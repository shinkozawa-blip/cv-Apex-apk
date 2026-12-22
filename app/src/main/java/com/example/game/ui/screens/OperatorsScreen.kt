package com.example.game.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.game.data.GameCatalog
import com.example.game.data.LocalProfileStats
import com.example.game.ui.components.AmberDeployButton
import com.example.game.ui.components.TacticalPanelCard
import com.example.game.ui.components.TacticalTopBar
import com.example.ui.theme.AmberGold
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TacticalSurface
import com.example.ui.theme.TacticalSurfaceHigh
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun OperatorsScreen(
    profile: LocalProfileStats,
    onSelectOperator: (String) -> Unit,
    onUpdateCallsign: (String) -> Unit,
    onBack: () -> Unit
) {
    var draftCallsign by remember(profile.callsign) { mutableStateOf(profile.callsign) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        TacticalTopBar(
            title = "OPERATORS & CALLSIGN",
            subtitle = "Choose your 3D articulated human operator skin",
            onBack = onBack
        )

        Column(
            modifier = Modifier.fillMaxSize().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GameCatalog.operators.forEach { op ->
                    val selected = profile.operatorId == op.id
                    val accent = Color(op.accentColor[0], op.accentColor[1], op.accentColor[2])
                    val uniform = Color(op.uniformColor[0], op.uniformColor[1], op.uniformColor[2])
                    val vest = Color(op.vestColor[0], op.vestColor[1], op.vestColor[2])
                    val visor = Color(op.visorColor[0], op.visorColor[1], op.visorColor[2])
                    Surface(
                        shape = CutCornerShape(8.dp),
                        color = if (selected) accent.copy(alpha = 0.14f) else TacticalSurface,
                        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) accent else TacticalBorder),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .clip(CutCornerShape(8.dp))
                            .clickable { onSelectOperator(op.id) }
                            .testTag("operator_card_${op.id}")
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(12.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(op.name, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                                if (selected) Icon(Icons.Filled.CheckCircle, contentDescription = "Equipped", tint = accent)
                            }

                            // Stylized tactical gear swatch preview emblem
                            Box(
                                modifier = Modifier
                                    .size(92.dp)
                                    .background(
                                        Brush.radialGradient(listOf(uniform, vest, ObsidianBg)),
                                        CutCornerShape(12.dp)
                                    )
                                    .border(1.5.dp, accent.copy(alpha = 0.75f), CutCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .width(42.dp)
                                            .height(14.dp)
                                            .background(visor, CutCornerShape(3.dp))
                                            .border(1.dp, Color.White.copy(alpha = 0.35f), CutCornerShape(3.dp))
                                    )
                                    Icon(Icons.Filled.Shield, contentDescription = null, tint = accent, modifier = Modifier.size(34.dp))
                                }
                            }

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(op.role.uppercase(), style = MaterialTheme.typography.labelSmall, color = accent)
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = if (selected) "EQUIPPED" else "TAP TO EQUIP",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) accent else TextSecondary
                                )
                            }
                        }
                    }
                }
            }

            // Callsign Editor Bar
            TacticalPanelCard(borderColor = AmberGold.copy(alpha = 0.4f)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("OPERATOR CALLSIGN", style = MaterialTheme.typography.labelLarge, color = AmberGold)
                    OutlinedTextField(
                        value = draftCallsign,
                        onValueChange = { if (it.length <= 20) draftCallsign = it.uppercase() },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AmberGold,
                            unfocusedBorderColor = TacticalBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedContainerColor = TacticalSurfaceHigh,
                            unfocusedContainerColor = TacticalSurfaceHigh
                        ),
                        modifier = Modifier.weight(1f).testTag("callsign_input")
                    )
                    AmberDeployButton(
                        text = "SAVE",
                        onClick = { onUpdateCallsign(draftCallsign) },
                        testTag = "save_callsign_button"
                    )
                }
            }
        }
    }
}
