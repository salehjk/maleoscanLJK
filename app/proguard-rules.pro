# Maleo Scan ProGuard / R8 Rules
-keepattributes SourceFile,LineNumberTable,*Annotation*,Signature,InnerClasses,EnclosingMethod

# Pertahankan entitas & DAO Room agar kueri lokal aman saat R8 aktif
-keep class com.example.data.** { *; }
-keep class com.example.omr.** { *; }

# ZXing QR Code offline
-dontwarn com.google.zxing.**
-keep class com.google.zxing.** { *; }

# Kotlin Coroutines & Compose
-dontwarn kotlinx.coroutines.**
