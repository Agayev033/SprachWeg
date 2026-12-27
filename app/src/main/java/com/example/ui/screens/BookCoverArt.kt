package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest

private fun cefrAccentColors(level: String): Pair<Color, Color> = when (level.uppercase()) {
    "A0" -> Color(0xFF0E7490) to Color(0xFF155E75)
    "A1" -> Color(0xFF047857) to Color(0xFF065F46)
    "A2" -> Color(0xFF0369A1) to Color(0xFF075985)
    "B1" -> Color(0xFF1D4ED8) to Color(0xFF1E3A8A)
    "B2" -> Color(0xFFB45309) to Color(0xFF92400E)
    "C1" -> Color(0xFFBE123C) to Color(0xFF881337)
    "C2" -> Color(0xFF6D28D9) to Color(0xFF4C1D95)
    else -> Color(0xFF334155) to Color(0xFF1E293B)
}

@Composable
fun BookCoverWithLevelBadge(
    title: String,
    author: String,
    cefrLevel: String,
    levelSource: String,
    coverUrl: String,
    modifier: Modifier = Modifier,
) {
    val (accentTop, accentBottom) = remember(cefrLevel) { cefrAccentColors(cefrLevel) }
    var imageFailed by remember(coverUrl) { mutableStateOf(false) }
    val showRemoteCover = coverUrl.isNotBlank() && !imageFailed
    val shape = RoundedCornerShape(10.dp)

    Box(
        modifier = modifier
            .width(76.dp)
            .height(110.dp)
            .clip(shape)
            .border(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f), shape)
            .background(Brush.verticalGradient(listOf(accentTop, accentBottom))),
    ) {
        // Fallback styled editorial jacket (always drawn underneath while image loads or if offline)
        Row(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .fillMaxHeight()
                    .background(Color.Black.copy(alpha = 0.25f)),
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(horizontal = 7.dp, vertical = 9.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Spacer(Modifier.height(14.dp))
                Text(
                    text = com.example.core.tr(title),
                    color = Color.White,
                    fontSize = 10.sp,
                    lineHeight = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = author.substringAfterLast(",").trim().ifBlank { author },
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = 8.sp,
                    lineHeight = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // Real Project Gutenberg book cover artwork when available
        if (showRemoteCover) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(coverUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = "$title cover",
                contentScale = ContentScale.Crop,
                onError = { imageFailed = true },
                modifier = Modifier.fillMaxSize(),
            )
            // Subtle top-left scrim so the CEFR badge pops cleanly over bright/white covers
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Black.copy(alpha = 0.42f),
                            0.38f to Color.Transparent,
                        )
                    ),
            )
        }

        // Prominent CEFR language level badge in front of the book cover
        Surface(
            shape = RoundedCornerShape(bottomEnd = 8.dp, topStart = 9.dp),
            color = accentTop,
            tonalElevation = 0.dp,
            shadowElevation = 2.dp,
            modifier = Modifier
                .align(Alignment.TopStart)
                .border(
                    width = 0.75.dp,
                    color = Color.White.copy(alpha = 0.75f),
                    shape = RoundedCornerShape(bottomEnd = 8.dp, topStart = 9.dp),
                )
                .testTag("book_cover_cefr_badge_$cefrLevel"),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = cefrLevel.uppercase(),
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.3.sp,
                )
                if (levelSource == "estimated") {
                    Text(
                        text = "~",
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}
