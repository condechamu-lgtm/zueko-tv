# ==============================================================================
# ZUEKO TV v1.4.0 PRO — R8 / ProGuard Production Rules (Zero Force-Closes on Android TV & Mobile)
# ==============================================================================

-keepattributes Signature, InnerClasses, EnclosingMethod, RuntimeVisibleAnnotations
-keepattributes RuntimeVisibleParameterAnnotations, *Annotation*
-keepattributes SourceFile, LineNumberTable

# Preserve Kotlin FunctionBase.getArity(), FunctionN interfaces & Compose ComposableLambdaImpl
# so R8 never strips arity metadata checked by TypeIntrinsics.beforeCheckcastToFunctionOfArity
-keep interface kotlin.jvm.internal.FunctionBase { *; }
-keep class kotlin.jvm.internal.Lambda { *; }
-keep interface kotlin.jvm.functions.** { *; }
-keep class androidx.compose.runtime.internal.ComposableLambdaImpl { *; }

# Preserve all Kotlin & Java enum methods used across DataStore, Room TypeConverters & JSON parsing
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# 1. ZUEKO TV DTOs, JSON Models, WallpaperTransformConfig, Application, Player Controller & Puente QR
-keep class com.zuekotv.app.ZuekoApplication { *; }
-keep class com.zuekotv.app.ui.player.** { *; }
-keep class com.zuekotv.app.data.model.WallpaperTransformConfig { *; }
-keep class com.zuekotv.app.data.model.** { *; }
-keep class com.zuekotv.app.data.stremio.** { *; }
-keep class com.zuekotv.app.data.ai.** { *; }
-keep class com.zuekotv.app.data.weather.** { *; }
-keep class com.zuekotv.app.data.updater.** { *; }
-keep class com.zuekotv.app.data.backup.** { *; }
-keep class com.zuekotv.app.data.prefs.** { *; }
-keep class com.zuekotv.app.data.remote.** { *; }
-keep class com.zuekotv.app.data.qrserver.** { *; }
-keep class com.zuekotv.app.data.parser.** { *; }
-keep class com.zuekotv.app.data.torrent.** { *; }
-keep class com.zuekotv.app.util.** { *; }
-keep class com.zuekotv.app.BuildConfig { *; }

# 1B. v1.4.0–v1.4.7 — TV Colombia + TV Latina + TV Premium multi-source IPTV & playlistId M3U isolation engine
-keep class com.zuekotv.app.data.live.** { *; }
-keep class com.zuekotv.app.data.m3u.** { *; }

# 2. Room Database v7, @Entity, @Dao, Migrations & KSP Generated Implementations
-keep class * extends androidx.room.RoomDatabase
-keep class * extends androidx.room.RoomDatabase { *; }
-keep class * implements androidx.room.RoomDatabase { *; }
-keep class * extends androidx.room.migration.Migration { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao class * { *; }
-keep @androidx.room.Dao interface * { *; }
-keep class com.zuekotv.app.data.local.** { *; }
-dontwarn androidx.room.paging.**

# 3. OkHttp, Okio & HTTP/2 Networking
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
-keepnames class okhttp3.internal.publicsuffix.PublicSuffixDatabase
-keep class okhttp3.** { *; }
-keep interface okhttp3.** { *; }
-keep class okio.** { *; }
-keep interface okio.** { *; }

# 4. JSON / Serialization / Retrofit / Gson / Kotlinx.Serialization Compatibility Guards
-dontwarn kotlinx.serialization.**
-dontwarn com.google.gson.**
-dontwarn retrofit2.**
-keepattributes *Annotation*
-keepclassmembers class * {
    @kotlinx.serialization.Serializable <fields>;
}

# 5. Media3 / ExoPlayer (HLS, DASH, RTSP, Extractors, OkHttpDataSource, DefaultHttpDataSource, Hardware MediaCodec, AudioFX)
-keep class androidx.media3.** { *; }
-keep interface androidx.media3.** { *; }
-dontwarn androidx.media3.**

# 6. Coil ImageLoader & Custom ImageLoaderFactory
-dontwarn coil.**
-keep class coil.** { *; }
-keep interface coil.** { *; }
-keep class * implements coil.ImageLoaderFactory { *; }

# 7. libtorrent4j & FrostWire Native JNI / SWIG Classes (arm64-v8a & armeabi-v7a)
-keep class org.libtorrent4j.** { *; }
-keep interface org.libtorrent4j.** { *; }
-dontwarn org.libtorrent4j.**
-keep class com.frostwire.** { *; }
-keep interface com.frostwire.** { *; }
-dontwarn com.frostwire.**

# 8. ZXing QR Generator & WorkManager CoroutineWorker
-keep class com.google.zxing.** { *; }
-dontwarn com.google.zxing.**
-keep class * extends androidx.work.Worker
-keep class * extends androidx.work.CoroutineWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
