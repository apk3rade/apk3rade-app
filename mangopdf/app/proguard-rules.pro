# Not applied: release builds ship unshrunk on purpose (completeness and safety over size).
# Kept for the day shrinking is proven safe on a device.
-keep class org.bouncycastle.jce.provider.** { *; }
-keep class org.bouncycastle.jcajce.provider.** { *; }
-dontwarn org.bouncycastle.**
-dontwarn com.tom_roush.**
