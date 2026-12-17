# Keep PDFBox-Android reflection & font/cmap resources
-keep class com.tom_roush.pdfbox.** { *; }
-keep class com.tom_roush.fontbox.** { *; }
-keep class com.tom_roush.harmony.** { *; }
-dontwarn com.tom_roush.pdfbox.**
-dontwarn com.tom_roush.fontbox.**
-dontwarn com.tom_roush.harmony.**
-dontwarn org.bouncycastle.**

# Keep ZXing QR encoder classes
-keep class com.google.zxing.** { *; }
-dontwarn com.google.zxing.**

# Keep AndroidX ExifInterface & DataStore
-keep class androidx.exifinterface.** { *; }
-keepclassmembers class * extends androidx.lifecycle.ViewModel {
    <init>(...);
}
-keepclassmembers class * extends androidx.lifecycle.AndroidViewModel {
    <init>(...);
}
