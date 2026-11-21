# Project-specific R8/ProGuard rules for G Trippin' (Play Store release readiness)

# Preserve source line numbers and generic signatures (required for Retrofit/Moshi/Coroutines)
-keepattributes SourceFile,LineNumberTable,Signature,InnerClasses,EnclosingMethod,*Annotation*
-renamesourcefileattribute SourceFile

# Firestore & Firebase Models serialized via @IgnoreExtraProperties / toObject()
-keepclassmembers class com.example.data.model.** { *; }
-keep @com.google.firebase.firestore.IgnoreExtraProperties class * { *; }

# Remote Geocoding Retrofit interfaces & Moshi DTOs / generated JsonAdapters
-keep class com.example.data.remote.** { *; }
-keepclassmembers class com.example.data.remote.** { *; }
-keep class * extends com.squareup.moshi.JsonAdapter { public <init>(...); }

# Moshi JSON adapters & Room Entities
-keepclassmembers class com.example.data.local.** { *; }
-keep class com.example.data.local.*JsonAdapter { public <init>(...); }
-keepclassmembers class * {
    @com.squareup.moshi.FromJson *;
    @com.squareup.moshi.ToJson *;
}

# Credential Manager & Google Identity
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }

# WorkManager Workers instantiated via reflection
-keep class com.example.util.DailyTransitWorker { *; }
