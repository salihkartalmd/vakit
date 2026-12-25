# Keep kotlinx.serialization generated serializers and data models
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}

-keep,includedescriptorclasses class com.salihkartal.vakit.data.**$$serializer { *; }
-keepclassmembers class com.salihkartal.vakit.data.** {
    *** Companion;
}
-keepclasseswithmembers class com.salihkartal.vakit.data.** {
    kotlinx.serialization.KSerializer serializer(...);
}
