package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/**
 * Extra bottom padding provided to top-level scrollable content when the floating
 * glass navigation bar overlays the bottom area so items scroll cleanly behind it
 * while still clearing the bar at the very bottom.
 */
val LocalGlassNavBottomPadding = compositionLocalOf { 0.dp }

data class NavBarTabItem(
    val selected: Boolean,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
    val onClick: () -> Unit
)

@Composable
fun MidogramBottomNavigationBar(
    items: List<NavBarTabItem>,
    glassEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    if (!glassEnabled) {
        Column(modifier = modifier.fillMaxWidth()) {
            HorizontalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant
            )
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.background,
                tonalElevation = 0.dp,
                windowInsets = WindowInsets.navigationBars
            ) {
                items.forEach { item ->
                    NavigationBarItem(
                        selected = item.selected,
                        onClick = item.onClick,
                        icon = {
                            Icon(
                                imageVector = if (item.selected) item.selectedIcon else item.unselectedIcon,
                                contentDescription = item.label
                            )
                        },
                        label = { Text(item.label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.onBackground,
                            selectedTextColor = MaterialTheme.colorScheme.onBackground,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            indicatorColor = Color.Transparent
                        ),
                        modifier = Modifier.testTag(item.testTag)
                    )
                }
            }
        }
        return
    }

    val colorScheme = MaterialTheme.colorScheme
    val isDark = colorScheme.background.luminance() < 0.5f
    val capsuleShape = RoundedCornerShape(28.dp)

    val glassFillBrush = remember(isDark, colorScheme.primary, colorScheme.surface) {
        if (isDark) {
            Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF1E232E).copy(alpha = 0.72f),
                    Color(0xFF12151C).copy(alpha = 0.58f)
                )
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.76f),
                    colorScheme.surface.copy(alpha = 0.62f)
                )
            )
        }
    }

    val specularBorderBrush = remember(isDark, colorScheme.primary) {
        if (isDark) {
            Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.34f),
                    Color.White.copy(alpha = 0.12f),
                    colorScheme.primary.copy(alpha = 0.22f)
                )
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.96f),
                    Color.White.copy(alpha = 0.45f),
                    colorScheme.primary.copy(alpha = 0.18f)
                )
            )
        }
    }

    val glassSheenBrush = remember(isDark) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = if (isDark) 0.11f else 0.36f),
                Color.Transparent,
                Color.White.copy(alpha = if (isDark) 0.04f else 0.14f)
            ),
            start = Offset.Zero,
            end = Offset(900f, 220f)
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .drawBehind {
                    val radius = 28.dp.toPx()
                    drawRoundRect(
                        color = if (isDark) {
                            Color.Black.copy(alpha = 0.28f)
                        } else {
                            Color.Black.copy(alpha = 0.08f)
                        },
                        topLeft = Offset(0f, 3.dp.toPx()),
                        size = size,
                        cornerRadius = CornerRadius(radius, radius)
                    )
                }
                .clip(capsuleShape)
                .background(brush = glassFillBrush)
                .background(brush = glassSheenBrush)
                .border(
                    border = BorderStroke(1.1.dp, specularBorderBrush),
                    shape = capsuleShape
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .padding(horizontal = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEach { item ->
                    val interactionSource = remember(item.testTag) { MutableInteractionSource() }
                    val itemShape = RoundedCornerShape(22.dp)
                    val activePillColor = if (isDark) {
                        colorScheme.primary.copy(alpha = 0.24f)
                    } else {
                        colorScheme.primary.copy(alpha = 0.14f)
                    }
                    val activeBorderColor = colorScheme.primary.copy(alpha = if (isDark) 0.42f else 0.26f)
                    val contentColor = if (item.selected) {
                        colorScheme.onBackground
                    } else {
                        colorScheme.onSurfaceVariant.copy(alpha = 0.88f)
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .padding(horizontal = 2.dp, vertical = 5.dp)
                            .clip(itemShape)
                            .then(
                                if (item.selected) {
                                    Modifier
                                        .background(activePillColor, itemShape)
                                        .border(0.8.dp, activeBorderColor, itemShape)
                                } else {
                                    Modifier
                                }
                            )
                            .clickable(
                                interactionSource = interactionSource,
                                indication = ripple(bounded = true),
                                onClick = item.onClick
                            )
                            .padding(vertical = 5.dp, horizontal = 2.dp)
                            .testTag(item.testTag),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (item.selected) item.selectedIcon else item.unselectedIcon,
                            contentDescription = item.label,
                            tint = if (item.selected) colorScheme.primary else contentColor,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (item.selected) FontWeight.Bold else FontWeight.Medium,
                            color = contentColor,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
