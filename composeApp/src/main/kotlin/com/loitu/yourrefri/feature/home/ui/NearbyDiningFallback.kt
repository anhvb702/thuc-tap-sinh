package com.loitu.yourrefri.feature.home.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.loitu.yourrefri.ui.theme.AppTheme

internal const val DEFAULT_NEARBY_DINING_QUERY = "quán cơm gia đình ngon gần đây"
internal const val NEARBY_DINING_SUBTITLE = "Tìm quán ăn ngon gần nhà để cả nhà vẫn có bữa ấm áp nhé."
internal const val NEARBY_DINING_CTA = "Tìm quán gần nhà"

internal fun shouldShowNearbyDiningCard(
    pantryHaveCount: Int,
    cookableRecipeCount: Int,
    isWeekend: Boolean,
): Boolean = pantryHaveCount == 0 || (isWeekend && cookableRecipeCount == 0)

internal fun nearbyDiningTitle(pantryHaveCount: Int): String =
    if (pantryHaveCount == 0) "Tủ chưa kịp mua đồ?" else "Cuối tuần bận chưa kịp nấu?"

internal fun nearbyDiningGeoUri(query: String = DEFAULT_NEARBY_DINING_QUERY): String {
    val q = query.trim().ifEmpty { DEFAULT_NEARBY_DINING_QUERY }
    return "geo:0,0?q=" + java.net.URLEncoder.encode(q, "UTF-8")
}

internal fun nearbyDiningWebFallbackUri(query: String = DEFAULT_NEARBY_DINING_QUERY): String {
    val q = query.trim().ifEmpty { DEFAULT_NEARBY_DINING_QUERY }
    return "https://www.google.com/maps/search/?api=1&query=" + java.net.URLEncoder.encode(q, "UTF-8")
}

internal fun openNearbyDiningMaps(context: Context, query: String = DEFAULT_NEARBY_DINING_QUERY): Boolean {
    val geoIntent = Intent(Intent.ACTION_VIEW, Uri.parse(nearbyDiningGeoUri(query))).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return try {
        context.startActivity(geoIntent)
        true
    } catch (_: ActivityNotFoundException) {
        val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(nearbyDiningWebFallbackUri(query))).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(webIntent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }
}

@Composable
internal fun NearbyDiningFallbackCard(
    pantryHaveCount: Int,
    onFindNearby: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.line),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = nearbyDiningTitle(pantryHaveCount),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.text,
            )
            Text(
                text = NEARBY_DINING_SUBTITLE,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.muted,
            )
            OutlinedButton(
                onClick = onFindNearby,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, colors.line),
            ) {
                Text(NEARBY_DINING_CTA, color = colors.accentText)
            }
        }
    }
}
