package com.razor.keyboard.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.KeyboardReturn
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.FormatColorFill
import androidx.compose.material.icons.filled.FormatColorText
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.razor.keyboard.data.KeyboardPreferences
import com.razor.keyboard.data.KeyboardSettings
import com.razor.keyboard.ui.keyboard.KeyboardViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

data class ColorPresetBundle(
    val name: String,
    val bg: Long,
    val key: Long,
    val font: Long,
    val accent: Long
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomColorPickerScreen(
    settings: KeyboardSettings,
    preferences: KeyboardPreferences,
    viewModel: KeyboardViewModel? = null,
    onBack: () -> Unit,
    scope: CoroutineScope
) {
    var selectedLayerTab by remember { mutableIntStateOf(0) } // 0: Bg, 1: Key, 2: Font, 3: Accent

    var currentBgColor by remember { mutableLongStateOf(settings.customBackgroundColor) }
    var currentKeyColor by remember { mutableLongStateOf(settings.customKeyColor) }
    var currentFontColor by remember { mutableLongStateOf(settings.customFontColor) }
    var currentPrimaryColor by remember { mutableLongStateOf(settings.customPrimaryColor) }

    fun commitColors(bg: Long, key: Long, font: Long, primary: Long) {
        currentBgColor = bg
        currentKeyColor = key
        currentFontColor = font
        currentPrimaryColor = primary
        viewModel?.applyCustomColors(bg, key, font)
        scope.launch {
            preferences.setCustomColors(bg = bg, key = key, font = font, primary = primary)
            preferences.setThemePreset("CUSTOM")
        }
    }

    val presetBundles = remember {
        listOf(
            ColorPresetBundle("Liquid Frost", 0xFF0D1B26L, 0xFF182D3EL, 0xFFF0F8FFL, 0xFF64D2FFL),
            ColorPresetBundle("Cyber Neon", 0xFF07070DL, 0xFF15162BL, 0xFF00E5FFL, 0xFFFF007FL),
            ColorPresetBundle("Midnight OLED", 0xFF000000L, 0xFF141416L, 0xFFFFFFFFL, 0xFF00E5FFL),
            ColorPresetBundle("Rose Gold", 0xFF1C1212L, 0xFF312222L, 0xFFF4ECECL, 0xFFE0A9A8L),
            ColorPresetBundle("Nordic Forest", 0xFF0B1A15L, 0xFF163228L, 0xFFE8F5E9L, 0xFF4EBA6FL),
            ColorPresetBundle("Solar Sunset", 0xFF1E1014L, 0xFF331C24L, 0xFFFFF3E0L, 0xFFFF7043L),
            ColorPresetBundle("Deep Violet", 0xFF140D26L, 0xFF24183EL, 0xFFEDE7F6L, 0xFFB388FFL),
            ColorPresetBundle("Clean Light", 0xFFF6F7FAL, 0xFFFFFFFFL, 0xFF191C20L, 0xFF3355EEL)
        )
    }

    val bgSwatches = listOf(
        0xFF0D1B26L, 0xFF000000L, 0xFF07070DL, 0xFF12131AL,
        0xFF1C1212L, 0xFF0B1A15L, 0xFF140D26L, 0xFF1E1014L,
        0xFF1F2937L, 0xFF0F172AL, 0xFFF6F7FAL, 0xFFFFFFFFL
    )

    val keySwatches = listOf(
        0xFF182D3EL, 0xFF141416L, 0xFF15162BL, 0xFF282A36L,
        0xFF312222L, 0xFF163228L, 0xFF24183EL, 0xFF331C24L,
        0xFF374151L, 0xFF1E293BL, 0xFFE5E7EBL, 0xFFFFFFFFL
    )

    val fontSwatches = listOf(
        0xFFF0F8FFL, 0xFFFFFFFFL, 0xFF00E5FFL, 0xFF64D2FFL,
        0xFF00FFA3L, 0xFFFFD166L, 0xFFFF70A6L, 0xFFE0A9A8L,
        0xFFB388FFL, 0xFFC4C6D0L, 0xFF191C20L, 0xFF000000L
    )

    val accentSwatches = listOf(
        0xFF64D2FFL, 0xFF00E5FFL, 0xFFFF007FL, 0xFF7C4DFFL,
        0xFF4EBA6FL, 0xFFFF7043L, 0xFFE0A9A8L, 0xFFFFD166L,
        0xFF3355EEL, 0xFF00BCD4L, 0xFFE91E63L, 0xFF4CAF50L
    )

    val scrollState = rememberScrollState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Custom Theme & Color Picker", fontWeight = FontWeight.Bold, fontSize = 18.sp) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            commitColors(
                                bg = 0xFF0D1B26L,
                                key = 0xFF182D3EL,
                                font = 0xFFF0F8FFL,
                                primary = 0xFF64D2FFL
                            )
                        }
                    ) {
                        Icon(Icons.Default.RestartAlt, contentDescription = "Reset Defaults")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(scrollState)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Live Interactive Mini-Keyboard Preview Box
            Text("Live Layout Preview", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(currentBgColor)),
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(8.dp, RoundedCornerShape(16.dp))
                    .border(1.dp, Color(currentKeyColor).copy(alpha = 0.5f), RoundedCornerShape(16.dp))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Mini Row 1
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf("Q", "W", "E", "R", "T", "Y", "U", "I", "O", "P").forEach { char ->
                            MiniKeyView(
                                label = char,
                                keyColor = Color(currentKeyColor),
                                fontColor = Color(currentFontColor),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Mini Row 2
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Spacer(modifier = Modifier.weight(0.5f))
                        listOf("A", "S", "D", "F", "G", "H", "J", "K", "L").forEach { char ->
                            MiniKeyView(
                                label = char,
                                keyColor = Color(currentKeyColor),
                                fontColor = Color(currentFontColor),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(modifier = Modifier.weight(0.5f))
                    }

                    // Mini Row 3
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        MiniIconKeyView(
                            icon = Icons.Default.KeyboardArrowUp,
                            keyColor = Color(currentKeyColor),
                            fontColor = Color(currentFontColor),
                            modifier = Modifier.weight(1.4f)
                        )
                        listOf("Z", "X", "C", "V", "B", "N", "M").forEach { char ->
                            MiniKeyView(
                                label = char,
                                keyColor = Color(currentKeyColor),
                                fontColor = Color(currentFontColor),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        MiniIconKeyView(
                            icon = Icons.AutoMirrored.Filled.Backspace,
                            keyColor = Color(currentKeyColor),
                            fontColor = Color(currentFontColor),
                            modifier = Modifier.weight(1.4f)
                        )
                    }

                    // Mini Row 4: Action Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MiniKeyView(
                            label = "?123",
                            keyColor = Color(currentKeyColor),
                            fontColor = Color(currentFontColor),
                            modifier = Modifier.weight(1.5f)
                        )
                        MiniKeyView(
                            label = "English (US)",
                            keyColor = Color(currentKeyColor),
                            fontColor = Color(currentFontColor),
                            modifier = Modifier.weight(4.5f)
                        )
                        MiniIconKeyView(
                            icon = Icons.AutoMirrored.Filled.KeyboardReturn,
                            keyColor = Color(currentPrimaryColor),
                            fontColor = Color.White,
                            modifier = Modifier.weight(1.5f)
                        )
                    }
                }
            }

            // Quick Preset Combos Section
            Text("One-Tap Theme Palettes", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 4.dp)
            ) {
                items(presetBundles) { bundle ->
                    val isMatch = currentBgColor == bundle.bg && currentKeyColor == bundle.key && currentFontColor == bundle.font
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = if (isMatch) androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                commitColors(bundle.bg, bundle.key, bundle.font, bundle.accent)
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(Color(bundle.bg))
                                    .border(1.dp, Color(bundle.font).copy(alpha = 0.5f), CircleShape)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = bundle.name,
                                fontWeight = if (isMatch) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 13.sp,
                                color = if (isMatch) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Layer Selector Tabs
            Text("Layer Selection", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            TabRow(
                selectedTabIndex = selectedLayerTab,
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.clip(RoundedCornerShape(12.dp))
            ) {
                Tab(
                    selected = selectedLayerTab == 0,
                    onClick = { selectedLayerTab = 0 },
                    text = { Text("Background", fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                    icon = { Icon(Icons.Default.Palette, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
                Tab(
                    selected = selectedLayerTab == 1,
                    onClick = { selectedLayerTab = 1 },
                    text = { Text("Key Fill", fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                    icon = { Icon(Icons.Default.FormatColorFill, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
                Tab(
                    selected = selectedLayerTab == 2,
                    onClick = { selectedLayerTab = 2 },
                    text = { Text("Key Font", fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                    icon = { Icon(Icons.Default.FormatColorText, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
                Tab(
                    selected = selectedLayerTab == 3,
                    onClick = { selectedLayerTab = 3 },
                    text = { Text("Accent", fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                    icon = { Icon(Icons.Default.ColorLens, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
            }

            // Active Layer Color Editor Card
            val (activeColorLong, activeTitle, swatches) = when (selectedLayerTab) {
                0 -> Triple(currentBgColor, "Keyboard Background Color", bgSwatches)
                1 -> Triple(currentKeyColor, "Key Button Fill Color", keySwatches)
                2 -> Triple(currentFontColor, "Key Font Text Color", fontSwatches)
                else -> Triple(currentPrimaryColor, "Primary Accent Color", accentSwatches)
            }

            val red = ((activeColorLong shr 16) and 0xFF).toInt()
            val green = ((activeColorLong shr 8) and 0xFF).toInt()
            val blue = (activeColorLong and 0xFF).toInt()

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Header of current layer with Hex Pill
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(activeTitle, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text("Pick a swatch or slide RGB", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }

                        // Hex display chip
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(activeColorLong),
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                        ) {
                            val hexString = String.format("#%06X", (0xFFFFFF and activeColorLong.toInt()))
                            Text(
                                text = hexString,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = if (isColorDark(Color(activeColorLong))) Color.White else Color.Black,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }

                    // Curated Swatches Grid / Row
                    Text("Palette Swatches", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        swatches.take(6).forEach { colorVal ->
                            ColorSwatchCircle(
                                color = Color(colorVal),
                                isSelected = activeColorLong == colorVal,
                                onClick = {
                                    when (selectedLayerTab) {
                                        0 -> commitColors(colorVal, currentKeyColor, currentFontColor, currentPrimaryColor)
                                        1 -> commitColors(currentBgColor, colorVal, currentFontColor, currentPrimaryColor)
                                        2 -> commitColors(currentBgColor, currentKeyColor, colorVal, currentPrimaryColor)
                                        3 -> commitColors(currentBgColor, currentKeyColor, currentFontColor, colorVal)
                                    }
                                }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        swatches.drop(6).take(6).forEach { colorVal ->
                            ColorSwatchCircle(
                                color = Color(colorVal),
                                isSelected = activeColorLong == colorVal,
                                onClick = {
                                    when (selectedLayerTab) {
                                        0 -> commitColors(colorVal, currentKeyColor, currentFontColor, currentPrimaryColor)
                                        1 -> commitColors(currentBgColor, colorVal, currentFontColor, currentPrimaryColor)
                                        2 -> commitColors(currentBgColor, currentKeyColor, colorVal, currentPrimaryColor)
                                        3 -> commitColors(currentBgColor, currentKeyColor, currentFontColor, colorVal)
                                    }
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // RGB Channel Sliders
                    Text("Precision RGB Tuning", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)

                    // Red Channel Slider
                    RgbChannelSlider(
                        label = "Red",
                        value = red,
                        sliderColor = Color(0xFFFF5252),
                        onValueChange = { newRed ->
                            val newColor = (0xFFL shl 24) or (newRed.toLong() shl 16) or (green.toLong() shl 8) or blue.toLong()
                            when (selectedLayerTab) {
                                0 -> commitColors(newColor, currentKeyColor, currentFontColor, currentPrimaryColor)
                                1 -> commitColors(currentBgColor, newColor, currentFontColor, currentPrimaryColor)
                                2 -> commitColors(currentBgColor, currentKeyColor, newColor, currentPrimaryColor)
                                3 -> commitColors(currentBgColor, currentKeyColor, currentFontColor, newColor)
                            }
                        }
                    )

                    // Green Channel Slider
                    RgbChannelSlider(
                        label = "Green",
                        value = green,
                        sliderColor = Color(0xFF69F0AE),
                        onValueChange = { newGreen ->
                            val newColor = (0xFFL shl 24) or (red.toLong() shl 16) or (newGreen.toLong() shl 8) or blue.toLong()
                            when (selectedLayerTab) {
                                0 -> commitColors(newColor, currentKeyColor, currentFontColor, currentPrimaryColor)
                                1 -> commitColors(currentBgColor, newColor, currentFontColor, currentPrimaryColor)
                                2 -> commitColors(currentBgColor, currentKeyColor, newColor, currentPrimaryColor)
                                3 -> commitColors(currentBgColor, currentKeyColor, currentFontColor, newColor)
                            }
                        }
                    )

                    // Blue Channel Slider
                    RgbChannelSlider(
                        label = "Blue",
                        value = blue,
                        sliderColor = Color(0xFF448AFF),
                        onValueChange = { newBlue ->
                            val newColor = (0xFFL shl 24) or (red.toLong() shl 16) or (green.toLong() shl 8) or newBlue.toLong()
                            when (selectedLayerTab) {
                                0 -> commitColors(newColor, currentKeyColor, currentFontColor, currentPrimaryColor)
                                1 -> commitColors(currentBgColor, newColor, currentFontColor, currentPrimaryColor)
                                2 -> commitColors(currentBgColor, currentKeyColor, newColor, currentPrimaryColor)
                                3 -> commitColors(currentBgColor, currentKeyColor, currentFontColor, newColor)
                            }
                        }
                    )
                }
            }

            // Save & Apply Button
            Button(
                onClick = {
                    commitColors(currentBgColor, currentKeyColor, currentFontColor, currentPrimaryColor)
                    onBack()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("btn_save_custom_theme"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Check, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Save & Apply Theme", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ColorSwatchCircle(
    color: Color,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(color)
            .border(
                width = if (isSelected) 3.dp else 1.dp,
                color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.4f),
                shape = CircleShape
            )
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        if (isSelected) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = "Selected",
                tint = if (isColorDark(color)) Color.White else Color.Black,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun RgbChannelSlider(
    label: String,
    value: Int,
    sliderColor: Color,
    onValueChange: (Int) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Text("$value", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = sliderColor)
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { onValueChange(it.roundToInt().coerceIn(0, 255)) },
            valueRange = 0f..255f,
            colors = SliderDefaults.colors(
                thumbColor = sliderColor,
                activeTrackColor = sliderColor
            )
        )
    }
}

@Composable
private fun MiniKeyView(
    label: String,
    keyColor: Color,
    fontColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(28.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(keyColor),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = if (label.length > 2) 9.sp else 12.sp,
            fontWeight = FontWeight.Medium,
            color = fontColor,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun MiniIconKeyView(
    icon: ImageVector,
    keyColor: Color,
    fontColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(28.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(keyColor),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = fontColor,
            modifier = Modifier.size(14.dp)
        )
    }
}

private fun isColorDark(color: Color): Boolean {
    val luminance = (0.299 * color.red + 0.587 * color.green + 0.114 * color.blue)
    return luminance < 0.5
}
