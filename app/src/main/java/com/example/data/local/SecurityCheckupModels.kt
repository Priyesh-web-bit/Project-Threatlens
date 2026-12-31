package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class CheckupCategory(val id: String, val label: String) {
    AUTH("auth", "Passwords & Auth"),
    DEVICE("device", "Device & Updates"),
    NETWORK("network", "Network & Wi-Fi"),
    PHISHING("phishing", "Phishing & Fraud"),
    PRIVACY("privacy", "Privacy & Backups");

    companion object {
        fun fromId(id: String): CheckupCategory {
            return entries.firstOrNull { it.id.equals(id, ignoreCase = true) || it.label.equals(id, ignoreCase = true) }
                ?: AUTH
        }
    }
}

data class CheckupOption(
    val id: String,
    val label: String,
    val points: Int // 0..100
)

data class CheckupQuestion(
    val id: String,
    val category: CheckupCategory,
    val question: String,
    val tip: String,
    val options: List<CheckupOption>
)

data class AchievementBadgeDef(
    val id: String,
    val title: String,
    val description: String
)

object SecurityCheckupCatalog {
    val badges: List<AchievementBadgeDef> = listOf(
        AchievementBadgeDef("first_checkup", "First Scan", "Completed your first security checkup"),
        AchievementBadgeDef("mfa_guardian", "MFA Guardian", "Scored 80%+ in Passwords & Auth"),
        AchievementBadgeDef("patch_sentinel", "Patch Sentinel", "Scored 80%+ in Device & Updates"),
        AchievementBadgeDef("phish_shield", "Phish Shield", "Scored 80%+ in Phishing & Fraud"),
        AchievementBadgeDef("action_taker", "Action Taker", "Completed 3 improvement checklist items"),
        AchievementBadgeDef("cyber_sentinel", "Cyber Sentinel", "Reached an overall Security Score of 85+")
    )

