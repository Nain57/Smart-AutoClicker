/*
 * Copyright (C) 2026 Kevin Buzeau
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */
package com.buzbuz.smartautoclicker.core.common.overlays.compose.prototype

import android.content.res.Configuration
import android.graphics.Point
import android.os.Build
import android.view.MotionEvent
import android.view.WindowManager

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.round
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState

import com.buzbuz.smartautoclicker.core.common.overlays.compose.R
import com.buzbuz.smartautoclicker.core.common.overlays.compose.backstack.MenuDestination
import com.buzbuz.smartautoclicker.core.common.overlays.compose.window.menu.LocalOverlayMenuWindow
import com.buzbuz.smartautoclicker.core.common.overlays.compose.window.menu.ScreenOverlay
import com.buzbuz.smartautoclicker.core.ui.R as UiR

import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

import kotlin.math.abs

/** Prototype of the ItemBriefMenu, to evaluate a menu covering the screen with an overlay. */
data object PrototypeBriefMenuDestination : MenuDestination

/**
 * The state shared by the menu and the screen overlay is declared here, in the menu composition: the screen overlay
 * content is disposed each time the menu is hidden, and would lose it.
 */
@Composable
fun PrototypeBriefMenu(
    onCloseClicked: () -> Unit,
    onItemClicked: (index: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val items = rememberSaveable(saver = BriefItemsSaver) { mutableStateListOf(*DUMMY_ITEMS) }
    val listState = rememberLazyListState()
    var isOverlayVisible by rememberSaveable { mutableStateOf(true) }
    var isRecording by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    // A gesture recorded in the previous orientation is meaningless
    val orientation = LocalConfiguration.current.orientation
    LaunchedEffect(orientation) { isRecording = false }

    fun addItem(name: String) {
        items.add(name)
        scope.launch { listState.scrollToItem(items.lastIndex) }
    }

    Column(
        modifier = modifier
            .clip(MENU_SHAPE)
            .background(colorResource(UiR.color.overlayMenuBackground))
            .padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        MenuButton(
            iconRes = UiR.drawable.ic_back,
            contentDescription = stringResource(R.string.content_desc_close_brief),
            modifier = Modifier.clickable(onClick = onCloseClicked),
        )
        MenuButton(
            iconRes = UiR.drawable.ic_add,
            contentDescription = stringResource(UiR.string.content_desc_add_button),
            modifier = Modifier.clickable { addItem("Item ${items.size + 1}") },
        )
        MenuButton(
            iconRes = if (isRecording) UiR.drawable.ic_recording else UiR.drawable.ic_gesture_record,
            contentDescription = stringResource(R.string.content_desc_record_gesture),
            modifier = Modifier.clickable {
                isRecording = !isRecording
                if (isRecording) isOverlayVisible = true
            },
        )
        MenuButton(
            iconRes = if (isOverlayVisible) UiR.drawable.ic_visible_on else UiR.drawable.ic_visible_off,
            contentDescription = stringResource(R.string.content_desc_toggle_screen_overlay),
            modifier = Modifier.clickable {
                isOverlayVisible = !isOverlayVisible
                if (!isOverlayVisible) isRecording = false
            },
        )
        MenuButton(
            iconRes = UiR.drawable.ic_move,
            contentDescription = stringResource(UiR.string.content_desc_move_menu),
            modifier = Modifier.moveMenuWindowOnDrag(LocalOverlayMenuWindow.current),
        )
    }

    ScreenOverlay(visible = isOverlayVisible) {
        BriefScreenOverlay(
            items = items,
            listState = listState,
            isRecording = isRecording,
            onItemClicked = onItemClicked,
            onMoveItem = { from, to ->
                items.add(to, items.removeAt(from))
                scope.launch { listState.animateScrollToItem(to) }
            },
            onDeleteItem = { index -> items.removeAt(index) },
            onGestureRecorded = { gesture ->
                isRecording = false
                addItem(gesture.toItemName())
            },
        )
    }
}

@Composable
private fun BriefScreenOverlay(
    items: List<String>,
    listState: LazyListState,
    isRecording: Boolean,
    onItemClicked: (index: Int) -> Unit,
    onMoveItem: (from: Int, to: Int) -> Unit,
    onDeleteItem: (index: Int) -> Unit,
    onGestureRecorded: (RecordedGesture) -> Unit,
) {
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val focusedIndex by remember(listState) { derivedStateOf { listState.centeredItemIndex() } }

    var showPanelRequest by remember { mutableIntStateOf(0) }
    var isPanelVisible by remember { mutableStateOf(false) }
    LaunchedEffect(showPanelRequest, isRecording) {
        // While recording, the panel would block the touches on the recorder
        isPanelVisible = !isRecording
        if (isRecording) return@LaunchedEffect

        delay(PANEL_AUTO_HIDE_DELAY_MS)
        isPanelVisible = false
    }
    LaunchedEffect(focusedIndex) { showPanelRequest++ }
    // Provided by the menu composition: the lifecycle of the menu entry, not the one of the overlay window
    LifecycleResumeEffect(Unit) {
        showPanelRequest++
        onPauseOrDispose { }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) { detectTapGestures { showPanelRequest++ } },
    ) {
        ScreenOverlayDebugInfo(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing),
        )

        AnimatedVisibility(
            visible = isPanelVisible,
            modifier = Modifier
                .align(if (isLandscape) Alignment.CenterStart else Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing),
            enter = if (isLandscape) slideInHorizontally(tween(PANEL_ANIMATION_DURATION_MS)) { -it }
                else slideInVertically(tween(PANEL_ANIMATION_DURATION_MS)) { it },
            exit = if (isLandscape) slideOutHorizontally(tween(PANEL_ANIMATION_DURATION_MS)) { -it }
                else slideOutVertically(tween(PANEL_ANIMATION_DURATION_MS)) { it },
        ) {
            BriefPanel(
                items = items,
                listState = listState,
                focusedIndex = focusedIndex,
                isLandscape = isLandscape,
                onItemClicked = onItemClicked,
                onMoveItem = onMoveItem,
                onDeleteItem = onDeleteItem,
            )
        }

        if (isRecording) GestureRecorder(onGestureRecorded = onGestureRecorded)
    }
}

