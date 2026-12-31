# CHATC ProGuard / R8 rules

# Keep line numbers for Crashlytics stack traces
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Kotlinx Serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class com.chatc.app.** {
    *** Companion;
}
-keepclasseswithmembers class com.chatc.app.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.chatc.app.**$$serializer { *; }

# Firebase / Firestore
-keep class com.google.firebase.** { *; }
-keep class com.google.android.gms.** { *; }
-dontwarn com.google.firebase.**
-keepnames class com.chatc.app.data.remote.firebase.** { *; }

# Retrofit / OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn retrofit2.**
-keepattributes Signature, Exceptions
-keepclasseswithmembers,allowshrinking interface retrofit2.Call
-keepclasseswithmembers,allowshrinking class retrofit2.Response

# Room
-keep class * extends androidx.room.RoomDatabase
-dontwarn androidx.room.paging.**

# ZXing
-keep class com.google.zxing.** { *; }

# Compose
-dontwarn androidx.compose.**
