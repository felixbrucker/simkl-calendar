package com.felixbrucker.simklcalendar.data.database.entities

import androidx.room.DatabaseView
import com.felixbrucker.simklcalendar.data.model.MediaType

@DatabaseView(
    viewName = "discover_candidates",
    value = """
        SELECT DISTINCT candidateId AS simklId, candidateMediaType AS mediaType
        FROM (
            SELECT r.relatedSimklId AS candidateId, r.mediaType AS candidateMediaType
            FROM related_media_items r
            WHERE r.simklId IN (SELECT simklId FROM watchlist_items)

            UNION

            SELECT s.similarSimklId AS candidateId, s.mediaType AS candidateMediaType
            FROM similar_media_items s
            WHERE s.simklId IN (SELECT simklId FROM watchlist_items)

            UNION

            SELECT rec.recommendedSimklId AS candidateId, rec.mediaType AS candidateMediaType
            FROM recommended_media_items rec
            WHERE rec.simklId IN (SELECT simklId FROM watchlist_items)
        )
        WHERE candidateId NOT IN (SELECT simklId FROM watchlist_items)
    """
)
data class DiscoverCandidate(
    val simklId: Int,
    val mediaType: MediaType
)
