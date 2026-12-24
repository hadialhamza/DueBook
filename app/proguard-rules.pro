# Add project specific ProGuard rules here.

# Keep Firestore models and Room entities intact under R8 minification
-keep class com.example.model.** { *; }
-keep class com.example.data.local.** { *; }
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod

# Keep Firebase Firestore & Credential Manager reflection classes safe
-keep class * extends androidx.room.RoomDatabase
-dontwarn com.google.errorprone.annotations.**
-dontwarn org.checkerframework.**
-dontwarn javax.annotation.**
-dontwarn org.codehaus.mojo.animal_sniffer.**
-dontwarn io.grpc.**
-keep class com.google.android.libraries.identity.googleid.** { *; }
-keep class androidx.credentials.playservices.** { *; }