    val questions: List<CheckupQuestion> = listOf(
        // Passwords & Auth (3)
        CheckupQuestion(
            id = "auth_1",
            category = CheckupCategory.AUTH,
            question = "How do you manage passwords across your accounts?",
            tip = "Unique long passwords stop credential-stuffing leaks from cascading.",
            options = listOf(
                CheckupOption("a", "Dedicated password manager with unique passwords", 100),
                CheckupOption("b", "Mostly different passwords stored in browser", 65),
                CheckupOption("c", "Variations of 2–3 favorite passwords", 25),
                CheckupOption("d", "Same password on most accounts", 0)
            )
        ),
        CheckupQuestion(
            id = "auth_2",
            category = CheckupCategory.AUTH,
            question = "How is multi-factor authentication (MFA) set up on email and banking?",
            tip = "Passkeys and authenticator apps resist SIM-swap attacks far better than SMS.",
            options = listOf(
                CheckupOption("a", "Passkeys or authenticator app on all key accounts", 100),
                CheckupOption("b", "SMS OTP enabled on most important accounts", 60),
                CheckupOption("c", "Enabled only on banking apps", 35),
                CheckupOption("d", "No MFA enabled yet", 0)
            )
        ),
        CheckupQuestion(
            id = "auth_3",
            category = CheckupCategory.AUTH,
            question = "Do you lock SIM cards or use alerts for unexpected login attempts?",
            tip = "SIM locks and login notifications stop silent account takeovers early.",
            options = listOf(
                CheckupOption("a", "Both login alerts and SIM/account lock enabled", 100),
                CheckupOption("b", "Login alerts enabled, no SIM lock", 60),
                CheckupOption("c", "Not sure / never checked", 20)
            )
        ),

        // Device & Updates (3)
        CheckupQuestion(
            id = "dev_1",
            category = CheckupCategory.DEVICE,
            question = "How quickly do you install phone and laptop security updates?",
            tip = "Attackers target known unpatched flaws within days of disclosure.",
            options = listOf(
                CheckupOption("a", "Automatic updates on — installed immediately", 100),
                CheckupOption("b", "Usually within a week or two", 65),
                CheckupOption("c", "Only when forced or every few months", 20)
            )
        ),
        CheckupQuestion(
            id = "dev_2",
            category = CheckupCategory.DEVICE,
            question = "Where do you download apps and software?",
            tip = "Sideloaded apps are a top carrier for banking trojans and spyware.",
            options = listOf(
                CheckupOption("a", "Official app stores and verified vendor sites only", 100),
                CheckupOption("b", "Occasionally from third-party links or APKs", 35),
                CheckupOption("c", "Frequently install unofficial or cracked apps", 0)
            )
        ),
        CheckupQuestion(
            id = "dev_3",
            category = CheckupCategory.DEVICE,
            question = "How strong is your device screen lock and Find My Device protection?",
            tip = "Strong locks plus remote wipe protect your data if a device is stolen.",
            options = listOf(
                CheckupOption("a", "Biometric + 6+ digit PIN/passphrase and remote locate", 100),
                CheckupOption("b", "Simple 4-digit PIN or pattern lock", 50),
                CheckupOption("c", "No lock screen enabled", 0)
            )
        ),

        // Network & Wi-Fi (2)
        CheckupQuestion(
            id = "net_1",
            category = CheckupCategory.NETWORK,
            question = "How do you handle public Wi-Fi in cafes, airports, or hotels?",
            tip = "Rogue hotspots can intercept unencrypted traffic or push fake portals.",
            options = listOf(
                CheckupOption("a", "Use cellular hotspot or trusted VPN on public Wi-Fi", 100),
                CheckupOption("b", "Connect sometimes but avoid banking/logins", 65),
                CheckupOption("c", "Auto-connect freely to open Wi-Fi networks", 15)
            )
        ),
        CheckupQuestion(
            id = "net_2",
            category = CheckupCategory.NETWORK,
            question = "Have you secured your home Wi-Fi router?",
            tip = "Default router admin passwords let attackers hijack DNS and devices.",
            options = listOf(
                CheckupOption("a", "Changed admin password, WPA2/WPA3 enabled, updated firmware", 100),
                CheckupOption("b", "Changed Wi-Fi password only", 55),
                CheckupOption("c", "Still using ISP default settings", 15)
            )
        ),

        // Phishing & Fraud (2)
        CheckupQuestion(
            id = "phish_1",
            category = CheckupCategory.PHISHING,
            question = "How do you verify urgent bank, KYC, or 'digital arrest' calls and SMS links?",
            tip = "Real banks and police never ask for OTPs, UPI PINs, or urgent transfers over links.",
            options = listOf(
                CheckupOption("a", "Never tap links — verify directly in official app or helpline", 100),
                CheckupOption("b", "Check sender name carefully before deciding", 55),
                CheckupOption("c", "Usually follow links if message looks official", 10)
            )
        ),
        CheckupQuestion(
            id = "phish_2",
            category = CheckupCategory.PHISHING,
            question = "Do you share OTPs, screen-share, or scan unknown QR codes for refunds?",
            tip = "Scanning a QR code or entering a UPI PIN authorizes money leaving your account.",
            options = listOf(
                CheckupOption("a", "Never share OTPs or enter PINs to receive money", 100),
                CheckupOption("b", "Only cautious with high-value transactions", 50),
                CheckupOption("c", "Sometimes share with callers claiming to be support", 0)
            )
        ),

        // Privacy & Backups (2)
        CheckupQuestion(
            id = "priv_1",
            category = CheckupCategory.PRIVACY,
            question = "How frequently do you back up irreplaceable photos and documents?",
            tip = "Cloud + offline backups neutralize ransomware and sudden hardware loss.",
            options = listOf(
                CheckupOption("a", "Automatic encrypted cloud backup plus occasional offline copy", 100),
                CheckupOption("b", "Cloud backup only for some files", 65),
                CheckupOption("c", "No regular backups set up", 10)
            )
        ),
        CheckupQuestion(
            id = "priv_2",
            category = CheckupCategory.PRIVACY,
            question = "How often do you review app permissions and connected third-party accounts?",
            tip = "Old OAuth grants and broad mic/location access quietly expand exposure.",
            options = listOf(
                CheckupOption("a", "Regularly audit permissions and remove unused apps", 100),
                CheckupOption("b", "Grant carefully on install, rarely re-check", 65),
                CheckupOption("c", "Usually tap Allow on all prompts", 15)
            )
        )
    )

