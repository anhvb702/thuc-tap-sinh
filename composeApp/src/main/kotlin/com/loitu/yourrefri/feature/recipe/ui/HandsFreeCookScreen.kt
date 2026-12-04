package com.loitu.yourrefri.feature.recipe.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import com.loitu.yourrefri.feature.recipe.domain.model.Seasoning
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.loitu.yourrefri.feature.recipe.data.Recipe
import com.loitu.yourrefri.feature.recipe.logic.CookingQueueEntry
import com.loitu.yourrefri.feature.recipe.logic.CookingQueueReducer
import com.loitu.yourrefri.ui.components.RecipeThumb
import com.loitu.yourrefri.ui.components.areSystemAnimatorsEnabled
import com.loitu.yourrefri.ui.components.pressScale
import com.loitu.yourrefri.ui.theme.AppIcons
import com.loitu.yourrefri.ui.theme.AppTheme
import kotlinx.coroutines.launch

private val NavButtonHeight = 72.dp
private val NavButtonGap = 16.dp

/**
 * Chế độ nấu rảnh tay: mỗi lần một bước, chữ lớn, hai nút to, màn hình luôn sáng.
 * Không tự điều hướng: người gọi nối [onClose] (thoát ngay, không hộp thoại) và [onFinished].
 */
@Composable
fun HandsFreeCookScreen(
    recipe: Recipe,
    onClose: () -> Unit,
    onFinished: () -> Unit,
    freezerNames: List<String> = emptyList(),
    modifier: Modifier = Modifier,
    initialStepIndex: Int = 0,
    onStepChanged: (Int) -> Unit = {},
    queueEntries: List<CookingQueueEntry> = emptyList(),
    nowEpochMs: Long = 0L,
    onSelectQueueDish: (String) -> Unit = {},
    onAddAnotherDish: (() -> Unit)? = null,
    onTimerEndEpochChanged: (Long?) -> Unit = {},
) {
    val colors = AppTheme.colors
    val total = recipe.steps.size
    var savedIndex by rememberSaveable(recipe.id) { mutableIntStateOf(initialStepIndex) }
    val initialState = HandsFreeState.of(savedIndex, total)
    val onStep by rememberUpdatedState(onStepChanged)

    // Giữ màn hình sáng khi đang nấu, trả lại như cũ khi rời. Không cần quyền nào.
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onClose,
                modifier = Modifier.size(48.dp).semantics { contentDescription = HandsFreeCopy.CLOSE_DESCRIPTION },
            ) {
                Icon(AppIcons.Close, contentDescription = null, tint = colors.text, modifier = Modifier.size(24.dp))
            }
            Text(
                text = recipe.title,
                modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = colors.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (onAddAnotherDish != null) {
                OutlinedButton(
                    onClick = onAddAnotherDish,
                    modifier = Modifier.heightIn(min = 48.dp),
                    shape = RoundedCornerShape(999.dp),
                ) {
                    Text("+ Món", color = colors.text, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        val queueAnimEnabled = areSystemAnimatorsEnabled()
        AnimatedVisibility(
            visible = queueEntries.size > 1,
            enter = if (queueAnimEnabled) fadeIn() + expandVertically() else EnterTransition.None,
            exit = if (queueAnimEnabled) fadeOut() + shrinkVertically() else ExitTransition.None,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                queueEntries.forEach { entry ->
                    val done = CookingQueueReducer.isTimerDone(entry, nowEpochMs)
                    val remaining = CookingQueueReducer.remainingSeconds(entry, nowEpochMs)
                    val suffix = when {
                        done -> "Xong!"
                        remaining != null -> timerLabel(remaining)
                        else -> "B${entry.stepIndex + 1}/${entry.totalSteps}"
                    }
                    val isActive = entry.recipeId == recipe.id
                    Surface(
                        onClick = { onSelectQueueDish(entry.recipeId) },
                        modifier = Modifier.heightIn(min = 40.dp),
                        shape = RoundedCornerShape(999.dp),
                        color = if (isActive) colors.primarySoft else colors.surface,
                        border = BorderStroke(
                            1.dp,
                            when {
                                isActive -> colors.primary
                                done -> colors.cta
                                else -> colors.line
                            },
                        ),
                    ) {
                        Text(
                            text = "${entry.title.take(14)} · $suffix",
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.text,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        if (initialState.isEmpty) {
            EmptySteps(onBack = onClose, modifier = Modifier.weight(1f))
            return@Column
        }

        // Mỗi món có pager riêng: đổi món thì pager dựng lại từ bước đã lưu trong hàng đợi.
        val pagerState = key(recipe.id) { rememberPagerState(initialPage = initialState.stepIndex, pageCount = { total }) }
        val state = HandsFreeState.of(pagerState.currentPage, total)
        LaunchedEffect(recipe.id, pagerState.currentPage) {
            savedIndex = pagerState.currentPage
            onStep(pagerState.currentPage)
        }

        var customTimerSeconds by remember(recipe.id, pagerState.currentPage) { mutableStateOf<Int?>(null) }
        val animatorsEnabled = areSystemAnimatorsEnabled()
        val fontScale = LocalDensity.current.fontScale
        val coroutineScope = rememberCoroutineScope()
        fun goToPage(page: Int) {
            coroutineScope.launch {
                if (animatorsEnabled) pagerState.animateScrollToPage(page) else pagerState.scrollToPage(page)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            slideSegmentStates(state.stepIndex, total).forEach { segment ->
                val color = when (segment) {
                    SlideSegmentState.CURRENT -> colors.cta
                    SlideSegmentState.COMPLETED -> colors.primary
                    SlideSegmentState.UPCOMING -> colors.line
                }
                Box(Modifier.weight(1f).height(5.dp).background(color, RoundedCornerShape(999.dp)))
            }
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            pageSpacing = 12.dp,
        ) { page ->
            Surface(
                modifier = Modifier.fillMaxSize(),
                shape = RoundedCornerShape(28.dp),
                color = colors.surface,
                border = BorderStroke(1.dp, colors.line),
                shadowElevation = 2.dp,
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Surface(shape = RoundedCornerShape(999.dp), color = colors.primarySoft) {
                        Text(
                            text = slideStepPillLabel(page, total),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.accentText,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    if (page == 0 && freezerNames.isNotEmpty()) {
                        DefrostNoticeBanner(freezerNames = freezerNames, modifier = Modifier.fillMaxWidth())
                    }
                    if (page == total - 1) {
                        Text(
                            text = "Dọn ra mâm",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = colors.accentText,
                        )
                        RecipeThumb(
                            recipeId = recipe.id,
                            modifier = Modifier.fillMaxWidth(),
                            size = 160.dp,
                            shape = RoundedCornerShape(20.dp),
                        )
                    }
                    val stepText = recipe.steps[page]
                    // Hẹn giờ của món đang nấu nằm ở bước đã lưu trong hàng đợi; chỉ bước đó nhận lại đồng hồ.
                    val timerEntry = queueEntries.firstOrNull { it.recipeId == recipe.id }
                        ?.takeIf { it.timerEndEpochMs != null && it.stepIndex == page }
                    Text(
                        text = stepText,
                        style = MaterialTheme.typography.headlineMedium,
                        fontSize = 26.sp,
                        lineHeight = 36.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.text,
                        modifier = Modifier.semantics {
                            if (page == pagerState.currentPage) {
                                liveRegion = LiveRegionMode.Polite
                                contentDescription = state.announcement(stepText)
                            }
                        },
                    )
                    if (recipe.seasonings.isNotEmpty()) {
                        HorizontalDivider(color = colors.line)
                        SeasoningSummary(recipe.seasonings.take(4))
                    }
                    val timerSeconds = stepTimerSeconds(recipe, page)
                    val quickSeconds = customTimerSeconds.takeIf { page == pagerState.currentPage }
                    if (timerSeconds == null && quickSeconds != null) {
                        CookTimerCard(
                            totalSeconds = quickSeconds,
                            stepKey = page,
                            dialSize = slideTimerDialDp(fontScale).dp,
                            onTimerEndEpochChanged = onTimerEndEpochChanged,
                        )
                        TextButton(
                            onClick = { customTimerSeconds = null },
                            modifier = Modifier.heightIn(min = 44.dp),
                        ) {
                            Text("Đóng", color = colors.text, fontWeight = FontWeight.SemiBold)
                        }
                    } else if (timerSeconds == null) {
                        QuickTimerStrip(onPick = { customTimerSeconds = it })
                    }
                    if (timerSeconds != null) {
                        CookTimerCard(
                            totalSeconds = timerSeconds,
                            stepKey = page,
                            dialSize = slideTimerDialDp(fontScale).dp,
                            initialRemainingSeconds = timerEntry?.let { CookingQueueReducer.remainingSeconds(it, nowEpochMs) },
                            initialRunning = timerEntry?.let { !CookingQueueReducer.isTimerDone(it, nowEpochMs) } ?: false,
                            onTimerEndEpochChanged = onTimerEndEpochChanged,
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(NavButtonGap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Giữ chỗ nút "Quay lại" ở bước đầu để nút "Tiếp" không nhảy vị trí.
            if (state.isFirst) {
                Spacer(Modifier.weight(1f))
            } else {
                val backInteractionSource = remember { MutableInteractionSource() }
                Button(
                    onClick = { goToPage(state.previous().stepIndex) },
                    interactionSource = backInteractionSource,
                    modifier = Modifier.weight(1f).heightIn(min = NavButtonHeight).pressScale(backInteractionSource),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.surface, contentColor = colors.text),
                    border = BorderStroke(1.5.dp, colors.line),
                ) {
                    Text(HandsFreeCopy.BACK, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                }
            }
            val nextInteractionSource = remember { MutableInteractionSource() }
            Button(
                onClick = { if (state.isLast) onFinished() else goToPage(state.next().stepIndex) },
                interactionSource = nextInteractionSource,
                modifier = Modifier
                    .weight(if (state.isLast) 1.6f else 1f)
                    .heightIn(min = NavButtonHeight)
                    .pressScale(nextInteractionSource),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colors.cta, contentColor = colors.onCta),
            ) {
                Text(state.nextLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun QuickTimerStrip(onPick: (Int) -> Unit) {
    val colors = AppTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Hẹn giờ nhanh",
            style = MaterialTheme.typography.labelLarge,
            color = colors.accentText,
            fontWeight = FontWeight.SemiBold,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            listOf(3 to 180, 5 to 300, 10 to 600).forEach { (minutes, seconds) ->
                Surface(
                    onClick = { onPick(seconds) },
                    modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = colors.surfaceSoft,
                    border = BorderStroke(1.dp, colors.line),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "$minutes phút",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.text,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SeasoningSummary(seasonings: List<Seasoning>) {
    val colors = AppTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Gia vị món này",
            style = MaterialTheme.typography.labelLarge,
            color = colors.accentText,
            fontWeight = FontWeight.SemiBold,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            seasonings.forEach { s ->
                Surface(shape = RoundedCornerShape(999.dp), color = colors.surfaceSoft, border = BorderStroke(1.dp, colors.line)) {
                    Text(
                        text = "${s.name} · ${s.amountText}",
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.text,
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptySteps(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    Column(
        modifier = modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        Text(
            text = HandsFreeCopy.EMPTY_TITLE,
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
            color = colors.text,
        )
        Button(
            onClick = onBack,
            modifier = Modifier.fillMaxWidth().heightIn(min = NavButtonHeight),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = colors.surfaceSoft, contentColor = colors.text),
        ) {
            Text(HandsFreeCopy.EMPTY_BACK, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        }
    }
}
