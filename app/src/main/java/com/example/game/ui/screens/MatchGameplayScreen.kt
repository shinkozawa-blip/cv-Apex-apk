package com.example.game.ui.screens

import android.annotation.SuppressLint
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.opengl.GLSurfaceView
import android.os.Handler
import android.os.Looper
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdsClick
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.game.data.GameSettings
import com.example.game.data.HudControlTransform
import com.example.game.engine.CombatTeam
import com.example.game.engine.GameWorldEngine
import com.example.game.engine.HudSnapshot
import com.example.game.engine.ZeroBreachRenderer
import com.example.game.ui.components.AmberDeployButton
import com.example.game.ui.components.TacticalPanelCard
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberGoldBright
import com.example.ui.theme.CyanTactical
import com.example.ui.theme.HitMarkerRed
import com.example.ui.theme.HudCrosshair
import com.example.ui.theme.HudGlass
import com.example.ui.theme.HudScrim
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.StatGreen
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TacticalSurface
import com.example.ui.theme.TeamBlue
import com.example.ui.theme.TeamBlueLight
import com.example.ui.theme.TeamRed
import com.example.ui.theme.TeamRedLight
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

@SuppressLint("ClickableViewAccessibility")
@Composable
fun MatchGameplayScreen(
    engine: GameWorldEngine,
    settings: GameSettings,
    onOpenSettings: () -> Unit,
    onPlayAgain: () -> Unit,
    onExitToLobby: () -> Unit
) {
    val context = LocalContext.current
    var hud by remember { mutableStateOf(engine.snapshot()) }
    var paused by remember { mutableStateOf(false) }

    engine.settings = settings
    engine.paused = paused

    // Optional real Android gyroscope fine-aiming
    DisposableEffect(settings.gyroscopeEnabled, settings.gyroSensitivity) {
        val sensorMgr = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val gyro = sensorMgr?.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                if (event == null || !settings.gyroscopeEnabled || paused) return
                val sens = settings.gyroSensitivity * 0.028f
                engine.addLookDelta(-event.values[0] * sens, event.values[1] * sens)
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        if (settings.gyroscopeEnabled && gyro != null) {
            sensorMgr.registerListener(listener, gyro, SensorManager.SENSOR_DELAY_GAME)
        }
        onDispose {
            sensorMgr?.unregisterListener(listener)
        }
    }

    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    val lifecycleOwner = LocalLifecycleOwner.current
    var glSurfaceRef by remember { mutableStateOf<GLSurfaceView?>(null) }

    DisposableEffect(lifecycleOwner, glSurfaceRef) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> glSurfaceRef?.onResume()
                Lifecycle.Event.ON_PAUSE -> glSurfaceRef?.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val renderer = remember(engine) {
        ZeroBreachRenderer(engine) { snap ->
            mainHandler.post { hud = snap }
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(ObsidianBg)) {
        // 1. Live Full-Screen 3D OpenGL ES Arena
        AndroidView(
            factory = { ctx ->
                GLSurfaceView(ctx).apply {
                    setEGLContextClientVersion(2)
                    setEGLConfigChooser(8, 8, 8, 8, 16, 0)
                    setRenderer(renderer)
                    renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
                    glSurfaceRef = this
                }
            },
            modifier = Modifier.fillMaxSize().testTag("fps_gl_view")
        )

        // 2. Sniper Scope Vignette Overlay (when ADS with 6x optic / M24)
        if (hud.showScopeOverlay && hud.alive) {
            SniperScopeOverlay(hud.scopeMagnification)
        }

        // 3. Damage Screen-Edge Red Vignette & Directional Hit Arcs
        if (hud.damageFlashAlpha > 0.02f || hud.damageIndicators.isNotEmpty()) {
            DamageVignetteAndArcs(hud)
        }

        // 4. Touch Look Pad (right half background — smooth drag camera turning!)
        if (!paused && !hud.matchEnded) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            val x = change.position.x
                            // Ignore drags starting inside left joystick zone
                            if (x > size.width * 0.34f) {
                                engine.addLookDelta(-dragAmount.x * 0.0048f, -dragAmount.y * 0.0042f)
                            }
                        }
                    }
            )
        }

        // 5. Dynamic Crosshair + Iconic CODM Hitmarker + Floating Damage Numbers
        if (hud.alive && !paused && !hud.matchEnded && !hud.showScopeOverlay) {
            DynamicCrosshairAndHitmarker(hud)
        }
        if (settings.showDamageNumbers && hud.floatingDamage.isNotEmpty()) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                hud.floatingDamage.forEach { fd ->
                    Text(
                        text = if (fd.headshot) "${fd.text}!" else fd.text,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (fd.headshot) AmberGoldBright else TextPrimary.copy(alpha = (fd.timer / 0.65f).coerceIn(0f, 1f)),
                        modifier = Modifier.offset(
                            x = maxWidth * fd.xFrac - 12.dp,
                            y = maxHeight * fd.yFrac
                        )
                    )
                }
            }
        }

        // 6. Main Tactical HUD Layer
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            val wPx = with(LocalDensity.current) { maxWidth.toPx() }
            val hPx = with(LocalDensity.current) { maxHeight.toPx() }

            // Top-Left: Tactical Minimap Radar + FPS
            Column(
                modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TacticalMinimap(hud = hud, modifier = Modifier.size(92.dp))
                if (settings.showFpsCounter) {
                    Text(
                        text = "${hud.fps} FPS · ${if (engine.isOnline) "ONLINE" else "OFFLINE"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (hud.fps >= 45) StatGreen else AmberGold
                    )
                }
            }

            // Top-Center: Scoreboard Banner + Hardpoint Indicator + Streak Medal
            Column(
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ScoreBanner(hud = hud, modeLabel = engine.mode.shortLabel)
                if (hud.hardpointActive && hud.hardpointHolder.isNotEmpty()) {
                    Surface(
                        color = when (hud.hardpointHolder) {
                            "BLUE" -> TeamBlue.copy(alpha = 0.8f)
                            "RED" -> TeamRed.copy(alpha = 0.8f)
                            else -> AmberGold.copy(alpha = 0.85f)
                        },
                        shape = CutCornerShape(4.dp)
                    ) {
                        Text(
                            text = if (hud.hardpointHolder == "CONTESTED") "ZONE CONTESTED" else "${hud.hardpointHolder} CONTROLS ZONE",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                AnimatedVisibility(visible = hud.streakBanner.isNotEmpty()) {
                    Surface(
                        shape = CutCornerShape(6.dp),
                        color = ObsidianBg.copy(alpha = 0.85f),
                        border = BorderStroke(1.5.dp, AmberGold)
                    ) {
                        Text(
                            text = hud.streakBanner,
                            style = MaterialTheme.typography.titleLarge.copy(letterSpacing = 2.sp),
                            color = AmberGoldBright,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                        )
                    }
                }
                if (hud.targetOnCrosshair && hud.targetName.isNotEmpty()) {
                    Text(
                        text = hud.targetName,
                        style = MaterialTheme.typography.labelSmall,
                        color = TeamRedLight
                    )
                }
            }

            // Top-Right: Kill Feed + Pause Button
            Row(
                modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.Top
            ) {
                if (settings.showKillfeed && hud.killFeed.isNotEmpty()) {
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        hud.killFeed.forEach { entry ->
                            Surface(
                                color = HudScrim,
                                shape = CutCornerShape(3.dp),
                                border = BorderStroke(
                                    0.5.dp,
                                    if (entry.isPlayerKiller) AmberGold else if (entry.isPlayerVictim) TeamRed else TacticalBorder
                                )
                            ) {
                                Text(
                                    text = "${entry.killer} ${if (entry.headshot) "✦" else "▸"} ${entry.victim}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (entry.isPlayerKiller) AmberGoldBright else TextPrimary,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
                IconButton(
                    onClick = { paused = true },
                    modifier = Modifier
                        .background(HudGlass, CutCornerShape(6.dp))
                        .border(1.dp, TacticalBorder, CutCornerShape(6.dp))
                        .testTag("match_pause_button")
                ) {
                    Icon(Icons.Filled.Pause, contentDescription = stringResource(R.string.cd_pause), tint = TextPrimary)
                }
            }

            // Bottom-Left: Virtual Movement Joystick
            if (!paused && !hud.matchEnded) {
                VirtualJoystick(
                    onMove = { ix, iy ->
                        engine.moveInputX = ix
                        engine.moveInputY = iy
                    },
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 18.dp, bottom = 22.dp)
                        .size(134.dp)
                )
            }

            // Bottom-Center: Health Bar + Weapon Ammo Pill + Swap & Inspect
            Column(
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (hud.reloading) {
                    LinearProgressIndicator(
                        progress = { hud.reloadProgress },
                        color = AmberGold,
                        trackColor = HudScrim,
                        modifier = Modifier.width(150.dp).height(4.dp)
                    )
                }
                Row(
                    modifier = Modifier
                        .background(HudScrim, CutCornerShape(6.dp))
                        .border(1.dp, TacticalBorder.copy(alpha = 0.7f), CutCornerShape(6.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(hud.weaponName, style = MaterialTheme.typography.labelSmall, color = AmberGold)
                        Text(
                            text = "${hud.ammoInMag} / ${hud.reserveAmmo}",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (hud.ammoInMag <= hud.maxMag / 4) TeamRedLight else TextPrimary
                        )
                    }
                    Box(Modifier.width(1.dp).height(26.dp).background(TacticalBorder))
                    Column(modifier = Modifier.width(72.dp)) {
                        Text("HP ${hud.health}", style = MaterialTheme.typography.labelSmall, color = if (hud.health > 35) StatGreen else TeamRedLight)
                        LinearProgressIndicator(
                            progress = { (hud.health / 100f).coerceIn(0f, 1f) },
                            color = if (hud.health > 35) StatGreen else TeamRed,
                            trackColor = ObsidianBg,
                            modifier = Modifier.fillMaxWidth().height(5.dp)
                        )
                    }
                    IconButton(
                        onClick = { engine.swapRequested = true },
                        modifier = Modifier.testTag("hud_swap_button")
                    ) {
                        Icon(Icons.Filled.SwapHoriz, contentDescription = stringResource(R.string.cd_swap), tint = CyanTactical, modifier = Modifier.size(20.dp))
                    }
                    IconButton(
                        onClick = { engine.inspectRequested = true },
                        modifier = Modifier.testTag("hud_inspect_button")
                    ) {
                        Icon(Icons.Filled.Visibility, contentDescription = stringResource(R.string.cd_inspect), tint = TextSecondary, modifier = Modifier.size(18.dp))
                    }
                }
            }

            // Customizable Right Action Buttons (respecting user HUD editor positions & sizes!)
            if (!paused && !hud.matchEnded && hud.alive) {
                val firePos = if (settings.leftHandedFire) HudControlTransform(0.18f, 0.50f, settings.fireBtnPos.scale) else settings.fireBtnPos
                HudHoldButton(
                    pos = firePos, containerW = wPx, containerH = hPx, baseSizeDp = 76f,
                    accent = AmberGold, fillColor = AmberGold.copy(alpha = 0.28f),
                    testTag = "hud_fire_button",
                    onPressChange = { engine.firePressed = it }
                ) {
                    Icon(Icons.Filled.GpsFixed, contentDescription = stringResource(R.string.cd_fire), tint = AmberGoldBright, modifier = Modifier.size(30.dp))
                }

                HudHoldButton(
                    pos = settings.adsBtnPos, containerW = wPx, containerH = hPx, baseSizeDp = 56f,
                    accent = if (hud.adsBlend > 0.3f) CyanTactical else TextPrimary,
                    fillColor = if (hud.adsBlend > 0.3f) CyanTactical.copy(alpha = 0.35f) else HudGlass,
                    testTag = "hud_ads_button",
                    onPressChange = { engine.adsPressed = it }
                ) {
                    Icon(Icons.Filled.AdsClick, contentDescription = stringResource(R.string.cd_ads), tint = CyanTactical, modifier = Modifier.size(24.dp))
                }

                HudTapButton(
                    pos = settings.reloadBtnPos, containerW = wPx, containerH = hPx, baseSizeDp = 52f,
                    accent = TextPrimary, testTag = "hud_reload_button",
                    onClick = { engine.reloadRequested = true }
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = stringResource(R.string.cd_reload), tint = TextPrimary, modifier = Modifier.size(22.dp))
                }

                HudTapButton(
                    pos = settings.jumpBtnPos, containerW = wPx, containerH = hPx, baseSizeDp = 52f,
                    accent = TextPrimary, testTag = "hud_jump_button",
                    onClick = { engine.jumpRequested = true }
                ) {
                    Text("JMP", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                }

                HudTapButton(
                    pos = settings.crouchBtnPos, containerW = wPx, containerH = hPx, baseSizeDp = 52f,
                    accent = if (hud.crouching) AmberGold else TextPrimary,
                    testTag = "hud_crouch_button",
                    onClick = { engine.crouchToggle = !engine.crouchToggle }
                ) {
                    Text(if (hud.sprinting) "SLD" else "CRC", style = MaterialTheme.typography.labelSmall, color = if (hud.crouching) AmberGold else TextPrimary)
                }

                HudTapButton(
                    pos = settings.grenadeBtnPos, containerW = wPx, containerH = hPx, baseSizeDp = 50f,
                    accent = if (hud.grenades > 0) AmberGold else TextSecondary,
                    testTag = "hud_grenade_button",
                    onClick = { engine.grenadeRequested = true }
                ) {
                    Text("G${hud.grenades}", style = MaterialTheme.typography.labelSmall, color = if (hud.grenades > 0) AmberGoldBright else TextSecondary)
                }
            }
        }

        // 7. Respawn Countdown Overlay
        if (!hud.alive && !hud.matchEnded) {
            Box(
                modifier = Modifier.fillMaxSize().background(TeamRed.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                TacticalPanelCard(borderColor = TeamRed) {
                    Column(
                        modifier = Modifier.padding(horizontal = 30.dp, vertical = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("ELIMINATED", style = MaterialTheme.typography.displayMedium, color = TeamRedLight)
                        Text(
                            text = "REDEPLOYING IN ${"%.1f".format(hud.respawnSeconds)}s",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                    }
                }
            }
        }

        // 8. Pause Overlay
        if (paused && !hud.matchEnded) {
            Box(
                modifier = Modifier.fillMaxSize().background(ObsidianBg.copy(alpha = 0.72f)),
                contentAlignment = Alignment.Center
            ) {
                TacticalPanelCard(modifier = Modifier.width(340.dp), borderColor = AmberGold.copy(alpha = 0.6f)) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("MATCH PAUSED", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                        AmberDeployButton(
                            text = stringResource(R.string.action_resume),
                            icon = Icons.Filled.PlayArrow,
                            onClick = { paused = false },
                            testTag = "pause_resume_button",
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = onOpenSettings,
                            colors = ButtonDefaults.buttonColors(containerColor = TacticalSurface, contentColor = TextPrimary),
                            border = BorderStroke(1.dp, TacticalBorder),
                            shape = CutCornerShape(6.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pause_settings_button")
                        ) {
                            Icon(Icons.Filled.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.action_settings), style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedButton(
                            onClick = onExitToLobby,
                            border = BorderStroke(1.dp, TeamRedLight),
                            shape = CutCornerShape(6.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pause_exit_button")
                        ) {
                            Text(stringResource(R.string.action_quit_match), style = MaterialTheme.typography.labelLarge, color = TeamRedLight)
                        }
                    }
                }
            }
        }

        // 9. Match Complete MVP & Scoreboard Overlay
        if (hud.matchEnded) {
            MatchEndOverlay(hud = hud, onPlayAgain = onPlayAgain, onExit = onExitToLobby)
        }
    }
}

@Composable
private fun ScoreBanner(hud: HudSnapshot, modeLabel: String) {
    val mins = hud.timeRemainingSec / 60
    val secs = hud.timeRemainingSec % 60
    Row(
        modifier = Modifier
            .background(HudScrim, CutCornerShape(6.dp))
            .border(1.dp, TacticalBorder.copy(alpha = 0.8f), CutCornerShape(6.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("${hud.blueScore}", style = MaterialTheme.typography.titleLarge, color = TeamBlueLight)
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("%d:%02d".format(mins, secs), style = MaterialTheme.typography.labelMedium, color = TextPrimary)
            Text("$modeLabel · ${hud.scoreLimit}", style = MaterialTheme.typography.labelSmall, color = AmberGold)
        }
        Text("${hud.redScore}", style = MaterialTheme.typography.titleLarge, color = TeamRedLight)
    }
}

@Composable
private fun TacticalMinimap(hud: HudSnapshot, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .background(HudScrim, CutCornerShape(6.dp))
            .border(1.dp, TacticalBorder.copy(alpha = 0.9f), CutCornerShape(6.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(4.dp)) {
            val w = size.width
            val h = size.height
            // Tactical radar grid
            drawLine(TacticalBorder.copy(alpha = 0.45f), Offset(w * 0.5f, 0f), Offset(w * 0.5f, h), 1f)
            drawLine(TacticalBorder.copy(alpha = 0.45f), Offset(0f, h * 0.5f), Offset(w, h * 0.5f), 1f)

            if (hud.hardpointActive) {
                drawCircle(
                    color = AmberGold.copy(alpha = 0.55f),
                    radius = 9f,
                    center = Offset(hud.hardpointXFrac * w, hud.hardpointZFrac * h),
                    style = Stroke(2f)
                )
            }
            hud.minimapDots.forEach { d ->
                val c = if (d.isAlly) TeamBlueLight else TeamRedLight
                drawCircle(c, radius = if (d.isFiring) 5.5f else 4f, center = Offset(d.xFrac * w, d.zFrac * h))
            }
            // Local player directional arrow
            val px = hud.playerXFrac * w
            val pz = hud.playerZFrac * h
            drawCircle(AmberGoldBright, radius = 5.2f, center = Offset(px, pz))
            drawLine(
                color = AmberGoldBright,
                start = Offset(px, pz),
                end = Offset(px + sin(hud.playerYaw) * 11f, pz + cos(hud.playerYaw) * 11f),
                strokeWidth = 2.5f
            )
        }
    }
}

@Composable
private fun DynamicCrosshairAndHitmarker(hud: HudSnapshot) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(64.dp)) {
            val cx = size.width * 0.5f
            val cy = size.height * 0.5f
            val gap = (7f * hud.crosshairSpread).coerceIn(5f, 22f)
            val len = 9f
            val color = if (hud.targetOnCrosshair) TeamRedLight else HudCrosshair
            // 4-line dynamic reticle
            drawLine(color, Offset(cx - gap - len, cy), Offset(cx - gap, cy), 2.5f)
            drawLine(color, Offset(cx + gap, cy), Offset(cx + gap + len, cy), 2.5f)
            drawLine(color, Offset(cx, cy - gap - len), Offset(cx, cy - gap), 2.5f)
            drawLine(color, Offset(cx, cy + gap), Offset(cx, cy + gap + len), 2.5f)
            drawCircle(color, radius = 2.2f, center = Offset(cx, cy))

            // Iconic CODM diagonal X hitmarker
            if (hud.hitmarkerAlpha > 0.05f) {
                val hmCol = (if (hud.hitmarkerCrit) HitMarkerRed else Color.White).copy(alpha = hud.hitmarkerAlpha)
                val s = 6f
                val e = 15f
                val stroke = if (hud.hitmarkerCrit) 3.8f else 2.8f
                drawLine(hmCol, Offset(cx - e, cy - e), Offset(cx - s, cy - s), stroke)
                drawLine(hmCol, Offset(cx + s, cy - s), Offset(cx + e, cy - e), stroke)
                drawLine(hmCol, Offset(cx - e, cy + e), Offset(cx - s, cy + s), stroke)
                drawLine(hmCol, Offset(cx + s, cy + s), Offset(cx + e, cy + e), stroke)
            }
        }
    }
}

@Composable
private fun SniperScopeOverlay(magLabel: String) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f
        val r = size.minDimension * 0.44f
        drawRect(Color.Black.copy(alpha = 0.96f), topLeft = Offset.Zero, size = Size(cx - r, size.height))
        drawRect(Color.Black.copy(alpha = 0.96f), topLeft = Offset(cx + r, 0f), size = Size(size.width - (cx + r), size.height))
        drawCircle(Color.Black, radius = r, center = Offset(cx, cy), style = Stroke(width = size.maxDimension * 0.25f))
        drawCircle(AmberGold.copy(alpha = 0.55f), radius = r, center = Offset(cx, cy), style = Stroke(3f))
        drawLine(Color.Black, Offset(cx - r, cy), Offset(cx + r, cy), 2f)
        drawLine(Color.Black, Offset(cx, cy - r), Offset(cx, cy + r), 2f)
        for (i in 1..4) {
            val d = i * 28f
            drawLine(Color.Black, Offset(cx - 8f, cy + d), Offset(cx + 8f, cy + d), 2f)
            drawLine(Color.Black, Offset(cx - 8f, cy - d), Offset(cx + 8f, cy - d), 1.5f)
        }
        drawCircle(HitMarkerRed, radius = 3.5f, center = Offset(cx, cy))
    }
    Box(modifier = Modifier.fillMaxSize().padding(top = 64.dp), contentAlignment = Alignment.TopCenter) {
        Text("OPTIC $magLabel", style = MaterialTheme.typography.labelSmall, color = AmberGold)
    }
}

@Composable
private fun DamageVignetteAndArcs(hud: HudSnapshot) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        if (hud.damageFlashAlpha > 0.02f) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Transparent, TeamRed.copy(alpha = hud.damageFlashAlpha * 0.65f)),
                    center = center,
                    radius = size.maxDimension * 0.62f
                )
            )
        }
        val r = size.minDimension * 0.28f
        hud.damageIndicators.forEach { ind ->
            val deg = Math.toDegrees(ind.angleRad.toDouble()).toFloat() - 90f
            drawArc(
                color = TeamRedLight.copy(alpha = (ind.timer / 1.1f).coerceIn(0f, 1f)),
                startAngle = deg - 18f,
                sweepAngle = 36f,
                useCenter = false,
                topLeft = Offset(center.x - r, center.y - r),
                size = Size(r * 2f, r * 2f),
                style = Stroke(width = 10f)
            )
        }
    }
}

