package com.example.ui.screens

import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import android.graphics.Color
import android.util.TypedValue
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdView
import android.content.Intent
import android.content.pm.ActivityInfo
import coil.compose.AsyncImage
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.media.RadioPlaybackService
import com.example.ui.components.GlassCard
import com.example.ui.theme.DeerCyan
import com.example.ui.theme.DeerSurface
import com.example.ui.theme.DeerTextPrimary
import com.example.ui.theme.DeerTextSecondary
import com.google.firebase.Firebase
import com.google.firebase.firestore.firestore
import com.google.firebase.firestore.FieldValue
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private enum class MediaMode { HOROSCOPE, JOBS, RADIO }
private enum class HoroscopeLanguage { SI, EN, TA }

private data class JobPortal(val title: String, val description: String, val url: String, val authority: String)
private fun officialJobPortals(country: String): List<JobPortal> = when (country) {
    "LK" -> listOf(
        JobPortal("Department of Manpower & Employment – Career Go", "Sri Lanka public employment service and jobseeker / employer portal", "https://www.dme.lk/", "Government of Sri Lanka"),
        JobPortal("Government Information Centre – Employment Opportunities", "Official information about employment services and BOI job banks", "https://gic.gov.lk/services/employment-information/employment-opportunities", "Government of Sri Lanka"),
        JobPortal("Sri Lanka Government Gazette", "Official gazette notices; check recruitment notices and closing dates", "https://documents.gov.lk/", "Government of Sri Lanka"),
        JobPortal("Sri Lanka Bureau of Foreign Employment", "Official foreign employment information and licensed recruitment guidance", "https://www.slbfe.lk/", "Government of Sri Lanka")
    )
    "US" -> listOf(JobPortal("USAJOBS", "Official US federal government vacancy search", "https://www.usajobs.gov/", "US Government"))
    "GB" -> listOf(JobPortal("Find a job – GOV.UK", "Official UK job search service for England, Scotland and Wales", "https://www.gov.uk/find-a-job", "UK Government"))
    "CA" -> listOf(JobPortal("Job Bank", "Government of Canada job search and vacancy listings", "https://www.jobbank.gc.ca/findajob", "Government of Canada"))
    "AU" -> listOf(JobPortal("Workforce Australia", "Australian Government job search portal", "https://www.workforceaustralia.gov.au/individuals/jobs/search", "Australian Government"))
    "IN" -> listOf(JobPortal("National Career Service", "Government of India employment and career portal", "https://www.ncs.gov.in/", "Government of India"))
    else -> emptyList()
}

private data class FreeChannel(
    val id: String,
    val name: String,
    val countryCode: String,
    val type: String,
    val streamUrl: String,
    val language: String,
    val sourceUrl: String,
    val logoUrl: String,
)


private data class DailyHoroscope(val reading: String, val luckyNumber: String, val luckyColour: String, val rahuTime: String, val providerDate: String)

private fun httpGet(url: String): String {
    val connection = (URL(url).openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        connectTimeout = 10000
        readTimeout = 15000
        setRequestProperty("Accept", "application/json")
        setRequestProperty("User-Agent", "DEER-Android/1.0")
    }
    return try {
        if (connection.responseCode !in 200..299) throw IllegalStateException("HTTP ${connection.responseCode}")
        connection.inputStream.bufferedReader().use { it.readText() }
    } finally { connection.disconnect() }
}

private suspend fun fetchDailyHoroscopes(date: String, language: HoroscopeLanguage): List<DailyHoroscope> = withContext(Dispatchers.IO) {
    val data = JSONObject(httpGet("https://freehoroscopeapi.com/api/v1/get-horoscope/all?period=daily")).optJSONObject("data")
        ?: throw IllegalStateException("Horoscope service returned no data")
    val providerDate = data.optString("date").takeIf { it.matches(Regex("\\d{4}-\\d{2}-\\d{2}")) }
        ?: throw IllegalStateException("Horoscope provider returned an invalid reading date")
    val items = data.optJSONArray("horoscopes") ?: throw IllegalStateException("Missing zodiac readings")
    val times = JSONObject(httpGet("https://freehoroscopeapi.com/api/v1/times?lat=6.5854&lng=79.9607&date=$date&timeformat=24"))
    val rahuObject = times.optJSONObject("rahukaalam")
    val rahu = if (rahuObject == null) "Unavailable" else {
        val start = rahuObject.optString("start")
        val end = rahuObject.optString("end")
        if (start.length >= 16 && end.length >= 16) start.substring(11, 16) + " – " + end.substring(11, 16) else rahuObject.optString("time", "Unavailable")
    }
    val coloursEn = listOf("Red", "White", "Yellow", "Green", "Blue", "Pink", "Violet", "Orange", "Gold", "Silver", "Turquoise", "Purple")
    val coloursSi = listOf("රතු", "සුදු", "කහ", "කොළ", "නිල්", "රෝස", "දම්", "තැඹිලි", "රන්", "රිදී", "පච්ච", "දම්")
    val coloursTa = listOf("சிவப்பு", "வெள்ளை", "மஞ்சள்", "பச்சை", "நீலம்", "இளஞ்சிவப்பு", "ஊதா", "ஆரஞ்சு", "தங்கம்", "வெள்ளி", "நீலப்பச்சை", "ஊதா")
    (0 until items.length()).map { index ->
        val item = items.getJSONObject(index)
        // Never substitute generic zodiac copy for a date-specific provider reading.
        val originalReading = item.optString("horoscope").trim()
        if (originalReading.isBlank()) throw IllegalStateException("A zodiac reading is missing from the provider response.")
        val reading = when (language) {
            HoroscopeLanguage.SI -> "මෙම ලග්නය සඳහා අද දින සිංහල පරිවර්තනය තාවකාලිකව ලබාගත නොහැක."
            HoroscopeLanguage.TA -> "இந்த ராசிக்கான இன்றைய தமிழ் மொழிபெயர்ப்பு தற்போது கிடைக்கவில்லை."
            HoroscopeLanguage.EN -> originalReading
        }
        val lucky = item.optJSONArray("lucky_numbers")?.let { if (it.length() > 0) it.opt(0).toString() else "—" } ?: "—"
        val luckyColourObject = item.opt("lucky_color")
        val colourName = when (luckyColourObject) {
            is JSONObject -> listOf("name", "color", "colour", "value").firstNotNullOfOrNull { key ->
                luckyColourObject.optString(key).takeIf { it.isNotBlank() && it != "null" }
            }
            is String -> luckyColourObject.takeIf { it.isNotBlank() && it != "null" }
            else -> null
        }
        val normalisedColour = colourName?.trim()?.lowercase(Locale.ROOT)
        val colourIndex = coloursEn.indexOfFirst { it.equals(colourName, ignoreCase = true) }.takeIf { it >= 0 }
            ?: when (normalisedColour) {
                "maroon" -> 0; "cream" -> 1; "lime" -> 3; "navy" -> 4; "pink" -> 5
                "purple" -> 6; "orange" -> 7; "golden" -> 8; "silver" -> 9; "teal" -> 10
                else -> null
            }
        val colour = when (language) {
            HoroscopeLanguage.SI -> colourIndex?.let { coloursSi[it] } ?: colourName ?: "ලබාගත නොහැක"
            HoroscopeLanguage.TA -> colourIndex?.let { coloursTa[it] } ?: colourName ?: "கிடைக்கவில்லை"
            HoroscopeLanguage.EN -> colourName ?: "Not available"
        }
        DailyHoroscope(reading, lucky, colour, rahu, providerDate)
    }
}

