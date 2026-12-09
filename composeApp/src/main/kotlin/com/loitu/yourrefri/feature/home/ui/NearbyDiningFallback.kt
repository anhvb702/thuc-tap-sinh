package com.loitu.yourrefri.feature.home.ui

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import com.loitu.yourrefri.ui.components.areSystemAnimatorsEnabled
import com.loitu.yourrefri.ui.theme.AnimatedDialogSurface
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import com.loitu.yourrefri.core.network.HttpRateLimitedException
import com.loitu.yourrefri.feature.home.domain.model.MAX_RECOMMENDED_PLACES
import com.loitu.yourrefri.feature.home.domain.model.RecommendedPlace
import com.loitu.yourrefri.feature.home.domain.model.formatDistanceVi
import com.loitu.yourrefri.feature.home.domain.model.placePinGeoUri
import com.loitu.yourrefri.feature.home.domain.model.placePinWebFallbackUri
import com.loitu.yourrefri.feature.pantry.ui.VoiceSession
import com.loitu.yourrefri.feature.pantry.ui.isVoiceInputAvailable
import com.loitu.yourrefri.feature.pantry.ui.startVoiceSession
import com.loitu.yourrefri.ui.theme.AppIcons
import com.loitu.yourrefri.ui.theme.AppTheme
import kotlinx.coroutines.launch

internal const val DEFAULT_NEARBY_DINING_QUERY = "quán cơm gia đình ngon gần đây"
internal const val NEARBY_DINING_SUBTITLE = "Tìm quán ăn ngon gần nhà để cả nhà vẫn có bữa ấm áp nhé."
internal const val NEARBY_DINING_CTA = "Tìm quán gần nhà"
internal const val SMART_DINING_CTA = "Gợi ý quán gần đây"
internal const val SMART_DINING_LOADING = "Đang tìm quán gần đây..."
internal const val SMART_DINING_EMPTY = "Chưa tìm thấy quán gần đây"
internal const val SMART_DINING_ERROR = "Không kết nối được, thử mở Google Maps"
internal const val SMART_DINING_RATE_LIMITED = "Bạn tìm hơi nhanh, thử lại sau 1 phút nhé"
internal const val SMART_DINING_OPEN_MAPS = "Mở Maps"
internal const val SMART_DINING_FALLBACK_MAPS = "Mở Google Maps"
internal const val DINING_CRAVING_PLACEHOLDER = "Muốn ăn gì? (gõ hoặc bấm micro)"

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

internal fun openNearbyDiningMaps(context: Context, query: String = DEFAULT_NEARBY_DINING_QUERY): Boolean =
    openMaps(context, nearbyDiningGeoUri(query), nearbyDiningWebFallbackUri(query))

internal fun openPlacePinOnMaps(context: Context, place: RecommendedPlace): Boolean =
    openMaps(context, placePinGeoUri(place), placePinWebFallbackUri(place))

private fun openMaps(context: Context, geoUri: String, webUri: String): Boolean =
    startMapsActivity(context, geoUri) || startMapsActivity(context, webUri)

private const val GOOGLE_MAPS_PACKAGE = "com.google.android.apps.maps"

private fun startMapsActivity(context: Context, uri: String): Boolean {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(uri)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    if (uri.startsWith("geo:")) {
        val pinned = Intent(intent).setPackage(GOOGLE_MAPS_PACKAGE)
        try {
            context.startActivity(pinned)
            return true
        } catch (_: ActivityNotFoundException) {
            // Không có Google Maps: dùng intent chung bên dưới.
        }
    }
    return try {
        context.startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    }
}

/** Nhãn lọc quán ăn; chọn nhiều nhãn cùng lúc, thứ tự ghép theo thứ tự khai báo. */
enum class DiningFilterTag(val labelVi: String, val queryToken: String) {
    FAMILY_RICE("Cơm gia đình", "cơm gia đình"),
    NOODLES("Phở / Bún", "phở bún"),
    HOTPOT_BBQ("Lẩu / Nướng", "lẩu nướng"),
    VEGETARIAN("Đồ chay", "đồ chay"),
    BUDGET("Bình dân", "bình dân"),
    KID_FRIENDLY("Cho trẻ em", "có chỗ cho trẻ em"),
    LIGHT_OIL("Ít dầu mỡ", "ít dầu mỡ"),
    LATE_NIGHT("Mở muộn", "mở muộn"),
}

