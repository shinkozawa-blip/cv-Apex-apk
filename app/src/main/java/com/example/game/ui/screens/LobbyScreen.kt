package com.example.game.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.AppScreen
import com.example.game.data.GameCatalog
import com.example.game.data.GameMode
import com.example.game.data.LoadoutState
import com.example.game.data.LocalProfileStats
import com.example.game.ui.components.AmberDeployButton
import com.example.game.ui.components.TacticalMenuTile
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberGoldBright
import com.example.ui.theme.CyanTactical
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.StatGreen
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TacticalSurface
import com.example.ui.theme.TacticalSurfaceBright
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun LobbyScreen(
    profile: LocalProfileStats,
    activeLoadout: LoadoutState,
    selectedMapId: String,
    selectedMode: GameMode,
    isSignedIn: Boolean,
    onNavigate: (AppScreen) -> Unit,
    onQuickDeployOffline: () -> Unit
) {
    val mapDef = GameCatalog.mapById(selectedMapId)
    val weapon = GameCatalog.weaponById(activeLoadout.primaryWeaponId)
    val operator = GameCatalog.operatorById(activeLoadout.operatorId)
    val kd = if (profile.deaths > 0) "%.2f".format(profile.kills.toFloat() / profile.deaths) else "${profile.kills}.00"
    val xpProgress = (profile.xp % 1000L) / 1000f

    Box(modifier = Modifier.fillMaxSize().background(ObsidianBg)) {
        // Full-bleed cinematic lobby key art
        Image(
            painter = painterResource(id = R.drawable.img_lobby_hero_1797980975398),
            contentDescription = stringResource(R.string.cd_lobby_hero),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        // Dramatic tactical gradient vignette leaving right-side operators crisp & visible
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to ObsidianBg.copy(alpha = 0.94f),
                        0.42f to ObsidianBg.copy(alpha = 0.72f),
                        0.72f to ObsidianBg.copy(alpha = 0.22f),
                        1.0f to ObsidianBg.copy(alpha = 0.45f)
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to ObsidianBg.copy(alpha = 0.78f),
                        0.22f to Color.Transparent,
                        0.78f to Color.Transparent,
                        1.0f to ObsidianBg.copy(alpha = 0.90f)
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // TOP BAR: Player Profile Banner + Status + Settings button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Callsign & Level Card
                Surface(
                    shape = CutCornerShape(6.dp),
                    color = TacticalSurface.copy(alpha = 0.86f),
                    border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .clip(CutCornerShape(6.dp))
                        .clickable { onNavigate(AppScreen.OPERATORS) }
                        .testTag("profile_banner_card")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .background(AmberGold.copy(alpha = 0.2f), CutCornerShape(4.dp))
                                .border(1.dp, AmberGold, CutCornerShape(4.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "LV${profile.level}",
                                style = MaterialTheme.typography.labelMedium,
                                color = AmberGoldBright
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.width(156.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = profile.callsign,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextPrimary,
                                    maxLines = 1
                                )
                                Text(
                                    text = "K/D $kd",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AmberGold
                                )
                            }
                            Spacer(Modifier.height(3.dp))
                            LinearProgressIndicator(
                                progress = { xpProgress },
                                modifier = Modifier.fillMaxWidth().height(4.dp),
                                color = AmberGold,
                                trackColor = TacticalSurfaceBright
                            )
                        }
                    }
                }

                // Right cluster: Cloud/Offline badge + Settings
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = CutCornerShape(4.dp),
                        color = TacticalSurface.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, if (isSignedIn) StatGreen.copy(alpha = 0.6f) else TacticalBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .background(if (isSignedIn) StatGreen else TextMuted, CutCornerShape(4.dp))
                            )
                            Text(
                                text = if (isSignedIn) "ONLINE READY" else "OFFLINE MODE",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSignedIn) StatGreen else TextSecondary
                            )
                        }
                    }

                    IconButton(
                        onClick = { onNavigate(AppScreen.SETTINGS) },
                        modifier = Modifier
                            .background(TacticalSurface.copy(alpha = 0.88f), CutCornerShape(6.dp))
                            .border(1.dp, TacticalBorder, CutCornerShape(6.dp))
                            .testTag("lobby_settings_button")
                    ) {
                        Icon(
                            Icons.Filled.Settings,
                            contentDescription = stringResource(R.string.cd_settings),
                            tint = TextPrimary
                        )
                    }
                }
            }

            // MIDDLE ROW: Left Menu Column + Right Bottom Map/Deploy
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left Navigation Column
                Column(
                    modifier = Modifier.width(248.dp).fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "ZERO BREACH",
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontSize = 32.sp,
                                letterSpacing = 3.sp
                            ),
                            color = TextPrimary
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.width(24.dp).height(2.dp).background(AmberGold))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.tagline),
                                style = MaterialTheme.typography.labelSmall,
                                color = AmberGold
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        TacticalMenuTile(
                            title = stringResource(R.string.action_offline),
                            subtitle = "Instant Bot Multiplayer · No Login",
                            icon = Icons.Filled.WifiOff,
                            accent = AmberGold,
                            testTag = "nav_offline_button",
                            onClick = { onNavigate(AppScreen.OFFLINE_SETUP) }
                        )
                        TacticalMenuTile(
                            title = stringResource(R.string.action_online),
                            subtitle = if (isSignedIn) "Live Rooms & Squad Sync" else "Sign in with Google",
                            icon = Icons.Filled.Public,
                            accent = CyanTactical,
                            testTag = "nav_online_button",
                            onClick = { onNavigate(AppScreen.ONLINE_HUB) }
                        )
                        TacticalMenuTile(
                            title = stringResource(R.string.action_gunsmith),
                            subtitle = "${weapon.name} · 7 Attachment Slots",
                            icon = Icons.Filled.Build,
                            accent = AmberGoldBright,
                            testTag = "nav_gunsmith_button",
                            onClick = { onNavigate(AppScreen.LOADOUT) }
                        )
                        TacticalMenuTile(
                            title = stringResource(R.string.action_operators),
                            subtitle = "${operator.name} · ${operator.role}",
                            icon = Icons.Filled.Person,
                            accent = TextPrimary,
                            testTag = "nav_operators_button",
                            onClick = { onNavigate(AppScreen.OPERATORS) }
                        )
                    }
                }

                // Bottom-Right Quick Info & Primary DEPLOY Action
                Column(
                    modifier = Modifier.fillMaxHeight(),
                    verticalArrangement = Arrangement.Bottom,
                    horizontalAlignment = Alignment.End
                ) {
                    // Active Operator & Loadout Pill
                    Surface(
                        shape = CutCornerShape(6.dp),
                        color = ObsidianBg.copy(alpha = 0.78f),
                        border = BorderStroke(1.dp, TacticalBorder.copy(alpha = 0.8f)),
                        modifier = Modifier.padding(bottom = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Filled.Shield, contentDescription = null, tint = AmberGold, modifier = Modifier.size(16.dp))
                            Text(
                                text = "${activeLoadout.name} · ${weapon.name}",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary
                            )
                            Icon(Icons.Filled.Groups, contentDescription = null, tint = CyanTactical, modifier = Modifier.size(16.dp))
                            Text(
                                text = "${profile.wins}W / ${profile.matchesPlayed}M",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Mini Map Selector Card
                        Surface(
                            shape = CutCornerShape(6.dp),
                            color = TacticalSurface.copy(alpha = 0.90f),
                            border = BorderStroke(1.dp, TacticalBorder),
                            modifier = Modifier
                                .width(172.dp)
                                .height(64.dp)
                                .clip(CutCornerShape(6.dp))
                                .clickable { onNavigate(AppScreen.OFFLINE_SETUP) }
                                .testTag("lobby_map_card")
                        ) {
                            Box {
                                Image(
                                    painter = painterResource(
                                        id = if (selectedMapId == "overpass") R.drawable.img_map_overpass_1797980979538
                                        else R.drawable.img_map_killhouse_1797980975851
                                    ),
                                    contentDescription = if (selectedMapId == "overpass")
                                        stringResource(R.string.cd_map_overpass)
                                    else stringResource(R.string.cd_map_killhouse),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(listOf(Color.Transparent, ObsidianBg.copy(alpha = 0.88f)))
                                        )
                                )
                                Column(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(horizontal = 8.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = selectedMode.label.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AmberGold
                                    )
                                    Text(
                                        text = mapDef.name,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = TextPrimary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        // Primary DEPLOY CTA
                        AmberDeployButton(
                            text = stringResource(R.string.action_deploy),
                            icon = Icons.Filled.PlayArrow,
                            onClick = onQuickDeployOffline,
                            testTag = "lobby_deploy_button",
                            modifier = Modifier.height(64.dp).width(178.dp)
                        )
                    }
                }
            }
        }
    }
}
