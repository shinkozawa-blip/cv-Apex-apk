package com.example.game.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberGoldBright
import com.example.ui.theme.AmberGoldDark
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.StatGreen
import com.example.ui.theme.StatRed
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TacticalSurface
import com.example.ui.theme.TacticalSurfaceBright
import com.example.ui.theme.TacticalSurfaceHigh
import com.example.ui.theme.TextOnAmber
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun TacticalTopBar(
    title: String,
    subtitle: String? = null,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: @Composable () -> Unit = {}
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .background(
                Brush.horizontalGradient(
                    listOf(ObsidianBg.copy(alpha = 0.94f), TacticalSurface.copy(alpha = 0.85f), ObsidianBg.copy(alpha = 0.92f))
                )
            )
            .border(width = 1.dp, color = TacticalBorder.copy(alpha = 0.55f))
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("top_back_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.cd_back),
                tint = AmberGold,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(Modifier.width(4.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary,
                maxLines = 1
            )
            if (subtitle != null) {
                Text(
                    text = subtitle.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = AmberGold,
                    maxLines = 1
                )
            }
        }
        trailing()
    }
}

@Composable
fun AmberDeployButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    testTag: String = "deploy_button"
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = CutCornerShape(8.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = AmberGold,
            contentColor = TextOnAmber,
            disabledContainerColor = TacticalSurfaceBright,
            disabledContentColor = TextSecondary
        ),
        border = BorderStroke(1.dp, if (enabled) AmberGoldBright else TacticalBorder),
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
        modifier = modifier
            .height(48.dp)
            .testTag(testTag)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.titleLarge.copy(letterSpacing = 1.8.sp),
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun TacticalMenuTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean = false,
    accent: Color = AmberGold,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = CutCornerShape(6.dp),
        color = if (selected) accent.copy(alpha = 0.16f) else TacticalSurface.copy(alpha = 0.88f),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) accent else TacticalBorder.copy(alpha = 0.7f)
        ),
        modifier = modifier
            .clip(CutCornerShape(6.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .background(accent.copy(alpha = 0.16f), CutCornerShape(4.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title.uppercase(),
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary,
                    maxLines = 1
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun WeaponStatBar(
    label: String,
    value: Int,
    baseValue: Int = value,
    modifier: Modifier = Modifier
) {
    val diff = value - baseValue
    val barFraction = (value / 100f).coerceIn(0.05f, 1f)
    val baseFraction = (baseValue / 100f).coerceIn(0.05f, 1f)
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            modifier = Modifier.width(66.dp)
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(6.dp)
                .background(TacticalSurfaceBright, CutCornerShape(2.dp))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(baseFraction)
                    .height(6.dp)
                    .background(TextSecondary.copy(alpha = 0.55f), CutCornerShape(2.dp))
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(barFraction)
                    .height(6.dp)
                    .background(
                        when {
                            diff > 0 -> StatGreen
                            diff < 0 -> StatRed
                            else -> AmberGold
                        },
                        CutCornerShape(2.dp)
                    )
            )
        }
        Text(
            text = if (diff > 0) "$value (+$diff)" else if (diff < 0) "$value ($diff)" else "$value",
            style = MaterialTheme.typography.labelSmall,
            color = when {
                diff > 0 -> StatGreen
                diff < 0 -> StatRed
                else -> TextPrimary
            },
            modifier = Modifier.width(56.dp)
        )
    }
}

@Composable
fun TacticalChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    accent: Color = AmberGold,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = CutCornerShape(4.dp),
        color = if (selected) accent else TacticalSurfaceHigh,
        border = BorderStroke(1.dp, if (selected) AmberGoldBright else TacticalBorder),
        modifier = modifier
            .height(48.dp)
            .clip(CutCornerShape(4.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) TextOnAmber else TextPrimary,
                maxLines = 1
            )
        }
    }
}

@Composable
fun TacticalPanelCard(
    modifier: Modifier = Modifier,
    borderColor: Color = TacticalBorder.copy(alpha = 0.7f),
    content: @Composable () -> Unit
) {
    Surface(
        shape = CutCornerShape(8.dp),
        color = TacticalSurface.copy(alpha = 0.90f),
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
    ) {
        content()
    }
}
