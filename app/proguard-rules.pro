# Keep Room entities & DAOs
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**

# OkHttp & Coil
-dontwarn okhttp3.**
-dontwarn okio.**
-keepnames class okhttp3.internal.publicsuffix.PublicSuffixDatabase

# Media3 ExoPlayer
-dontwarn androidx.media3.**
-keepclassmembers class androidx.media3.** { *; }

# Keep ZUEKO TV models used in JSON serialization
-keep class com.zuekotv.app.data.model.** { *; }

# Keep libtorrent4j JNI & SWIG classes
-keep class org.libtorrent4j.** { *; }
-dontwarn org.libtorrent4j.**
