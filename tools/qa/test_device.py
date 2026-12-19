"""Synthetic Android output only. Tests require neither adb nor a phone."""
import contextlib
import io
import unittest
from unittest.mock import patch

import device

PACKAGE = device.APP + ".debug"
SCREEN = f"""
    init=1200x2600 440dpi cur=1200x2600 app=1200x2450
    mCurrentFocus=Window{{abc u0 {PACKAGE}/{device.ACTIVITY}}}
"""


class FixtureTest(unittest.TestCase):
    def test_launch_uses_android_classification(self):
        report = f"Status: ok\nActivity: {PACKAGE}/{device.ACTIVITY}\nWaitTime: 230"
        self.assertEqual(
            {"launch_state": None, "total_ms": None, "wait_ms": 230},
            device.startup(report, PACKAGE),
        )
        for state in ("COLD", "WARM", "HOT"):
            result = device.startup(f"{report}\nLaunchState: {state}\nTotalTime: 200", PACKAGE)
            self.assertEqual(state, result["launch_state"])
            self.assertEqual(200, result["total_ms"])
        with self.assertRaises(device.DeviceError):
            device.startup(report, device.APP)
        with self.assertRaises(device.DeviceError):
            device.startup("Status: timeout", PACKAGE)

    def test_gfxinfo_skips_legacy_and_reports_unknown_when_no_frames(self):
        output = """Stats since: 12345ns
Total frames rendered: 120
Janky frames: 2 (1.67%)
Janky frames (legacy): 15 (12.50%)
95th percentile: 8ms
99th percentile: 15ms"""
        self.assertEqual(
            dict(frames=120, janky=2, janky_percent=1.667, stats_since_ns=12345, p95_ms=8, p99_ms=15),
            device.frames(output),
        )
        self.assertIsNone(device.frames("Total frames rendered: 0\nJanky frames: 0")["janky_percent"])
        self.assertIsNone(device.frames("Janky frames (legacy): 1")["janky"])

    def test_memory_and_power(self):
        self.assertEqual(
            dict(pss_kib=40123, rss_kib=70123),
            device.memory("TOTAL PSS: 40123            TOTAL RSS: 70123    TOTAL SWAP PSS: 10"),
        )
        self.assertEqual(
            dict(battery_level=40, battery_scale=100, battery_tenths_c=315,
                 battery_status=2, thermal_status=0),
            device.power("  level: 40\n  scale: 100\n  temperature: 315\n  status: 2",
                         "Thermal Status: 0\nCached temperatures:"),
        )
        self.assertIsNone(device.memory("")["pss_kib"])
        self.assertIsNone(device.power("", "Permission Denial")["thermal_status"])

    def test_apk_size_includes_splits_and_rejects_bad_paths(self):
        path = "package:/data/app/~~abc_12==/package.1-z==/"
        values = iter([path + "base.apk\n" + path + "split.apk", "400", "300"])
        self.assertEqual(700, device.installed_apk_bytes(lambda *args: next(values), PACKAGE))
        values = iter([path + "bad;name.apk"])
        self.assertIsNone(device.installed_apk_bytes(lambda *args: next(values), PACKAGE))

    def test_swipes_require_single_portrait_window_and_exact_package(self):
        self.assertEqual((600, 1872, 936), device.swipe_coordinates(SCREEN, PACKAGE))
        for output in (SCREEN + SCREEN, SCREEN.replace(PACKAGE, PACKAGE + "2"),
                       SCREEN.replace("cur=1200x2600", "cur=2600x1200"), "mCurrentFocus=null"):
            with self.assertRaises(device.DeviceError):
                device.swipe_coordinates(output, PACKAGE)

    def test_stress_aborts_on_critical_thermal_status(self):
        phone = device.Device(None, False)
        with patch.object(phone, "snapshot", return_value=4), patch.object(phone, "pid", return_value="1"):
            with self.assertRaises(device.DeviceError), contextlib.redirect_stdout(io.StringIO()):
                phone.stress(10)

    def test_supervised_stress_alternates_and_samples(self):
        phone = device.Device(None, False)
        now = [0]
        events = []
        with (
            patch.object(phone, "snapshot", return_value=1) as sample,
            patch.object(phone, "pid", return_value="1"),
            patch.object(phone, "shell", side_effect=lambda *args: "" if args[0] == "input" else SCREEN) as shell,
            patch("device.time.monotonic", side_effect=lambda: now[0]),
            patch("device.time.sleep", side_effect=lambda delay: now.__setitem__(0, now[0] + delay)),
            patch("device.emit", side_effect=lambda event, **data: events.append(event)),
        ):
            phone.stress(61)
        actions = [call.args for call in shell.call_args_list if call.args[0] == "input"]
        self.assertEqual(["begin", "end"], events)
        self.assertEqual(31, len(actions))
        self.assertEqual([0, 60, 61], [call.args[0] for call in sample.call_args_list])
        self.assertEqual(("input", "swipe", "600", "1872", "600", "936", "350"), actions[0])
        self.assertEqual(("input", "swipe", "600", "936", "600", "1872", "350"), actions[5])

    def test_stress_refuses_implicit_input(self):
        with patch.object(device.Device, "shell") as shell, contextlib.redirect_stderr(io.StringIO()):
            with self.assertRaises(SystemExit):
                device.main(["stress"])
            shell.assert_not_called()

    def test_lost_focus_and_restart_abort_before_input(self):
        for responses in (["1", "2"], ["1", "1", "mCurrentFocus=null"]):
            phone = device.Device(None, False)
            with patch.object(phone, "snapshot", return_value=None), patch.object(phone, "shell", side_effect=responses) as shell:
                with self.assertRaises(device.DeviceError), contextlib.redirect_stdout(io.StringIO()):
                    phone.stress(10)
                self.assertFalse(any(call.args[0] == "input" for call in shell.call_args_list))


if __name__ == "__main__":
    unittest.main()