private val zodiacNames = mapOf(
    HoroscopeLanguage.SI to listOf("මේෂ", "වෘෂභ", "මිථුන", "කටක", "සිංහ", "කන්‍යා", "තුලා", "වෘශ්චික", "ධනු", "මකර", "කුම්භ", "මීන"),
    HoroscopeLanguage.EN to listOf("Aries", "Taurus", "Gemini", "Cancer", "Leo", "Virgo", "Libra", "Scorpio", "Sagittarius", "Capricorn", "Aquarius", "Pisces"),
    HoroscopeLanguage.TA to listOf("மேஷம்", "ரிஷபம்", "மிதுனம்", "கடகம்", "சிம்மம்", "கன்னி", "துலாம்", "விருச்சிகம்", "தனுசு", "மகரம்", "கும்பம்", "மீனம்")
)

private val horoscopeCopy = mapOf(
    HoroscopeLanguage.SI to listOf(
        "අද නව අදහසක් ක්‍රියාත්මක කිරීමට සුදුසු දවසකි. තීරණ ගැනීමට පෙර කරුණු සලකා බලන්න.",
        "මුදල් සහ වෘත්තීය කටයුතු සැලසුම් කරගෙන යාමෙන් ප්‍රයෝජන ලැබේ. ඉවසීමෙන් කටයුතු කරන්න.",
        "සන්නිවේදනය සහ ඉගෙනීම සඳහා හොඳ අවස්ථා ලැබිය හැක. වැදගත් පණිවිඩ දෙවරක් පරීක්ෂා කරන්න.",
        "පවුලේ සහ සමීප සබඳතාවලට කාලය වෙන් කරන්න. ඉක්මන් ප්‍රතිචාර වෙනුවට සන්සුන්ව කතා කරන්න.",
        "නායකත්වය පෙන්වීමට අවස්ථාවක් ලැබිය හැක. අන් අයගේ අදහස්ද අගය කරන්න.",
        "වැඩ පිළිවෙළකට කිරීමෙන් ප්‍රගතියක් ලැබේ. විවේකය අමතක නොකරන්න.",
        "හවුල් වැඩ සහ සාකච්ඡා සඳහා හොඳ දිනයකි. එකඟතා පැහැදිලිව තහවුරු කරගන්න.",
        "අවධානයෙන් සහ රහස්‍යභාවයෙන් කටයුතු කරන්න. අනවශ්‍ය අවදානම්වලින් වළකින්න.",
        "නව දැනුමක් හෝ අත්දැකීමක් ලබාගැනීමට උනන්දු වන්න. සැලසුම් යථාර්ථවාදීව තබාගන්න.",
        "දිගුකාලීන අරමුණු වෙත කුඩා පියවරක් ගන්න. වගකීම් ප්‍රමුඛතාව අනුව සකසන්න.",
        "නිර්මාණශීලී අදහස් මතු විය හැක. කණ්ඩායම් සමඟ අදහස් බෙදාගන්න.",
        "නිර්මාණශීලීත්වය සහ අභ්‍යන්තර සන්සුන්භාවය සඳහා කාලය වෙන් කරන්න."
    ),
    HoroscopeLanguage.EN to listOf(
        "A good day to begin a fresh idea. Review the facts before making important decisions.",
        "Planning money and work carefully may bring progress. Be patient with delays.",
        "Communication and learning are highlighted. Double-check important messages and details.",
        "Make time for family and close relationships. Choose calm discussion over quick reactions.",
        "An opportunity to show leadership may arise. Make room for other people's views.",
        "Organising tasks step by step can help you move forward. Remember to rest.",
        "A favourable day for cooperation and discussion. Confirm agreements clearly.",
        "Stay thoughtful and protect your privacy. Avoid unnecessary risks.",
        "Be open to learning or a new experience. Keep plans practical.",
        "Take one steady step toward a long-term goal. Prioritise responsibilities.",
        "Creative ideas may surface. Share them constructively with your team.",
        "Make space for creativity and inner calm. Avoid taking on too much."
    ),
    HoroscopeLanguage.TA to listOf(
        "புதிய யோசனையைத் தொடங்க ஏற்ற நாள். முக்கிய முடிவுகளுக்கு முன் விவரங்களைச் சரிபார்க்கவும்.",
        "பணம் மற்றும் வேலைகளைத் திட்டமிடுவது முன்னேற்றம் தரலாம். பொறுமையாக இருங்கள்.",
        "தொடர்பாடலும் கற்றலும் முக்கியம். முக்கிய தகவல்களை மீண்டும் சரிபார்க்கவும்.",
        "குடும்பத்திற்கும் நெருங்கிய உறவுகளுக்கும் நேரம் ஒதுக்குங்கள். அமைதியாகப் பேசுங்கள்.",
        "தலைமைத் திறனை வெளிப்படுத்த வாய்ப்பு கிடைக்கலாம். பிறரின் கருத்துகளையும் மதியுங்கள்.",
        "வேலைகளை ஒழுங்குபடுத்துவது முன்னேற்றத்திற்கு உதவும். ஓய்வையும் மறக்காதீர்கள்.",
        "ஒத்துழைப்பு மற்றும் கலந்துரையாடலுக்கு ஏற்ற நாள். ஒப்பந்தங்களைத் தெளிவுபடுத்துங்கள்.",
        "கவனமாகச் செயல்பட்டு தனியுரிமையைப் பாதுகாக்கவும். தேவையற்ற ஆபத்துகளைத் தவிர்க்கவும்.",
        "புதிய அறிவைப் பெற ஆர்வமாக இருங்கள். திட்டங்களை நடைமுறைக்கு ஏற்றவாறு அமைக்கவும்.",
        "நீண்டகால இலக்கை நோக்கி ஒரு சிறிய படி எடுங்கள். பொறுப்புகளை முன்னுரிமைப்படுத்துங்கள்.",
        "படைப்பாற்றல் மிக்க யோசனைகள் தோன்றலாம். குழுவுடன் பகிர்ந்து கொள்ளுங்கள்.",
        "படைப்பாற்றலுக்கும் மன அமைதிக்கும் நேரம் ஒதுக்குங்கள்."
    )
)

