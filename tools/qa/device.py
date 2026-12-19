"""Stage 1 Android measurements. Only sanitized aggregates leave stdout."""
import argparse
import json
import re
import subprocess
import sys
import time
from datetime import datetime, timezone

APP = "com.luxeron.auroracut"
ACTIVITY = APP + ".MainActivity"


class DeviceError(Exception):
    pass


def number(output, pattern):
    match = re.search(pattern, output, re.MULTILINE)
    return int(match[1]) if match else None


def startup(output, package):
    if not re.search(r"^Status:\s*ok\s*$", output, re.M):
        raise DeviceError("Android did not confirm activity launch")
    if not re.search(rf"^Activity:\s*{re.escape(package)}/(?:{re.escape(APP)})?\.MainActivity\s*$", output, re.M):
        raise DeviceError("Unexpected launch target")
    state = re.search(r"^LaunchState:\s*(COLD|WARM|HOT|RELAUNCH)\s*$", output, re.M)
    return {
        "launch_state": state[1] if state else None,
        "total_ms": number(output, r"^TotalTime:\s*(\d+)\s*$"),
        "wait_ms": number(output, r"^WaitTime:\s*(\d+)\s*$"),
    }


def frames(output):
    count = number(output, r"^\s*Total frames rendered:\s*(\d+)")
    janky = number(output, r"^\s*Janky frames:\s*(\d+)")
    return {
        "frames": count,
        "janky": janky,
        "janky_percent": round(100 * janky / count, 3) if count and janky is not None else None,
        "p95_ms": number(output, r"^\s*95th percentile:\s*(\d+)ms"),
        "p99_ms": number(output, r"^\s*99th percentile:\s*(\d+)ms"),
        "stats_since_ns": number(output, r"^\s*Stats since:\s*(\d+)ns"),
    }


def memory(output):
    return {
        "pss_kib": number(output, r"\bTOTAL PSS:\s*(\d+)"),
        "rss_kib": number(output, r"\bTOTAL RSS:\s*(\d+)"),
    }


def power(battery, thermal):
    return {
        "battery_level": number(battery, r"^\s*level:\s*(\d+)"),
        "battery_scale": number(battery, r"^\s*scale:\s*(\d+)"),
        "battery_tenths_c": number(battery, r"^\s*temperature:\s*(-?\d+)"),
        "battery_status": number(battery, r"^\s*status:\s*(\d+)"),
        "thermal_status": number(thermal, r"^\s*Thermal Status:\s*(\d+)"),
    }


def installed_apk_bytes(shell, package):
    lines = shell("pm", "path", package).splitlines()
    if not lines:
        return None
    size = 0
    for line in lines:
        # Never pass unchecked shell metacharacters back to a device.
        if not re.fullmatch(r"package:/[a-zA-Z0-9_./~+=-]+\.apk", line):
            return None
        value = shell("stat", "-c", "%s", line.removeprefix("package:"))
        if not value.isdecimal():
            return None
        size += int(value)
    return size


def swipe_coordinates(output, package):
    focus = re.findall(r"mCurrentFocus=(.+)", output)
    dimensions = re.findall(r"\bcur=(\d+)x(\d+)\b", output)
    component = rf"{re.escape(package)}/(?:{re.escape(APP)})?\.MainActivity"
    if len(focus) != 1 or not re.fullmatch(rf"Window\{{\S+ u\d+ {component}\}}", focus[0].strip()):
        raise DeviceError("AuroraCut is not the only focused activity")
    if len(dimensions) != 1:
        raise DeviceError("Cannot identify a single display")
    width, height = map(int, dimensions[0])
    if not 200 <= width < height:
        raise DeviceError("Use full-screen portrait mode")
    return width // 2, int(height * 0.72), int(height * 0.36)


def emit(event, **details):
    utc = datetime.now(timezone.utc).isoformat(timespec="seconds")
    print(json.dumps({"utc": utc, "event": event, **details}), flush=True)


