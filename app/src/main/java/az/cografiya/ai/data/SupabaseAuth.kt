package az.cografiya.ai.data

import android.content.Context
import android.net.Uri
import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * cografiya.org ilə eyni Supabase Auth (GoTrue) hesabları. Sayt kimi e-poçt + parol işlədir.
 * Burada yalnız açıq (publishable/anon) açar var; service_role açarını heç vaxt tətbiqə qoymayın.
 */
object SupabaseAuth {
    internal const val URL_BASE = "https://rhdfijmephdocxksfsix.supabase.co"
    internal const val ANON_KEY = "sb_publishable_GLEkQjz6m-XjYBF4u6lySA_feJMRsU8"
    // E-poçt linkləri (təsdiq, parol yeniləmə) saytda açılır; bu ünvan Supabase Redirect URLs siyahısındadır.
    private const val SITE_URL = "https://cografiya.org/"

    /** Google girişindən sonra Supabase istifadəçini bu ünvana qaytarır (AndroidManifest-də qeydiyyatdadır). */
    const val OAUTH_REDIRECT = "az.cografiya.ai://auth-callback"

    val GRADES = listOf("6-cı sinif", "7-ci sinif", "8-ci sinif", "9-cu sinif", "10-cu sinif", "11-ci sinif", "Abituriyent", "MİQ-ə hazırlaşıram")

    data class Account(val email: String, val name: String, val refreshToken: String, val accessToken: String = "")

    sealed interface SignUpResult {
        data class SignedIn(val account: Account) : SignUpResult
        data object ConfirmEmail : SignUpResult
    }

    class AuthException(message: String) : Exception(message)

    suspend fun signIn(email: String, password: String): Result<Account> = runCatching {
        val (code, body) = post("/auth/v1/token?grant_type=password", buildJsonObject { put("email", email); put("password", password) })
        if (code !in 200..299) throw AuthException(errorText(code, body))
        account(parse(body), email)
    }.mapNetwork()

    suspend fun signUp(email: String, password: String, fullName: String, grade: String): Result<SignUpResult> = runCatching {
        val redirect = URLEncoder.encode(SITE_URL + "giris.html", "UTF-8")
        val (code, body) = post("/auth/v1/signup?redirect_to=$redirect", buildJsonObject {
            put("email", email); put("password", password)
            put("data", buildJsonObject { put("full_name", fullName); put("grade", grade) })
        })
        if (code !in 200..299) throw AuthException(errorText(code, body))
        val o = parse(body)
        // E-poçt təsdiqi açıqdırsa, mövcud e-poçt üçün identities boş qayıdır (saytdakı məntiq).
        val identities = (o["user"] as? JsonObject ?: o)["identities"]
        if (identities != null && runCatching { identities.jsonArray.isEmpty() }.getOrDefault(false)) {
            throw AuthException("Bu e-poçt ilə artıq qeydiyyatdan keçilib.")
        }
        if (o["access_token"] != null) SignUpResult.SignedIn(account(o, email)) else SignUpResult.ConfirmEmail
    }.mapNetwork()

    // ---------- Google ilə giriş (OAuth + PKCE) ----------
    private const val OAUTH_PREFS = "cografiya_oauth"

