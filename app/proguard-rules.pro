# ML Kit, CameraX, and Compose ship their own consumer ProGuard rules inside their AARs.
# Keep only classes accessed reflectively if not covered by consumer rules.
-dontwarn com.google.android.gms.**
-dontwarn com.google.zxing.**

# Preserve ML Kit barcode scanning runtime classes referenced via JNI / reflection
-keep class com.google.android.libraries.barhopper.** { *; }
-keep class com.google.android.gms.internal.mlkit_vision_barcode_bundled.** { *; }
