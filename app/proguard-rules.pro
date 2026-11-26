# MorisTrails-specific rules will be added alongside libraries that require them.
# Retrofit model classes will use explicit serialization annotations in the network module.

# kotlinx.serialization: keep generated serializers for our @Serializable DTOs
# (weather, trail routes, Cloud Functions request/response bodies).
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclasseswithmembers class mu.moristrails.**.*$$serializer {
    *** INSTANCE;
}
-keepclassmembers class mu.moristrails.** {
    *** Companion;
}
-keepclasseswithmembers class mu.moristrails.** {
    kotlinx.serialization.KSerializer serializer(...);
}
