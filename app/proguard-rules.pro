# Hilt and Room are wired at compile time. Add targeted keep rules as reflective APIs appear.
-keepattributes *Annotation*
-keep class com.luxeron.auroracut.data.local.** { *; }
