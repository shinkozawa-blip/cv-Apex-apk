package com.example.game.ui.screens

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.R
import com.example.game.data.BotDifficulty
import com.example.game.data.GameCatalog
import com.example.game.data.GameMode
import com.example.game.ui.components.AmberDeployButton
import com.example.game.ui.components.TacticalChip
import com.example.game.ui.components.TacticalPanelCard
import com.example.game.ui.components.TacticalTopBar
import com.example.ui.theme.AmberGold
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TacticalSurface
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun OfflineSetupScreen(
    selectedMapId: String,
    selectedMode: GameMode,
    selectedDifficulty: BotDifficulty,
    onSelectMap: (String) -> Unit,
    onSelectMode: (GameMode) -> Unit,
    onSelectDifficulty: (BotDifficulty) -> Unit,
    onStartMatch: () -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        TacticalTopBar(
            title = "OFFLINE BOT MULTIPLAYER",
            subtitle = "Zero-latency local skirmish · AI tactical squadmates & enemies",
            onBack = onBack
        )

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Left: Map Selection Cards with generated artwork
            Column(
                modifier = Modifier.weight(1.3f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("SELECT ARENA", style = MaterialTheme.typography.labelLarge, color = AmberGold)
                Row(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GameCatalog.maps.forEach { map ->
                        val isSelected = map.id == selectedMapId
                        Surface(
                            shape = CutCornerShape(8.dp),
                            color = TacticalSurface,
                            border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) AmberGold else TacticalBorder),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .clip(CutCornerShape(8.dp))
                                .clickable { onSelectMap(map.id) }
                                .testTag("map_select_${map.id}")
                        ) {
                            Box {
                                Image(
                                    painter = painterResource(
                                        id = if (map.id == "overpass") R.drawable.img_map_overpass_1797980979538
                                        else R.drawable.img_map_killhouse_1797980975851
                                    ),
                                    contentDescription = map.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(listOf(Color.Transparent, ObsidianBg.copy(alpha = 0.90f)))
                                        )
                                )
                                if (isSelected) {
                                    Icon(
                                        Icons.Filled.CheckCircle,
                                        contentDescription = "Selected",
                                        tint = AmberGold,
                                        modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)
                                    )
                                }
                                Column(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(10.dp)
                                ) {
                                    Text(map.name, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                                    Text(map.subtitle, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                }
                            }
                        }
                    }
                }
            }

            // Right: Mode + Bot Difficulty + Deploy
            TacticalPanelCard(
                modifier = Modifier.weight(0.9f),
                borderColor = AmberGold.copy(alpha = 0.35f)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(14.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("GAME MODE", style = MaterialTheme.typography.labelLarge, color = AmberGold)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            GameMode.entries.forEach { mode ->
                                TacticalChip(
                                    label = mode.shortLabel,
                                    selected = selectedMode == mode,
                                    onClick = { onSelectMode(mode) },
                                    testTag = "mode_chip_${mode.name.lowercase()}",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        Text(
                            text = when (selectedMode) {
                                GameMode.TDM -> "5v5-style squad combat · First team to ${selectedMode.defaultScoreLimit} eliminations."
                                GameMode.FFA -> "Every operator for themselves · First to ${selectedMode.defaultScoreLimit} kills wins."
                                GameMode.HARDPOINT -> "Capture & hold the rotating 3D holographic zone to score points."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )

                        Spacer(Modifier.height(4.dp))
                        Text("BOT DIFFICULTY", style = MaterialTheme.typography.labelLarge, color = AmberGold)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            BotDifficulty.entries.forEach { diff ->
                                TacticalChip(
                                    label = diff.label.take(4),
                                    selected = selectedDifficulty == diff,
                                    onClick = { onSelectDifficulty(diff) },
                                    testTag = "diff_chip_${diff.name.lowercase()}",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        Text(
                            text = "${selectedDifficulty.label} AI · Reaction ${selectedDifficulty.reactionMs}ms · Strafe & cover tactics",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }

                    AmberDeployButton(
                        text = stringResource(R.string.action_start_match),
                        icon = Icons.Filled.PlayArrow,
                        onClick = onStartMatch,
                        testTag = "offline_start_button",
                        modifier = Modifier.fillMaxWidth().height(54.dp)
                    )
                }
            }
        }
    }
}
