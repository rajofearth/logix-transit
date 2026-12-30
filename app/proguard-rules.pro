# Keep Google GenAI SDK + Jackson models for reflection
-keep class com.google.genai.** { *; }
-keep class com.fasterxml.jackson.** { *; }
-dontwarn com.google.genai.**
-dontwarn com.google.auth.**
-dontwarn com.google.api.**
-dontwarn org.apache.http.**
-dontwarn org.apache.commons.**
-dontwarn io.grpc.**
-dontwarn io.opencensus.**
-dontwarn javax.annotation.**
-dontwarn java.lang.invoke.StringConcatFactory
-dontwarn org.codehaus.mojo.animal_sniffer.**
-dontwarn java.beans.ConstructorProperties
-dontwarn java.beans.Transient

# Keep Kotlinx Serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.logix.transit.**$$serializer { *; }
-keepclassmembers class com.logix.transit.** {
    *** Companion;
}
-keepclasseswithmembers class com.logix.transit.** {
    kotlinx.serialization.KSerializer serializer(...);
}
