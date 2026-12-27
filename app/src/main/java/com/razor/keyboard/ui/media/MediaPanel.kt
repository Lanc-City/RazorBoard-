package com.razor.keyboard.ui.media

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Gif
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.razor.keyboard.data.EmojiCategoryData
import com.razor.keyboard.data.EmojiDataSource
import com.razor.keyboard.data.KlipyMediaItem
import com.razor.keyboard.data.KlipyRepository
import com.razor.keyboard.ui.keyboard.DirectTypingInputBox
import com.razor.keyboard.ui.keyboard.InternalInputTarget
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val GBOARD_EMOJI_CATEGORIES: List<EmojiCategoryData> get() = EmojiDataSource.EMOJI_CATEGORIES

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MediaPanel(
    initialTab: Int = 0, // 0 = Emoji, 1 = GIF, 2 = Emoji Kitchen
    emojiSearchState: MutableState<String> = remember { mutableStateOf("") },
    gifSearchState: MutableState<String> = remember { mutableStateOf("") },
    activeInputTarget: InternalInputTarget = InternalInputTarget.NONE,
    gifSearchSubmitSignal: Int = 0,
    recentEmojis: List<String> = emptyList(),
    skinToneMap: Map<String, String> = emptyMap(),
    onActivateSearchTarget: (InternalInputTarget) -> Unit = {},
    onDeactivateSearchTarget: () -> Unit = {},
    onSelectSkinTone: (baseEmoji: String, variantEmoji: String) -> Unit = { _, _ -> },
    onEmojiSelected: (String) -> Unit,
    onEmojiKitchenSelected: (leftEmoji: String, rightEmoji: String, fallbackText: String, accentArgb: Long) -> Unit = { _, _, fallback, _ ->
        onEmojiSelected(fallback)
    },
    onGifSelected: (url: String, title: String) -> Unit,
    onBackToKeyboard: () -> Unit,
    onDeleteCharacter: () -> Unit = {},
    emojiSizeSp: Float = 24f,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }
    var selectedCategoryIndex by remember { mutableIntStateOf(1) } // Smileys by default

    var emojiSearchQuery by emojiSearchState
    var gifSearchQuery by gifSearchState

    // Skin tone floating selector state
    var skinToneTargetBase by remember { mutableStateOf<String?>(null) }
    var skinToneAnchorRootPos by remember { mutableStateOf(Offset.Zero) }
    var skinToneAnchorSize by remember { mutableStateOf(IntSize.Zero) }
    var panelRootPos by remember { mutableStateOf(Offset.Zero) }
    var panelWidthPx by remember { mutableIntStateOf(0) }

    // Custom 2-emoji mixer state
    var kitchenLeft by remember { mutableStateOf("😀") }
    var kitchenRight by remember { mutableStateOf("🔥") }

    // GIF search state
    var gifResults by remember { mutableStateOf<List<KlipyMediaItem>>(emptyList()) }
    var isGifLoading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val klipyRepository = remember { KlipyRepository() }

    val fallbackRecents = remember {
        listOf("😀", "😂", "🔥", "❤️", "👍", "🙏", "🎉", "✨", "😊", "😎", "😍", "🥳", "🚀", "💡", "🍕", "☕️")
    }
    val effectiveRecents = recentEmojis.ifEmpty { fallbackRecents }

    // Fetch trending GIFs when entering GIF tab or searching
    LaunchedEffect(selectedTab) {
        if (selectedTab == 1 && gifResults.isEmpty()) {
            isGifLoading = true
            gifResults = klipyRepository.getTrending()
            isGifLoading = false
        }
    }

    // Live debounced GIF search while typing directly with Razor Keyboard keys
    LaunchedEffect(gifSearchQuery, selectedTab) {
        if (selectedTab == 1) {
            if (gifSearchQuery.isBlank()) {
                if (gifResults.isEmpty()) {
                    isGifLoading = true
                    gifResults = klipyRepository.getTrending()
                    isGifLoading = false
                }
            } else {
                delay(420)
                isGifLoading = true
                gifResults = klipyRepository.search(gifSearchQuery)
                isGifLoading = false
            }
        }
    }

    // Immediate GIF search when keyboard Enter / Search key is tapped
    LaunchedEffect(gifSearchSubmitSignal) {
        if (gifSearchSubmitSignal > 0) {
            selectedTab = 1
            isGifLoading = true
            gifResults = if (gifSearchQuery.isBlank()) {
                klipyRepository.getTrending()
            } else {
                klipyRepository.search(gifSearchQuery)
            }
            isGifLoading = false
        }
    }

    val isCompactSearchMode =
        (selectedTab == 0 && activeInputTarget == InternalInputTarget.EMOJI_SEARCH) ||
            (selectedTab == 1 && activeInputTarget == InternalInputTarget.GIF_SEARCH)

    Box(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .onGloballyPositioned { coords ->
                panelRootPos = coords.positionInRoot()
                panelWidthPx = coords.size.width
            }
            .testTag("media_panel")
    ) {
        if (isCompactSearchMode) {
            // COMPACT DIRECT-TYPING SEARCH MODE (sits directly above QWERTY keyboard)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onDeactivateSearchTarget,
                        modifier = Modifier
                            .size(34.dp)
                            .testTag("search_back_to_grid")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Media Grid",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(4.dp))

                    if (selectedTab == 0) {
                        DirectTypingInputBox(
                            value = emojiSearchQuery,
                            placeholder = "Search emojis",
                            leadingIcon = Icons.Default.Search,
                            isActive = true,
                            onActivate = { onActivateSearchTarget(InternalInputTarget.EMOJI_SEARCH) },
                            onClear = { emojiSearchQuery = "" },
                            onPasteText = { pasted -> emojiSearchQuery = pasted },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("emoji_search_input")
                        )
                    } else {
                        DirectTypingInputBox(
                            value = gifSearchQuery,
                            placeholder = "Search KLIPY GIFs",
                            leadingIcon = Icons.Default.Search,
                            isActive = true,
                            onActivate = { onActivateSearchTarget(InternalInputTarget.GIF_SEARCH) },
                            onClear = {
                                gifSearchQuery = ""
                                scope.launch {
                                    isGifLoading = true
                                    gifResults = klipyRepository.getTrending()
                                    isGifLoading = false
                                }
                            },
                            onPasteText = { pasted -> gifSearchQuery = pasted },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("gif_search_input")
                        )
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .height(34.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                if (selectedTab == 1) {
                                    scope.launch {
                                        isGifLoading = true
                                        gifResults = if (gifSearchQuery.isBlank()) {
                                            klipyRepository.getTrending()
                                        } else {
                                            klipyRepository.search(gifSearchQuery)
                                        }
                                        isGifLoading = false
                                    }
                                }
                                onDeactivateSearchTarget()
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Done Searching",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Done",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                if (selectedTab == 0) {
                    val liveMatches = remember(emojiSearchQuery, effectiveRecents) {
                        if (emojiSearchQuery.isBlank()) effectiveRecents
                        else EmojiDataSource.searchEmojis(emojiSearchQuery)
                    }

                    if (liveMatches.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No emojis match \"$emojiSearchQuery\"",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        LazyRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("emoji_search_strip"),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            items(liveMatches) { rawEmoji ->
                                val baseEmoji = EmojiDataSource.stripSkinTone(rawEmoji)
                                val hasSkinTones = EmojiDataSource.supportsSkinTone(rawEmoji)
                                val displayEmoji = if (emojiSearchQuery.isBlank()) {
                                    rawEmoji
                                } else {
                                    skinToneMap[baseEmoji] ?: rawEmoji
                                }
                                var cellPos by remember { mutableStateOf(Offset.Zero) }
                                var cellSize by remember { mutableStateOf(IntSize.Zero) }

                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                        .onGloballyPositioned { coords ->
                                            cellPos = coords.positionInRoot()
                                            cellSize = coords.size
                                        }
                                        .combinedClickable(
                                            onClick = { onEmojiSelected(displayEmoji) },
                                            onLongClick = {
                                                if (hasSkinTones) {
                                                    skinToneAnchorRootPos = cellPos
                                                    skinToneAnchorSize = cellSize
                                                    skinToneTargetBase = baseEmoji
                                                }
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(text = displayEmoji, fontSize = 23.sp)
                                    if (hasSkinTones) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(4.dp)
                                                .size(4.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.7f))
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    if (isGifLoading) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(58.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    } else if (gifResults.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(58.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No GIFs found for \"$gifSearchQuery\"",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        LazyRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(58.dp)
                                .testTag("gif_search_strip"),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            items(gifResults, key = { it.id }) { item ->
                                val preview = item.getResolvedPreviewUrl()
                                val gifUrl = item.getResolvedUrl()
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    modifier = Modifier
                                        .width(86.dp)
                                        .height(54.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            onGifSelected(gifUrl, item.title ?: "GIF")
                                        }
                                ) {
                                    AsyncImage(
                                        model = ImageRequest.Builder(LocalContext.current)
                                            .data(preview)
                                            .crossfade(true)
                                            .build(),
                                        contentDescription = item.title ?: "GIF Preview",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // FULL GBOARD MEDIA BROWSER MODE
            Column(modifier = Modifier.fillMaxSize()) {
                when (selectedTab) {
                    0 -> {
                        // 1. IME-Isolated Pill Search Bar ("Search emojis")
                        DirectTypingInputBox(
                            value = emojiSearchQuery,
                            placeholder = "Search emojis",
                            leadingIcon = Icons.Default.Search,
                            isActive = false,
                            onActivate = { onActivateSearchTarget(InternalInputTarget.EMOJI_SEARCH) },
                            onClear = { emojiSearchQuery = "" },
                            onPasteText = { pasted -> emojiSearchQuery = pasted },
                            modifier = Modifier
                                .padding(horizontal = 16.dp, vertical = 4.dp)
                                .testTag("emoji_search_input")
                        )

                        // 2. Category Tabs Bar (Emoji Kitchen shortcut + Unicode categories)
                        LazyRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            item {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.8f),
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .clickable { selectedTab = 2 }
                                        .testTag("tab_emoji_kitchen_shortcut")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.AutoAwesome,
                                            contentDescription = "Emoji Kitchen",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            items(GBOARD_EMOJI_CATEGORIES.indices.toList()) { index ->
                                val cat = GBOARD_EMOJI_CATEGORIES[index]
                                val isSelected = selectedCategoryIndex == index
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                                        .clickable { selectedCategoryIndex = index },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = cat.icon,
                                        fontSize = 17.sp,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }

                        // 3. Quick Emoji Kitchen Mashup Shelf + Recent History Row
                        if (emojiSearchQuery.isBlank() && selectedCategoryIndex != 0) {
                            LazyRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                items(EmojiDataSource.EMOJI_KITCHEN_MASHUPS.take(6)) { mashup ->
                                    KitchenMashupChip(
                                        left = mashup.left,
                                        right = mashup.right,
                                        tintArgb = mashup.tintArgb,
                                        onClick = {
                                            onEmojiKitchenSelected(
                                                mashup.left,
                                                mashup.right,
                                                mashup.fallbackText,
                                                mashup.tintArgb
                                            )
                                        }
                                    )
                                }

                                item {
                                    Text(
                                        text = "|",
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.outlineVariant
                                    )
                                }

                                items(effectiveRecents.take(10)) { recent ->
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                            .clickable { onEmojiSelected(recent) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(text = recent, fontSize = 18.sp)
                                    }
                                }
                            }
                        }

                        // 4. Full 8-Column Unicode Emoji Grid (with Long-Press Skin Tone Support)
                        val displayedEmojis = remember(selectedCategoryIndex, emojiSearchQuery, effectiveRecents) {
                            if (emojiSearchQuery.isNotBlank()) {
                                EmojiDataSource.searchEmojis(emojiSearchQuery)
                            } else if (selectedCategoryIndex == 0) {
                                effectiveRecents
                            } else {
                                GBOARD_EMOJI_CATEGORIES.getOrNull(selectedCategoryIndex)?.emojis ?: emptyList()
                            }
                        }

                        LazyVerticalGrid(
                            columns = GridCells.Fixed(8),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .testTag("emoji_grid")
                        ) {
                            items(displayedEmojis) { rawEmoji ->
                                val baseEmoji = EmojiDataSource.stripSkinTone(rawEmoji)
                                val hasSkinTones = EmojiDataSource.supportsSkinTone(rawEmoji)
                                val displayEmoji = if (selectedCategoryIndex == 0 && emojiSearchQuery.isBlank()) {
                                    // Preserve exact variants chosen in Recent history
                                    rawEmoji
                                } else {
                                    skinToneMap[baseEmoji] ?: rawEmoji
                                }

                                var cellRootPos by remember { mutableStateOf(Offset.Zero) }
                                var cellSize by remember { mutableStateOf(IntSize.Zero) }

                                Box(
                                    modifier = Modifier
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .onGloballyPositioned { coords ->
                                            cellRootPos = coords.positionInRoot()
                                            cellSize = coords.size
                                        }
                                        .combinedClickable(
                                            onClick = { onEmojiSelected(displayEmoji) },
                                            onLongClick = {
                                                if (hasSkinTones) {
                                                    skinToneAnchorRootPos = cellRootPos
                                                    skinToneAnchorSize = cellSize
                                                    skinToneTargetBase = baseEmoji
                                                }
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = displayEmoji,
                                        fontSize = emojiSizeSp.sp,
                                        textAlign = TextAlign.Center
                                    )

                                    if (hasSkinTones) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(3.dp)
                                                .size(4.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f))
                                        )
                                    }
                                }
                            }
                        }
                    }

                    2 -> {
                        // EMOJI KITCHEN & CUSTOM COMBINATIONS SECTION
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "Kitchen",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable {
                                                    val pool = listOf("😀", "😂", "❤️", "😎", "🥳", "🥶", "🤯", "🐶", "👻", "🙏")
                                                    kitchenLeft = pool[(pool.indexOf(kitchenLeft) + 1) % pool.size]
                                                }
                                        ) {
                                            Text(text = kitchenLeft, fontSize = 20.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                        }
                                        Icon(
                                            imageVector = Icons.Default.Add,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable {
                                                    val pool = listOf("🔥", "✨", "🚀", "❄️", "🎂", "💡", "🫶", "💯", "🎃", "⚡️")
                                                    kitchenRight = pool[(pool.indexOf(kitchenRight) + 1) % pool.size]
                                                }
                                        ) {
                                            Text(text = kitchenRight, fontSize = 20.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                        }
                                    }

                                    val customMashup = EmojiDataSource.createCustomMashup(kitchenLeft, kitchenRight)
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable {
                                                onEmojiKitchenSelected(
                                                    customMashup.left,
                                                    customMashup.right,
                                                    customMashup.fallbackText,
                                                    customMashup.tintArgb
                                                )
                                            }
                                            .testTag("custom_kitchen_send_button")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(text = "${kitchenLeft}${kitchenRight}", fontSize = 18.sp)
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "Send",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            LazyVerticalGrid(
                                columns = GridCells.Fixed(4),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .testTag("emoji_kitchen_grid")
                            ) {
                                items(EmojiDataSource.EMOJI_KITCHEN_MASHUPS) { mashup ->
                                    val tintColor = Color(mashup.tintArgb)
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        border = BorderStroke(1.dp, tintColor.copy(alpha = 0.45f)),
                                        modifier = Modifier
                                            .aspectRatio(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable {
                                                onEmojiKitchenSelected(
                                                    mashup.left,
                                                    mashup.right,
                                                    mashup.fallbackText,
                                                    mashup.tintArgb
                                                )
                                            }
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(
                                                    Brush.radialGradient(
                                                        colors = listOf(tintColor.copy(alpha = 0.28f), Color.Transparent)
                                                    )
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = mashup.left,
                                                fontSize = 26.sp,
                                                modifier = Modifier.offset(x = (-6).dp, y = (-3).dp)
                                            )
                                            Text(
                                                text = mashup.right,
                                                fontSize = 20.sp,
                                                modifier = Modifier.offset(x = 10.dp, y = 8.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        // KLIPY GIF VIEW (with IME-isolated direct typing search bar)
                        DirectTypingInputBox(
                            value = gifSearchQuery,
                            placeholder = "Search KLIPY GIFs",
                            leadingIcon = Icons.Default.Search,
                            isActive = false,
                            onActivate = { onActivateSearchTarget(InternalInputTarget.GIF_SEARCH) },
                            onClear = {
                                gifSearchQuery = ""
                                scope.launch {
                                    isGifLoading = true
                                    gifResults = klipyRepository.getTrending()
                                    isGifLoading = false
                                }
                            },
                            onPasteText = { pasted -> gifSearchQuery = pasted },
                            modifier = Modifier
                                .padding(horizontal = 16.dp, vertical = 4.dp)
                                .testTag("gif_search_input")
                        )

                        if (isGifLoading) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(34.dp),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        } else if (gifResults.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "No GIFs found. Try another search term.",
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(2),
                                contentPadding = PaddingValues(6.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .testTag("gif_results_grid")
                            ) {
                                items(gifResults, key = { it.id }) { item ->
                                    val preview = item.getResolvedPreviewUrl()
                                    val gifUrl = item.getResolvedUrl()
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(92.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                onGifSelected(gifUrl, item.title ?: "GIF")
                                            }
                                    ) {
                                        AsyncImage(
                                            model = ImageRequest.Builder(LocalContext.current)
                                                .data(preview)
                                                .crossfade(true)
                                                .build(),
                                            contentDescription = item.title ?: "GIF Media",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Bottom Stock Gboard Media Sub-Toolbar: ABC | Emoji | Kitchen | GIF | Backspace
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onBackToKeyboard() }
                            .testTag("media_back_abc")
                    ) {
                        Text(
                            text = "ABC",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        IconButton(
                            onClick = { selectedTab = 0 },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.EmojiEmotions,
                                contentDescription = "Emojis",
                                tint = if (selectedTab == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        IconButton(
                            onClick = { selectedTab = 2 },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = "Emoji Kitchen",
                                tint = if (selectedTab == 2) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        IconButton(
                            onClick = { selectedTab = 1 },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Gif,
                                contentDescription = "GIFs",
                                tint = if (selectedTab == 1) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = onDeleteCharacter,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Backspace,
                            contentDescription = "Delete",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // GBOARD SKIN TONE MODIFIER FLOATING PICKER OVERLAY (pure Compose overlay, IME-safe)
        val activeSkinBase = skinToneTargetBase
        AnimatedVisibility(
            visible = activeSkinBase != null,
            enter = fadeIn() + scaleIn(initialScale = 0.9f),
            exit = fadeOut() + scaleOut(targetScale = 0.9f),
            modifier = Modifier
                .fillMaxSize()
                .zIndex(120f)
        ) {
            if (activeSkinBase != null) {
                val variants = remember(activeSkinBase) { EmojiDataSource.getSkinToneVariants(activeSkinBase) }
                val currentSavedVariant = skinToneMap[activeSkinBase] ?: activeSkinBase
                val density = LocalDensity.current
                val popupWidthPx = with(density) { 276.dp.roundToPx() }
                val popupHeightPx = with(density) { 54.dp.roundToPx() }
                val edgePadPx = with(density) { 8.dp.roundToPx() }

                val relX = (skinToneAnchorRootPos.x - panelRootPos.x) + (skinToneAnchorSize.width / 2f)
                val relY = (skinToneAnchorRootPos.y - panelRootPos.y)
                val clampedX = (relX - popupWidthPx / 2f).roundToInt()
                    .coerceIn(edgePadPx, (panelWidthPx - popupWidthPx - edgePadPx).coerceAtLeast(edgePadPx))
                val aboveY = (relY - popupHeightPx - 8).roundToInt()
                val clampedY = if (aboveY >= edgePadPx) aboveY else (relY + skinToneAnchorSize.height + 6).roundToInt()

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.18f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            skinToneTargetBase = null
                        }
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        shadowElevation = 12.dp,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .offset { IntOffset(clampedX, clampedY) }
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {}
                            .testTag("emoji_skin_tone_popup")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            variants.forEachIndexed { index, variant ->
                                val isSelected = variant == currentSavedVariant
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        Color.Transparent
                                    },
                                    modifier = Modifier
                                        .size(width = 40.dp, height = 44.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            onSelectSkinTone(activeSkinBase, variant)
                                            onEmojiSelected(variant)
                                            skinToneTargetBase = null
                                        }
                                        .testTag("skin_tone_option_$index")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = variant,
                                            fontSize = 24.sp,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KitchenMashupChip(
    left: String,
    right: String,
    tintArgb: Long,
    onClick: () -> Unit
) {
    val tint = Color(tintArgb)
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = tint.copy(alpha = 0.18f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.45f)),
        modifier = Modifier
            .height(32.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable { onClick() }
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 8.dp)
        ) {
            Text(
                text = "$left$right",
                fontSize = 15.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}
