package com.example.data.remote

import android.util.Log
import android.util.Xml
import com.example.data.local.CveEntity
import com.example.data.local.NewsArticleEntity
import com.example.data.local.Severity
import com.squareup.moshi.Moshi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

private const val TAG = "ThreatFeedService"

private data class RssSource(
    val name: String,
    val url: String,
    val category: String,
    val defaultRegion: String = "GLOBAL"
)

private val INDIA_KEYWORDS = listOf(
    "india", "indian", "cert-in", "cert in", "ncipc", "i4c", "meity",
    "aadhaar", "uidai", "upi", "npci", "rbi", "sebi", "irctc", "bhim",
    "aiims", "drdo", "isro", "nic ", "digital arrest", "cybercrime",
    "mumbai", "delhi", "bengaluru", "bangalore", "hyderabad", "chennai",
    "pune", "kolkata", "gujarat", "kerala", "maharashtra", "noida", "gurugram",
    "infosys", "tcs", "wipro", "hcl", "reliance", "jio", "airtel", "bsnl", "sbi",
    "hdfc", "icici", "paytm", "phonepe", "1930", "rupee", "crore"
)

class ThreatFeedService(
    private val okHttpClient: OkHttpClient = defaultOkHttpClient(),
    private val moshi: Moshi = Moshi.Builder().build()
) {
    private val cisaKevUrl =
        "https://www.cisa.gov/sites/default/files/feeds/known_exploited_vulnerabilities.json"
    private val nvdBaseUrl = "https://services.nvd.nist.gov/rest/json/cves/2.0"

    private val rssSources = listOf(
        // Dedicated India cyberattack & cybersecurity feeds
        RssSource(
            name = "India Cyber Watch",
            url = "https://news.google.com/rss/search?q=(India+OR+CERT-In+OR+Indian)+AND+(cyberattack+OR+ransomware+OR+hacked+OR+%22data+breach%22+OR+cybersecurity+OR+%22UPI+fraud%22+OR+%22digital+arrest%22)&hl=en-IN&gl=IN&ceid=IN:en",
            category = "India Cyber",
            defaultRegion = "INDIA"
        ),
        RssSource(
            name = "The420.in",
            url = "https://the420.in/feed/",
            category = "India Cybercrime",
            defaultRegion = "INDIA"
        ),
        // Global cybersecurity intelligence feeds
        RssSource("CISA", "https://www.cisa.gov/cybersecurity-advisories/all.xml", "Advisory", "GLOBAL"),
        RssSource("The Hacker News", "https://feeds.feedburner.com/TheHackersNews", "Threat Intel", "GLOBAL"),
        RssSource("BleepingComputer", "https://www.bleepingcomputer.com/feed/", "Breaking", "GLOBAL"),
        RssSource("Dark Reading", "https://www.darkreading.com/rss.xml", "Global Threat", "GLOBAL"),
        RssSource("Krebs on Security", "https://krebsonsecurity.com/feed/", "Investigation", "GLOBAL")
    )

    suspend fun fetchCisaKevCves(limit: Int = 60): List<CveEntity> = withContext(Dispatchers.IO) {
        val body = executeGet(cisaKevUrl)
        val adapter = moshi.adapter(CisaKevCatalogDto::class.java)
        val catalog = adapter.fromJson(body) ?: return@withContext emptyList()

        catalog.vulnerabilities
            .sortedByDescending { it.dateAdded.orEmpty() }
            .take(limit)
            .map { entry ->
                val isRansomware = entry.knownRansomwareCampaignUse.equals("Known", ignoreCase = true)
                val refs = buildList {
                    add("https://nvd.nist.gov/vuln/detail/${entry.cveId}")
                    entry.notes.orEmpty()
                        .split(";", " ", "\n")
                        .map { it.trim() }
                        .filter { it.startsWith("https://") || it.startsWith("http://") }
                        .take(4)
                        .forEach { if (it !in this) add(it) }
                }
                val inferredSeverity = if (isRansomware) Severity.CRITICAL.label else Severity.HIGH.label
                CveEntity(
                    id = entry.cveId,
                    title = entry.vulnerabilityName?.takeIf { it.isNotBlank() }
                        ?: "${entry.vendorProject.orEmpty()} ${entry.product.orEmpty()}".trim(),
                    description = entry.shortDescription.orEmpty(),
                    vendor = entry.vendorProject.orEmpty().ifBlank { "Vendor Unspecified" },
                    product = entry.product.orEmpty().ifBlank { "Product Unspecified" },
                    severity = inferredSeverity,
                    cvssScore = null,
                    cvssVector = "Active Exploitation Verified (CISA KEV)",
                    isKev = true,
                    ransomwareUse = isRansomware,
                    publishedDate = entry.dateAdded.orEmpty(),
                    dueDate = entry.dueDate.orEmpty(),
                    requiredAction = entry.requiredAction.orEmpty(),
                    cwes = entry.cwes.orEmpty().joinToString(", "),
                    referenceUrls = refs.joinToString("|"),
                    source = "CISA KEV"
                )
            }
    }

    suspend fun fetchNvdRecentCves(limit: Int = 30): List<CveEntity> = withContext(Dispatchers.IO) {
        val url = "$nvdBaseUrl?resultsPerPage=$limit&noRejected"
        val body = executeGet(url)
        val adapter = moshi.adapter(NvdResponseDto::class.java)
        val response = adapter.fromJson(body) ?: return@withContext emptyList()

        response.vulnerabilities.map { wrapper ->
            val cve = wrapper.cve
            val desc = cve.descriptions.firstOrNull { it.lang.equals("en", ignoreCase = true) }?.value
                ?: cve.descriptions.firstOrNull()?.value
                ?: "No technical description provided."

            val metric = cve.metrics?.cvssMetricV40?.firstOrNull()
                ?: cve.metrics?.cvssMetricV31?.firstOrNull()
                ?: cve.metrics?.cvssMetricV30?.firstOrNull()
                ?: cve.metrics?.cvssMetricV2?.firstOrNull()

            val score = metric?.cvssData?.baseScore
            val sevLabel = metric?.cvssData?.baseSeverity ?: metric?.baseSeverity
            val severity = Severity.fromScoreOrLabel(score, sevLabel)
            val vector = metric?.cvssData?.vectorString.orEmpty()
            val cwes = cve.weaknesses
                .flatMap { it.description }
                .filter { it.lang.equals("en", ignoreCase = true) }
                .map { it.value }
                .filter { it.startsWith("CWE-") }
                .distinct()
                .joinToString(", ")

            val refs = cve.references.map { it.url }.distinct().take(5)
            val titleSnippet = desc.substringBefore(". ").take(88).ifBlank { cve.id }
            val datePart = cve.published.orEmpty().take(10)

            CveEntity(
                id = cve.id,
                title = titleSnippet,
                description = desc,
                vendor = extractVendorHint(desc),
                product = cve.vulnStatus ?: "Analyzed",
                severity = severity.label,
                cvssScore = score,
                cvssVector = vector.ifBlank { "CVSS Pending" },
                isKev = false,
                ransomwareUse = false,
                publishedDate = datePart,
                dueDate = "",
                requiredAction = "Review vendor security advisory and apply latest security updates.",
                cwes = cwes,
                referenceUrls = (listOf("https://nvd.nist.gov/vuln/detail/${cve.id}") + refs)
                    .distinct()
                    .take(5)
                    .joinToString("|"),
                source = "NVD"
            )
        }
    }

    suspend fun fetchLiveNews(): List<NewsArticleEntity> = coroutineScope {
        val deferred = rssSources.map { source ->
            async(Dispatchers.IO) {
                runCatching {
                    val xml = executeGet(source.url)
                    parseFeedXml(xml, source)
                }.onFailure { err ->
                    Log.w(TAG, "Failed to fetch RSS feed ${source.name}: ${err.message}")
                }.getOrDefault(emptyList())
            }
        }
        val allArticles = deferred.awaitAll()
            .flatten()
            .distinctBy { it.id }

        val indiaArticles = allArticles
            .filter { it.region == "INDIA" }
            .sortedByDescending { it.publishedAtMillis }
            .take(45)

        val globalArticles = allArticles
            .filter { it.region != "INDIA" }
            .sortedByDescending { it.publishedAtMillis }
            .take(55)

        (indiaArticles + globalArticles)
            .sortedWith(
                compareByDescending<NewsArticleEntity> { it.publishedAtMillis }
                    .thenByDescending { it.region == "INDIA" }
            )
            .take(100)
    }

    private fun executeGet(url: String): String {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "ThreatLens-Android/1.0 (Cybersecurity Intelligence Client)")
            .header("Accept", "application/json, application/xml, text/xml, */*")
            .build()
        okHttpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("HTTP ${response.code} from ${request.url.host}")
            }
            return response.body?.string()
                ?: throw IllegalStateException("Empty response from ${request.url.host}")
        }
    }

    private fun parseFeedXml(xmlContent: String, source: RssSource): List<NewsArticleEntity> {
        val articles = mutableListOf<NewsArticleEntity>()
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(StringReader(xmlContent))

        var inEntry = false
        var currentTag = ""
        var title = ""
        var description = ""
        var link = ""
        var pubDate = ""
        var category = source.category

        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    val tag = parser.name.lowercase(Locale.US)
                    currentTag = tag
                    if (tag == "item" || tag == "entry") {
                        inEntry = true
                        title = ""
                        description = ""
                        link = ""
                        pubDate = ""
                        category = source.category
                    } else if (inEntry && tag == "link") {
                        val href = parser.getAttributeValue(null, "href")
                        if (!href.isNullOrBlank()) {
                            link = href.trim()
                        }
                    }
                }

                XmlPullParser.TEXT -> {
                    if (inEntry) {
                        val text = parser.text.orEmpty()
                        when (currentTag) {
                            "title" -> title += text
                            "description", "summary", "content", "content:encoded" -> {
                                if (description.length < 1800) description += text
                            }
                            "link" -> if (link.isBlank() && text.isNotBlank()) link += text.trim()
                            "pubdate", "published", "updated", "dc:date" -> {
                                if (pubDate.isBlank() && text.isNotBlank()) pubDate += text.trim()
                            }
                            "category" -> {
                                val cleaned = text.trim()
                                if (cleaned.isNotBlank() && cleaned.length <= 24) {
                                    category = cleaned
                                }
                            }
                        }
                    }
                }

                XmlPullParser.END_TAG -> {
                    val tag = parser.name.lowercase(Locale.US)
                    if (tag == "item" || tag == "entry") {
                        val cleanTitle = cleanHtml(title).trim()
                        val cleanSummary = cleanHtml(description).trim().take(520)
                        val cleanLink = link.trim()
                        if (cleanTitle.isNotBlank() && cleanLink.startsWith("http")) {
                            val millis = parseFeedDateMillis(pubDate)
                            val haystack = "$cleanTitle $cleanSummary".lowercase(Locale.US)
                            val isIndiaRelated = source.defaultRegion == "INDIA" ||
                                INDIA_KEYWORDS.any { keyword -> keyword in haystack }
                            val detectedRegion = if (isIndiaRelated) "INDIA" else "GLOBAL"
                            val finalSummary = cleanSummary.ifBlank {
                                "Tap to inspect the original advisory on ${source.name}."
                            }
                            articles.add(
                                NewsArticleEntity(
                                    id = sha256Short(cleanLink),
                                    title = cleanTitle,
                                    summary = finalSummary,
                                    sourceName = source.name,
                                    category = category.ifBlank { source.category },
                                    region = detectedRegion,
                                    articleUrl = cleanLink,
                                    publishedAtMillis = millis,
                                    publishedDisplay = formatRelativeDate(millis, pubDate)
                                )
                            )
                        }
                        inEntry = false
                    }
                    currentTag = ""
                }
            }
            eventType = parser.next()
        }
        return articles.take(24)
    }

    private fun cleanHtml(raw: String): String {
        return raw
            .replace(Regex("<!\\[CDATA\\[(.*?)]]>", RegexOption.DOT_MATCHES_ALL), "$1")
            .replace(Regex("<script.*?</script>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)), " ")
            .replace(Regex("<style.*?</style>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)), " ")
            .replace(Regex("<[^>]+>"), " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&rsquo;", "’")
            .replace("&lsquo;", "‘")
            .replace("&rdquo;", "”")
            .replace("&ldquo;", "“")
            .replace("&mdash;", "—")
            .replace("&ndash;", "–")
            .replace("&nbsp;", " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun parseFeedDateMillis(raw: String): Long {
        if (raw.isBlank()) return 0L
        val patterns = listOf(
            "EEE, dd MMM yyyy HH:mm:ss Z",
            "EEE, dd MMM yyyy HH:mm:ss z",
            "EEE, d MMM yyyy HH:mm:ss Z",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd HH:mm:ss"
        )
        for (pattern in patterns) {
            try {
                val sdf = SimpleDateFormat(pattern, Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }
                val parsed = sdf.parse(raw.trim())
                if (parsed != null) return parsed.time
            } catch (_: Exception) {
                // try next pattern
            }
        }
        return 0L
    }

    private fun formatRelativeDate(millis: Long, fallback: String): String {
        if (millis <= 0L) return fallback.take(16).ifBlank { "Recent" }
        val fmt = SimpleDateFormat("MMM d, yyyy · HH:mm 'UTC'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return fmt.format(java.util.Date(millis))
    }

    private fun extractVendorHint(description: String): String {
        val candidate = description.substringBefore(" ")
            .trim(',', '.', ':', ';', '(', ')')
        return if (candidate.length in 3..22 && candidate[0].isUpperCase()) candidate else "Multi-Vendor"
    }

    private fun sha256Short(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return digest.take(12).joinToString("") { "%02x".format(it) }
    }

    companion object {
        fun defaultOkHttpClient(): OkHttpClient {
            return OkHttpClient.Builder()
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(12, TimeUnit.SECONDS)
                .followRedirects(true)
                .followSslRedirects(true)
                .build()
        }
    }
}
