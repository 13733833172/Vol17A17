# Manifest-referenced components (also kept by AAPT's generated rules).
-keep class io.github.vol17a17.VolumeAccessibilityService { *; }
-keep class io.github.vol17a17.MediaNotificationListenerService { *; }
-keep class com.airbnb.lottie.** { *; }

# Okio references the JSR-305 annotation only in signatures.
-dontwarn javax.annotation.Nullable
-dontwarn javax.annotation.**
