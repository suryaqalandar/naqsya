# Hanya pustaka yang tidak dipakai yang dibuang. Kode Naqsya sendiri disimpan utuh, dan nama aslinya tidak disamarkan
# supaya laporan galat tetap terbaca.
-dontobfuscate
-keep class com.suryaqalandar.naqsya.** { *; }
-keepattributes SourceFile,LineNumberTable
-keepclassmembers class * { @android.webkit.JavascriptInterface <methods>; }
