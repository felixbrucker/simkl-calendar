package com.felixbrucker.simklcalendar.data.database.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.Instant
import java.time.Instant.now

@Entity(tableName = "user_token")
data class UserToken(
    @PrimaryKey val id: Int = 1, // Single-row lock for active user
    val accessToken: String,
    val username: String,
    val refreshToken: String = "",
    val accessTokenExpiresAt: Instant = Instant.EPOCH,
    val refreshTokenExpiresAt: Instant = Instant.EPOCH,
) {
    val isAccessTokenExpired: Boolean get() = now().minusSeconds(60).isAfter(accessTokenExpiresAt)
    val isRefreshTokenExpired: Boolean get() = now().minusSeconds(60).isAfter(refreshTokenExpiresAt)
}
