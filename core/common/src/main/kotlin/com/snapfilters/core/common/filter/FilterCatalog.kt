package com.snapfilters.core.common.filter

/**
 * Filter item specification published in core-common per PRD v3.0 Chapter 5 & 14.
 * Defines metadata, brand colors, and real-time 4x5 ColorMatrix for live preview and editor grading.
 */
data class FilterItem(
    val id: String,
    val name: String,
    val category: String,
    val description: String,
    val primaryColor: Long,
    val secondaryColor: Long,
    val colorMatrix: FloatArray
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as FilterItem
        return id == other.id
    }

    override fun hashCode(): Int = id.hashCode()
}

object FilterCatalog {

    val IDENTITY_MATRIX = floatArrayOf(
        1f, 0f, 0f, 0f, 0f,
        0f, 1f, 0f, 0f, 0f,
        0f, 0f, 1f, 0f, 0f,
        0f, 0f, 0f, 1f, 0f
    )

    // Meridian: Teal & Orange Hollywood cinema tone curve
    private val MERIDIAN_MATRIX = floatArrayOf(
        1.15f, 0.05f, -0.05f, 0f, 10f,
        0.00f, 1.05f, 0.05f, 0f, 0f,
        -0.10f, 0.10f, 1.20f, 0f, -10f,
        0f, 0f, 0f, 1f, 0f
    )

    // Halide: High contrast, deep shadows, gold highlights
    private val HALIDE_MATRIX = floatArrayOf(
        1.25f, 0.05f, 0.00f, 0f, -12f,
        0.05f, 1.15f, 0.00f, 0f, -12f,
        -0.05f, 0.00f, 0.95f, 0f, -15f,
        0f, 0f, 0f, 1f, 0f
    )

    // Nocturne: Midnight blue & neon shadows
    private val NOCTURNE_MATRIX = floatArrayOf(
        0.75f, 0.10f, 0.05f, 0f, -15f,
        0.05f, 0.85f, 0.15f, 0f, -5f,
        0.10f, 0.15f, 1.35f, 0f, 15f,
        0f, 0f, 0f, 1f, 0f
    )

    // Tungsten: Warm incandescent 3200K interior glow
    private val TUNGSTEN_MATRIX = floatArrayOf(
        1.25f, 0.10f, 0.00f, 0f, 18f,
        0.05f, 1.10f, 0.00f, 0f, 8f,
        -0.10f, 0.00f, 0.80f, 0f, -20f,
        0f, 0f, 0f, 1f, 0f
    )

    // Portra 400: Kodak pastel highlights & warm gentle skin tones
    private val PORTRA_400_MATRIX = floatArrayOf(
        1.08f, 0.04f, 0.00f, 0f, 8f,
        0.02f, 1.04f, 0.02f, 0f, 4f,
        0.00f, 0.02f, 0.96f, 0f, -6f,
        0f, 0f, 0f, 1f, 0f
    )

    // Ektar 100: Vivid saturated primaries for landscape
    private val EKTAR_MATRIX = floatArrayOf(
        1.30f, -0.10f, -0.10f, 0f, 0f,
        -0.10f, 1.25f, -0.10f, 0f, 0f,
        -0.10f, -0.10f, 1.30f, 0f, 0f,
        0f, 0f, 0f, 1f, 0f
    )

    // Tri-X 400: High-contrast silver monochrome
    private val TRI_X_MATRIX = floatArrayOf(
        0.35f, 0.65f, 0.15f, 0f, -10f,
        0.35f, 0.65f, 0.15f, 0f, -10f,
        0.35f, 0.65f, 0.15f, 0f, -10f,
        0f, 0f, 0f, 1f, 0f
    )

    // CineStill: Warm halation highlights, emerald-cyan shadows
    private val CINE_STILL_MATRIX = floatArrayOf(
        1.20f, 0.00f, 0.00f, 0f, 15f,
        0.00f, 1.10f, 0.08f, 0f, 5f,
        0.05f, 0.10f, 1.15f, 0f, -8f,
        0f, 0f, 0f, 1f, 0f
    )

    // Skin True: Minimal hue shift, protected natural complexion
    private val SKIN_TRUE_MATRIX = floatArrayOf(
        1.02f, 0.02f, 0.00f, 0f, 4f,
        0.01f, 1.01f, 0.01f, 0f, 2f,
        0.00f, 0.01f, 0.99f, 0f, 0f,
        0f, 0f, 0f, 1f, 0f
    )