    /** Brauzerdə açılacaq Google giriş ünvanını qaytarır; PKCE doğrulayıcısını müvəqqəti saxlayır. */
    fun googleSignInUri(context: Context, remember: Boolean): Uri {
        val bytes = ByteArray(48).also { SecureRandom().nextBytes(it) }
        val verifier = Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
        val challenge = Base64.encodeToString(
            MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(Charsets.US_ASCII)),
            Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING,
        )
        context.getSharedPreferences(OAUTH_PREFS, Context.MODE_PRIVATE).edit()
            .putString("verifier", verifier).putBoolean("remember", remember).apply()
        return Uri.parse("$URL_BASE/auth/v1/authorize").buildUpon()
            .appendQueryParameter("provider", "google")
            .appendQueryParameter("redirect_to", OAUTH_REDIRECT)
            .appendQueryParameter("code_challenge", challenge)
            .appendQueryParameter("code_challenge_method", "s256")
            .build()
    }

    fun isOAuthCallback(uri: Uri?): Boolean = uri != null && uri.scheme == "az.cografiya.ai" && uri.host == "auth-callback"

    /** Brauzerdən qayıdan ünvanı emal edir: kodu sessiya ilə dəyişir. İkinci dəyər «Məni xatırla» seçimidir. */
    suspend fun completeOAuth(context: Context, uri: Uri): Result<Pair<Account, Boolean>> = runCatching {
        val prefs = context.getSharedPreferences(OAUTH_PREFS, Context.MODE_PRIVATE)
        val verifier = prefs.getString("verifier", null)
        val remember = prefs.getBoolean("remember", true)
        prefs.edit().clear().apply()
        val err = uri.getQueryParameter("error_description") ?: uri.getQueryParameter("error")
        if (err != null) throw AuthException("Google ilə giriş alınmadı.")
        val code = uri.getQueryParameter("code")
        if (code.isNullOrBlank() || verifier.isNullOrBlank()) throw AuthException("Google ilə giriş alınmadı. Yenidən cəhd edin.")
        val (status, body) = post("/auth/v1/token?grant_type=pkce", buildJsonObject { put("auth_code", code); put("code_verifier", verifier) })
        if (status !in 200..299) throw AuthException("Google ilə giriş alınmadı. Yenidən cəhd edin.")
        account(parse(body), "") to remember
    }.mapNetwork()

    suspend fun recover(email: String): Result<Unit> = runCatching {
        val redirect = URLEncoder.encode(SITE_URL + "parol-yenile.html", "UTF-8")
        val (code, body) = post("/auth/v1/recover?redirect_to=$redirect", buildJsonObject { put("email", email) })
        if (code !in 200..299) throw AuthException(errorText(code, body))
    }.mapNetwork()

    /**
     * Hesabı həmişəlik silir (Google Play tələbi). Supabase-də istifadəçini yalnız service_role silə bilər, ona görə
     * `delete-account` Edge Function-ı çağırılır (kodu: supabase/functions/delete-account). Açar tətbiqdə yoxdur:
     * funksiya istifadəçinin öz giriş tokeni ilə kimliyi yoxlayır.
     */
    suspend fun deleteAccount(accessToken: String, refreshToken: String): Result<Unit> = runCatching {
        var token = accessToken
        if (token.isBlank()) {
            if (refreshToken.isBlank()) throw AuthException("Sessiya tapılmadı. Çıxış edib yenidən daxil olun, sonra hesabı silin.")
            val (code, body) = post("/auth/v1/token?grant_type=refresh_token", buildJsonObject { put("refresh_token", refreshToken) })
            if (code !in 200..299) throw AuthException("Sessiyanın vaxtı bitib. Çıxış edib yenidən daxil olun, sonra hesabı silin.")
            token = parse(body)["access_token"]?.jsonPrimitive?.contentOrNull.orEmpty()
            if (token.isBlank()) throw AuthException("Sessiya tapılmadı. Çıxış edib yenidən daxil olun, sonra hesabı silin.")
        }
        val (status, _) = post("/functions/v1/delete-account", buildJsonObject { }, bearer = token)
        if (status !in 200..299) throw AuthException("Hesab silinmədi. Bir az sonra yenidən cəhd edin.")
    }.mapNetwork()

    /**
     * Xəta/təklif göndərir (supabase/feedback.sql). [screenshot] verilibsə əvvəlcə `feedback-shots` bucket-inə
     * yüklənir, yolu `screenshot_path` sütununa yazılır.
     */
    suspend fun sendFeedback(
        kind: String, message: String, contact: String, appVersion: String, screenshot: ByteArray? = null,
    ): Result<Unit> = runCatching {
        var shotPath: String? = null
        if (screenshot != null) {
            val name = "${System.currentTimeMillis()}-${SecureRandom().nextInt(Int.MAX_VALUE)}.jpg"
            val (code, body) = postBytes("/storage/v1/object/feedback-shots/$name", screenshot, "image/jpeg")
            if (code !in 200..299) throw AuthException("Ekran şəkli yüklənmədi (${serverReason(code, body)}). Şəkilsiz göndərin və ya bir az sonra yenidən cəhd edin.")
            shotPath = name
        }
        val (code, body) = post("/rest/v1/feedback", buildJsonObject {
            put("kind", kind); put("message", message); put("contact", contact); put("app_version", appVersion)
            if (shotPath != null) put("screenshot_path", shotPath)
        }, prefer = "return=minimal")
        if (code !in 200..299) throw AuthException("Göndərilmədi (${serverReason(code, body)}). Bir az sonra yenidən cəhd edin.")
    }.mapNetwork()

    // ---------- daxili ----------
    /** Serverin cavabından qısa səbəb: «HTTP 404: relation ... does not exist». Xətanın səbəbini görmək üçün. */
    private fun serverReason(code: Int, body: String): String {
        val o = runCatching { parse(body) }.getOrNull()
        val m = listOf("message", "msg", "error_description", "error")
            .firstNotNullOfOrNull { k -> o?.get(k)?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } }
        return "HTTP $code" + (m?.let { ": " + it.take(120) } ?: "")
    }

    private fun <T> Result<T>.mapNetwork(): Result<T> = recoverCatching { e ->
        if (e is AuthException) throw e
        throw AuthException("İnternet bağlantısını yoxlayın.")
    }

    private fun parse(body: String): JsonObject = AppJson.parseToJsonElement(body).jsonObject

    private fun account(o: JsonObject, fallbackEmail: String): Account {
        val user = o["user"] as? JsonObject ?: o
        val meta = user["user_metadata"] as? JsonObject
        val email = user["email"]?.jsonPrimitive?.contentOrNull ?: fallbackEmail
        val name = meta?.get("full_name")?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: email
        return Account(
            email, name,
            o["refresh_token"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            o["access_token"]?.jsonPrimitive?.contentOrNull.orEmpty(),
        )
    }

    /** Xəta mətnlərini Azərbaycan dilinə çevirir (saytdakı authErr ilə eyni). */
    internal fun errorText(code: Int, body: String): String {
        val o = runCatching { parse(body) }.getOrNull()
        val m = listOf("msg", "message", "error_description", "error_code")
            .mapNotNull { o?.get(it)?.let { v -> (v as? JsonPrimitive)?.contentOrNull } }.joinToString(" ").lowercase()
        return when {
            m.contains("error sending") || m.contains("sending confirmation") || m.contains("sending recovery") -> "Təsdiq məktubu göndərilə bilmədi. Bir az sonra yenidən yoxlayın."
            m.contains("invalid login credentials") -> "E-poçt və ya parol yanlışdır."
            m.contains("email not confirmed") -> "E-poçt hələ təsdiqlənməyib. Gələn qutudakı təsdiq linkinə keçin."
            m.contains("already registered") || m.contains("user_already_exists") -> "Bu e-poçt ilə artıq qeydiyyatdan keçilib."
            m.contains("at least") || m.contains("weak_password") -> "Parol ən azı 8 simvol olmalıdır."
            m.contains("rate limit") || m.contains("too many") || code == 429 -> "Çox cəhd edildi. Bir az gözləyib yenidən yoxlayın."
            m.contains("valid email") || m.contains("invalid format") -> "E-poçt ünvanı düzgün deyil."
            else -> "Xəta baş verdi. Yenidən cəhd edin."
        }
    }

    private suspend fun post(path: String, json: JsonObject, bearer: String? = null, prefer: String? = null): Pair<Int, String> = withContext(Dispatchers.IO) {
        val c = URL(URL_BASE + path).openConnection() as HttpURLConnection
        try {
            c.requestMethod = "POST"
            c.connectTimeout = 10_000
            c.readTimeout = 20_000
            c.doOutput = true
            c.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            c.setRequestProperty("apikey", ANON_KEY)
            if (bearer != null) c.setRequestProperty("Authorization", "Bearer $bearer")
            if (prefer != null) c.setRequestProperty("Prefer", prefer)
            c.outputStream.use { it.write(json.toString().toByteArray(Charsets.UTF_8)) }
            val code = c.responseCode
            val stream = if (code in 200..299) c.inputStream else c.errorStream
            code to (stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty())
        } finally {
            c.disconnect()
        }
    }

    private suspend fun postBytes(path: String, data: ByteArray, mime: String): Pair<Int, String> = withContext(Dispatchers.IO) {
        val c = URL(URL_BASE + path).openConnection() as HttpURLConnection
        try {
            c.requestMethod = "POST"
            c.connectTimeout = 10_000
            c.readTimeout = 40_000
            c.doOutput = true
            c.setFixedLengthStreamingMode(data.size)
            c.setRequestProperty("Content-Type", mime)
            c.setRequestProperty("apikey", ANON_KEY)
            c.outputStream.use { it.write(data) }
            val code = c.responseCode
            val stream = if (code in 200..299) c.inputStream else c.errorStream
            code to (stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty())
        } finally {
            c.disconnect()
        }
    }
}
