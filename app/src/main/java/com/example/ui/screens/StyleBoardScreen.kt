package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.i18n.UiStrings
import com.example.styles.STYLE_DIRECTIONS
import com.example.styles.StyleDirection
import com.example.ui.AppUiState
import com.example.ui.MainViewModel
import com.example.ui.ViewMode
import com.example.ui.theme.EisenColors

@Composable
fun StyleBoardScreen(
    ui: AppUiState,
    strings: UiStrings,
    vm: MainViewModel,
    modifier: Modifier = Modifier,
) {
    BackHandler { vm.setViewMode(ViewMode.MENU) }
    val safeInsets = WindowInsets.safeDrawing.asPaddingValues()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(EisenColors.DeepNight)
            .padding(safeInsets)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            FilledTonalIconButton(
                onClick = { vm.setViewMode(ViewMode.MENU) },
                modifier = Modifier.size(48.dp).testTag("style_board_back_button"),
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.mainMenu, tint = EisenColors.BrassGold)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(strings.styleBoard, style = MaterialTheme.typography.headlineMedium, color = EisenColors.BrassGold)
                Text(strings.subtitle, style = MaterialTheme.typography.labelSmall, color = EisenColors.MutedParchment, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 310.dp),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(STYLE_DIRECTIONS, key = { it.id.id }) { dir ->
                StyleDirectionCard(
                    dir = dir,
                    active = ui.styleId == dir.id,
                    strings = strings,
                    onSelect = { vm.setStyleDirection(dir.id) },
                )
            }
        }
    }
}

@Composable
private fun StyleDirectionCard(
    dir: StyleDirection,
    active: Boolean,
    strings: UiStrings,
    onSelect: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = EisenColors.SlatePanel,
        border = BorderStroke(if (active) 2.dp else 1.dp, if (active) EisenColors.BrassGold else EisenColors.BorderSlate),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(dir.name, style = MaterialTheme.typography.titleMedium, color = EisenColors.BrassGold)
                    Text(dir.origin, style = MaterialTheme.typography.labelSmall, color = EisenColors.MutedParchment)
                }
                if (active) {
                    Icon(Icons.Filled.Check, contentDescription = dir.name, tint = EisenColors.ForestEmerald)
                }
            }

            // Day / Night Split Diorama Preview Canvas
            val theme = dir.canvasTheme
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
                    .clip(RoundedCornerShape(12.dp)),
            ) {
                val halfW = size.width / 2f
                drawRect(color = Color(theme.dayGround), topLeft = Offset.Zero, size = Size(halfW, size.height))
                drawRect(color = Color(theme.nightGround), topLeft = Offset(halfW, 0f), size = Size(halfW, size.height))

                // Torch & Shrine glow
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(theme.torchGlow), Color.Transparent),
                        center = Offset(size.width * 0.72f, size.height * 0.52f),
                        radius = size.height * 0.55f,
                    ),
                    radius = size.height * 0.55f,
                    center = Offset(size.width * 0.72f, size.height * 0.52f),
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(theme.shrineGlow), Color.Transparent),
                        center = Offset(size.width * 0.50f, size.height * 0.45f),
                        radius = size.height * 0.40f,
                    ),
                    radius = size.height * 0.40f,
                    center = Offset(size.width * 0.50f, size.height * 0.45f),
                )

                // Stylized pine canopies
                drawCircle(color = Color(theme.foliageDay), radius = 16f, center = Offset(size.width * 0.16f, size.height * 0.30f))
                drawCircle(color = Color(theme.foliageNight), radius = 18f, center = Offset(size.width * 0.84f, size.height * 0.32f))

                // Alliance vs Schwarzwald units with outline rule
                val aPos = Offset(size.width * 0.30f, size.height * 0.62f)
                val bPos = Offset(size.width * 0.68f, size.height * 0.58f)
                drawCircle(color = Color(theme.alliance), radius = 13f, center = aPos)
                drawCircle(color = Color(theme.outline), radius = 13f, center = aPos, style = Stroke(width = theme.outlineWidth))
                drawCircle(color = Color(theme.bloodtusk), radius = 14f, center = bPos)
                drawCircle(color = Color(theme.outline), radius = 14f, center = bPos, style = Stroke(width = theme.outlineWidth))
            }

            // Palette Swatches
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                dir.palette.forEach { sw ->
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(22.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(sw.hex)),
                        )
                        Text(sw.hexLabel, style = MaterialTheme.typography.labelSmall, color = EisenColors.MutedParchment, maxLines = 1)
                    }
                }
            }

            Text(dir.rule, style = MaterialTheme.typography.bodyMedium, color = EisenColors.Ivory)
            Text("${dir.mood} • ${dir.shape}", style = MaterialTheme.typography.labelSmall, color = EisenColors.MutedParchment)

            if (active) {
                Button(
                    onClick = onSelect,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("style_card_${dir.id.id}"),
                    colors = ButtonDefaults.buttonColors(containerColor = EisenColors.BrassGold),
                ) {
                    Text(dir.name, color = Color(0xFF1A1205), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            } else {
                OutlinedButton(
                    onClick = onSelect,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("style_card_${dir.id.id}"),
                    border = BorderStroke(1.dp, EisenColors.BorderBrass),
                ) {
                    Text(strings.playBattle.let { dir.name }, color = EisenColors.Ivory, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
