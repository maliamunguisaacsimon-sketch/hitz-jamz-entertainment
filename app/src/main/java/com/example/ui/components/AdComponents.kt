package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AdPlacement
import com.example.data.model.Advertisement
import com.example.ui.theme.AmberAd
import com.example.ui.theme.BorderGoldSubtle
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.GoldWash
import com.example.ui.theme.MoltenGold
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite

@Composable
fun AdBannerSlot(
    ad: Advertisement,
    onImpression: (String) -> Unit,
    onClick: (Advertisement) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    LaunchedEffect(ad.id) {
        onImpression(ad.id)
    }

    val isAdSense = ad.resolvedPlacement() == AdPlacement.ADSENSE_UNIT
    val isSponsored = ad.resolvedPlacement() == AdPlacement.SPONSORED_PROMO

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("ad_slot_${ad.id}")
            .clickable {
                onClick(ad)
                openSafeExternalUrl(context, ad.targetUrl)
            },
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSponsored) GoldWash else ElevatedCard
        ),
        border = BorderStroke(1.dp, if (isSponsored) MoltenGold else BorderGoldSubtle)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            if (isSponsored) GoldWash else CharcoalSurface,
                            ElevatedCard
                        )
                    )
                )
                .padding(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ArtworkImage(
                    coverUrl = ad.imageUrl.ifBlank { "preset:hero_banner" },
                    contentDescription = ad.title,
                    modifier = Modifier.size(60.dp),
                    cornerRadius = 10.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            color = if (isAdSense) AmberAd.copy(alpha = 0.2f) else MoltenGold.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = when (ad.resolvedPlacement()) {
                                    AdPlacement.ADSENSE_UNIT -> "GOOGLE ADSENSE"
                                    AdPlacement.SPONSORED_PROMO -> "SPONSORED PROMO"
                                    AdPlacement.BANNER_TOP -> "FEATURED BANNER"
                                    AdPlacement.LISTING_NATIVE -> "SPONSORED AD"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isAdSense) AmberAd else MoltenGold,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        if (isSponsored) {
                            Icon(
                                imageVector = Icons.Filled.Verified,
                                contentDescription = "Verified Promo",
                                tint = MoltenGold,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                    Text(
                        text = ad.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = PureWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    if (ad.subtitle.isNotBlank()) {
                        Text(
                            text = ad.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSilver,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (isAdSense && ad.adUnitCode.isNotBlank()) {
                        Text(
                            text = "Unit: ${ad.adUnitCode}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedSilver.copy(alpha = 0.7f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.width(4.dp))
                FilledTonalButton(
                    onClick = {
                        onClick(ad)
                        openSafeExternalUrl(context, ad.targetUrl)
                    },
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MoltenGold,
                        contentColor = ObsidianBlack
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(
                        imageVector = if (isSponsored) Icons.Filled.Campaign else Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = ad.ctaLabel.ifBlank { "Open" },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

fun openSafeExternalUrl(context: android.content.Context, rawUrl: String) {
    val clean = rawUrl.trim()
    if (!clean.startsWith("https://") && !clean.startsWith("http://")) return
    try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(clean))
        context.startActivity(intent)
    } catch (_: Exception) {
    }
}
