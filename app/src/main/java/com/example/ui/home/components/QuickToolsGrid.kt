package com.example.ui.home.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.StudioToolType
import com.example.ui.theme.ElectricBlueBright
import com.example.ui.theme.ElectricBlueContainer
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.NavyBorderSubtle
import com.example.ui.theme.NavyCard
import com.example.ui.theme.NavyVoid
import com.example.ui.theme.ProGold
import com.example.ui.theme.ProGoldContainer
import com.example.ui.theme.StatusTeal
import com.example.ui.theme.StatusViolet
import com.example.ui.theme.TextPrimary

@Composable
fun QuickToolsGrid(
    onToolClick: (StudioToolType) -> Unit,
    modifier: Modifier = Modifier,
) {
    val firstRow = listOf(
        StudioToolType.TEMPLATES,
        StudioToolType.AUTO_CAPTIONS,
        StudioToolType.AI_TOOLS,
    )
    val secondRow = listOf(
        StudioToolType.BACKGROUND_REMOVER,
        StudioToolType.VIDEO_EFFECTS,
        StudioToolType.EXPORT_HISTORY,
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = stringResource(id = R.string.section_studio_tools),
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            firstRow.forEach { tool ->
                StudioToolTile(
                    tool = tool,
                    onClick = { onToolClick(tool) },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            secondRow.forEach { tool ->
                StudioToolTile(
                    tool = tool,
                    onClick = { onToolClick(tool) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun StudioToolTile(
    tool: StudioToolType,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val (icon: ImageVector, tint: Color, iconBg: Color) = when (tool) {
        StudioToolType.TEMPLATES -> Triple(
            Icons.Rounded.DashboardCustomize,
            ElectricBlueBright,
            ElectricBlueContainer,
        )
        StudioToolType.AUTO_CAPTIONS -> Triple(
            Icons.Rounded.ClosedCaption,
            ElectricCyan,
            ElectricBlueContainer,
        )
        StudioToolType.AI_TOOLS -> Triple(
            Icons.Rounded.AutoAwesome,
            ProGold,
            ProGoldContainer,
        )
        StudioToolType.BACKGROUND_REMOVER -> Triple(
            Icons.Rounded.ContentCut,
            StatusTeal,
            StatusTeal.copy(alpha = 0.16f),
        )
        StudioToolType.VIDEO_EFFECTS -> Triple(
            Icons.Rounded.AutoFixHigh,
            StatusViolet,
            StatusViolet.copy(alpha = 0.16f),
        )
        StudioToolType.EXPORT_HISTORY -> Triple(
            Icons.Rounded.History,
            ProGold,
            ProGoldContainer,
        )
    }

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("studio_tool_${tool.id}"),
        shape = RoundedCornerShape(16.dp),
        color = NavyCard,
        border = BorderStroke(1.dp, NavyBorderSubtle),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 12.dp),
        ) {
            if (tool.isAiPowered) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .clip(RoundedCornerShape(5.dp))
                        .background(ProGold)
                        .padding(horizontal = 4.dp, vertical = 1.dp),
                ) {
                    Text(
                        text = "AI",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = NavyVoid,
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(iconBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = tool.title,
                        tint = tint,
                        modifier = Modifier.size(21.dp),
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = tool.shortTitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = TextPrimary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
