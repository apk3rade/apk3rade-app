# Mango PDF release rules.

# Bouncy Castle registers its JCA implementations by class name, so the provider
# tables and the classes they point at must keep their names, or opening an
# encrypted PDF throws at runtime.
-keep class org.bouncycastle.jce.provider.** { *; }
-keep class org.bouncycastle.jcajce.provider.** { *; }

# pdfbox-android loads its fonts and cmaps from packaged assets (untouched by R8);
# the Java API is reached directly and needs no keeps.

-dontwarn org.bouncycastle.**
-dontwarn com.tom_roush.**
