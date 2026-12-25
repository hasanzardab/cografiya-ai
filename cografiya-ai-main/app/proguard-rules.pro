# kotlinx.serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class az.cografiya.ai.**$$serializer { *; }
-keepclassmembers class az.cografiya.ai.** { *** Companion; }
-keepclasseswithmembers class az.cografiya.ai.** { kotlinx.serialization.KSerializer serializer(...); }

# WebView JS interface (oyunlar)
-keepclassmembers class * { @android.webkit.JavascriptInterface <methods>; }
