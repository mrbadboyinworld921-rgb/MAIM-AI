package com.example.device

import android.Manifest
import android.app.Activity
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.R
import com.example.ai.DeviceTelemetry
import com.example.data.local.ConnectedAppEntity
import com.example.security.CyberShieldEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.Locale
import java.util.concurrent.TimeUnit

data class InstalledPhoneApp(
    val label: String,
    val packageName: String
)

const val REMINDER_CHANNEL_ID = "maim_reminders"

class ReminderWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val title = inputData.getString("title") ?: "MAIM Scheduled Reminder"
        val body = inputData.getString("body") ?: "Your scheduled reminder is due."

        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE)
            as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                REMINDER_CHANNEL_ID,
                "MAIM Reminders & Briefings",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Scheduled reminders and daily assistant alerts"
            }
            manager.createNotificationChannel(channel)
        }

        val canNotify = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

        if (canNotify) {
            val notification = NotificationCompat.Builder(applicationContext, REMINDER_CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(body)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .build()
            manager.notify((System.currentTimeMillis() % 100_000).toInt(), notification)
        }
        return Result.success()
    }
}

class DeviceControlManager(private val context: Context) {

    private val shield = CyberShieldEngine()

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val knownAppPackages = mapOf(
        "youtube" to "com.google.android.youtube",
        "chrome" to "com.android.chrome",
        "browser" to "com.android.chrome",
        "gmail" to "com.google.android.gm",
        "mail" to "com.google.android.gm",
        "whatsapp" to "com.whatsapp",
        "instagram" to "com.instagram.android",
        "insta" to "com.instagram.android",
        "facebook" to "com.facebook.katana",
        "telegram" to "org.telegram.messenger",
        "twitter" to "com.twitter.android",
        "maps" to "com.google.android.apps.maps",
        "google maps" to "com.google.android.apps.maps",
        "spotify" to "com.spotify.music",
        "jiosaavn" to "com.jio.media.jiobeats",
        "saavn" to "com.jio.media.jiobeats",
        "settings" to "com.android.settings",
        "calculator" to "com.google.android.calculator",
        "clock" to "com.google.android.deskclock",
        "calendar" to "com.google.android.calendar",
        "camera" to "com.google.android.GoogleCamera",
        "phone" to "com.google.android.dialer",
        "dialer" to "com.google.android.dialer",
        "messages" to "com.google.android.apps.messaging",
        "sms" to "com.google.android.apps.messaging",
        "photos" to "com.google.android.apps.photos",
        "gallery" to "com.google.android.apps.photos",
        "play store" to "com.android.vending",
        "playstore" to "com.android.vending",
        "phonepe" to "com.phonepe.app",
        "paytm" to "net.one97.paytm",
        "gpay" to "com.google.android.apps.nbu.paisa.user",
        "google pay" to "com.google.android.apps.nbu.paisa.user",
        "amazon" to "in.amazon.mShop.android.shopping",
        "flipkart" to "com.flipkart.android",
        "zomato" to "com.application.zomato",
        "swiggy" to "in.swiggy.android"
    )

    fun readTelemetry(appBrightnessPercent: Int): DeviceTelemetry {
        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val batteryPct = if (level >= 0 && scale > 0) (level * 100) / scale else 100
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork
        val caps = cm.getNetworkCapabilities(network)
        val isOnline = caps != null && (
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
            )
        val netLabel = when {
            caps == null -> "OFFLINE"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "WI-FI LINK"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "CELLULAR"
            else -> "ONLINE"
        }

        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val maxVol = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val curVol = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
        val volPct = ((curVol * 100f) / maxVol).toInt().coerceIn(0, 100)

        return DeviceTelemetry(
            batteryPercent = batteryPct,
            isCharging = isCharging,
            isOnline = isOnline,
            networkLabel = netLabel,
            mediaVolumePercent = volPct,
            appBrightnessPercent = appBrightnessPercent
        )
    }

    fun adjustMediaVolume(directionOrSet: String, targetPercent: Int): Int {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val maxVol = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val current = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
        val next = when {
            targetPercent in 0..100 -> ((targetPercent / 100f) * maxVol).toInt()
            directionOrSet.contains("mute", ignoreCase = true) -> 0
            directionOrSet.contains("down", ignoreCase = true) ||
                directionOrSet.contains("low", ignoreCase = true) -> (current - (maxVol / 5).coerceAtLeast(1)).coerceAtLeast(0)
            else -> (current + (maxVol / 5).coerceAtLeast(1)).coerceAtMost(maxVol)
        }
        audio.setStreamVolume(AudioManager.STREAM_MUSIC, next, AudioManager.FLAG_SHOW_UI)
        return ((next * 100f) / maxVol).toInt().coerceIn(0, 100)
    }