internal fun composeNearbyDiningQuery(selected: Set<DiningFilterTag>): String {
    if (selected.isEmpty()) return DEFAULT_NEARBY_DINING_QUERY
    val tokens = DiningFilterTag.entries.filter { it in selected }.joinToString(" ") { it.queryToken }
    return "quán $tokens gần đây"
}

internal fun normalizeDiningArea(raw: String): String = raw.trim().take(40)

internal fun composeNearbyDiningQuery(selected: Set<DiningFilterTag>, area: String): String {
    val cleanArea = normalizeDiningArea(area)
    if (cleanArea.isEmpty()) return composeNearbyDiningQuery(selected)
    if (selected.isEmpty()) return "quán cơm gia đình ngon tại $cleanArea"
    val tokens = DiningFilterTag.entries.filter { it in selected }.joinToString(" ") { it.queryToken }
    return "quán $tokens tại $cleanArea"
}

internal fun normalizeDiningCraving(raw: String): String = raw.trim().take(40)

/** Danh sách lọc gửi Worker: nhu cầu tự do lên đầu (nếu có), rồi tới các chip; tối đa 8 mục. */
internal fun buildDiningWorkerFilters(selected: Set<DiningFilterTag>, craving: String): List<String> {
    val cleanCraving = normalizeDiningCraving(craving)
    val tokens = DiningFilterTag.entries.filter { it in selected }.map { it.queryToken }
    return (listOfNotNull(cleanCraving.ifEmpty { null }) + tokens).take(8)
}

internal fun composeNearbyDiningQuery(selected: Set<DiningFilterTag>, area: String, craving: String): String {
    val cleanCraving = normalizeDiningCraving(craving)
    if (cleanCraving.isEmpty()) return composeNearbyDiningQuery(selected, area)
    val cleanArea = normalizeDiningArea(area)
    val combined = (listOf(cleanCraving) + DiningFilterTag.entries.filter { it in selected }.map { it.queryToken })
        .joinToString(" ")
    return if (cleanArea.isEmpty()) "quán $combined gần đây" else "quán $combined tại $cleanArea"
}

internal fun diningSearchCtaLabel(area: String): String {
    val clean = normalizeDiningArea(area)
    return if (clean.isEmpty()) NEARBY_DINING_CTA else "Tìm quán tại $clean"
}

internal fun serializeDiningTags(tags: Set<DiningFilterTag>): String =
    DiningFilterTag.entries.filter { it in tags }.joinToString(",") { it.name }

internal fun initialDiningTags(saved: Set<DiningFilterTag>, isVegetarianDiet: Boolean): Set<DiningFilterTag> =
    if (isVegetarianDiet) saved + DiningFilterTag.VEGETARIAN else saved

/** Đọc lại bộ chip đã lưu; bỏ qua tên lạ hoặc chuỗi rỗng. */
internal fun parseDiningTags(raw: String?): Set<DiningFilterTag> {
    if (raw.isNullOrBlank()) return emptySet()
    val names = raw.split(",").map { it.trim() }.toSet()
    return DiningFilterTag.entries.filter { it.name in names }.toSet()
}