private val rahuByDay = listOf("16:30 – 18:00", "07:30 – 09:00", "15:00 – 16:30", "12:00 – 13:30", "13:30 – 15:00", "10:30 – 12:00", "09:00 – 10:30")
private val colours = listOf("රතු / Red / சிவப்பு", "සුදු / White / வெள்ளை", "කහ / Yellow / மஞ்சள்", "කොළ / Green / பச்சை", "නිල් / Blue / நீலம்", "රෝස / Pink / இளஞ்சிவப்பு", "දම් / Violet / ஊதா")
private val directions = listOf("නැගෙනහිර / East / கிழக்கு", "දකුණ / South / தெற்கு", "බටහිර / West / மேற்கு", "උතුර / North / வடக்கு", "ඊසාන / North-East / வடகிழக்கு", "ගිනිකොන / South-East / தென்கிழக்கு", "වයඹ / North-West / வடமேற்கு", "නිරිත / South-West / தென்மேற்கு")

private fun countryFlag(code: String): String = code.uppercase(Locale.ROOT).map { c -> String(Character.toChars(0x1F1E6 + c.code - 'A'.code)) }.joinToString("")

private fun isNativeStreamUrl(url: String, type: String): Boolean {
    val uri = runCatching { android.net.Uri.parse(url) }.getOrNull() ?: return false
    if (uri.scheme != "https" || uri.host.isNullOrBlank()) return false
    val host = uri.host!!.lowercase(Locale.ROOT)
    if (host.contains("youtube.com") || host.contains("youtu.be") ||
        host.contains("facebook.com") || host.contains("tiktok.com")) return false
    val path = uri.path.orEmpty().lowercase(Locale.ROOT)
    return if (type == "tv") {
        path.endsWith(".m3u8") || path.endsWith(".mpd") || path.endsWith(".mp4") || path.endsWith(".m4v")
    } else {
        path.endsWith(".mp3") || path.endsWith(".aac") || path.endsWith(".m4a") ||
            path.endsWith(".ogg") || path.endsWith(".m3u8") ||
            path.contains("/stream") || path.contains("/listen/") || uri.encodedQuery.orEmpty().contains("stream", ignoreCase = true) || host.endsWith("thestreamtech.com")
    }
}


/**
 * Sri Lankan TV directory: channel names are taken from the public Dialog free-channel
 * lineup. A directory listing is NOT proof of an online stream licence. Until a broadcaster
 * publishes a direct authorised HLS/DASH URL, the entry is shown as catalogue-only.
 */
private fun sriLankaTvDirectory(): List<FreeChannel> {
    // A catalogue item is not considered playable without a broadcaster-authorised
    // direct HLS/DASH endpoint. Never use YouTube, websites or third-party IPTV lists.
    data class Tv(val name: String, val host: String, val logo: String = "", val stream: String = "")
    val entries = listOf(
        Tv("Ahasa TV", "ahasatv.lk"),
        Tv("Asia TV", "asiatvnet.com"),
        Tv("Charana TV", "charanatv.lk"),
        Tv("Channel Eye", "rupavahini.lk"),
        Tv("Hiru TV", "hirutv.lk", "https://i.imgur.com/M66UqPB.png", "https://tv.hiruhost.com:1936/8012/8012/playlist.m3u8"),
        Tv("ITN", "itn.lk", "https://i.imgur.com/NLu3guG.png"),
        Tv("Monara TV", "monaratv.lk"),
        Tv("NDTV Lanka", "ndtvlanka.lk"),
        Tv("Nethra TV", "itn.lk"),
        Tv("Rupavahini", "rupavahini.lk"),
        Tv("Shakthi TV", "shakthitv.lk", "https://i.imgur.com/RX6IwK8.png"),
        Tv("Sirasa TV", "sirasatv.lk", "https://upload.wikimedia.org/wikipedia/commons/thumb/8/85/Sirasa_TV_Logo.png/500px-Sirasa_TV_Logo.png"),
        Tv("Siyatha TV", "siyathatv.lk", "https://i.imgur.com/9Zc8G7i.png"),
        Tv("Star Tamil TV", "startamil.lk"),
        Tv("Swarnavahini", "swarnavahini.lk", "https://i.imgur.com/0hnpeq9.png"),
        Tv("TNL TV", "tnl.lk"),
        Tv("TV Derana", "derana.lk", "https://i.imgur.com/vToOI2s.png"),
        Tv("Verbum TV", "verbumtv.com"),
        Tv("Talent TV", "talenttv.lk")
    )
    return entries.mapIndexed { index, item ->
        FreeChannel(
            id = "lk_tv_live_$index",
            name = item.name,
            countryCode = "LK",
            type = "tv",
            streamUrl = item.stream,
            language = "Sinhala / Tamil / English",
            sourceUrl = "",
            logoUrl = item.logo.ifBlank { "https://www.google.com/s2/favicons?domain=${item.host}&sz=256" }
        )
    }
}

/**
 * Public direct audio endpoints listed as currently working by FreqTrail's Sri Lanka
 * directory. These are third-party directory discoveries, not a claim of broadcaster
 * endorsement. Stream owners may change URLs; failed streams are surfaced to the user.
 */
