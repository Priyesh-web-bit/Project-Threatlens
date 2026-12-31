package com.example.data.local

data class DefenseOption(
    val id: String,
    val title: String,
    val detail: String,
    val integrityDelta: Int,
    val scoreDelta: Int,
    val feedback: String,
    val isOptimal: Boolean
)

data class IncidentPhase(
    val phaseNumber: Int,
    val title: String,
    val alertTime: String,
    val telemetryLog: String,
    val situation: String,
    val options: List<DefenseOption>
)

data class AttackScenario(
    val id: String,
    val title: String,
    val category: String,
    val severity: Severity,
    val estimatedMinutes: Int,
    val summary: String,
    val phases: List<IncidentPhase>
)

object AttackScenariosCatalog {
    val scenarios: List<AttackScenario> = listOf(
        AttackScenario(
            id = "vpn-intrusion",
            title = "Edge Gateway Intrusion",
            category = "Perimeter Defense",
            severity = Severity.CRITICAL,
            estimatedMinutes = 3,
            summary = "Alerts detect suspicious outbound connections from a perimeter VPN appliance during off-hours.",
            phases = listOf(
                IncidentPhase(
                    phaseNumber = 1,
                    title = "Unusual Egress Beacon",
                    alertTime = "02:14 UTC",
                    telemetryLog = "gw-edge-01 -> anomalous outbound HTTPS beacon (interval 12s)\nprocess monitor: unexpected command interpreter activity",
                    situation = "Your perimeter gateway appears compromised. Choose your first containment action.",
                    options = listOf(
                        DefenseOption(
                            id = "a",
                            title = "Isolate gateway and revoke active sessions",
                            detail = "Block suspicious egress traffic, capture volatile logs, and expire session tokens.",
                            integrityDelta = 8,
                            scoreDelta = 35,
                            feedback = "Excellent triage. Cutting outbound traffic and killing tokens halts attacker control while saving evidence.",
                            isOptimal = true
                        ),
                        DefenseOption(
                            id = "b",
                            title = "Reboot appliance immediately",
                            detail = "Restart the unit to terminate active processes.",
                            integrityDelta = -12,
                            scoreDelta = 10,
                            feedback = "Rebooting clears volatile forensics and leaves the underlying flaw open for re-entry.",
                            isOptimal = false
                        ),
                        DefenseOption(
                            id = "c",
                            title = "Wait until morning to investigate",
                            detail = "Leave the device running normally and check logs at 9 AM.",
                            integrityDelta = -26,
                            scoreDelta = -10,
                            feedback = "Delaying response during an active intrusion allows rapid credential theft and pivoting.",
                            isOptimal = false
                        )
                    )
                ),
                IncidentPhase(
                    phaseNumber = 2,
                    title = "Service Identity Risk",
                    alertTime = "02:30 UTC",
                    telemetryLog = "identity alert: svc-vpn-sync logged in from internal subnet\nunusual authentication burst on directory server",
                    situation = "A shared service identity shows unexpected internal login attempts.",
                    options = listOf(
                        DefenseOption(
                            id = "a",
                            title = "Disable service account and rotate secrets",
                            detail = "Suspend the identity, rotate privileged keys, and review directory login history.",
                            integrityDelta = 8,
                            scoreDelta = 35,
                            feedback = "Great call. Stopping compromised identities prevents deeper lateral movement across your fleet.",
                            isOptimal = true
                        ),
                        DefenseOption(
                            id = "b",
                            title = "Rename one alert rule",
                            detail = "Suppress noisy authentication warnings during triage.",
                            integrityDelta = -22,
                            scoreDelta = -5,
                            feedback = "Suppressing alerts blinds your security team while unauthorized access continues.",
                            isOptimal = false
                        ),
                        DefenseOption(
                            id = "c",
                            title = "Update only one workstation password",
                            detail = "Reset a local user account and leave the service identity active.",
                            integrityDelta = -15,
                            scoreDelta = 6,
                            feedback = "Too narrow. The compromised service account remains usable across servers.",
                            isOptimal = false
                        )
                    )
                ),
                IncidentPhase(
                    phaseNumber = 3,
                    title = "Recovery and Patching",
                    alertTime = "03:08 UTC",
                    telemetryLog = "scanner: vendor patch available\ninventory: 2 standby gateways still on older version",
                    situation = "Standby gateways still carry the unpatched flaw. How do you finalize recovery?",
                    options = listOf(
                        DefenseOption(
                            id = "a",
                            title = "Patch every node and lock admin portal",
                            detail = "Update primary and standby devices, restrict management access, and verify integrity.",
                            integrityDelta = 10,
                            scoreDelta = 30,
                            feedback = "Complete containment. Patching every entry point closes the door on repeat attacks.",
                            isOptimal = true
                        ),
                        DefenseOption(
                            id = "b",
                            title = "Patch only the primary unit",
                            detail = "Schedule standby maintenance for next month.",
                            integrityDelta = -16,
                            scoreDelta = 5,
                            feedback = "Unpatched standby appliances often remain reachable and invite a second breach.",
                            isOptimal = false
                        ),
                        DefenseOption(
                            id = "c",
                            title = "Skip patching and add one IP block",
                            detail = "Rely solely on blocking the original remote address.",
                            integrityDelta = -20,
                            scoreDelta = 0,
                            feedback = "Attackers easily change IP addresses. Fixing the software defect is essential.",
                            isOptimal = false
                        )
                    )
                )
            )
        ),
        AttackScenario(
            id = "ransomware-drill",
            title = "Ransomware Containment Drill",
            category = "Endpoint Response",
            severity = Severity.CRITICAL,
            estimatedMinutes = 3,
            summary = "Endpoint telemetry flags rapid file renames on a finance laptop scanning internal file shares.",
            phases = listOf(
                IncidentPhase(
                    phaseNumber = 1,
                    title = "Rapid File Changes",
                    alertTime = "18:40 UTC",
                    telemetryLog = "edr fin-laptop-08: mass rename spike detected\nnetwork: scanning internal file share port 445",
                    situation = "One endpoint is rapidly modifying files and probing shared folders.",
                    options = listOf(
                        DefenseOption(
                            id = "a",
                            title = "Isolate endpoint and pause SMB sharing",
                            detail = "Quarantine the laptop via EDR and restrict internal lateral sharing temporarily.",
                            integrityDelta = 10,
                            scoreDelta = 35,
                            feedback = "Fast isolation protects shared servers and limits blast radius to a single host.",
                            isOptimal = true
                        ),
                        DefenseOption(
                            id = "b",
                            title = "Send a chat message asking the user",
                            detail = "Wait for confirmation before blocking the device.",
                            integrityDelta = -26,
                            scoreDelta = -5,
                            feedback = "Automated encryption spreads much faster than manual email or chat replies.",
                            isOptimal = false
                        ),
                        DefenseOption(
                            id = "c",
                            title = "Run a slow full-disk scan online",
                            detail = "Keep network connectivity active while scanning.",
                            integrityDelta = -18,
                            scoreDelta = 6,
                            feedback = "Leaving the host connected lets threats pivot to shared drives during the scan.",
                            isOptimal = false
                        )
                    )
                ),
                IncidentPhase(
                    phaseNumber = 2,
                    title = "Backup Vault Alert",
                    alertTime = "18:52 UTC",
                    telemetryLog = "backup-console: unexpected admin sign-in attempt\npolicy: immutable snapshot lock check triggered",
                    situation = "Suspicious admin activity targets your backup management console.",
                    options = listOf(
                        DefenseOption(
                            id = "a",
                            title = "Verify immutable locks and enforce MFA",
                            detail = "Revoke console sessions, isolate admin access, and confirm clean offline snapshots.",
                            integrityDelta = 8,
                            scoreDelta = 35,
                            feedback = "Protecting clean backups preserves full recovery power without bowing to extortion.",
                            isOptimal = true
                        ),
                        DefenseOption(
                            id = "b",
                            title = "Pause audit logging to speed up UI",
                            detail = "Disable backup event logging temporarily.",
                            integrityDelta = -24,
                            scoreDelta = -10,
                            feedback = "Disabling logs removes visibility right when you need accurate evidence.",
                            isOptimal = false
                        ),
                        DefenseOption(
                            id = "c",
                            title = "Change display label of the vault",
                            detail = "Rename the backup cluster without rotating access tokens.",
                            integrityDelta = -14,
                            scoreDelta = 4,
                            feedback = "Cosmetic renames do not revoke stolen sessions or keys.",
                            isOptimal = false
                        )
                    )
                ),
                IncidentPhase(
                    phaseNumber = 3,
                    title = "Clean Restoration",
                    alertTime = "20:10 UTC",
                    telemetryLog = "recovery: verified clean snapshot from 16:00 UTC\naudit: entry vector traced to unsafe document macro",
                    situation = "How should you bring affected machines safely back online?",
                    options = listOf(
                        DefenseOption(
                            id = "a",
                            title = "Wipe, patch macro policy, and restore clean",
                            detail = "Reimage the endpoint, disable risky macros, rotate keys, and monitor closely.",
                            integrityDelta = 10,
                            scoreDelta = 30,
                            feedback = "Textbook recovery. Clean rebuilds erase hidden persistence and prevent recurrence.",
                            isOptimal = true
                        ),
                        DefenseOption(
                            id = "b",
                            title = "Copy files back over the existing OS",
                            detail = "Skip reimaging to save setup time.",
                            integrityDelta = -16,
                            scoreDelta = 6,
                            feedback = "Hidden startup entries or backdoors can re-trigger later on an infected OS.",
                            isOptimal = false
                        ),
                        DefenseOption(
                            id = "c",
                            title = "Download an unknown decryption tool",
                            detail = "Try a random utility posted on an anonymous forum.",
                            integrityDelta = -24,
                            scoreDelta = -10,
                            feedback = "Unverified utilities often carry secondary malware or permanently damage files.",
                            isOptimal = false
                        )
                    )
                )
            )
        ),
        AttackScenario(
            id = "cloud-key-leak",
            title = "Cloud API Key Exposure",
            category = "Cloud Security",
            severity = Severity.HIGH,
            estimatedMinutes = 2,
            summary = "Traffic monitors show unusually high downloads from a staging storage bucket using an over-privileged key.",
            phases = listOf(
                IncidentPhase(
                    phaseNumber = 1,
                    title = "Unexpected Download Spike",
                    alertTime = "14:07 UTC",
                    telemetryLog = "storage-audit: 84 GB read from staging-export bucket\napi-key: static token with wildcard read permission",
                    situation = "An automated script is rapidly downloading objects from staging storage.",
                    options = listOf(
                        DefenseOption(
                            id = "a",
                            title = "Revoke API key and save access logs",
                            detail = "Disable the exposed credential immediately, block public access, and export logs.",
                            integrityDelta = 8,
                            scoreDelta = 35,
                            feedback = "Sharp execution. Revoking the credential stops data egress while preserving the trail.",
                            isOptimal = true
                        ),
                        DefenseOption(
                            id = "b",
                            title = "Delete the storage bucket right away",
                            detail = "Remove everything including audit history.",
                            integrityDelta = -15,
                            scoreDelta = 8,
                            feedback = "Destroying the bucket prevents accurate breach scoping and risks operational loss.",
                            isOptimal = false
                        ),
                        DefenseOption(
                            id = "c",
                            title = "Throttle download speed only",
                            detail = "Keep the leaked key active at a lower rate.",
                            integrityDelta = -20,
                            scoreDelta = 0,
                            feedback = "Throttling still allows continuous unauthorized access to sensitive records.",
                            isOptimal = false
                        )
                    )
                ),
                IncidentPhase(
                    phaseNumber = 2,
                    title = "Sensitive Records Found",
                    alertTime = "14:25 UTC",
                    telemetryLog = "dlp-scan: exported archive contains user contact fields\niam-check: token had full wildcard bucket access",
                    situation = "Staging exports accidentally held real customer contact records.",
                    options = listOf(
                        DefenseOption(
                            id = "a",
                            title = "Notify privacy team and apply least privilege",
                            detail = "Document exact accessed files and replace wildcard roles with scoped policies.",
                            integrityDelta = 8,
                            scoreDelta = 35,
                            feedback = "Responsible incident handling supports compliance and reduces future blast radius.",
                            isOptimal = true
                        ),
                        DefenseOption(
                            id = "b",
                            title = "Skip escalation because it was staging",
                            detail = "Treat the leak as internal-only and close the ticket.",
                            integrityDelta = -24,
                            scoreDelta = -10,
                            feedback = "Real personal records carry disclosure obligations regardless of environment label.",
                            isOptimal = false
                        ),
                        DefenseOption(
                            id = "c",
                            title = "Rename the exported archive file",
                            detail = "Keep wildcard permissions unchanged.",
                            integrityDelta = -14,
                            scoreDelta = 4,
                            feedback = "Renaming does not secure future uploads or protect previously downloaded data.",
                            isOptimal = false
                        )
                    )
                ),
                IncidentPhase(
                    phaseNumber = 3,
                    title = "Preventing Repeat Leaks",
                    alertTime = "15:12 UTC",
                    telemetryLog = "posture-audit: 4 static API keys older than 12 months\nalerts: no automated egress threshold active",
                    situation = "Choose the strongest long-term safeguard for staging environments.",
                    options = listOf(
                        DefenseOption(
                            id = "a",
                            title = "Use synthetic test data and short-lived tokens",
                            detail = "Remove real user data from staging, automate rotation, and add egress alerts.",
                            integrityDelta = 10,
                            scoreDelta = 30,
                            feedback = "Modern defense in depth. Even future misconfigurations will expose zero real user records.",
                            isOptimal = true
                        ),
                        DefenseOption(
                            id = "b",
                            title = "Review bucket logs manually once a week",
                            detail = "Leave real records and static keys in place.",
                            integrityDelta = -18,
                            scoreDelta = 5,
                            feedback = "Automated leaks finish in minutes — weekly manual review catches them far too late.",
                            isOptimal = false
                        ),
                        DefenseOption(
                            id = "c",
                            title = "Disable cloud logging to lower cost",
                            detail = "Turn off object read telemetry.",
                            integrityDelta = -25,
                            scoreDelta = -10,
                            feedback = "Without telemetry, teams cannot detect or investigate unauthorized access.",
                            isOptimal = false
                        )
                    )
                )
            )
        )
    )
}
