# Manifest-referenced components (also kept by AAPT's generated rules).
-keep class com.dsh.vol17.a17.VolumeAccessibilityService { *; }
-keep class com.dsh.vol17.a17.MediaNotificationListenerService { *; }
-keep class com.airbnb.lottie.** { *; }

# Okio references the JSR-305 annotation only in signatures.
-dontwarn javax.annotation.Nullable
-dontwarn javax.annotation.**
