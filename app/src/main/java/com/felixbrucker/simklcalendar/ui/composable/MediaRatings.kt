package com.felixbrucker.simklcalendar.ui.composable

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.felixbrucker.simklcalendar.R
import java.util.Locale

@Composable
fun MediaRatingsRow(
    simklRating: Double?,
    imdbRating: Double?,
    malRating: Double?,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 14.sp,
    fontWeight: FontWeight = FontWeight.Bold,
    color: Color = Color.White,
    logoHeight: Dp = RATING_LOGO_HEIGHT,
    itemSpacing: Dp = 10.dp,
    labelSpacing: Dp = 4.dp,
) {
    val ratings = listOfNotNull(
        simklRating?.takeIf { it > 0.0 }?.let { RatingValue(RatingSource.SIMKL, it) },
        imdbRating?.takeIf { it > 0.0 }?.let { RatingValue(RatingSource.IMDB, it) },
        malRating?.takeIf { it > 0.0 }?.let { RatingValue(RatingSource.MAL, it) }
    )
    if (ratings.isNotEmpty()) {
        Row(
            modifier = modifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(itemSpacing)
        ) {
            for (rating in ratings) {
                RatingLabel(
                    source = rating.source,
                    rating = rating.value,
                    fontSize = fontSize,
                    fontWeight = fontWeight,
                    color = color,
                    logoHeight = logoHeight,
                    labelSpacing = labelSpacing,
                )
            }
        }
    }
}

@Composable
private fun RatingLabel(
    source: RatingSource,
    rating: Double,
    fontSize: TextUnit,
    fontWeight: FontWeight,
    color: Color,
    logoHeight: Dp,
    labelSpacing: Dp,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(labelSpacing)
    ) {
        RatingSourceMark(source = source, logoHeight = logoHeight)
        Text(
            text = String.format(Locale.US, "%.1f", rating),
            fontSize = fontSize,
            fontWeight = fontWeight,
            color = color
        )
    }
}

@Composable
private fun RatingSourceMark(source: RatingSource, logoHeight: Dp) {
    when (source) {
        RatingSource.SIMKL -> Image(
            painter = painterResource(R.drawable.simkl_logo_vector),
            contentDescription = "Simkl rating",
            contentScale = ContentScale.Fit,
            modifier = Modifier.height(logoHeight)
        )
        RatingSource.IMDB -> Image(
            painter = painterResource(R.drawable.imdb_logo),
            contentDescription = "IMDb rating",
            contentScale = ContentScale.Fit,
            modifier = Modifier.height(logoHeight)
        )
        RatingSource.MAL -> Image(
            painter = painterResource(R.drawable.myanimelist_logo),
            contentDescription = "MyAnimeList rating",
            contentScale = ContentScale.Fit,
            modifier = Modifier.height(logoHeight)
        )
    }
}

private val RATING_LOGO_HEIGHT = 11.dp

private data class RatingValue(val source: RatingSource, val value: Double)

private enum class RatingSource {
    SIMKL,
    IMDB,
    MAL
}