private fun sriLankaRadioDirectory(): List<FreeChannel> {
    val stations = listOf(
        Triple("Sooriyan FM", "https://radio.lotustechnologieslk.net:8006/", "sooriyanfm.lk"),
        Triple("Shakthi FM", "https://mbc.thestreamtech.com:8086/stream", "shakthifm.com"),
        Triple("SLBC Tamil National Service", "https://stream-32.zeno.fm/xekhrn4zetzuv", "slbc.lk"),
        Triple("Isai FM Tamil", "https://stream.tamilocean.com/isailive/", "tamilocean.com"),
        Triple("Neth FM", "https://cp11.serverse.com/proxy/nethfm/stream", "nethfm.lk"),
        Triple("Ran FM", "https://a3.asurahosting.com/listen/ranfm/radio.mp3", "ranfm.lk"),
        Triple("Radio Plus Hitz", "https://altair.streamerr.co:8054/hitzlive", "radioplus.lk"),
        Triple("Rangiri Radio", "https://rangiri.radioca.st/stream", "rangirisrilanka.lk"),
        Triple("Siyatha FM", "https://srv01.onlineradio.voaplus.com/siyathafm", "siyathafm.lk"),
        Triple("Star FM Sri Lanka", "https://stream.starfm.lk:12025/stream", "starfm.lk"),
        Triple("Kiss FM Sri Lanka", "https://srv02.onlineradio.voaplus.com/kissfm", "kissfm.lk"),
        Triple("Gee FM", "https://stream.zeno.fm/jiylwkly3ufvv", "geefm.lk"),
        Triple("Sun FM", "https://radio.lotustechnologieslk.net:2020/sunfmgarden", "sunfm.lk"),
        Triple("Real Radio 97.1", "https://srv02.onlineradio.voaplus.com/realfm", "realradio.lk"),
        Triple("Sangu Naatham", "https://radio-station.widhura.lk/listen/sangu-naatham/radio.mp3", "widhura.lk"),
        Triple("Radio Udugama", "https://radio-station.widhura.lk/listen/radio-udugama/radio.mp3", "widhura.lk"),
        Triple("Saknada Radio", "https://radio-station.widhura.lk/listen/saknada-radio/radio.mp3", "widhura.lk"),
        Triple("Lite 87.8", "https://srv02.onlineradio.voaplus.com/lite878", "lite878.lk"),
        Triple("Pothikai FM", "https://pothikaifm-unicast2u.radioca.st/stream.mp3", "pothikaifm.com"),
        Triple("Y FM", "https://mbc.thestreamtech.com:7032/", "mbc.thestreamtech.com"),
        Triple("Lakhanda FM", "https://cp12.serverse.com/proxy/itnfm?mp=/stream", "itn.lk"),
        Triple("Shaa FM", "https://radio.lotustechnologieslk.net:2020/shaafmgarden", "shaafm.lk"),
        Triple("Tikiri Radio", "https://radio-station.widhura.lk/listen/tikiri-radio/radio.mp3", "widhura.lk"),
        Triple("DhamSak Radio", "https://radio-station.widhura.lk/listen/dhamsak-radio/radio.mp3", "widhura.lk"),
        Triple("Prince FM", "https://radio-station.widhura.lk/listen/prince-fm/radio.mp3", "widhura.lk"),
        Triple("Jothi FM", "https://radio-station.hadawatha.lk/listen/jothi-fm/radio.mp3", "hadawatha.lk"),
        Triple("Kothmale FM", "https://s11.myradiostream.com:25116/listen.mp3", "myradiostream.com"),
        Triple("E7th FM", "https://radio-station.widhura.lk/listen/e7th-fm/radio.mp3", "widhura.lk"),
        Triple("DreamzLanka FM", "https://radio-station.hadawatha.lk/listen/dreamzlanka-fm/radio.mp3", "hadawatha.lk"),
        Triple("Radio Plus Sri Lanka", "https://altair.streamerr.co/stream/8036", "radioplus.lk"),
        Triple("Youth FM", "https://ec6.yesstreaming.net:1920/stream", "yesstreaming.net"),
        Triple("Classic Radio", "https://cp11.serverse.com/proxy/classic/stream", "serverse.com"),
        Triple("Legends 96.6 FM", "https://mbc.thestreamtech.com:8585/stream", "mbc.thestreamtech.com"),
        Triple("Hiru FM", "https://radio.lotustechnologieslk.net:2020/stream/hirufmgarden/stream/1/", "hirufm.lk"),
        Triple("FM Derana", "https://cp12.serverse.com/proxy/fmderana/stream", "fmderana.lk"),
        Triple("Lak FM", "https://r1.comcities.com/proxy/oxmycwll/stream", "lakfm.lk"),
        Triple("Sirasa FM", "https://mbc.thestreamtech.com:8087/index.html", "sirasafm.lk"),
        Triple("Gold FM", "https://radio.lotustechnologieslk.net:8000/", "goldfm.lk"),
        Triple("E FM 88.3", "https://a3.asurahosting.com/listen/efm/radio.mp3", "efm.lk"),
        Triple("Radio Plus Evergreen", "https://altair.streamerr.co:8072/evergreenlive", "radioplus.lk"),
        Triple("Radio LK", "https://stream.zeno.fm/fz1quc2fzacuv", "radio.lk"),
        Triple("Free FM", "https://stream.zeno.fm/1tcs4fbw7rquv", "freefm.lk"),
        Triple("Hadawatha FM", "https://radio-station.hadawatha.lk/listen/hadawatha-fm/radio.mp3", "hadawatha.lk"),
        Triple("Radio Conch Wave", "https://radio-station.widhura.lk/listen/radio-conch-wave/radio.mp3", "widhura.lk")

    )
    return stations.mapIndexed { index, station ->
        FreeChannel("lk_radio_$index", station.first, "LK", "radio", station.second,
            "Sri Lanka", "https://www.freqtrail.com/stations/LK", 
            "https://www.google.com/s2/favicons?domain=${station.third}&sz=256")
    }
}

