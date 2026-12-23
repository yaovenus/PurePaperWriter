# Keep Room entities & Kotlinx Serialization models
-keepattributes *Annotation*
-keepclassmembers class * {
    @kotlinx.serialization.Serializable <fields>;
}
-keep class com.purepaper.writer.data.backup.** { *; }
