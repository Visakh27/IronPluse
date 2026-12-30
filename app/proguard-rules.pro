# Keep Room and Kotlinx Serialization models
-keepattributes *Annotation*
-keepclassmembers class * {
    @kotlinx.serialization.* <fields>;
}
