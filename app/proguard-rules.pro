-keepattributes *Annotation*,InnerClasses,EnclosingMethod,Signature
-keep class br.com.destinai.core.network.** { *; }
-keep class br.com.destinai.data.local.entity.** { *; }
-keepclassmembers class * {
    @kotlinx.serialization.SerialName <fields>;
}
-dontwarn java.lang.invoke.StringConcatFactory