    // Daylight: Neutral 5600K daylight balance
    private val DAYLIGHT_MATRIX = floatArrayOf(
        1.02f, 0.00f, 0.00f, 0f, 2f,
        0.00f, 1.02f, 0.00f, 0f, 2f,
        0.00f, 0.00f, 1.04f, 0f, 4f,
        0f, 0f, 0f, 1f, 0f
    )

    // Overcast: Diffused cool silver light
    private val OVERCAST_MATRIX = floatArrayOf(
        0.95f, 0.05f, 0.05f, 0f, 5f,
        0.05f, 0.98f, 0.05f, 0f, 5f,
        0.05f, 0.05f, 1.08f, 0f, 10f,
        0f, 0f, 0f, 1f, 0f
    )

    // Portrait Soft: Diffused glamour, smoothed transitions
    private val PORTRAIT_SOFT_MATRIX = floatArrayOf(
        1.05f, 0.03f, 0.02f, 0f, 10f,
        0.02f, 1.03f, 0.02f, 0f, 8f,
        0.01f, 0.02f, 1.02f, 0f, 6f,
        0f, 0f, 0f, 1f, 0f
    )

    val ALL_FILTERS: List<FilterItem> = listOf(
        FilterItem("original", "Original", "Standard", "Raw sensor input with zero grading", 0xFFFFFFFF, 0xFF8E8E93, IDENTITY_MATRIX),
        FilterItem("meridian", "Meridian", "Cinematic", "Teal shadows, warm gold highlights", 0xFF008080, 0xFFFFA500, MERIDIAN_MATRIX),
        FilterItem("halide", "Halide", "Cinematic", "High contrast, deep shadows, gold highlights", 0xFF1C1C1E, 0xFFFFD700, HALIDE_MATRIX),
        FilterItem("nocturne", "Nocturne", "Cinematic", "Midnight blues, cinematic neon desaturation", 0xFF191970, 0xFF00CED1, NOCTURNE_MATRIX),
        FilterItem("tungsten", "Tungsten", "Cinematic", "Warm 3200K indoor incandescent, cobalt shadows", 0xFFFF8C00, 0xFF4682B4, TUNGSTEN_MATRIX),
        FilterItem("portra_400", "Portra 400", "Film", "Soft pastel tones, warm skin tones", 0xFFF7E7CE, 0xFFFF7F50, PORTRA_400_MATRIX),
        FilterItem("ektar", "Ektar 100", "Film", "Ultra vibrant saturated landscape color", 0xFFDC143C, 0xFF2E8B57, EKTAR_MATRIX),
        FilterItem("tri_x", "Tri-X 400", "Film", "High contrast monochrome, rich silver grain", 0xFF1C1C1C, 0xFFF5F5F7, TRI_X_MATRIX),
        FilterItem("cine_still", "CineStill", "Film", "Warm highlight halation, emerald shadows", 0xFF00FA9A, 0xFFFF4500, CINE_STILL_MATRIX),
        FilterItem("skin_true", "Skin True", "Natural", "Minimal hue shift, protected natural skin tones", 0xFFFFE4C4, 0xFFD2B48C, SKIN_TRUE_MATRIX),
        FilterItem("daylight", "Daylight", "Natural", "Clean 5600K balanced daylight", 0xFFFFFACD, 0xFF87CEEB, DAYLIGHT_MATRIX),
        FilterItem("overcast", "Overcast", "Natural", "Cool diffused light, lifted midtones", 0xFFB0C4DE, 0xFF708090, OVERCAST_MATRIX),
        FilterItem("portrait_soft", "Portrait Soft", "Natural", "Soft portrait contrast, dreamy glow", 0xFFFFC0CB, 0xFFE6E6FA, PORTRAIT_SOFT_MATRIX)
    )

    fun getFilter(id: String): FilterItem = ALL_FILTERS.find { it.id == id } ?: ALL_FILTERS.first()

    fun filtersByCategory(category: String): List<FilterItem> =
        ALL_FILTERS.filter { it.category.equals(category, ignoreCase = true) }

    /**
     * Linearly blends between the neutral 4x5 identity matrix (0f) and the filter's target ColorMatrix (1f).
     */
    fun interpolatedColorMatrix(filterId: String, intensity: Float): FloatArray {
        val t = intensity.coerceIn(0f, 1f)
        if (t == 0f || filterId == "original") return IDENTITY_MATRIX.copyOf()
        val target = getFilter(filterId).colorMatrix
        if (t == 1f) return target.copyOf()
        return FloatArray(20) { i ->
            IDENTITY_MATRIX[i] + t * (target[i] - IDENTITY_MATRIX[i])
        }
    }
}