/** Lối vào "Ăn ngoài" dạng thẻ gợi ý khi tủ trống hoặc chưa nấu được món nào. */
internal fun shouldShowNearbyDiningEntry(pantryHaveCount: Int, cookableRecipeCount: Int): Boolean =
    pantryHaveCount == 0 || cookableRecipeCount == 0

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun NearbyDiningFilterDialog(
    initialSelected: Set<DiningFilterTag>,
    onSearch: (String) -> Unit,
    onDismiss: () -> Unit,
    onSelectedChange: (Set<DiningFilterTag>) -> Unit = {},
    initialArea: String = "",
    onAreaChange: (String) -> Unit = {},
    onFetchRecommendations: (suspend (Set<DiningFilterTag>) -> Result<List<RecommendedPlace>>)? = null,
    onOpenPlacePin: (RecommendedPlace) -> Unit = {},
    locationHint: String? = null,
    onFetchRecommendationsWithCraving: (suspend (Set<DiningFilterTag>, String) -> Result<List<RecommendedPlace>>)? = null,
) {
    val colors = AppTheme.colors
    val context = LocalContext.current
    val animEnabled = areSystemAnimatorsEnabled()
    var selected by remember { mutableStateOf(initialSelected) }
    var area by remember { mutableStateOf(initialArea) }
    var craving by remember { mutableStateOf("") }
    var listeningCraving by remember { mutableStateOf(false) }
    var cravingVoice by remember { mutableStateOf<VoiceSession?>(null) }
    DisposableEffect(Unit) {
        onDispose {
            cravingVoice?.destroy()
            cravingVoice = null
        }
    }
    val scope = rememberCoroutineScope()
    val isNearby = area.isBlank()
    val canFetchNearby = isNearby && (onFetchRecommendationsWithCraving != null || onFetchRecommendations != null)
    var loading by remember { mutableStateOf(false) }
    var outcome by remember(selected, isNearby) { mutableStateOf<Result<List<RecommendedPlace>>?>(null) }
    val micAvailable = isVoiceInputAvailable(context)

    fun startCravingVoice() {
        cravingVoice?.destroy()
        listeningCraving = true
        cravingVoice = startVoiceSession(
            context,
            onPartial = { if (it.isNotBlank()) craving = it.take(40) },
            onResult = {
                if (it.isNotBlank()) craving = it.take(40)
                listeningCraving = false
            },
            onFailure = { listeningCraving = false },
        )
        if (cravingVoice == null) listeningCraving = false
    }

    val micPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startCravingVoice()
    }
    val micIcon: @Composable () -> Unit = {
        IconButton(
            onClick = {
                when {
                    listeningCraving -> cravingVoice?.stop()
                    ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                        PackageManager.PERMISSION_GRANTED -> startCravingVoice()
                    else -> micPermission.launch(Manifest.permission.RECORD_AUDIO)
                }
            },
            modifier = Modifier.size(48.dp),
        ) {
            Icon(
                AppIcons.Mic,
                contentDescription = if (listeningCraving) "Dừng nghe" else "Nói nhu cầu ăn ngoài",
                tint = if (listeningCraving) colors.cta else colors.accentText,
            )
        }
    }
    Dialog(onDismissRequest = onDismiss) {
        AnimatedDialogSurface(animEnabled) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = colors.surface,
            shadowElevation = 10.dp,
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth().background(colors.primarySoft).padding(start = 20.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "Hôm nay ăn ngoài?",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.text,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                        Icon(AppIcons.Close, contentDescription = "Đóng", tint = colors.text)
                    }
                }
                Column(
                    modifier = Modifier
                        .imePadding()
                        .verticalScroll(rememberScrollState())
                        .animateContentSize(
                            animationSpec = if (animEnabled) spring(dampingRatio = 0.85f, stiffness = 380f) else snap(),
                        )
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        DiningFilterTag.entries.forEach { tag ->
                            val on = tag in selected
                            val chipFill by animateColorAsState(
                                if (on) colors.primarySoft else colors.surface,
                                animationSpec = if (animEnabled) tween(200) else snap(),
                                label = "diningChipFill",
                            )
                            val chipBorder by animateColorAsState(
                                if (on) colors.primary else colors.line,
                                animationSpec = if (animEnabled) tween(200) else snap(),
                                label = "diningChipBorder",
                            )
                            Surface(
                                onClick = {
                                    selected = if (on) selected - tag else selected + tag
                                    onSelectedChange(selected)
                                },
                                shape = RoundedCornerShape(50),
                                color = chipFill,
                                border = BorderStroke(if (on) 1.5.dp else 1.dp, chipBorder),
                                modifier = Modifier.heightIn(min = 48.dp).semantics {
                                    this.selected = on
                                    role = Role.Checkbox
                                },
                            ) {
                                Box(Modifier.padding(horizontal = 14.dp, vertical = 6.dp), contentAlignment = Alignment.Center) {
                                    Text(
                                        text = if (on) "✓ ${tag.labelVi}" else tag.labelVi,
                                        color = if (on) colors.accentText else colors.text,
                                        fontWeight = if (on) FontWeight.Bold else FontWeight.Normal,
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 2,
                                        softWrap = true,
                                    )
                                }
                            }
                        }
                    }
                    OutlinedTextField(
                        value = craving,
                        onValueChange = { craving = it.take(40) },
                        singleLine = true,
                        placeholder = { Text(DINING_CRAVING_PLACEHOLDER, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        trailingIcon = if (micAvailable) micIcon else null,
                    )
                    OutlinedTextField(
                        value = area,
                        onValueChange = {
                            area = it.take(40)
                            onAreaChange(area)
                        },
                        singleLine = true,
                        placeholder = { Text("Khu vực") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                    )
                    Button(
                        onClick = {
                            if (!canFetchNearby) {
                                onSearch(composeNearbyDiningQuery(selected, area, craving))
                            } else if (!loading) {
                                val tags = selected
                                val text = craving
                                loading = true
                                outcome = null
                                scope.launch {
                                    try {
                                        outcome = onFetchRecommendationsWithCraving?.invoke(tags, text)
                                            ?: onFetchRecommendations?.invoke(tags)
                                    } finally {
                                        loading = false
                                    }
                                }
                            }
                        },
                        enabled = !canFetchNearby || !loading,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary),
                    ) {
                        Text(
                            when {
                                !canFetchNearby -> diningSearchCtaLabel(area)
                                loading -> SMART_DINING_LOADING
                                else -> SMART_DINING_CTA
                            },
                        )
                    }
                    if (canFetchNearby) outcome?.let { result ->
                        val places = result.getOrNull()?.take(MAX_RECOMMENDED_PLACES)
                        locationHint?.let { hint ->
                            Text(
                                hint,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        when {
                            result.isFailure -> Text(
                                if (result.exceptionOrNull() is HttpRateLimitedException) {
                                    SMART_DINING_RATE_LIMITED
                                } else {
                                    SMART_DINING_ERROR
                                },
                                color = colors.text,
                            )
                            places.isNullOrEmpty() -> Text(SMART_DINING_EMPTY, color = colors.text)
                            else -> places.forEach { place ->
                                RecommendedPlaceCard(place = place, onOpenMaps = { onOpenPlacePin(place) })
                            }
                        }
                        OutlinedButton(
                            onClick = { onSearch(composeNearbyDiningQuery(selected, area, craving)) },
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Text(SMART_DINING_FALLBACK_MAPS)
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun RecommendedPlaceCard(place: RecommendedPlace, onOpenMaps: () -> Unit) {
    val colors = AppTheme.colors
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, colors.line),
        color = colors.surface,
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                place.name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = colors.text,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (place.tag.isNotBlank()) {
                Text(
                    place.tag,
                    modifier = Modifier.background(colors.primarySoft, CircleShape)
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.accentText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                buildString {
                    append(formatDistanceVi(place.distanceM))
                    if (place.address.isNotBlank()) append(" · ${place.address}")
                },
                style = MaterialTheme.typography.bodySmall,
                color = colors.muted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            OutlinedButton(onClick = onOpenMaps, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(SMART_DINING_OPEN_MAPS)
            }
        }
    }
}

/** Lối vào duy nhất "Đi ăn ngoài" ngay dưới thẻ gợi ý món trên Trang chủ. */
@Composable
internal fun NearbyDiningEntryRow(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().heightIn(min = 48.dp),
        shape = RoundedCornerShape(16.dp),
        color = colors.primarySoft.copy(alpha = 0.6f),
        border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.25f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier.size(28.dp).background(colors.primary, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(AppIcons.Utensils, contentDescription = null, tint = colors.onPrimary, modifier = Modifier.size(16.dp))
            }
            Text(
                "Đi ăn ngoài",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.text,
                modifier = Modifier.weight(1f),
            )
            Icon(AppIcons.Chevron, contentDescription = null, tint = colors.muted, modifier = Modifier.size(20.dp))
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
        onClick = onFindNearby,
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
