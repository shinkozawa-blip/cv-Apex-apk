package com.example.game.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.data.FiringMode
import com.example.game.data.GameSettings
import com.example.game.data.GraphicsQuality
import com.example.game.data.HudControlTransform
import com.example.game.ui.components.AmberDeployButton
import com.example.game.ui.components.TacticalChip
import com.example.game.ui.components.TacticalPanelCard
import com.example.game.ui.components.TacticalTopBar
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CyanTactical
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TacticalSurface
import com.example.ui.theme.TacticalSurfaceBright
import com.example.ui.theme.TacticalSurfaceHigh
import com.example.ui.theme.TextOnAmber
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    settings: GameSettings,
    onUpdateSettings: (GameSettings) -> Unit,
    onResetDefaults: () -> Unit,
    onOpenHudEditor: () -> Unit,
    onBack: () -> Unit
) {
    var activeTab by remember { mutableStateOf("CONTROLS") } // CONTROLS | GRAPHICS | AUDIO

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        TacticalTopBar(
            title = "SETTINGS",
            subtitle = "Customize controls, graphics, audio & HUD layout",
            onBack = onBack,
            trailing = {
                OutlinedButton(
                    onClick = onResetDefaults,
                    border = BorderStroke(1.dp, TacticalBorder),
                    shape = CutCornerShape(4.dp),
                    modifier = Modifier.height(48.dp).testTag("settings_reset_button")
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("RESET", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                }
            }
        )

        Row(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Left Vertical Tab Rail
            Column(
                modifier = Modifier.width(172.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TacticalChip("CONTROLS", activeTab == "CONTROLS", { activeTab = "CONTROLS" }, "settings_tab_controls", modifier = Modifier.fillMaxWidth())
                TacticalChip("GRAPHICS", activeTab == "GRAPHICS", { activeTab = "GRAPHICS" }, "settings_tab_graphics", modifier = Modifier.fillMaxWidth())
                TacticalChip("AUDIO & GAME", activeTab == "AUDIO", { activeTab = "AUDIO" }, "settings_tab_audio", modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.weight(1f))
                Button(
                    onClick = onOpenHudEditor,
                    colors = ButtonDefaults.buttonColors(containerColor = CyanTactical, contentColor = ObsidianBg),
                    shape = CutCornerShape(6.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("open_hud_editor_button")
                ) {
                    Icon(Icons.Filled.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.action_hud_layout), style = MaterialTheme.typography.labelLarge)
                }
            }

            // Right Scrollable Settings Panel
            TacticalPanelCard(
                modifier = Modifier.weight(1f),
                borderColor = TacticalBorder
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (activeTab) {
                        "CONTROLS" -> {
                            Text("FIRING MODE", style = MaterialTheme.typography.labelLarge, color = AmberGold)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                FiringMode.entries.forEach { fm ->
                                    TacticalChip(
                                        label = fm.label,
                                        selected = settings.firingMode == fm,
                                        onClick = { onUpdateSettings(settings.copy(firingMode = fm)) },
                                        testTag = "firing_mode_${fm.name.lowercase()}",
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            SettingSliderRow(
                                label = "Aim Sensitivity",
                                value = settings.aimSensitivity,
                                range = 0.3f..2.2f,
                                display = "${(settings.aimSensitivity * 100).roundToInt()}%",
                                onChange = { onUpdateSettings(settings.copy(aimSensitivity = it)) }
                            )
                            SettingSliderRow(
                                label = "ADS Sensitivity",
                                value = settings.adsSensitivity,
                                range = 0.2f..1.8f,
                                display = "${(settings.adsSensitivity * 100).roundToInt()}%",
                                onChange = { onUpdateSettings(settings.copy(adsSensitivity = it)) }
                            )
                            SettingSliderRow(
                                label = "Sniper Scope Sensitivity",
                                value = settings.sniperSensitivity,
                                range = 0.15f..1.2f,
                                display = "${(settings.sniperSensitivity * 100).roundToInt()}%",
                                onChange = { onUpdateSettings(settings.copy(sniperSensitivity = it)) }
                            )
                            SettingToggleRow("Gyroscope Aiming", "Tilt device to fine-tune aim", settings.gyroscopeEnabled) {
                                onUpdateSettings(settings.copy(gyroscopeEnabled = it))
                            }
                            if (settings.gyroscopeEnabled) {
                                SettingSliderRow(
                                    label = "Gyro Sensitivity",
                                    value = settings.gyroSensitivity,
                                    range = 0.3f..2.5f,
                                    display = "${(settings.gyroSensitivity * 100).roundToInt()}%",
                                    onChange = { onUpdateSettings(settings.copy(gyroSensitivity = it)) }
                                )
                            }
                            SettingToggleRow("Aim Assist", "Gentle magnetic aim lock near enemies", settings.aimAssistEnabled) {
                                onUpdateSettings(settings.copy(aimAssistEnabled = it))
                            }
                            SettingToggleRow("Auto-Sprint", "Sprint automatically when pushing stick forward", settings.autoSprint) {
                                onUpdateSettings(settings.copy(autoSprint = it))
                            }
                            SettingToggleRow("Invert Y-Axis", "Flip vertical camera look direction", settings.invertYAxis) {
                                onUpdateSettings(settings.copy(invertYAxis = it))
                            }
                            SettingToggleRow("Left-Handed Fire Layout", "Swap primary fire button side", settings.leftHandedFire) {
                                onUpdateSettings(settings.copy(leftHandedFire = it))
                            }
                        }

                        "GRAPHICS" -> {
                            Text("GRAPHICS QUALITY PRESET", style = MaterialTheme.typography.labelLarge, color = AmberGold)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                GraphicsQuality.entries.forEach { q ->
                                    TacticalChip(
                                        label = q.label,
                                        selected = settings.graphicsQuality == q,
                                        onClick = { onUpdateSettings(settings.copy(graphicsQuality = q)) },
                                        testTag = "gfx_${q.name.lowercase()}",
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            Text("TARGET FRAME RATE", style = MaterialTheme.typography.labelLarge, color = AmberGold)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                listOf(30, 60, 120).forEach { fps ->
                                    TacticalChip(
                                        label = if (fps == 120) "MAX" else "$fps FPS",
                                        selected = settings.targetFps == fps,
                                        accent = CyanTactical,
                                        onClick = { onUpdateSettings(settings.copy(targetFps = fps)) },
                                        testTag = "fps_$fps",
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            SettingSliderRow(
                                label = "Camera Field of View (FOV)",
                                value = settings.fieldOfView,
                                range = 60f..95f,
                                display = "${settings.fieldOfView.roundToInt()}°",
                                onChange = { onUpdateSettings(settings.copy(fieldOfView = it)) }
                            )
                            SettingToggleRow("Dynamic Muzzle Flash", "Real-time point lighting when firing", settings.dynamicMuzzleFlash) {
                                onUpdateSettings(settings.copy(dynamicMuzzleFlash = it))
                            }
                            SettingToggleRow("Camera Recoil Shake", "Immersive punch on shots & explosions", settings.screenShake) {
                                onUpdateSettings(settings.copy(screenShake = it))
                            }
                            SettingToggleRow("Floating Damage Numbers", "Show hit damage values on enemies", settings.showDamageNumbers) {
                                onUpdateSettings(settings.copy(showDamageNumbers = it))
                            }
                        }

                        else -> {
                            SettingSliderRow(
                                label = "Master Volume",
                                value = settings.masterVolume,
                                range = 0f..1f,
                                display = "${(settings.masterVolume * 100).roundToInt()}%",
                                onChange = { onUpdateSettings(settings.copy(masterVolume = it)) }
                            )
                            SettingSliderRow(
                                label = "SFX Volume (Gunshots & Hits)",
                                value = settings.sfxVolume,
                                range = 0f..1f,
                                display = "${(settings.sfxVolume * 100).roundToInt()}%",
                                onChange = { onUpdateSettings(settings.copy(sfxVolume = it)) }
                            )
                            SettingSliderRow(
                                label = "Ambient Volume",
                                value = settings.ambientVolume,
                                range = 0f..1f,
                                display = "${(settings.ambientVolume * 100).roundToInt()}%",
                                onChange = { onUpdateSettings(settings.copy(ambientVolume = it)) }
                            )
                            SettingToggleRow("Haptic Feedback", "Vibration on fire, hitmarkers & kills", settings.hapticsEnabled) {
                                onUpdateSettings(settings.copy(hapticsEnabled = it))
                            }
                            SettingToggleRow("Show FPS Counter", "Display live frame rate in HUD", settings.showFpsCounter) {
                                onUpdateSettings(settings.copy(showFpsCounter = it))
                            }
                            SettingToggleRow("Show Kill Feed", "Display elimination ticker in match", settings.showKillfeed) {
                                onUpdateSettings(settings.copy(showKillfeed = it))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingSliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    display: String,
    onChange: (Float) -> Unit
) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            Text(display, style = MaterialTheme.typography.labelMedium, color = AmberGold)
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = AmberGold,
                activeTrackColor = AmberGold,
                inactiveTrackColor = TacticalSurfaceBright
            )
        )
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(TacticalSurfaceHigh.copy(alpha = 0.7f), CutCornerShape(6.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = TextOnAmber,
                checkedTrackColor = AmberGold,
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = TacticalSurface
            )
        )
    }
}

@Composable
fun HudEditorScreen(
    settings: GameSettings,
    onSave: (GameSettings) -> Unit,
    onBack: () -> Unit
) {
    var draft by remember(settings) { mutableStateOf(settings) }
    var selectedControl by remember { mutableStateOf("FIRE") }
    val density = LocalDensity.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        TacticalTopBar(
            title = "CUSTOM HUD LAYOUT",
            subtitle = stringResource(R.string.msg_hud_drag_hint),
            onBack = onBack,
            trailing = {
                AmberDeployButton(
                    text = stringResource(R.string.action_save),
                    onClick = { onSave(draft); onBack() },
                    testTag = "hud_editor_save_button"
                )
            }
        )

        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth().padding(8.dp)) {
            val wPx = with(density) { maxWidth.toPx() }
            val hPx = with(density) { maxHeight.toPx() }

            // Background grid guide
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(TacticalSurface.copy(alpha = 0.7f), CutCornerShape(8.dp))
                    .border(1.dp, TacticalBorder, CutCornerShape(8.dp))
            ) {
                DraggableHudNode("FIRE", draft.fireBtnPos, selectedControl == "FIRE", AmberGold, wPx, hPx,
                    onSelect = { selectedControl = "FIRE" }) { draft = draft.copy(fireBtnPos = it) }
                DraggableHudNode("ADS", draft.adsBtnPos, selectedControl == "ADS", CyanTactical, wPx, hPx,
                    onSelect = { selectedControl = "ADS" }) { draft = draft.copy(adsBtnPos = it) }
                DraggableHudNode("RLD", draft.reloadBtnPos, selectedControl == "RLD", TextPrimary, wPx, hPx,
                    onSelect = { selectedControl = "RLD" }) { draft = draft.copy(reloadBtnPos = it) }
                DraggableHudNode("JMP", draft.jumpBtnPos, selectedControl == "JMP", TextPrimary, wPx, hPx,
                    onSelect = { selectedControl = "JMP" }) { draft = draft.copy(jumpBtnPos = it) }
                DraggableHudNode("CRC", draft.crouchBtnPos, selectedControl == "CRC", TextPrimary, wPx, hPx,
                    onSelect = { selectedControl = "CRC" }) { draft = draft.copy(crouchBtnPos = it) }
                DraggableHudNode("FRG", draft.grenadeBtnPos, selectedControl == "FRG", AmberGold, wPx, hPx,
                    onSelect = { selectedControl = "FRG" }) { draft = draft.copy(grenadeBtnPos = it) }

                // Scale bar for selected control
                val curScale = when (selectedControl) {
                    "FIRE" -> draft.fireBtnPos.scale
                    "ADS" -> draft.adsBtnPos.scale
                    "RLD" -> draft.reloadBtnPos.scale
                    "JMP" -> draft.jumpBtnPos.scale
                    "CRC" -> draft.crouchBtnPos.scale
                    else -> draft.grenadeBtnPos.scale
                }
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(12.dp)
                        .background(ObsidianBg.copy(alpha = 0.88f), CutCornerShape(6.dp))
                        .border(1.dp, TacticalBorder, CutCornerShape(6.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .width(260.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("$selectedControl SIZE", style = MaterialTheme.typography.labelSmall, color = AmberGold)
                    Slider(
                        value = curScale,
                        onValueChange = { s ->
                            draft = when (selectedControl) {
                                "FIRE" -> draft.copy(fireBtnPos = draft.fireBtnPos.copy(scale = s))
                                "ADS" -> draft.copy(adsBtnPos = draft.adsBtnPos.copy(scale = s))
                                "RLD" -> draft.copy(reloadBtnPos = draft.reloadBtnPos.copy(scale = s))
                                "JMP" -> draft.copy(jumpBtnPos = draft.jumpBtnPos.copy(scale = s))
                                "CRC" -> draft.copy(crouchBtnPos = draft.crouchBtnPos.copy(scale = s))
                                else -> draft.copy(grenadeBtnPos = draft.grenadeBtnPos.copy(scale = s))
                            }
                        },
                        valueRange = 0.7f..1.5f,
                        colors = SliderDefaults.colors(thumbColor = AmberGold, activeTrackColor = AmberGold)
                    )
                }
            }
        }
    }
}

@Composable
private fun DraggableHudNode(
    label: String,
    pos: HudControlTransform,
    selected: Boolean,
    accent: androidx.compose.ui.graphics.Color,
    containerW: Float,
    containerH: Float,
    onSelect: () -> Unit,
    onMoved: (HudControlTransform) -> Unit
) {
    val sizeDp = (58f * pos.scale).coerceAtLeast(48f).dp
    val density = LocalDensity.current
    val halfPx = with(density) { (sizeDp * 0.5f).toPx() }
    val xPx = (pos.xFraction * containerW - halfPx).roundToInt()
    val yPx = (pos.yFraction * containerH - halfPx).roundToInt()
    val currentPos by rememberUpdatedState(pos)
    val currentOnMoved by rememberUpdatedState(onMoved)

    Surface(
        shape = CircleShape,
        color = if (selected) accent.copy(alpha = 0.35f) else TacticalSurfaceHigh.copy(alpha = 0.8f),
        border = BorderStroke(if (selected) 2.dp else 1.dp, accent),
        modifier = Modifier
            .offset { IntOffset(xPx, yPx) }
            .size(sizeDp)
            .clickable(onClick = onSelect)
            .pointerInput(label, containerW, containerH) {
                detectDragGestures(
                    onDragStart = { onSelect() },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val p = currentPos
                        val nx = (p.xFraction + dragAmount.x / containerW.coerceAtLeast(1f)).coerceIn(0.08f, 0.94f)
                        val ny = (p.yFraction + dragAmount.y / containerH.coerceAtLeast(1f)).coerceIn(0.14f, 0.92f)
                        currentOnMoved(p.copy(xFraction = nx, yFraction = ny))
                    }
                )
            }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(label, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
        }
    }
}