@Composable
private fun VirtualJoystick(
    onMove: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var knob by remember { mutableStateOf(Offset.Zero) }
    val maxRadius = 110f

    Box(
        modifier = modifier
            .background(HudGlass, CircleShape)
            .border(1.5.dp, TacticalBorder.copy(alpha = 0.85f), CircleShape)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val raw = knob + dragAmount
                        val len = hypot(raw.x, raw.y)
                        knob = if (len > maxRadius) raw * (maxRadius / len) else raw
                        onMove((knob.x / maxRadius).coerceIn(-1f, 1f), (-knob.y / maxRadius).coerceIn(-1f, 1f))
                    },
                    onDragEnd = { knob = Offset.Zero; onMove(0f, 0f) },
                    onDragCancel = { knob = Offset.Zero; onMove(0f, 0f) }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .offset { IntOffset(knob.x.roundToInt(), knob.y.roundToInt()) }
                .size(54.dp)
                .background(AmberGold.copy(alpha = 0.42f), CircleShape)
                .border(2.dp, AmberGoldBright, CircleShape)
        )
    }
}

@Composable
private fun HudHoldButton(
    pos: HudControlTransform,
    containerW: Float,
    containerH: Float,
    baseSizeDp: Float,
    accent: Color,
    fillColor: Color,
    testTag: String,
    onPressChange: (Boolean) -> Unit,
    content: @Composable () -> Unit
) {
    val sizeDp = (baseSizeDp * pos.scale).coerceAtLeast(48f).dp
    val halfPx = with(LocalDensity.current) { (sizeDp * 0.5f).toPx() }
    val xPx = (pos.xFraction * containerW - halfPx).roundToInt()
    val yPx = (pos.yFraction * containerH - halfPx).roundToInt()

    Surface(
        shape = CircleShape,
        color = fillColor,
        border = BorderStroke(2.dp, accent.copy(alpha = 0.9f)),
        modifier = Modifier
            .offset { IntOffset(xPx, yPx) }
            .size(sizeDp)
            .pointerInput(testTag) {
                detectTapGestures(
                    onPress = {
                        onPressChange(true)
                        try {
                            tryAwaitRelease()
                        } finally {
                            onPressChange(false)
                        }
                    }
                )
            }
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) { content() }
    }
}

