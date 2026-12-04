package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.ui.theme.BorderGoldSubtle
import com.example.ui.theme.BrightGold
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.MoltenGold
import com.example.ui.theme.ObsidianBlack
import java.io.File

@Composable
fun ArtworkImage(
    coverUrl: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 12.dp
) {
    val shape = RoundedCornerShape(cornerRadius)
    val presetDrawable = when (coverUrl.trim()) {
        "preset:hero_banner" -> R.drawable.img_hero_banner
        "preset:dj_mixtape" -> R.drawable.img_cover_dj_mixtape
        "preset:gospel_soul" -> R.drawable.img_cover_gospel_soul
        "preset:afro_gold", "" -> R.drawable.img_cover_afro_gold
        else -> null
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(CharcoalSurface)
            .border(1.dp, BorderGoldSubtle, shape),
        contentAlignment = Alignment.Center
    ) {
        if (presetDrawable != null) {
            Image(
                painter = painterResource(id = presetDrawable),
                contentDescription = contentDescription,
                modifier = Modifier.matchParentSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            val modelData: Any = if (coverUrl.startsWith("/")) File(coverUrl) else coverUrl
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(modelData)
                    .crossfade(true)
                    .build(),
                contentDescription = contentDescription,
                placeholder = painterResource(id = R.drawable.img_cover_afro_gold),
                error = painterResource(id = R.drawable.img_cover_afro_gold),
                modifier = Modifier.matchParentSize(),
                contentScale = ContentScale.Crop
            )
        }
    }
}

@Composable
fun HitzJamzBrandLogo(
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(if (compact) 36.dp else 44.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(listOf(MoltenGold, BrightGold))
                )
                .border(1.5.dp, MaterialTheme.colorScheme.secondary, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.GraphicEq,
                contentDescription = "HITZ JAMZ ENTERTAINMENT Logo",
                tint = ObsidianBlack,
                modifier = Modifier.size(if (compact) 22.dp else 26.dp)
            )
        }
        Column {
            Text(
                text = "HITZ JAMZ",
                style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.secondary,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = "ENTERTAINMENT",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
