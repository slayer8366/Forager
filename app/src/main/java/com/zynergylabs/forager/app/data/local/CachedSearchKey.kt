package com.zynergylabs.forager.app.data.local

import com.zynergylabs.forager.app.domain.model.Region
import com.zynergylabs.forager.app.domain.model.TaxonFilter

// Split out of CachedSearchEntity.kt when that moved to :shared (dispatch 2026-12-03-04): it needs :app's domain types.
/**
 * The lookup key for a search, and the single source of truth for what "the same search" means.
 * Built by both the read and the write path so they cannot drift apart.
 *
 * The filter part discriminates on [TaxonFilter]'s two shapes exhaustively via `when`, so adding a
 * third one is a compile error here rather than a silent key collision between two different
 * searches.
 */
internal fun cachedSearchKey(region: Region, month: Int, filter: TaxonFilter): String {
    val filterPart = when (filter) {
        is TaxonFilter.IconicCategory -> "iconic:${filter.iconicTaxonName}:without=${filter.excludedTaxonId}"
        is TaxonFilter.SpecificTaxon -> "taxon:${filter.taxonId}"
    }
    return "${region.lat}|${region.lng}|${region.radiusKm}|$month|$filterPart"
}
