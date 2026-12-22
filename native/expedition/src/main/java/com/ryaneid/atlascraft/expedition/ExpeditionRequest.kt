package com.ryaneid.atlascraft.expedition

private val detailedFieldSite = Regex("^mountain-(peaks|ranges)-[a-z0-9-]+$")

/** Renderer entry validation is independent of the Android host. */
internal fun isDetailedFieldRequest(feature: String, site: String?): Boolean {
    if (site == null || site.length > 90 || !detailedFieldSite.matches(site)) return false
    return feature == "measured-grid" ||
        (feature == "summit-detail" && site.startsWith("mountain-peaks-"))
}
