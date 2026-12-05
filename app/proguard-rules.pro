# Keep serialization & Room entities
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.gar.galacticcapital.**$$serializer { *; }
-keepclassmembers class com.gar.galacticcapital.** {
    *** Companion;
}
-keepclasseswithmembers class com.gar.galacticcapital.** {
    kotlinx.serialization.KSerializer serializer(...);
}