    fun defaultChecklistForWeakCategories(categoryScores: Map<CheckupCategory, Int>): List<CheckupChecklistEntity> {
        val now = System.currentTimeMillis()
        val suggestions = mutableListOf<CheckupChecklistEntity>()
        if ((categoryScores[CheckupCategory.AUTH] ?: 0) < 85) {
            suggestions.add(
                CheckupChecklistEntity(
                    id = "def_auth_mfa",
                    category = CheckupCategory.AUTH.label,
                    title = "Enable authenticator MFA or passkeys",
                    description = "Turn on app-based 2FA on your primary email, banking, and cloud storage accounts.",
                    isCompleted = false,
                    isFromAi = false,
                    createdAt = now
                )
            )
        }
        if ((categoryScores[CheckupCategory.DEVICE] ?: 0) < 85) {
            suggestions.add(
                CheckupChecklistEntity(
                    id = "def_dev_updates",
                    category = CheckupCategory.DEVICE.label,
                    title = "Turn on automatic OS & app updates",
                    description = "Keep auto-updates enabled so critical security patches install without delay.",
                    isCompleted = false,
                    isFromAi = false,
                    createdAt = now
                )
            )
        }
        if ((categoryScores[CheckupCategory.PHISHING] ?: 0) < 85) {
            suggestions.add(
                CheckupChecklistEntity(
                    id = "def_phish_verify",
                    category = CheckupCategory.PHISHING.label,
                    title = "Bookmark official banking & helpline portals",
                    description = "Always verify urgent KYC, OTP, or refund requests inside the official app directly.",
                    isCompleted = false,
                    isFromAi = false,
                    createdAt = now
                )
            )
        }
        if ((categoryScores[CheckupCategory.NETWORK] ?: 0) < 85) {
            suggestions.add(
                CheckupChecklistEntity(
                    id = "def_net_wifi",
                    category = CheckupCategory.NETWORK.label,
                    title = "Disable Wi-Fi auto-join on open networks",
                    description = "Change your home router admin password and avoid open Wi-Fi for sensitive logins.",
                    isCompleted = false,
                    isFromAi = false,
                    createdAt = now
                )
            )
        }
        if ((categoryScores[CheckupCategory.PRIVACY] ?: 0) < 85) {
            suggestions.add(
                CheckupChecklistEntity(
                    id = "def_priv_backup",
                    category = CheckupCategory.PRIVACY.label,
                    title = "Set up encrypted automatic backups",
                    description = "Back up important photos and documents automatically and prune unused app permissions.",
                    isCompleted = false,
                    isFromAi = false,
                    createdAt = now
                )
            )
        }
        return suggestions
    }
}

@Entity(tableName = "checkup_history")
data class CheckupHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val overallScore: Int,
    val authScore: Int,
    val deviceScore: Int,
    val networkScore: Int,
    val phishingScore: Int,
    val privacyScore: Int,
    val aiSummary: String? = null,
    val timestampMillis: Long = System.currentTimeMillis()
) {
    fun scoreMap(): Map<CheckupCategory, Int> = mapOf(
        CheckupCategory.AUTH to authScore,
        CheckupCategory.DEVICE to deviceScore,
        CheckupCategory.NETWORK to networkScore,
        CheckupCategory.PHISHING to phishingScore,
        CheckupCategory.PRIVACY to privacyScore
    )
}

@Entity(tableName = "checkup_checklist")
data class CheckupChecklistEntity(
    @PrimaryKey val id: String,
    val category: String,
    val title: String,
    val description: String,
    val isCompleted: Boolean = false,
    val isFromAi: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "checkup_badges")
data class CheckupBadgeEntity(
    @PrimaryKey val badgeId: String,
    val unlockedAtMillis: Long = System.currentTimeMillis()
)

data class CheckupAiRecommendation(
    val title: String,
    val category: String,
    val action: String,
    val priority: String
)

data class CheckupAiReport(
    val summary: String,
    val recommendations: List<CheckupAiRecommendation>
)
