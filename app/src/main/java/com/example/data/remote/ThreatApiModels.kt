package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

// --- CISA Known Exploited Vulnerabilities (KEV) DTOs ---

@JsonClass(generateAdapter = true)
data class CisaKevCatalogDto(
    val title: String? = null,
    val catalogVersion: String? = null,
    val dateReleased: String? = null,
    val count: Int? = null,
    val vulnerabilities: List<CisaKevEntryDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class CisaKevEntryDto(
    @Json(name = "cveID") val cveId: String,
    val vendorProject: String? = null,
    val product: String? = null,
    val vulnerabilityName: String? = null,
    val dateAdded: String? = null,
    val shortDescription: String? = null,
    val requiredAction: String? = null,
    val dueDate: String? = null,
    val knownRansomwareCampaignUse: String? = null,
    val notes: String? = null,
    val cwes: List<String>? = null
)

// --- NVD API 2.0 DTOs ---

@JsonClass(generateAdapter = true)
data class NvdResponseDto(
    val totalResults: Int? = null,
    val vulnerabilities: List<NvdVulnerabilityWrapperDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class NvdVulnerabilityWrapperDto(
    val cve: NvdCveDto
)

@JsonClass(generateAdapter = true)
data class NvdCveDto(
    val id: String,
    val published: String? = null,
    val lastModified: String? = null,
    val vulnStatus: String? = null,
    val descriptions: List<NvdLangStringDto> = emptyList(),
    val metrics: NvdMetricsDto? = null,
    val weaknesses: List<NvdWeaknessDto> = emptyList(),
    val references: List<NvdReferenceDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class NvdLangStringDto(
    val lang: String,
    val value: String
)

@JsonClass(generateAdapter = true)
data class NvdMetricsDto(
    val cvssMetricV40: List<NvdCvssMetricDto>? = null,
    val cvssMetricV31: List<NvdCvssMetricDto>? = null,
    val cvssMetricV30: List<NvdCvssMetricDto>? = null,
    val cvssMetricV2: List<NvdCvssMetricDto>? = null
)

@JsonClass(generateAdapter = true)
data class NvdCvssMetricDto(
    val source: String? = null,
    val type: String? = null,
    val cvssData: NvdCvssDataDto? = null,
    val baseSeverity: String? = null
)

@JsonClass(generateAdapter = true)
data class NvdCvssDataDto(
    val version: String? = null,
    val vectorString: String? = null,
    val baseScore: Double? = null,
    val baseSeverity: String? = null
)

@JsonClass(generateAdapter = true)
data class NvdWeaknessDto(
    val description: List<NvdLangStringDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class NvdReferenceDto(
    val url: String
)
