package com.felixbrucker.simklcalendar.data.database.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import com.felixbrucker.simklcalendar.data.model.MediaType

sealed interface RelationType {
    val key: String
    val displayName: String

    data object Prequel : RelationType {
        override val key: String = "prequel"
        override val displayName: String = "Prequel"
    }
    data object Sequel : RelationType {
        override val key: String = "sequel"
        override val displayName: String = "Sequel"
    }
    data object Summary : RelationType {
        override val key: String = "summary"
        override val displayName: String = "Summary"
    }
    data object SideStory : RelationType {
        override val key: String = "side story"
        override val displayName: String = "Side Story"
    }
    data object AlternativeSetting : RelationType {
        override val key: String = "alternative setting"
        override val displayName: String = "Alternative Setting"
    }
    data object SameSetting : RelationType {
        override val key: String = "same setting"
        override val displayName: String = "Same Setting"
    }
    data object Other : RelationType {
        override val key: String = "other"
        override val displayName: String = "Other"
    }
    data class Season(val number: Int) : RelationType {
        override val key: String = "season $number"
        override val displayName: String = "Season $number"
    }
    data object Parent : RelationType {
        override val key: String = "parent"
        override val displayName: String = "Parent"
    }
    data object Unknown : RelationType {
        override val key: String = "unknown"
        override val displayName: String = "Unknown"
    }

    companion object {
        fun fromKey(key: String?): RelationType {
            if (key.isNullOrBlank()) return Unknown
            val trimmed = key.trim().lowercase()

            if (trimmed.startsWith("season")) {
                val numStr = trimmed.substringAfter("season").trim()
                val num = numStr.toIntOrNull() ?: 1
                return Season(num)
            }

            return when (trimmed) {
                Prequel.key -> Prequel
                Sequel.key -> Sequel
                Summary.key -> Summary
                SideStory.key -> SideStory
                AlternativeSetting.key -> AlternativeSetting
                SameSetting.key -> SameSetting
                Other.key -> Other
                Parent.key -> Parent
                else -> Unknown
            }
        }
    }
}

@Entity(
    tableName = "related_media_items",
    primaryKeys = ["simklId", "relatedSimklId"],
    foreignKeys = [
        ForeignKey(
            entity = MediaItem::class,
            parentColumns = ["simklId"],
            childColumns = ["simklId"],
            onDelete = ForeignKey.CASCADE,
            onUpdate = ForeignKey.CASCADE,
        )
    ],
    indices = [
        Index(value = ["simklId"]),
        Index(value = ["relatedSimklId"])
    ]
)
data class RelatedMediaItem(
    val simklId: Int,
    val relatedSimklId: Int,
    val mediaType: MediaType,
    val title: String,
    val titleRomaji: String? = null,
    val year: Int? = null,
    val poster: String? = null,
    val relationType: RelationType = RelationType.Unknown,
    val isDirect: Boolean? = null
)