@Composable
fun EntertainmentScreen(onBack: () -> Unit, isAdmin: Boolean = false) {
    var mode by remember { mutableStateOf(MediaMode.HOROSCOPE) }
    var language by remember { mutableStateOf(HoroscopeLanguage.SI) }
    var selectedCountry by remember { mutableStateOf("LK") }
    var channels by remember { mutableStateOf<List<FreeChannel>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var selectedChannel by remember { mutableStateOf<FreeChannel?>(null) }
    var backgroundStation by remember { mutableStateOf<FreeChannel?>(null) }
    var showAddChannel by remember { mutableStateOf(false) }
    var newChannelName by remember { mutableStateOf("") }
    var newStreamUrl by remember { mutableStateOf("") }
    var newLanguage by remember { mutableStateOf("") }
    var newSourceUrl by remember { mutableStateOf("") }
    var confirmFreeRights by remember { mutableStateOf(false) }
    var saveMessage by remember { mutableStateOf<String?>(null) }
    var dailyHoroscopes by remember { mutableStateOf<List<DailyHoroscope>>(emptyList()) }
    var horoscopeLoading by remember { mutableStateOf(false) }
    var horoscopeError by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    var today by remember { mutableStateOf(Date()) }
    var horoscopeRefreshToken by remember { mutableIntStateOf(0) }
    val context = LocalContext.current
    val db = remember { Firebase.firestore }

    val sriLankaTimeZone = remember { java.util.TimeZone.getTimeZone("Asia/Colombo") }
    LaunchedEffect(Unit) {
        val startupRollover = Calendar.getInstance(sriLankaTimeZone).apply {
            set(Calendar.HOUR_OF_DAY, 5)
            set(Calendar.MINUTE, 35)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        if (System.currentTimeMillis() < startupRollover) {
            delay(startupRollover - System.currentTimeMillis())
            today = Date()
            horoscopeRefreshToken++
        }
        while (true) {
            val nextMidnight = Calendar.getInstance(sriLankaTimeZone).apply {
                add(Calendar.DAY_OF_YEAR, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            delay((nextMidnight - System.currentTimeMillis()).coerceAtLeast(1000L))
            today = Date()
            horoscopeRefreshToken++

            // The current free horoscope source rolls over at 00:00 UTC (05:30 Sri Lanka).
            // Retry after that rollover so the new source-day reading replaces the cached one.
            val providerRollover = Calendar.getInstance(sriLankaTimeZone).apply {
                set(Calendar.HOUR_OF_DAY, 5)
                set(Calendar.MINUTE, 35)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            delay((providerRollover - System.currentTimeMillis()).coerceAtLeast(1000L))
            today = Date()
            horoscopeRefreshToken++
        }
    }

    LaunchedEffect(SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = sriLankaTimeZone }.format(today), language, horoscopeRefreshToken) {
        val day = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = sriLankaTimeZone }.format(today)
        horoscopeLoading = true
        horoscopeError = null
        try {
            val loaded = fetchDailyHoroscopes(day, language)
            if (loaded.size != 12) throw IllegalStateException("Incomplete zodiac readings")
            dailyHoroscopes = loaded
        } catch (e: Exception) {
            horoscopeError = e.localizedMessage ?: "Daily horoscope service is unavailable."
        } finally { horoscopeLoading = false }
    }

    LaunchedEffect(selectedCountry, mode) {
        if (mode == MediaMode.HOROSCOPE) return@LaunchedEffect
        loading = true
        error = null
        try {
            if (mode == MediaMode.JOBS) return@LaunchedEffect
            val type = "radio"
            val result = db.collection("public_media_channels")
                .whereEqualTo("countryCode", selectedCountry)
                .whereEqualTo("type", type)
                .whereEqualTo("isFree", true)
                .whereEqualTo("isVerified", true)
                .get().await()
            val databaseChannels = result.documents.mapNotNull { doc ->
                val url = doc.getString("streamUrl").orEmpty()
                if (!isNativeStreamUrl(url, type)) null else FreeChannel(
                    id = doc.id,
                    name = doc.getString("name").orEmpty(),
                    countryCode = selectedCountry,
                    type = type,
                    streamUrl = url,
                    language = doc.getString("language").orEmpty(),
                    sourceUrl = doc.getString("sourceUrl").orEmpty(),
                    logoUrl = doc.getString("logoUrl").orEmpty()
                )
            }
            val localDirectory = if (selectedCountry == "LK") sriLankaRadioDirectory() else emptyList()
            channels = (databaseChannels + localDirectory.filterNot { local ->
                databaseChannels.any { it.name.equals(local.name, ignoreCase = true) }
            }).sortedBy { it.name.lowercase() }
        } catch (e: Exception) {
            channels = emptyList()
            error = e.localizedMessage ?: "Unable to load channels."
        } finally {
            loading = false
        }
    }

    BackHandler(enabled = selectedChannel != null || mode != MediaMode.HOROSCOPE) {
        if (selectedChannel != null) selectedChannel = null else mode = MediaMode.HOROSCOPE
    }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
            Text("DEER Explore", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Text(SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(today), color = DeerCyan, style = MaterialTheme.typography.labelMedium)
        }
        ScrollableTabRow(selectedTabIndex = mode.ordinal, edgePadding = 12.dp) {
            listOf("Daily Horoscope", "Job Directory", "FM Radio").forEachIndexed { index, label ->
                Tab(selected = mode.ordinal == index, onClick = { mode = MediaMode.entries[index]; selectedChannel = null }, text = { Text(label) })
            }
        }

        when (mode) {
            MediaMode.HOROSCOPE -> {
                Column(Modifier.fillMaxSize().padding(16.dp)) {
                    Text("Daily Lagna Palapala", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        runCatching {
                            val localDate = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH).apply { timeZone = sriLankaTimeZone }.format(today)
                            val providerDate = dailyHoroscopes.firstOrNull()?.providerDate ?: "—"
                            when (language) {
                                HoroscopeLanguage.SI -> "ශ්‍රී ලංකා දිනය: $localDate · සේවා කියවීම් දිනය (UTC): $providerDate"
                                HoroscopeLanguage.EN -> "Sri Lanka date: $localDate · Provider reading date (UTC): $providerDate"
                                HoroscopeLanguage.TA -> "இலங்கை தேதி: $localDate · சேவை வாசிப்பு தேதி (UTC): $providerDate"
                            }
                        }.getOrDefault(""),
                        color = DeerTextSecondary
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HoroscopeLanguage.entries.forEach { lang ->
                            FilterChip(selected = language == lang, onClick = { language = lang }, label = { Text(when(lang) { HoroscopeLanguage.SI -> "සිංහල"; HoroscopeLanguage.EN -> "English"; HoroscopeLanguage.TA -> "தமிழ்" }) })
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    when {
                        horoscopeLoading -> Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                        horoscopeError != null -> Text("Daily update unavailable: ${horoscopeError.orEmpty()}", color = MaterialTheme.colorScheme.error)
                        else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                            items(zodiacNames.getValue(language).indices.toList()) { index ->
                                dailyHoroscopes.getOrNull(index)?.let { entry ->
                                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                            Text(zodiacNames.getValue(language)[index], style = MaterialTheme.typography.titleLarge, color = DeerCyan)
                                            Text(entry.reading, color = DeerTextPrimary)
                                            HorizontalDivider()
                                            Text(when(language) { HoroscopeLanguage.SI -> "ජය අංකය: ${entry.luckyNumber}"; HoroscopeLanguage.EN -> "Lucky number: ${entry.luckyNumber}"; HoroscopeLanguage.TA -> "அதிர்ஷ்ட எண்: ${entry.luckyNumber}" }, color = DeerTextPrimary)
                                            Text(when(language) { HoroscopeLanguage.SI -> "ජය වර්ණය: ${entry.luckyColour}"; HoroscopeLanguage.EN -> "Lucky colour: ${entry.luckyColour}"; HoroscopeLanguage.TA -> "அதிர்ஷ்ட நிறம்: ${entry.luckyColour}" }, color = DeerTextPrimary)
                                            Text(when(language) { HoroscopeLanguage.SI -> "රාහු කාලය (කළුතර): ${entry.rahuTime}"; HoroscopeLanguage.EN -> "Rahu Kaal (Kalutara): ${entry.rahuTime}"; HoroscopeLanguage.TA -> "ராகு காலம் (களுத்துறை): ${entry.rahuTime}" }, color = DeerTextSecondary)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    ExploreNativeAd()
                    Text("Daily horoscope is for entertainment only. Rahu Kaal is calculated for Kalutara, Sri Lanka; local times vary by location.", style = MaterialTheme.typography.labelSmall, color = DeerTextSecondary)
                    
                }
            }
            MediaMode.JOBS -> {
                Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    var countryMenu by remember { mutableStateOf(false) }
                    val countries = remember {
                        Locale.getISOCountries().map { code ->
                            val locale = Locale("", code)
                            Triple(code, countryFlag(code), locale.getDisplayCountry(Locale.ENGLISH))
                        }.sortedBy { it.third }
                    }
                    OutlinedButton(onClick = { countryMenu = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("${countryFlag(selectedCountry)}  ${countries.firstOrNull { it.first == selectedCountry }?.third ?: selectedCountry}  ▾")
                    }
                    DropdownMenu(expanded = countryMenu, onDismissRequest = { countryMenu = false }, modifier = Modifier.heightIn(max = 420.dp)) {
                        countries.forEach { (code, flag, name) ->
                            DropdownMenuItem(text = { Text("$flag  $name") }, onClick = { selectedCountry = code; countryMenu = false })
                        }
                    }
                    Text("Official Job Vacancies", style = MaterialTheme.typography.titleLarge, color = DeerTextPrimary)
                    Text("Country-specific employment sources. Listings open from the responsible government portal; DEER does not invent vacancy details.", color = DeerTextSecondary, style = MaterialTheme.typography.bodySmall)
                    val portals = remember(selectedCountry) { officialJobPortals(selectedCountry) }
                    if (portals.isEmpty()) {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Verified official job portal not added yet", color = DeerTextPrimary, style = MaterialTheme.typography.titleMedium)
                                Text("We have not added a source for this country because its official employment portal has not yet been verified. No unverified vacancy information is shown.", color = DeerTextSecondary)
                            }
                        }
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                            items(portals, key = { it.url }) { portal ->
                                GlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(portal.title, style = MaterialTheme.typography.titleMedium, color = DeerCyan)
                                        Text(portal.description, color = DeerTextPrimary)
                                        Text(portal.authority, color = DeerTextSecondary, style = MaterialTheme.typography.labelSmall)
                                        OutlinedButton(onClick = {
                                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(portal.url))) }
                                                .onFailure { saveMessage = it.localizedMessage ?: "Unable to open official job portal." }
                                        }, modifier = Modifier.fillMaxWidth()) { Text("Open official vacancies") }
                                    }
                                }
                            }
                        }
                    }
                    Text("Safety: verify the employer, closing date and application instructions on the original notice. Never pay an unverified person for a job offer.", color = DeerTextSecondary, style = MaterialTheme.typography.labelSmall)
                }
            }
            MediaMode.RADIO -> {
                Column(Modifier.fillMaxSize().padding(16.dp)) {
                    var countryMenu by remember { mutableStateOf(false) }
                    val countries = remember {
                        Locale.getISOCountries().map { code ->
                            val locale = Locale("", code)
                            Triple(code, countryFlag(code), locale.getDisplayCountry(Locale.ENGLISH))
                        }.sortedBy { it.third }
                    }
                    OutlinedButton(onClick = { countryMenu = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("${countryFlag(selectedCountry)}  ${countries.firstOrNull { it.first == selectedCountry }?.third ?: selectedCountry}  ▾")
                    }
                    DropdownMenu(expanded = countryMenu, onDismissRequest = { countryMenu = false }, modifier = Modifier.heightIn(max = 420.dp)) {
                        countries.forEach { (code, flag, name) ->
                            DropdownMenuItem(text = { Text("$flag  $name") }, onClick = { selectedCountry = code; countryMenu = false })
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Free FM & Online Radio", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                        if (isAdmin) TextButton(onClick = { showAddChannel = true }) { Text("+ Add channel") }
                    }
                    Text("Sri Lanka online radio · direct audio streams", color = DeerTextSecondary)
                    if (mode == MediaMode.RADIO) {
                        Spacer(Modifier.height(10.dp))
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Box(Modifier.size(48.dp).background(DeerCyan.copy(alpha = 0.13f), RoundedCornerShape(50)), contentAlignment = Alignment.Center) { Text("♫", color = DeerCyan, style = MaterialTheme.typography.headlineMedium) }
                                Column(Modifier.weight(1f)) {
                                    Text("DEER RHYTHM", color = DeerCyan, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                                    Text("Sri Lanka Radio Experience", color = DeerTextSecondary, style = MaterialTheme.typography.labelSmall)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                                    listOf(9, 18, 13, 23, 11, 19, 8).forEach { h -> Box(Modifier.width(3.dp).height(h.dp).background(DeerCyan.copy(alpha = if (backgroundStation != null) 0.95f else 0.35f), RoundedCornerShape(3.dp))) }
                                }
                            }
                        }
                    }
                    ExploreNativeAd()
                    saveMessage?.let { Text(it, color = DeerCyan, style = MaterialTheme.typography.bodySmall) }
                    when {
                        loading -> Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                        error != null -> Text(error.orEmpty(), color = MaterialTheme.colorScheme.error)
                        channels.isEmpty() -> GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("No official live pages are configured for this country yet.", color = DeerTextPrimary, style = MaterialTheme.typography.titleMedium)
                                Text("DEER will list a broadcaster only after its official live page or authorised stream is checked and added.", color = DeerTextSecondary)
                            }
                        }
                        else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 20.dp)) {
                            items(channels, key = { it.id }) { channel ->
                                GlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Row(Modifier.weight(1f).clickable { selectedChannel = channel }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                            if (channel.logoUrl.isNotBlank()) AsyncImage(model = channel.logoUrl, contentDescription = channel.name, modifier = Modifier.size(48.dp))
                                            else Box(Modifier.size(48.dp).background(DeerCyan.copy(alpha = 0.16f), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) { Text(channel.name.take(2).uppercase(), color = DeerCyan, fontWeight = FontWeight.Bold) }
                                            Column(Modifier.weight(1f)) {
                                            Text(channel.name, style = MaterialTheme.typography.titleMedium, color = DeerTextPrimary)
                                            Text(listOf(channel.language, if (channel.streamUrl.isNotBlank()) "Native live stream" else "Direct stream not configured").filter { it.isNotBlank() }.joinToString(" · "), color = DeerTextSecondary, style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                        IconButton(
                                            onClick = { selectedChannel = channel }
                                        ) {
                                            Icon(Icons.Filled.PlayArrow, contentDescription = "Play ${channel.name}", tint = if (channel.streamUrl.isNotBlank()) DeerCyan else DeerTextSecondary)
                                        }
                                        if (isAdmin) IconButton(onClick = {
                                            scope.launch {
                                                runCatching {
                                                    db.collection("public_media_channels").document(channel.id).delete().await()
                                                    channels = channels.filterNot { it.id == channel.id }
                                                    saveMessage = "Channel removed from public directory."
                                                }.onFailure { saveMessage = it.localizedMessage ?: "Could not remove channel." }
                                            }
                                        }) { Icon(Icons.Filled.Delete, contentDescription = "Remove channel", tint = MaterialTheme.colorScheme.error) }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    backgroundStation?.let { station ->
        GlassCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp)) {
            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("♫", color = DeerCyan, style = MaterialTheme.typography.headlineMedium)
                Column(Modifier.weight(1f)) {
                    Text("DEER RHYTHM · PLAYING", color = DeerCyan, style = MaterialTheme.typography.labelSmall)
                    Text(station.name, color = DeerTextPrimary, fontWeight = FontWeight.SemiBold)
                    Text("Background radio is on", color = DeerTextSecondary, style = MaterialTheme.typography.labelSmall)
                }
                TextButton(onClick = {
                    context.startService(Intent(context, RadioPlaybackService::class.java).setAction(RadioPlaybackService.ACTION_STOP))
                    backgroundStation = null
                }) { Text("STOP") }
            }
        }
    }

    }

    if (showAddChannel && isAdmin) {
        AlertDialog(
            onDismissRequest = { showAddChannel = false },
            title = { Text("Add verified free channel") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Country: $selectedCountry · Type: Radio")
                    OutlinedTextField(value = newChannelName, onValueChange = { newChannelName = it }, label = { Text("Channel name") }, singleLine = true)
                    OutlinedTextField(value = newStreamUrl, onValueChange = { newStreamUrl = it }, label = { Text("HTTPS stream URL") }, singleLine = true)
                    OutlinedTextField(value = newLanguage, onValueChange = { newLanguage = it }, label = { Text("Language") }, singleLine = true)
                    OutlinedTextField(value = newSourceUrl, onValueChange = { newSourceUrl = it }, label = { Text("Official source / rights URL") }, singleLine = true)
                    Text("Only add streams that are officially free-to-air and authorised for redistribution.", color = DeerTextSecondary, style = MaterialTheme.typography.labelSmall)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = confirmFreeRights, onCheckedChange = { confirmFreeRights = it })
                        Text("I verified this is an official, free stream and its source permits public viewing.", style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val channelType = "radio"
                    val streamOk = isNativeStreamUrl(newStreamUrl.trim(), channelType)
                    val sourceOk = newSourceUrl.startsWith("https://")
                    if (newChannelName.isBlank() || !streamOk || !sourceOk || !confirmFreeRights) {
                        saveMessage = "Enter channel details and confirm its official free-to-air status."
                    } else {
                        scope.launch {
                            try {
                                db.collection("public_media_channels").add(mapOf(
                                    "name" to newChannelName.trim(),
                                    "countryCode" to selectedCountry,
                                    "type" to channelType,
                                    "streamUrl" to newStreamUrl.trim(),
                                    "language" to newLanguage.trim(),
                                    "sourceUrl" to newSourceUrl.trim(),
                                    "isFree" to true,
                                    "isVerified" to true,
                                    "verifiedAt" to FieldValue.serverTimestamp(),
                                    "createdAt" to FieldValue.serverTimestamp()
                                )).await()
                                saveMessage = "Channel added. Reloading directory…"
                                showAddChannel = false
                                newChannelName = ""; newStreamUrl = ""; newLanguage = ""; newSourceUrl = ""; confirmFreeRights = false
                                val result = db.collection("public_media_channels")
                                    .whereEqualTo("countryCode", selectedCountry)
                                    .whereEqualTo("type", channelType)
                                    .whereEqualTo("isFree", true)
                                    .whereEqualTo("isVerified", true)
                                    .get().await()
                                channels = result.documents.mapNotNull { doc ->
                                    val url = doc.getString("streamUrl").orEmpty()
                                    if (url.startsWith("https://")) FreeChannel(doc.id, doc.getString("name").orEmpty(), selectedCountry, channelType, url, doc.getString("language").orEmpty(), doc.getString("sourceUrl").orEmpty(), doc.getString("logoUrl").orEmpty()) else null
                                }.sortedBy { it.name.lowercase() }
                            } catch (e: Exception) {
                                saveMessage = e.localizedMessage ?: "Could not add channel."
                            }
                        }
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddChannel = false }) { Text("Cancel") } }
        )
    }

    selectedChannel?.let { channel ->
        val activity = context as? android.app.Activity
        DisposableEffect(channel.id) {
            val window = activity?.window
            val oldOrientation = activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            val oldUiFlags = window?.decorView?.systemUiVisibility ?: 0
            if (channel.type == "tv") {
                activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                window?.decorView?.systemUiVisibility =
                    (android.view.View.SYSTEM_UI_FLAG_FULLSCREEN
                        or android.view.View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        or android.view.View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                        or android.view.View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        or android.view.View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        or android.view.View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION)
            }
            onDispose {
                activity?.requestedOrientation = oldOrientation
                window?.decorView?.systemUiVisibility = oldUiFlags
            }
        }
        Dialog(onDismissRequest = { selectedChannel = null }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Column((if (channel.type == "tv") Modifier.fillMaxSize() else Modifier.fillMaxWidth()).background(DeerSurface, RoundedCornerShape(22.dp)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (channel.logoUrl.isNotBlank()) AsyncImage(model = channel.logoUrl, contentDescription = channel.name, modifier = Modifier.size(48.dp))
                    else Box(Modifier.size(48.dp).background(DeerCyan.copy(alpha = 0.16f), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) { Text(channel.name.take(2).uppercase(), color = DeerCyan, fontWeight = FontWeight.Bold) }
                    Column(Modifier.weight(1f)) {
                        Text(channel.name, style = MaterialTheme.typography.titleMedium, color = DeerTextPrimary)
                        Text(if (channel.type == "tv") "DEER TV Player" else "DEER Radio Player", color = DeerTextSecondary, style = MaterialTheme.typography.labelSmall)
                    }
                    TextButton(onClick = { selectedChannel = null }) { Text("Close") }
                }
                if (channel.streamUrl.isBlank()) {
                    Text(
                        "Authorized direct stream is not configured for this channel yet. DEER will play it here once the broadcaster supplies or approves an HLS/DASH stream URL.",
                        color = DeerTextSecondary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text("External video services and website embeds are disabled.", color = DeerTextSecondary, style = MaterialTheme.typography.labelSmall)
                } else {
                    var playbackError by remember(channel.id) { mutableStateOf<String?>(null) }
                    var isBuffering by remember(channel.id) { mutableStateOf(true) }
                    val player = remember(channel.id) {
                        val requestHeaders = buildMap {
                            put("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/120.0 Mobile Safari/537.36")
                            if (channel.name.equals("Sirasa TV", ignoreCase = true)) {
                                put("Referer", "https://www.sirasatv.lk/")
                                put("Origin", "https://www.sirasatv.lk")
                            }
                        }
                        val httpFactory = androidx.media3.datasource.DefaultHttpDataSource.Factory()
                            .setUserAgent(requestHeaders["User-Agent"]!!)
                            .setDefaultRequestProperties(requestHeaders)
                            .setAllowCrossProtocolRedirects(true)
                        val mediaFactory = androidx.media3.exoplayer.source.DefaultMediaSourceFactory(httpFactory)
                        ExoPlayer.Builder(context).setMediaSourceFactory(mediaFactory).build().apply {
                            val itemBuilder = MediaItem.Builder().setUri(channel.streamUrl)
                            if (channel.type == "tv" && channel.streamUrl.substringBefore("?").endsWith(".m3u8", true)) {
                                itemBuilder.setMimeType(androidx.media3.common.MimeTypes.APPLICATION_M3U8)
                            }
                            if (channel.type == "radio") {
                                val mime = if (channel.streamUrl.contains("thestreamtech", true)) "audio/aac" else "audio/mpeg"
                                itemBuilder.setMimeType(mime)
                                setAudioAttributes(
                                    androidx.media3.common.AudioAttributes.Builder()
                                        .setUsage(androidx.media3.common.C.USAGE_MEDIA)
                                        .setContentType(androidx.media3.common.C.AUDIO_CONTENT_TYPE_MUSIC)
                                        .build(),
                                    true
                                )
                            }
                            setMediaItem(itemBuilder.build())
                            playWhenReady = true
                            prepare()
                        }
                    }
                    DisposableEffect(player) {
                        val listener = object : Player.Listener {
                            override fun onPlaybackStateChanged(state: Int) {
                                isBuffering = state == Player.STATE_BUFFERING || state == Player.STATE_IDLE
                                if (state == Player.STATE_READY) playbackError = null
                            }
                            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                                playbackError = error.message ?: "Stream playback failed (${error.errorCodeName})."
                                isBuffering = false
                            }
                        }
                        player.addListener(listener)
                        onDispose { player.removeListener(listener); player.release() }
                    }
                    if (isBuffering && playbackError == null) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Text("Connecting to live stream…", color = DeerTextSecondary)
                        }
                    }
                    playbackError?.let { message ->
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Direct stream unavailable: $message", color = MaterialTheme.colorScheme.error)
                            Text("This broadcaster may block external players. You can retry or open its official website.", color = DeerTextSecondary, style = MaterialTheme.typography.bodySmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = {
                                    playbackError = null
                                    isBuffering = true
                                    player.prepare()
                                    player.playWhenReady = true
                                }) { Text("Retry stream") }
                                if (channel.sourceUrl.startsWith("https://")) {
                                    TextButton(onClick = {
                                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(channel.sourceUrl))) }
                                            .onFailure { playbackError = it.localizedMessage ?: "Unable to open broadcaster page." }
                                    }) { Text("Open official website") }
                                }
                            }
                        }
                    }
                    if (channel.type == "radio") {
                        DeerRadioLiveVisual(channelName = channel.name, isPlaying = player.isPlaying, isBuffering = isBuffering)
                    } else {
                        AndroidView(
                            modifier = Modifier.fillMaxWidth().weight(1f),
                            factory = { ctx ->
                                PlayerView(ctx).apply {
                                    useController = true
                                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                                    this.player = player
                                }
                            },
                            update = { it.player = player }
                        )
                    }
                }
                if (channel.type == "radio") {
                    OutlinedButton(
                        onClick = {
                            val intent = Intent(context, RadioPlaybackService::class.java).apply {
                                action = RadioPlaybackService.ACTION_PLAY
                                putExtra(RadioPlaybackService.EXTRA_URL, channel.streamUrl)
                                putExtra(RadioPlaybackService.EXTRA_TITLE, channel.name)
                                putExtra(RadioPlaybackService.EXTRA_LOGO, channel.logoUrl)
                            }
                            androidx.core.content.ContextCompat.startForegroundService(context, intent)
                            backgroundStation = channel
                            selectedChannel = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Play in background")
                    }
                }
                Text("DEER Native Player · direct stream playback", color = DeerTextSecondary, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}


@Composable
private fun DeerRadioLiveVisual(channelName: String, isPlaying: Boolean, isBuffering: Boolean) {
    val transition = rememberInfiniteTransition(label = "deer-radio-visual")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave-phase"
    )
    Box(
        modifier = Modifier.fillMaxWidth().height(176.dp)
            .background(
                brush = androidx.compose.ui.graphics.Brush.linearGradient(
                    listOf(
                        androidx.compose.ui.graphics.Color(0xFF071A28),
                        androidx.compose.ui.graphics.Color(0xFF0D3545),
                        androidx.compose.ui.graphics.Color(0xFF10152B)
                    )
                ),
                shape = RoundedCornerShape(18.dp)
            ).padding(14.dp)
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val count = 30
            val gap = size.width * 0.012f
            val barWidth = (size.width - gap * (count - 1)) / count
            for (i in 0 until count) {
                val wave = (sin(phase + i * 0.48f) * 0.5f + 0.5f).toFloat()
                val secondary = (sin(phase * 0.63f + i * 0.21f) * 0.5f + 0.5f).toFloat()
                val active = if (isPlaying) 0.18f + wave * 0.72f else 0.10f + secondary * 0.12f
                val barHeight = size.height * active
                val x = i * (barWidth + gap)
                drawRoundRect(
                    color = androidx.compose.ui.graphics.Color(0xFF27D9E8).copy(alpha = if (isPlaying) 0.92f else 0.35f),
                    topLeft = androidx.compose.ui.geometry.Offset(x, (size.height - barHeight) / 2f),
                    size = androidx.compose.ui.geometry.Size(barWidth, barHeight),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(barWidth / 2f)
                )
            }
        }
        Column(modifier = Modifier.align(Alignment.TopStart), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.size(7.dp).background(
                    if (isPlaying) androidx.compose.ui.graphics.Color(0xFFFF4D6D) else DeerCyan,
                    RoundedCornerShape(50)
                ))
                Text(if (isBuffering) "CONNECTING" else if (isPlaying) "ON AIR · LIVE" else "DEER FM",
                    color = androidx.compose.ui.graphics.Color.White,
                    style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            }
            Text(channelName, color = androidx.compose.ui.graphics.Color.White,
                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(if (isBuffering) "Connecting to station…" else "DEER LIVE RADIO",
                color = androidx.compose.ui.graphics.Color(0xFF9CBBC8), style = MaterialTheme.typography.labelSmall)
        }
        Text("DEER", modifier = Modifier.align(Alignment.BottomEnd),
            color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.78f),
            style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
private fun ExploreNativeAd() {
    val context = LocalContext.current
    var nativeAd by remember { mutableStateOf<NativeAd?>(null) }
    var failed by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        MobileAds.initialize(context)
        val unitId = com.example.BuildConfig.ADMOB_NATIVE_FEED_UNIT_ID
        if (unitId.isBlank()) {
            failed = true
        } else {
            AdLoader.Builder(context, unitId)
                .forNativeAd { ad ->
                    nativeAd?.destroy()
                    nativeAd = ad
                }
                .withAdListener(object : AdListener() {
                    override fun onAdFailedToLoad(error: LoadAdError) {
                        failed = true
                    }
                })
                .build()
                .loadAd(AdRequest.Builder().build())
        }
    }

    DisposableEffect(Unit) {
        onDispose { nativeAd?.destroy(); nativeAd = null }
    }

    nativeAd?.let { ad ->
        AndroidView(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            factory = { ctx ->
                NativeAdView(ctx).apply {
                    val container = LinearLayout(ctx).apply {
                        orientation = LinearLayout.VERTICAL
                        setPadding(18, 14, 18, 14)
                        setBackgroundColor(Color.rgb(16, 38, 49))
                    }
                    val headline = TextView(ctx).apply {
                        setTextColor(Color.WHITE)
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
                    }
                    val body = TextView(ctx).apply {
                        setTextColor(Color.LTGRAY)
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                        setPadding(0, 8, 0, 8)
                    }
                    val cta = TextView(ctx).apply {
                        setTextColor(Color.WHITE)
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                        setPadding(0, 8, 0, 0)
                    }
                    container.addView(headline)
                    container.addView(body)
                    container.addView(cta)
                    addView(container)
                    headlineView = headline
                    bodyView = body
                    callToActionView = cta
                }
            },
            update = { adView ->
                (adView.headlineView as? TextView)?.text = ad.headline
                (adView.bodyView as? TextView)?.text = ad.body.orEmpty()
                (adView.callToActionView as? TextView)?.text = ad.callToAction.orEmpty()
                adView.setNativeAd(ad)
            }
        )
    }
}