class Device:
    def __init__(self, serial, release):
        self.adb = ["adb"] + (["-s", serial] if serial else [])
        self.package = APP if release else APP + ".debug"

    def shell(self, *args, optional=False):
        result = subprocess.run(
            [*self.adb, "shell", *args], capture_output=True, timeout=25,
            encoding="utf-8", errors="replace",
        )
        if result.returncode:
            if optional:
                return ""
            raise DeviceError(f"adb shell {args[0].split()[0]} failed. Check adb devices and permissions")
        return result.stdout.strip()

    def launch(self):
        output = self.shell(
            "am", "start", "-W", "-a", "android.intent.action.MAIN",
            "-c", "android.intent.category.LAUNCHER", "-f", "0x10200000",
            "-n", f"{self.package}/{ACTIVITY}",
        )
        emit("launch", package=self.package, **startup(output, self.package))

    def pid(self):
        pid = self.shell("pidof", self.package, optional=True)
        if not pid.isdecimal():
            raise DeviceError("Expected one running AuroraCut main process")
        return pid

    def snapshot(self, elapsed_s=0, include_size=True):
        pid = self.pid()
        data = {
            **frames(self.shell("dumpsys", "gfxinfo", self.package)),
            **memory(self.shell("dumpsys", "meminfo", "-s", self.package)),
            **power(self.shell("dumpsys", "battery", optional=True),
                    self.shell("dumpsys", "thermalservice", optional=True)),
        }
        if include_size:
            data["apk_bytes"] = installed_apk_bytes(
                lambda *args: self.shell(*args, optional=True), self.package,
            )
        if self.pid() != pid:
            raise DeviceError("Process restarted while sampling")
        emit("sample", package=self.package, elapsed_s=elapsed_s, **data)
        return data["thermal_status"]

    def stress(self, seconds):
        pid = self.pid()
        started = time.monotonic()
        end = started + seconds
        next_sample = started
        gestures = 0
        emit("begin", package=self.package, requested_s=seconds)
        while time.monotonic() < end:
            now = time.monotonic()
            if now >= next_sample:
                status = self.snapshot(round(now - started, 2), include_size=gestures == 0)
                if status is not None and status >= 4:
                    raise DeviceError("Android reported critical thermal status")
                next_sample = now + 60
            if self.pid() != pid:
                raise DeviceError("Process restarted during stress")
            window = self.shell("dumpsys window | grep -E 'mCurrentFocus=|init=.*cur='")
            x, first, last = swipe_coordinates(window, self.package)
            if time.monotonic() >= end:
                break
            if gestures % 10 >= 5:
                first, last = last, first
            result = self.shell("input", "swipe", str(x), str(first), str(x), str(last), "350")
            if result:
                raise DeviceError("Unexpected input response. Check USB input permissions")
            gestures += 1
            time.sleep(max(0, min(2, end - time.monotonic())))
        elapsed = round(time.monotonic() - started, 2)
        self.snapshot(elapsed, include_size=False)
        if self.pid() != pid or not gestures:
            raise DeviceError("Process restarted or no gestures were sent")
        emit("end", elapsed_s=elapsed, swipes_sent=gestures)


def main(argv=None):
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--serial", help="adb device selector")
    parser.add_argument("--release", action="store_true", help="use release package")
    commands = parser.add_subparsers(dest="command", required=True)
    commands.add_parser("launch", help="launch once and report Android's launch classification")
    commands.add_parser("snapshot", help="sample the running application")
    stress = commands.add_parser("stress", help="supervised gallery swipes for up to 30 minutes")
    stress.add_argument("--swipe-gallery", action="store_true", required=True,
                        help="confirm gallery is visible full-screen in portrait and permit input")
    stress.add_argument("--seconds", type=int, default=1800)
    args = parser.parse_args(argv)
    device = Device(args.serial, args.release)
    try:
        if args.command == "stress":
            if not 10 <= args.seconds <= 1800:
                parser.error("--seconds must be in 10..1800")
            device.stress(args.seconds)
        elif args.command == "launch":
            device.launch()
        else:
            device.snapshot()
    except (OSError, subprocess.TimeoutExpired, DeviceError, KeyboardInterrupt) as error:
        emit("aborted", reason=str(error) if isinstance(error, DeviceError) else type(error).__name__)
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())