    fun canWriteSystemSettings(): Boolean = Settings.System.canWrite(context)

    fun openWriteSettingsScreen() {
        val intent = Intent(
            Settings.ACTION_MANAGE_WRITE_SETTINGS,
            Uri.parse("package:${context.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    fun applyAppWindowBrightness(activity: Activity?, percent: Int): Int {
        val clamped = percent.coerceIn(5, 100)
        activity?.window?.let { win ->
            val lp = win.attributes
            lp.screenBrightness = clamped / 100f
            win.attributes = lp
        }
        if (canWriteSystemSettings()) {
            val sysValue = ((clamped / 100f) * 255f).toInt().coerceIn(10, 255)
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
            )
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS,
                sysValue
            )
        }
        return clamped
    }

    fun listLaunchablePhoneApps(): List<InstalledPhoneApp> {
        val pm = context.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(mainIntent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(mainIntent, 0)
        }
        return resolved
            .mapNotNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                if (pkg == context.packageName) return@mapNotNull null
                val label = info.loadLabel(pm)?.toString()?.trim().orEmpty()
                if (label.isBlank()) return@mapNotNull null
                InstalledPhoneApp(label = label, packageName = pkg)
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase(Locale.ROOT) }
    }

    fun openAppByName(
        rawName: String,
        connectedApps: List<ConnectedAppEntity> = emptyList()
    ): String {
        val query = rawName.trim().lowercase(Locale.ROOT)
        val pm = context.packageManager

        val userConnectedPkg = connectedApps.firstOrNull {
            query.contains(it.aliasName.lowercase(Locale.ROOT)) ||
                it.aliasName.lowercase(Locale.ROOT).contains(query) ||
                query == it.packageName.lowercase(Locale.ROOT)
        }?.packageName

        val knownPkg = knownAppPackages.entries
            .firstOrNull { query.contains(it.key) }
            ?.value

        val discoveredPkg = if (userConnectedPkg == null && knownPkg == null) {
            listLaunchablePhoneApps().firstOrNull {
                val lowerLabel = it.label.lowercase(Locale.ROOT)
                query.contains(lowerLabel) || lowerLabel.contains(query)
            }?.packageName
        } else null

        val candidatePkg = userConnectedPkg ?: knownPkg ?: discoveredPkg

        val launchIntent = candidatePkg?.let { pm.getLaunchIntentForPackage(it) }
            ?: when {
                query.contains("calculator") -> pm.getLaunchIntentForPackage("com.android.calculator2")
                query.contains("camera") -> pm.getLaunchIntentForPackage("com.android.camera2")
                query.contains("phone") || query.contains("dialer") ->
                    Intent(Intent.ACTION_DIAL).takeIf { it.resolveActivity(pm) != null }
                else -> null
            }

        return if (launchIntent != null) {
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(launchIntent)
            "Launched $rawName."
        } else {
            val storeUri = if (candidatePkg != null) {
                Uri.parse("https://play.google.com/store/apps/details?id=$candidatePkg")
            } else {
                Uri.parse("https://play.google.com/store/search?q=${Uri.encode(rawName)}&c=apps")
            }
            val storeIntent = Intent(Intent.ACTION_VIEW, storeUri)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching {
                context.startActivity(storeIntent)
                "$rawName is not installed — opened Google Play Store to install it."
            }.getOrElse {
                "App \"$rawName\" is not installed on this device."
            }
        }
    }

    fun openWebsite(rawUrl: String): String {
        val safeUrl = shield.validateExternalUrl(rawUrl).getOrElse { err ->
            return err.localizedMessage ?: "Blocked unsafe URL."
        }
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            context.startActivity(intent)
            "Opened $safeUrl in browser."
        }.getOrElse {
            "Could not open URL $safeUrl: ${it.localizedMessage}"
        }
    }

    fun searchGoogle(query: String): String {
        val encoded = Uri.encode(query)
        val url = "https://www.google.com/search?q=$encoded"
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            context.startActivity(intent)
            "Opened Google Search for \"$query\"."
        }.getOrElse {
            "Unable to launch browser search: ${it.localizedMessage}"
        }
    }

    fun setAlarm(hour: Int, minute: Int, label: String): String {
        val safeHour = if (hour in 0..23) hour else 7
        val safeMin = if (minute in 0..59) minute else 0
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, safeHour)
            putExtra(AlarmClock.EXTRA_MINUTES, safeMin)
            putExtra(AlarmClock.EXTRA_MESSAGE, label.ifBlank { "MAIM Alarm" })
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            String.format("Prepared alarm for %02d:%02d (%s).", safeHour, safeMin, label.ifBlank { "MAIM Alarm" })
        }.getOrElse {
            "Clock app unavailable for setting alarms: ${it.localizedMessage}"
        }
    }

    fun setTimer(minutes: Int, label: String): String {
        val seconds = (if (minutes > 0) minutes else 5) * 60
        val intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
            putExtra(AlarmClock.EXTRA_LENGTH, seconds)
            putExtra(AlarmClock.EXTRA_MESSAGE, label.ifBlank { "MAIM Timer" })
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            "Prepared a ${seconds / 60}-minute timer."
        }.getOrElse {
            "Clock app unavailable for timers: ${it.localizedMessage}"
        }
    }

    fun createCalendarEvent(title: String, details: String): String {
        val startMillis = System.currentTimeMillis() + TimeUnit.HOURS.toMillis(1)
        val intent = Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.Events.TITLE, title.ifBlank { "MAIM Scheduled Event" })
            putExtra(CalendarContract.Events.DESCRIPTION, details)
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMillis)
            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, startMillis + TimeUnit.HOURS.toMillis(1))
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            "Opened Calendar composer for \"${title.ifBlank { "Event" }}\"."
        }.getOrElse {
            "Calendar app unavailable: ${it.localizedMessage}"
        }
    }

    fun scheduleReminderNotification(title: String, delayMinutes: Int): String {
        val safeDelay = delayMinutes.coerceIn(1, 10_080).toLong()
        val data = Data.Builder()
            .putString("title", "MAIM Reminder")
            .putString("body", title)
            .build()
        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(safeDelay, TimeUnit.MINUTES)
            .setInputData(data)
            .build()
        WorkManager.getInstance(context).enqueue(request)
        return "Scheduled notification reminder \"$title\" in $safeDelay minute(s)."
    }

    suspend fun fetchWebsiteReadableText(rawUrl: String): Result<String> = withContext(Dispatchers.IO) {
        val normalized = shield.validateExternalUrl(rawUrl).getOrElse { err ->
            return@withContext Result.failure(err)
        }
        runCatching {
            val request = Request.Builder()
                .url(normalized)
                .header("User-Agent", "Mozilla/5.0 (Android) MAIM-Assistant/1.0")
                .build()
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IllegalStateException("HTTP ${response.code} fetching $normalized")
                }
                val html = response.body?.string().orEmpty()
                val stripped = html
                    .replace(Regex("(?is)<script.*?>.*?</script>"), " ")
                    .replace(Regex("(?is)<style.*?>.*?</style>"), " ")
                    .replace(Regex("(?is)<[^>]+>"), " ")
                    .replace("&nbsp;", " ")
                    .replace("&amp;", "&")
                    .replace(Regex("\\s+"), " ")
                    .trim()
                if (stripped.isBlank()) {
                    throw IllegalStateException("No readable text found at $normalized.")
                }
                stripped
            }
        }
    }

    fun readDocumentContent(uri: Uri): Pair<String, String> {
        val name = queryDisplayName(uri)
        val text = context.contentResolver.openInputStream(uri)?.use { stream ->
            val bytes = stream.readBytes()
            val maxBytes = bytes.take(64_000).toByteArray()
            String(maxBytes, Charsets.UTF_8)
        }.orEmpty()
        return name to text
    }

    fun decodeBoundedBitmap(uri: Uri): Bitmap? {
        return context.contentResolver.openInputStream(uri)?.use { stream ->
            val original = BitmapFactory.decodeStream(stream) ?: return@use null
            val maxDim = 1280
            if (original.width <= maxDim && original.height <= maxDim) {
                original
            } else {
                val scale = minOf(maxDim.toFloat() / original.width, maxDim.toFloat() / original.height)
                Bitmap.createScaledBitmap(
                    original,
                    (original.width * scale).toInt().coerceAtLeast(1),
                    (original.height * scale).toInt().coerceAtLeast(1),
                    true
                )
            }
        }
    }

    fun queryDisplayName(uri: Uri): String {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) return cursor.getString(idx) ?: "Selected Document"
                }
            }
        return uri.lastPathSegment ?: "Selected Document"
    }

    suspend fun fetchLiveWeather(cityQuery: String): Result<String> = withContext(Dispatchers.IO) {
        val city = cityQuery.trim().ifBlank { "New Delhi" }
        runCatching {
            val geoUrl = "https://geocoding-api.open-meteo.com/v1/search?name=${Uri.encode(city)}&count=1&language=en&format=json"
            val geoReq = Request.Builder().url(geoUrl).build()
            val geoBody = httpClient.newCall(geoReq).execute().use { resp ->
                if (!resp.isSuccessful) throw IllegalStateException("Weather geocoding HTTP ${resp.code}")
                resp.body?.string().orEmpty()
            }
            val geoJson = org.json.JSONObject(geoBody)
            val results = geoJson.optJSONArray("results")
                ?: throw IllegalStateException("Location \"$city\" not found.")
            if (results.length() == 0) throw IllegalStateException("Location \"$city\" not found.")
            val place = results.getJSONObject(0)
            val lat = place.getDouble("latitude")
            val lon = place.getDouble("longitude")
            val resolvedName = listOfNotNull(
                place.optString("name").takeIf { it.isNotBlank() },
                place.optString("country").takeIf { it.isNotBlank() }
            ).joinToString(", ")

            val wxUrl = "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m,relative_humidity_2m,apparent_temperature,wind_speed_10m,weather_code&timezone=auto"
            val wxReq = Request.Builder().url(wxUrl).build()
            val wxBody = httpClient.newCall(wxReq).execute().use { resp ->
                if (!resp.isSuccessful) throw IllegalStateException("Weather forecast HTTP ${resp.code}")
                resp.body?.string().orEmpty()
            }
            val current = org.json.JSONObject(wxBody).getJSONObject("current")
            val temp = current.optDouble("temperature_2m")
            val feelsLike = current.optDouble("apparent_temperature")
            val humidity = current.optInt("relative_humidity_2m")
            val wind = current.optDouble("wind_speed_10m")
            val code = current.optInt("weather_code", 0)
            val condition = describeWeatherCode(code)

            "Live weather for $resolvedName: $condition, Temperature ${temp}°C (feels like ${feelsLike}°C), Humidity $humidity%, Wind ${wind} km/h."
        }
    }

    suspend fun fetchTrendingNews(topic: String): Result<String> = withContext(Dispatchers.IO) {
        val cleanTopic = topic.trim()
        val url = if (cleanTopic.isBlank() || cleanTopic.equals("general", ignoreCase = true) || cleanTopic.equals("india", ignoreCase = true)) {
            "https://news.google.com/rss?hl=en-IN&gl=IN&ceid=IN:en"
        } else {
            "https://news.google.com/rss/search?q=${Uri.encode(cleanTopic)}&hl=en-IN&gl=IN&ceid=IN:en"
        }
        runCatching {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0 (Android) MAIM-Assistant/1.0")
                .build()
            val xml = httpClient.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) throw IllegalStateException("News feed HTTP ${resp.code}")
                resp.body?.string().orEmpty()
            }
            val itemRegex = Regex("(?is)<item>.*?<title>(.*?)</title>.*?</item>")
            val headlines = itemRegex.findAll(xml)
                .map { match ->
                    match.groupValues[1]
                        .replace("<![CDATA[", "")
                        .replace("]]>", "")
                        .replace("&amp;", "&")
                        .replace("&quot;", "\"")
                        .replace("&#39;", "'")
                        .trim()
                }
                .filter { it.isNotBlank() }
                .take(6)
                .toList()
            if (headlines.isEmpty()) throw IllegalStateException("No news headlines parsed.")
            "Live trending headlines:\n" + headlines.mapIndexed { idx, h -> "${idx + 1}. $h" }.joinToString("\n")
        }
    }

    fun shareText(text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(intent, "Share via")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }

    private fun describeWeatherCode(code: Int): String = when (code) {
        0 -> "Clear sky"
        1, 2, 3 -> "Partly cloudy"
        45, 48 -> "Foggy"
        51, 53, 55 -> "Light drizzle"
        61, 63, 65 -> "Rain"
        71, 73, 75 -> "Snowfall"
        80, 81, 82 -> "Rain showers"
        95, 96, 99 -> "Thunderstorm"
        else -> "Moderate conditions"
    }

    fun deleteDocumentSafely(uri: Uri): Boolean {
        return runCatching {
            DocumentsContract.deleteDocument(context.contentResolver, uri)
        }.getOrDefault(false)
    }
}
