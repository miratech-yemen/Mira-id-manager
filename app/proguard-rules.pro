-keep class com.rscja.** { *; }
-dontwarn com.rscja.**
-keep class com.miratechye.miraid.data.** { *; }
-keepclassmembers,allowobfuscation class * {
    @com.google.gson.annotations.SerializedName <fields>;
}
-keepattributes Signature,InnerClasses,EnclosingMethod,RuntimeVisibleAnnotations
