package com.example.data.repository

import com.example.data.local.CheckupAiRecommendation
import com.example.data.local.CheckupAiReport
import com.example.data.local.CheckupCategory
import com.example.data.local.CveEntity
import com.example.data.local.NewsArticleEntity
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/**
 * Single AI abstraction for ThreatLens analyst and checkup features.
 */
interface AiRepository {
    val isLiveGeminiEnabled: Boolean

    fun streamAnalysis(
        userPrompt: String,
        contextCve: CveEntity? = null,
        contextArticle: NewsArticleEntity? = null
    ): Flow<String>

    suspend fun generateCheckupRecommendations(
        overallScore: Int,
        categoryScores: Map<CheckupCategory, Int>
    ): CheckupAiReport
}

class PlaceholderAiRepository : AiRepository {
    override val isLiveGeminiEnabled: Boolean = false

    override suspend fun generateCheckupRecommendations(
        overallScore: Int,
        categoryScores: Map<CheckupCategory, Int>
    ): CheckupAiReport {
        delay(350L)
        return CheckupAiReport(
            summary = "Sample preview summary for score $overallScore/100. Enable Firebase AI Logic for live Gemini recommendations.",
            recommendations = listOf(
                CheckupAiRecommendation(
                    title = "Enable authenticator-based MFA",
                    category = CheckupCategory.AUTH.label,
                    action = "Replace SMS OTPs with passkeys or an authenticator app on primary email and banking.",
                    priority = "HIGH"
                )
            )
        )
    }

    override fun streamAnalysis(
        userPrompt: String,
        contextCve: CveEntity?,
        contextArticle: NewsArticleEntity?
    ): Flow<String> = flow {
        val response = buildSampleResponse(userPrompt, contextCve, contextArticle)
        // Stream cleanly in readable segments so the UI demonstrates progressive output.
        val chunks = response.chunked(28)
        val buffer = StringBuilder()
        for (chunk in chunks) {
            buffer.append(chunk)
            emit(buffer.toString())
            delay(18L)
        }
    }

    private fun buildSampleResponse(
        prompt: String,
        cve: CveEntity?,
        article: NewsArticleEntity?
    ): String {
        val lower = prompt.lowercase()
        val header = "[SAMPLE PREVIEW — Enable Firebase AI Logic for live Gemini analysis]\n\n"

        if (cve != null) {
            val scoreText = cve.cvssScore?.let { String.format(java.util.Locale.US, "%.1f (%s)", it, cve.severity) }
                ?: cve.severity
            val kevNote = if (cve.isKev) {
                "Listed on the CISA Known Exploited Vulnerabilities (KEV) catalog" +
                    if (cve.ransomwareUse) " with confirmed ransomware campaign activity." else "."
            } else {
                "Tracked via NVD advisory feeds; verify exploit maturity against your exposed asset inventory."
            }
            val dueNote = if (cve.dueDate.isNotBlank()) "Target federal remediation date: ${cve.dueDate}." else ""

            return when {
                "mitre" in lower || "att&ck" in lower -> header +
                    "## MITRE ATT&CK Mapping — ${cve.id}\n" +
                    "Target: ${cve.vendor} ${cve.product} · Severity: $scoreText\n\n" +
                    "• Initial Access (TA0001): Exploit Public-Facing Application (T1190) if internet-reachable.\n" +
                    "• Execution (TA0002): Potential code or command execution depending on vulnerable component.\n" +
                    "• Impact (TA0040): ${if (cve.ransomwareUse) "High risk of Data Encrypted for Impact (T1486) based on KEV ransomware tagging." else "Service disruption or unauthorized data access."}\n\n" +
                    "## Recommended Telemetry\n" +
                    "• Inspect ingress WAF logs, abnormal child processes, and unexpected outbound connections from ${cve.product} hosts.\n" +
                    "• Cross-check referenced advisories in the CVE Brief before tuning production alerts."

                "detection" in lower || "sigma" in lower || "rule" in lower -> header +
                    "## Detection Strategy — ${cve.id}\n" +
                    "Scope: ${cve.vendor} ${cve.product}\n\n" +
                    "1. Edge & WAF Logging: Monitor anomalous requests, malformed payloads, and burst 4xx/5xx patterns targeting ${cve.product} endpoints.\n" +
                    "2. Endpoint Telemetry: Alert on unexpected shell spawns, credential access attempts, or archive staging originating from the service account.\n" +
                    "3. Vulnerability Scanning: Confirm installed versions match patched releases referenced in the advisory.\n\n" +
                    "Note: Connect live Gemini via Firebase AI Logic to generate tailored Sigma, YARA, or KQL rules for your specific stack."

                "patch" in lower || "remediat" in lower || "checklist" in lower -> header +
                    "## Defensive Remediation Checklist — ${cve.id}\n" +
                    "Status: $kevNote $dueNote\n\n" +
                    "1. Asset Discovery: Inventory all internet-exposed and internal instances of ${cve.vendor} ${cve.product}.\n" +
                    "2. Priority Patching: ${cve.requiredAction.ifBlank { "Apply the vendor's latest security update or follow official workaround guidance." }}\n" +
                    "3. Compensating Controls: Restrict management interfaces behind VPN/Zero-Trust access and tighten egress firewall rules.\n" +
                    "4. Verification: Re-scan affected hosts after patching and monitor logs for 14 days for residual compromise indicators."

                else -> header +
                    "## Executive Triage — ${cve.id}\n" +
                    "Severity: $scoreText · Component: ${cve.vendor} ${cve.product}\n" +
                    "$kevNote\n\n" +
                    "## Technical Context\n" +
                    "${cve.description}\n\n" +
                    "## Immediate Defensive Steps\n" +
                    "• ${cve.requiredAction.ifBlank { "Apply the vendor-supplied patch immediately on affected systems." }}\n" +
                    "• Isolate unpatched external-facing instances and enforce strict least-privilege access.\n" +
                    "• Audit logs for unusual authentication events or anomalous outbound traffic.\n" +
                    dueNote.takeIf { it.isNotBlank() }?.let { "• $it" }.orEmpty()
            }.trim()
        }

        if (article != null) {
            return (header +
                "## Threat Brief Summary — ${article.sourceName}\n" +
                "Headline: ${article.title}\n\n" +
                "## Key Takeaway\n" +
                "${article.summary}\n\n" +
                "## Suggested Blue-Team Actions\n" +
                "• Check whether products or sectors cited in this brief overlap with your organization's attack surface.\n" +
                "• Open the original advisory link to collect exact indicators of compromise (IoCs) and affected version ranges.\n" +
                "• Search the CVE Tracker tab for any referenced vulnerability identifiers to add them to your watchlist.").trim()
        }

        return (header +
            "## ThreatLens Sample Assessment\n" +
            "Prompt: \"$prompt\"\n\n" +
            "• Recommended Workflow: Open a vulnerability from the CVE Tracker or a breaking item from Security News and tap \"Analyze with AI\" to attach live threat context.\n" +
            "• Prioritization Tip: Focus remediation first on CVEs tagged Known Exploited (CISA KEV) and Ransomware Linked, followed by internet-facing Critical CVSS ≥ 9.0 flaws.\n" +
            "• Defensive Posture: Maintain immutable backups, enforce MFA on administrative portals, and continuously verify external asset exposure.\n\n" +
            "Enable Firebase AI Logic to unlock real-time Gemini reasoning, custom Sigma/KQL rule generation, and deep exploit-chain explanations.").trim()
    }
}
