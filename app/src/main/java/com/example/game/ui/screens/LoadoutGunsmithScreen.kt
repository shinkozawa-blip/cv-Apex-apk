package com.example.game.ui.screens

import android.annotation.SuppressLint
import android.graphics.PixelFormat
import android.opengl.GLSurfaceView
import android.view.MotionEvent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.game.data.AttachmentSlot
import com.example.game.data.GameCatalog
import com.example.game.data.LoadoutState
import com.example.game.engine.GunsmithPreviewRenderer
import com.example.game.ui.components.TacticalChip
import com.example.game.ui.components.TacticalPanelCard
import com.example.game.ui.components.TacticalTopBar
import com.example.game.ui.components.WeaponStatBar
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberGoldBright
import com.example.ui.theme.CyanTactical
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TacticalSurface
import com.example.ui.theme.TacticalSurfaceHigh
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@SuppressLint("ClickableViewAccessibility")
@Composable
fun LoadoutGunsmithScreen(
    loadouts: List<LoadoutState>,
    activeSlot: Int,
    onSelectSlot: (Int) -> Unit,
    onUpdateLoadout: (LoadoutState) -> Unit,
    onBack: () -> Unit
) {
    val curLoadout = loadouts.getOrElse(activeSlot) { GameCatalog.defaultLoadouts.first() }
    val curWeapon = GameCatalog.weaponById(curLoadout.primaryWeaponId)
    val baseStats = remember(curWeapon.id) { GameCatalog.computeStats(curWeapon, curLoadout, applyAttachments = false) }
    val modStats = remember(curLoadout) { GameCatalog.computeStats(curWeapon, curLoadout, applyAttachments = true) }

    var editingMode by remember { mutableStateOf("ATTACHMENTS") } // ATTACHMENTS | PRIMARY | SECONDARY
    var activeAttSlot by remember { mutableStateOf(AttachmentSlot.OPTIC) }
    val previewRenderer = remember { GunsmithPreviewRenderer() }
    previewRenderer.loadout = curLoadout

    Box(modifier = Modifier.fillMaxSize().background(ObsidianBg)) {
        Image(
            painter = painterResource(id = R.drawable.img_gunsmith_bg_1797980977494),
            contentDescription = stringResource(R.string.cd_gunsmith_bg),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(listOf(ObsidianBg.copy(alpha = 0.72f), ObsidianBg.copy(alpha = 0.35f), ObsidianBg.copy(alpha = 0.88f)))
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            TacticalTopBar(
                title = "GUNSMITH & LOADOUT",
                subtitle = "Drag 3D weapon to inspect · ${curWeapon.name}",
                onBack = onBack,
                trailing = {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        for (i in 0 until 5) {
                            TacticalChip(
                                label = "L${i + 1}",
                                selected = activeSlot == i,
                                onClick = { onSelectSlot(i) },
                                testTag = "loadout_slot_$i"
                            )
                        }
                    }
                }
            )

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Left + Center: Interactive 3D Turntable Weapon Preview + Live Stat Bars
                Column(
                    modifier = Modifier.weight(1.25f).fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Weapon Header rendered above GL surface so it is never occluded
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp)
                    ) {
                        Text(curWeapon.weaponClass.label.uppercase(), style = MaterialTheme.typography.labelSmall, color = AmberGold)
                        Text(curWeapon.name, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                        Text(
                            text = "MAG ${modStats.magSize}/${modStats.reserveAmmo} · RLD ${"%.2f".format(modStats.reloadSeconds)}s · ${if (modStats.suppressed) "SUPPRESSED" else "UNSUPPRESSED"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = CyanTactical
                        )
                    }

                    val lifecycleOwner = LocalLifecycleOwner.current
                    var previewGlView by remember { mutableStateOf<GLSurfaceView?>(null) }
                    DisposableEffect(lifecycleOwner, previewGlView) {
                        val observer = LifecycleEventObserver { _, event ->
                            when (event) {
                                Lifecycle.Event.ON_RESUME -> previewGlView?.onResume()
                                Lifecycle.Event.ON_PAUSE -> previewGlView?.onPause()
                                else -> Unit
                            }
                        }
                        lifecycleOwner.lifecycle.addObserver(observer)
                        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clip(CutCornerShape(8.dp))
                    ) {
                        AndroidView(
                            factory = { ctx ->
                                var lastX = 0f
                                var lastY = 0f
                                GLSurfaceView(ctx).apply {
                                    setEGLContextClientVersion(2)
                                    setEGLConfigChooser(8, 8, 8, 8, 16, 0)
                                    holder.setFormat(PixelFormat.TRANSLUCENT)
                                    setZOrderMediaOverlay(true)
                                    setRenderer(previewRenderer)
                                    renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
                                    setOnTouchListener { _, ev ->
                                        when (ev.actionMasked) {
                                            MotionEvent.ACTION_DOWN -> {
                                                lastX = ev.x; lastY = ev.y
                                                previewRenderer.autoSpin = false
                                            }
                                            MotionEvent.ACTION_MOVE -> {
                                                val dx = ev.x - lastX
                                                val dy = ev.y - lastY
                                                lastX = ev.x; lastY = ev.y
                                                previewRenderer.yawDeg += dx * 0.45f
                                                previewRenderer.pitchDeg = (previewRenderer.pitchDeg + dy * 0.25f).coerceIn(-30f, 30f)
                                            }
                                            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                                                previewRenderer.autoSpin = true
                                            }
                                        }
                                        true
                                    }
                                    previewGlView = this
                                }
                            },
                            update = { _ -> previewRenderer.loadout = curLoadout },
                            modifier = Modifier.fillMaxSize().testTag("gunsmith_3d_preview")
                        )
                    }

                    // Live Weapon Stats Comparison Card
                    TacticalPanelCard(borderColor = AmberGold.copy(alpha = 0.35f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                WeaponStatBar("DAMAGE", modStats.statDamage, baseStats.statDamage)
                                WeaponStatBar("FIRE RATE", modStats.statFireRate, baseStats.statFireRate)
                                WeaponStatBar("ACCURACY", modStats.statAccuracy, baseStats.statAccuracy)
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                WeaponStatBar("MOBILITY", modStats.statMobility, baseStats.statMobility)
                                WeaponStatBar("RANGE", modStats.statRange, baseStats.statRange)
                                WeaponStatBar("CONTROL", modStats.statControl, baseStats.statControl)
                            }
                        }
                    }
                }

                // Right: Mode Tabs + Weapon / Attachment Selector
                TacticalPanelCard(
                    modifier = Modifier.weight(1.0f).fillMaxHeight(),
                    borderColor = TacticalBorder
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            TacticalChip("PARTS", editingMode == "ATTACHMENTS", { editingMode = "ATTACHMENTS" }, "tab_parts", modifier = Modifier.weight(1f))
                            TacticalChip("PRIMARY", editingMode == "PRIMARY", { editingMode = "PRIMARY" }, "tab_primary", modifier = Modifier.weight(1f))
                            TacticalChip("SIDEARM", editingMode == "SECONDARY", { editingMode = "SECONDARY" }, "tab_secondary", modifier = Modifier.weight(1f))
                        }

                        when (editingMode) {
                            "ATTACHMENTS" -> {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(AttachmentSlot.entries) { slot ->
                                        val selected = activeAttSlot == slot
                                        TacticalChip(
                                            label = slot.label,
                                            selected = selected,
                                            accent = CyanTactical,
                                            onClick = { activeAttSlot = slot },
                                            testTag = "att_slot_${slot.name.lowercase()}"
                                        )
                                    }
                                }
                                val options = GameCatalog.attachmentsForSlot(activeAttSlot)
                                val currentId = curLoadout.attachmentFor(activeAttSlot)
                                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                                    items(options, key = { it.id }) { att ->
                                        val isEquipped = att.id == currentId
                                        Surface(
                                            shape = CutCornerShape(6.dp),
                                            color = if (isEquipped) AmberGold.copy(alpha = 0.16f) else TacticalSurfaceHigh,
                                            border = BorderStroke(if (isEquipped) 1.5.dp else 1.dp, if (isEquipped) AmberGold else TacticalBorder),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(CutCornerShape(6.dp))
                                                .clickable { onUpdateLoadout(curLoadout.withAttachment(activeAttSlot, att.id)) }
                                                .testTag("att_opt_${att.id}")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(att.name.uppercase(), style = MaterialTheme.typography.labelLarge, color = if (isEquipped) AmberGoldBright else TextPrimary)
                                                    Text(att.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                                }
                                                Spacer(Modifier.width(8.dp))
                                                Text(
                                                    text = if (isEquipped) "EQUIPPED" else att.shortCode,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (isEquipped) AmberGoldBright else CyanTactical
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            "PRIMARY" -> {
                                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                                    items(GameCatalog.primaryWeapons, key = { it.id }) { w ->
                                        val equipped = w.id == curLoadout.primaryWeaponId
                                        Surface(
                                            shape = CutCornerShape(6.dp),
                                            color = if (equipped) AmberGold.copy(alpha = 0.16f) else TacticalSurfaceHigh,
                                            border = BorderStroke(if (equipped) 1.5.dp else 1.dp, if (equipped) AmberGold else TacticalBorder),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(CutCornerShape(6.dp))
                                                .clickable { onUpdateLoadout(curLoadout.copy(primaryWeaponId = w.id)) }
                                                .testTag("primary_weapon_${w.id}")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column {
                                                    Text(w.name, style = MaterialTheme.typography.titleMedium, color = if (equipped) AmberGoldBright else TextPrimary)
                                                    Text("${w.weaponClass.label} · ${w.fireRateRpm} RPM · DMG ${w.damage.toInt()}${if (w.pellets > 1) "×${w.pellets}" else ""}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                                }
                                                if (equipped) Text("ACTIVE", style = MaterialTheme.typography.labelSmall, color = AmberGold)
                                            }
                                        }
                                    }
                                }
                            }

                            else -> {
                                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                                    items(GameCatalog.secondaryWeapons, key = { it.id }) { w ->
                                        val equipped = w.id == curLoadout.secondaryWeaponId
                                        Surface(
                                            shape = CutCornerShape(6.dp),
                                            color = if (equipped) CyanTactical.copy(alpha = 0.16f) else TacticalSurfaceHigh,
                                            border = BorderStroke(if (equipped) 1.5.dp else 1.dp, if (equipped) CyanTactical else TacticalBorder),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(CutCornerShape(6.dp))
                                                .clickable { onUpdateLoadout(curLoadout.copy(secondaryWeaponId = w.id)) }
                                                .testTag("secondary_weapon_${w.id}")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column {
                                                    Text(w.name, style = MaterialTheme.typography.titleMedium, color = if (equipped) CyanTactical else TextPrimary)
                                                    Text("Sidearm · MAG ${w.magSize} · DMG ${w.damage.toInt()}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                                }
                                                if (equipped) Text("ACTIVE", style = MaterialTheme.typography.labelSmall, color = CyanTactical)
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
    }
}
