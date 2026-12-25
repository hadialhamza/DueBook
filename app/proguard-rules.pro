# Disable AGP 9.1+ default repackaging into unnamed package for compatibility
-dontrepackage

# Keep domain models and Room entities intact under R8 minification
-keep class com.duebook.app.model.** { *; }
-keep class com.duebook.app.data.local.** { *; }
-keepattributes *Annotation*, RuntimeVisibleAnnotations, AnnotationDefault, Signature, InnerClasses, EnclosingMethod

# Keep Room Database implementations (room-runtime consumer rules also apply)
-keep class * extends androidx.room.RoomDatabase { void <init>(); }

# Google Play Services Auth warnings cleanup
-dontwarn com.google.errorprone.annotations.**
-dontwarn org.checkerframework.**
-dontwarn javax.annotation.**
