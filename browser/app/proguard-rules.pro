# Keep rules. Every line here exists because something looks a class up by name at
# runtime and would break if R8 renamed, merged or stripped it.

# The app itself: activities, the JS bridge, services and everything reached from
# the manifest.
-keep class com.mangoad.comango.** { *; }

# youtubedl-android: the engine is started through a native bridge and its JSON is
# mapped onto these classes by name.
-keep class com.yausername.** { *; }
-keep class com.fasterxml.jackson.** { *; }

# youtubedl-android unpacks its bundled binaries with commons-compress, and
# commons-compress builds zip extra-field parsers reflectively from class names
# (ExtraFieldUtils: Class.forName("...AsiExtraField").newInstance()). With these
# classes obfuscated, AsiExtraField became "R.a" and R8's merging turned it into a
# non-concrete class, so starting the engine died with
#   ExceptionInInitializerError <- RuntimeException: class R.a is not a concrete class
# Keep the whole tree under its real names, and do not let R8 merge any of it.
-keep class org.apache.commons.compress.** { *; }
-keep class org.tukaani.xz.** { *; }
# commons-io ships in the same downloader stack; nothing in it was proven broken,
# but it is the same family of library and keeping it costs little.
-keep class org.apache.commons.io.** { *; }

# Reflection needs the metadata, not just the names.
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod, Exceptions

# Anything the WebView calls back into, in any package.
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

# Optional codecs that commons-compress probes for and tolerates missing.
-dontwarn **