@Composable
private fun HudTapButton(
    pos: HudControlTransform,
    containerW: Float,
    containerH: Float,
    baseSizeDp: Float,
    accent: Color,
    testTag: String,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    val sizeDp = (baseSizeDp * pos.scale).coerceAtLeast(48f).dp
    val halfPx = with(LocalDensity.current) { (sizeDp * 0.5f).toPx() }
    val xPx = (pos.xFraction * containerW - halfPx).roundToInt()
    val yPx = (pos.yFraction * containerH - halfPx).roundToInt()

    Surface(
        shape = CircleShape,
        color = HudGlass,
        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.85f)),
        modifier = Modifier
            .offset { IntOffset(xPx, yPx) }
            .size(sizeDp)
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) { content() }
    }
}

@Composable
private fun MatchEndOverlay(
    hud: HudSnapshot,
    onPlayAgain: () -> Unit,
    onExit: () -> Unit
) {
    Box(
        modifier = Modifier.fillMaxSize().background(ObsidianBg.copy(alpha = 0.84f)),
        contentAlignment = Alignment.Center
    ) {
        TacticalPanelCard(
            modifier = Modifier.width(560.dp),
            borderColor = if (hud.victory) AmberGold else TeamRed
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (hud.victory) "VICTORY" else "DEFEAT",
                    style = MaterialTheme.typography.displayLarge,
                    color = if (hud.victory) AmberGoldBright else TeamRedLight
                )
                Text(
                    text = "SCORE ${hud.blueScore} - ${hud.redScore}  ·  +${hud.xpEarned} XP  ·  ${hud.kills}K / ${hud.deaths}D",
                    style = MaterialTheme.typography.labelMedium,
                    color = CyanTactical
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                    hud.scoreboard.take(6).forEach { row ->
                        val isBlue = row.team == CombatTeam.BLUE
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    if (row.isPlayer) AmberGold.copy(alpha = 0.18f) else TacticalSurface.copy(alpha = 0.8f),
                                    CutCornerShape(4.dp)
                                )
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = row.callsign + if (row.isBot) " [BOT]" else "",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (row.isPlayer) AmberGoldBright else if (isBlue) TeamBlueLight else TeamRedLight
                            )
                            Text("${row.kills} K  /  ${row.deaths} D", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = onExit,
                        border = BorderStroke(1.dp, TacticalBorder),
                        shape = CutCornerShape(6.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("end_exit_button")
                    ) {
                        Text(stringResource(R.string.action_quit_match), style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                    }
                    AmberDeployButton(
                        text = stringResource(R.string.action_play_again),
                        onClick = onPlayAgain,
                        testTag = "end_play_again_button",
                        modifier = Modifier.weight(1f).height(48.dp)
                    )
                }
            }
        }
    }
}