@Composable
private fun BriefPanel(
    items: List<String>,
    listState: LazyListState,
    focusedIndex: Int,
    isLandscape: Boolean,
    onItemClicked: (index: Int) -> Unit,
    onMoveItem: (from: Int, to: Int) -> Unit,
    onDeleteItem: (index: Int) -> Unit,
) {
    val panelModifier = Modifier
        .clip(PANEL_SHAPE)
        .background(colorResource(UiR.color.overlayMenuBackground))
        // Touches on the panel must not reach the screen overlay below
        .pointerInput(Unit) { detectTapGestures { } }
    val buttons: @Composable () -> Unit = {
        BriefButtons(
            itemCount = items.size,
            focusedIndex = focusedIndex,
            isLandscape = isLandscape,
            onMoveItem = onMoveItem,
            onDeleteItem = onDeleteItem,
        )
    }

    if (isLandscape) {
        Row(modifier = panelModifier.fillMaxHeight(), verticalAlignment = Alignment.CenterVertically) {
            BriefList(items, listState, focusedIndex, isVertical = true, onItemClicked, Modifier.fillMaxHeight())
            Column(horizontalAlignment = Alignment.CenterHorizontally) { buttons() }
        }
    } else {
        Column(modifier = panelModifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.CenterVertically) { buttons() }
            BriefList(items, listState, focusedIndex, isVertical = false, onItemClicked, Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun BriefButtons(
    itemCount: Int,
    focusedIndex: Int,
    isLandscape: Boolean,
    onMoveItem: (from: Int, to: Int) -> Unit,
    onDeleteItem: (index: Int) -> Unit,
) {
    val hasItems = itemCount > 0

    PanelButton(
        iconRes = if (isLandscape) UiR.drawable.ic_move_up else UiR.drawable.ic_move_left,
        contentDescription = stringResource(R.string.content_desc_move_item_previous),
        enabled = hasItems && focusedIndex > 0,
        onClick = { onMoveItem(focusedIndex, focusedIndex - 1) },
    )
    BasicText(
        text = if (hasItems) "${focusedIndex + 1}/$itemCount" else "0/0",
        style = TextStyle(color = colorResource(UiR.color.textTitle), fontSize = 16.sp),
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
    )
    PanelButton(
        iconRes = if (isLandscape) UiR.drawable.ic_move_down else UiR.drawable.ic_move_right,
        contentDescription = stringResource(R.string.content_desc_move_item_next),
        enabled = hasItems && focusedIndex < itemCount - 1,
        onClick = { onMoveItem(focusedIndex, focusedIndex + 1) },
    )
    PanelButton(
        iconRes = UiR.drawable.ic_delete,
        contentDescription = stringResource(R.string.content_desc_delete_item),
        enabled = hasItems,
        onClick = { onDeleteItem(focusedIndex) },
    )
}

/** Snaps the focused item at the center: the content padding allows the first and last items to be centered. */
@Composable
private fun BriefList(
    items: List<String>,
    listState: LazyListState,
    focusedIndex: Int,
    isVertical: Boolean,
    onItemClicked: (index: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (items.isEmpty()) {
        BasicText(
            text = stringResource(R.string.brief_no_items),
            style = TextStyle(color = colorResource(UiR.color.textTitle), textAlign = TextAlign.Center),
            modifier = modifier.padding(24.dp),
        )
        return
    }

    BoxWithConstraints(modifier = modifier) {
        val flingBehavior = rememberSnapFlingBehavior(listState)
        val listContent: LazyListScope.() -> Unit = {
            itemsIndexed(items) { index, item ->
                BriefItem(
                    name = item,
                    isFocused = index == focusedIndex,
                    onClick = { onItemClicked(index) },
                )
            }
        }

        if (isVertical) {
            LazyColumn(
                state = listState,
                flingBehavior = flingBehavior,
                contentPadding = PaddingValues(vertical = ((maxHeight - BRIEF_ITEM_SIZE) / 2).coerceAtLeast(0.dp)),
                horizontalAlignment = Alignment.CenterHorizontally,
                content = listContent,
            )
        } else {
            LazyRow(
                state = listState,
                flingBehavior = flingBehavior,
                contentPadding = PaddingValues(horizontal = ((maxWidth - BRIEF_ITEM_SIZE) / 2).coerceAtLeast(0.dp)),
                verticalAlignment = Alignment.CenterVertically,
                content = listContent,
            )
        }
    }
}

@Composable
private fun BriefItem(name: String, isFocused: Boolean, onClick: () -> Unit) {
    val color = colorResource(UiR.color.overlayViewPrimary)

    Box(
        modifier = Modifier
            .padding(8.dp)
            .size(BRIEF_ITEM_SIZE - 16.dp)
            .clip(ITEM_SHAPE)
            .border(if (isFocused) 3.dp else 1.dp, color, ITEM_SHAPE)
            .clickable(onClick = onClick)
            .padding(8.dp),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            text = name,
            style = TextStyle(color = colorResource(UiR.color.textTitle), textAlign = TextAlign.Center),
        )
    }
}

@Composable
private fun PanelButton(
    @DrawableRes iconRes: Int,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Image(
        painter = painterResource(iconRes),
        contentDescription = contentDescription,
        colorFilter = ColorFilter.tint(colorResource(UiR.color.overlayMenuButtons)),
        modifier = Modifier
            .size(MENU_BUTTON_SIZE)
            .alpha(if (enabled) 1f else DISABLED_ALPHA)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(12.dp),
    )
}

/**
 * Records a single stroke, on the whole screen. The MotionEvents are used, as for the View based recorder, to compare
 * their raw (screen) and local positions: the window must be at the origin of the screen.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun GestureRecorder(onGestureRecorded: (RecordedGesture) -> Unit) {
    val points = remember { mutableStateListOf<Offset>() }
    var startTimeMs by remember { mutableStateOf(0L) }
    val strokeColor = colorResource(UiR.color.overlayViewPrimary)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(RECORDER_BACKGROUND)
            .pointerInteropFilter { event ->
                val position = Offset(event.x, event.y)
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        points.clear()
                        points.add(position)
                        startTimeMs = event.eventTime
                    }
                    MotionEvent.ACTION_MOVE -> points.add(position)
                    MotionEvent.ACTION_UP -> {
                        points.add(position)
                        onGestureRecorded(
                            RecordedGesture(
                                pointCount = points.size,
                                durationMs = event.eventTime - startTimeMs,
                                windowOffset = Offset(event.rawX - event.x, event.rawY - event.y).round(),
                            )
                        )
                    }
                    MotionEvent.ACTION_CANCEL -> points.clear()
                }
                true
            }
            .drawBehind {
                if (points.size < 2) return@drawBehind
                val path = Path().apply {
                    moveTo(points.first().x, points.first().y)
                    points.drop(1).forEach { lineTo(it.x, it.y) }
                }
                drawPath(path, strokeColor, style = Stroke(width = 4.dp.toPx()))
            },
    ) {
        BasicText(
            text = stringResource(R.string.brief_record_instructions),
            style = TextStyle(color = colorResource(UiR.color.textTitle), fontSize = 18.sp),
            modifier = Modifier
                .align(Alignment.Center)
                .clip(ITEM_SHAPE)
                .background(colorResource(UiR.color.overlayMenuBackground))
                .padding(16.dp),
        )
    }
}

/** Shows what is to verify: the window covers the whole display, and the entry lifecycle is given to the overlay. */
@Composable
private fun ScreenOverlayDebugInfo(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val displaySize = remember(configuration) {
        val windowManager = context.getSystemService(WindowManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            windowManager.maximumWindowMetrics.bounds.let { IntSize(it.width(), it.height()) }
        } else {
            @Suppress("DEPRECATION")
            Point().also(windowManager.defaultDisplay::getRealSize).let { IntSize(it.x, it.y) }
        }
    }
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    var overlayBounds by remember { mutableStateOf(IntOffset.Zero to IntSize.Zero) }

    // Placed fullscreen to measure the window, the text only is displayed below the insets
    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { overlayBounds = it.positionOnScreen().round() to it.size },
    )
    BasicText(
        text = "Overlay ${overlayBounds.second.width}x${overlayBounds.second.height} " +
                "at (${overlayBounds.first.x}, ${overlayBounds.first.y})\n" +
                "Display ${displaySize.width}x${displaySize.height}\n" +
                "Entry $lifecycleState",
        style = TextStyle(color = colorResource(UiR.color.textTitle), fontSize = 12.sp, textAlign = TextAlign.Center),
        modifier = modifier
            .padding(8.dp)
            .clip(ITEM_SHAPE)
            .background(colorResource(UiR.color.overlayMenuBackground))
            .padding(8.dp),
    )
}

private data class RecordedGesture(
    val pointCount: Int,
    val durationMs: Long,
    val windowOffset: IntOffset,
)

private fun RecordedGesture.toItemName(): String =
    "Gesture\n$pointCount points\n${durationMs}ms\noffset (${windowOffset.x}, ${windowOffset.y})"

private fun LazyListState.centeredItemIndex(): Int {
    val info = layoutInfo
    val center = (info.viewportStartOffset + info.viewportEndOffset) / 2
    return info.visibleItemsInfo.minByOrNull { abs(it.offset + it.size / 2 - center) }?.index ?: 0
}

private val BriefItemsSaver = listSaver<SnapshotStateList<String>, String>(
    save = { it.toList() },
    restore = { it.toMutableStateList() },
)

private fun List<String>.toMutableStateList(): SnapshotStateList<String> =
    mutableStateListOf<String>().also { it.addAll(this) }

private val DUMMY_ITEMS = Array(5) { index -> "Item ${index + 1}" }

private val BRIEF_ITEM_SIZE = 120.dp
private val PANEL_SHAPE = RoundedCornerShape(16.dp)
private val ITEM_SHAPE = RoundedCornerShape(10.dp)
private val RECORDER_BACKGROUND = Color.Black.copy(alpha = 0.2f)
private const val DISABLED_ALPHA = 0.4f

/** Same delay as the AutoHideAnimationController of the View based brief menus. */
private const val PANEL_AUTO_HIDE_DELAY_MS = 3_000L
private const val PANEL_ANIMATION_DURATION_MS = 300
