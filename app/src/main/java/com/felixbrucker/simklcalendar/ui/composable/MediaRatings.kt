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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.felixbrucker.simklcalendar.R
import java.util.Locale

@Composable
fun MediaRatingsRow(
    simklRating: Double?,
    imdbRating: Double?,
    malRating: Double?,
    modifier: Modifier = Modifier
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
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            for (rating in ratings) {
                RatingLabel(source = rating.source, rating = rating.value)
            }
        }
    }
}

@Composable
private fun RatingLabel(source: RatingSource, rating: Double) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        RatingSourceMark(source)
        Text(
            text = String.format(Locale.US, "%.1f", rating),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
    }
}

@Composable
private fun RatingSourceMark(source: RatingSource) {
    when (source) {
        RatingSource.SIMKL -> Image(
            painter = painterResource(R.drawable.simkl_logo_vector),
            contentDescription = "Simkl rating",
            contentScale = ContentScale.Fit,
            modifier = Modifier.height(RATING_LOGO_HEIGHT)
        )
        RatingSource.IMDB -> Image(
            painter = painterResource(R.drawable.imdb_logo),
            contentDescription = "IMDb rating",
            contentScale = ContentScale.Fit,
            modifier = Modifier.height(RATING_LOGO_HEIGHT)
        )
        RatingSource.MAL -> Image(
            painter = painterResource(R.drawable.myanimelist_logo),
            contentDescription = "MyAnimeList rating",
            contentScale = ContentScale.Fit,
            modifier = Modifier.height(RATING_LOGO_HEIGHT)
        )
    }
}

// Matches the visible height of the original simkl_logo.png (516/800) at 16.dp
private val RATING_LOGO_HEIGHT = 10.32.dp

private data class RatingValue(val source: RatingSource, val value: Double)

private enum class RatingSource {
    SIMKL,
    IMDB,
    MAL
}
