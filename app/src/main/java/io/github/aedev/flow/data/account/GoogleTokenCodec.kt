package io.github.aedev.flow.data.account

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * The token text Metrolist uses to move a YouTube sign-in between installs: one cookie jar, a
 * visitor id, the account id, the session index and the account header, each on a
 * `***NAME*** =value` line. Parsing, normalising and the cookie-input formats (JSON exports,
 * `Cookie:`/`Set-Cookie:` headers, Netscape cookies.txt, plain header text) are ported from
 * Metrolist (TokenLoginScreen); both projects are GPL-3.0.
 */
data class GoogleLoginToken(
    val cookie: String,
    val visitorData: String?,
    val dataSyncId: String?,
    val authUser: String?,
    val accountName: String? = null,
    val accountEmail: String? = null,
    val accountChannelHandle: String? = null,
    val isStructured: Boolean = false,
)

object GoogleTokenCodec {
    private val COOKIE_REGEX =
        Regex(
            """\*\*\*INNERTUBE COOKIE\*\*\*[ \t]*=?[ \t]*(.*?)(?=\n\*\*\*|$)""",
            setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE),
        )
    private val VISITOR_DATA_REGEX =
        Regex("""\*\*\*VISITOR DATA\*\*\*[ \t]*=?[ \t]*(.*?)(?=\n\*\*\*|$)""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
    private val DATASYNC_ID_REGEX =
        Regex("""\*\*\*DATASYNC ID\*\*\*[ \t]*=?[ \t]*(.*?)(?=\n\*\*\*|$)""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
    private val AUTH_USER_REGEX =
        Regex(
            """(?:\*\*\*AUTH USER\*\*\*|x-goog-authuser|X-Goog-AuthUser|SESSION_INDEX)["']?\s*[:=]?\s*["']?([0-9]+)""",
            setOf(RegexOption.IGNORE_CASE),
        )

    private fun tokenFieldRegex(name: String) =
        Regex("""\*\*\*$name\*\*\*[ \t]*=?[ \t]*(.*?)(?=\n\*\*\*|$)""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))

    private fun Regex.tokenField(token: String): String? = find(token)?.groupValues?.get(1)?.trim()

    /** True when the cookie jar carries one of the cookies YouTube can authenticate with. */
    fun hasAuthCookie(cookie: String): Boolean {
        listOf("SAPISID", "__Secure-3PAPISID", "__Secure-1PAPISID").forEach { name ->
            val value = cookie.substringAfter("$name=", "").substringBefore(';')
            if (cookie.contains("$name=") && value.isNotBlank()) return true
        }
        return false
    }

    /** Reads a pasted token: structured (`***FIELD*** =`) or a bare cookie in any accepted format. */
    fun parse(token: String): GoogleLoginToken {
        val isStructured = token.contains("***")
        val cookie =
            COOKIE_REGEX
                .find(token)
                ?.groupValues
                ?.get(1)
                ?.let(::sanitizeCookie)
                ?: if (!isStructured) sanitizeCookie(token) else ""
        return GoogleLoginToken(
            cookie = cookie,
            visitorData =
                VISITOR_DATA_REGEX
                    .find(token)
                    ?.groupValues
                    ?.get(1)
                    ?.let(::sanitizeVisitorData),
            dataSyncId =
                DATASYNC_ID_REGEX
                    .find(token)
                    ?.groupValues
                    ?.get(1)
                    ?.let(::sanitizeDataSyncId),
            authUser =
                AUTH_USER_REGEX
                    .find(token)
                    ?.groupValues
                    ?.get(1)
                    ?.let(::sanitizeAuthUser),
            accountName = tokenFieldRegex("ACCOUNT NAME").tokenField(token),
            accountEmail = tokenFieldRegex("ACCOUNT EMAIL").tokenField(token),
            accountChannelHandle = tokenFieldRegex("ACCOUNT CHANNEL HANDLE").tokenField(token),
            isStructured = isStructured,
        )
    }

    /** Writes the stored session as the token text another install (or Metrolist) can paste. */
    fun build(
        session: GoogleSession,
        profile: GoogleProfile?,
    ): String =
        buildList {
            val cookie = sanitizeCookie(session.cookie)
            if (cookie.isNotBlank()) add("***INNERTUBE COOKIE*** =$cookie")
            session.visitorData
                ?.let(::sanitizeVisitorData)
                ?.takeIf(String::isNotBlank)
                ?.let { add("***VISITOR DATA*** =$it") }
            session.dataSyncId
                ?.let(::sanitizeDataSyncId)
                ?.takeIf(String::isNotBlank)
                ?.let { add("***DATASYNC ID*** =$it") }
            add("***AUTH USER*** =${sanitizeAuthUser(session.authUser ?: "0")}")
            add("***ACCOUNT NAME*** =${profile?.name.orEmpty()}")
            add("***ACCOUNT EMAIL*** =${profile?.email.orEmpty()}")
            add("***ACCOUNT CHANNEL HANDLE*** =${profile?.channelHandle.orEmpty()}")
        }.joinToString("\n")

    fun sanitizeCookie(cookie: String): String = normalizeCookieInput(cookie).removeSuffix(";").trim()

    /** Accepts a browser cookie export (JSON), `Cookie:`/`Set-Cookie:` lines, cookies.txt rows, or plain header text. */
    private fun normalizeCookieInput(input: String): String {
        val value = input.trim()
        if (value.isEmpty()) return ""

        val jsonCookies =
            runCatching {
                val root = Json.parseToJsonElement(value)
                val cookies =
                    when (root) {
                        is JsonArray -> root
                        is JsonObject -> root["cookies"] as? JsonArray ?: return@runCatching null
                        else -> return@runCatching null
                    }
                cookies
                    .mapNotNull { element ->
                        val cookie = element.jsonObject
                        val domain = cookie["domain"]?.jsonPrimitive?.contentOrNull
                        if (!isYouTubeCookieDomain(domain)) return@mapNotNull null
                        val name =
                            cookie["name"]
                                ?.jsonPrimitive
                                ?.contentOrNull
                                ?.trim()
                                .orEmpty()
                        val cookieValue = cookie["value"]?.jsonPrimitive?.contentOrNull.orEmpty()
                        cookieEntry(name, cookieValue)
                    }
            }.getOrNull()
        if (jsonCookies != null) return jsonCookies.joinToString("; ")

        val headerCookies = mutableListOf<String>()
        val netscapeCookies = mutableListOf<String>()
        value.lineSequence().forEach { rawLine ->
            val line = rawLine.trim()
            when {
                line.startsWith("Cookie:", ignoreCase = true) -> {
                    line
                        .substringAfter(':')
                        .trim()
                        .takeIf(String::isNotBlank)
                        ?.let(headerCookies::add)
                }

                line.startsWith("Set-Cookie:", ignoreCase = true) -> {
                    line
                        .substringAfter(':')
                        .substringBefore(';')
                        .trim()
                        .takeIf(String::isNotBlank)
                        ?.let(headerCookies::add)
                }

                line.count { it == '\t' } >= 6 -> {
                    val fields = line.split('\t')
                    val domain = fields.firstOrNull()?.removePrefix("#HttpOnly_")
                    if (!isYouTubeCookieDomain(domain)) return@forEach
                    val name = fields.getOrNull(fields.lastIndex - 1)?.trim().orEmpty()
                    val cookieValue = fields.lastOrNull()?.trim().orEmpty()
                    cookieEntry(name, cookieValue)?.let(netscapeCookies::add)
                }
            }
        }
        if (headerCookies.isNotEmpty()) return headerCookies.joinToString("; ")
        if (netscapeCookies.isNotEmpty()) return netscapeCookies.joinToString("; ")

        return value
            .removePrefix("Cookie:")
            .removePrefix("cookie:")
            .trim()
    }

    private val cookieNamePattern = Regex("[!#$%&'*+.^_`|~0-9A-Za-z-]+")

    private fun cookieEntry(
        name: String?,
        value: String?,
    ): String? {
        if (name.isNullOrBlank() || !cookieNamePattern.matches(name) || value == null) return null
        if (value.any { it <= '\u001F' || it == '\u007F' || it == ';' }) return null
        return "$name=$value"
    }

    private fun isYouTubeCookieDomain(domain: String?): Boolean {
        val normalized = domain?.trim()?.removePrefix(".")?.lowercase() ?: return false
        return normalized == "youtube.com" || normalized.endsWith(".youtube.com")
    }

    /**
     * Metrolist normalisation of a DATASYNC_ID: `<account>||` is the main account, `<channel>||<account>` a
     * brand channel; the first non-empty part is the identity to act as.
     */
    fun sanitizeDataSyncId(dataSyncId: String): String =
        dataSyncId
            .trim()
            .substringBefore("||")
            .ifBlank {
                dataSyncId.trim().substringAfter("||", "").trim()
            }

    /** Pasted tokens often wrap long visitor data; header values cannot contain the resulting line breaks. */
    fun sanitizeVisitorData(visitorData: String): String = visitorData.filterNot(Char::isWhitespace).removePrefix("=")

    fun sanitizeAuthUser(authUser: String): String = authUser.filter { it.isDigit() }.ifBlank { "0" }

    /** Page id of a brand-channel DATASYNC_ID (`<page>||<user>`); null for a personal value. */
    fun delegatedSessionIdFromDataSyncId(rawDataSyncId: String): String? {
        val raw = rawDataSyncId.trim()
        if ("||" !in raw) return null
        val page = raw.substringBefore("||").trim()
        return page.takeIf { it.isNotEmpty() && raw.substringAfter("||").isNotBlank() }
    }
}
