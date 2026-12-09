package com.example.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AncientGlyph
import com.example.model.BuildingType
import com.example.model.DevCardType
import com.example.model.GamePhase
import com.example.model.PlayerState
import com.example.model.paletteFor
import com.example.ui.theme.Amber200
import com.example.ui.theme.Amber300
import com.example.ui.theme.Amber400
import com.example.ui.theme.AncientShapes
import com.example.ui.theme.BronzeGoldTrim
import com.example.ui.theme.BronzeHairline
import com.example.ui.theme.BronzeHairlineDim
import com.example.ui.theme.ObsidianMatteDeep
import com.example.ui.theme.ObsidianMatteSelected
import com.example.ui.theme.Rose400
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate300
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate800
import com.example.viewmodel.AppUiState
import kotlin.math.ceil
import kotlin.math.max

private val ColorSettlements = Color(0xFF3D9970) // Imperial Jade
private val ColorCities = Color(0xFF6B8EA8)      // Weathered Lapis Stone
private val ColorLongestRoad = Color(0xFFE0A43B) // Burnished Gold
private val ColorLargestArmy = Color(0xFFD14942) // Imperial Vermilion
private val ColorMetropolis = Color(0xFF7CB4CE)  // Metropolis Moonlit Steel
private val ColorExpansionBonus = Color(0xFF4BA884) // Sage Emerald Discovery / Defender / Merchant
private val ColorHarbormaster = Color(0xFF3A9E9C) // Twilight Sea-Glass Teal
private val ColorSecretVp = Color(0xFFA668A3)    // Tyrian Purple

private data class PlayerVpBreakdown(
    val playerId: Int,
    val name: String,
    val isHuman: Boolean,
    val canSeeSecrets: Boolean,
    val settlementsCount: Int,
    val citiesCount: Int,
    val settlementVp: Int,
    val cityVp: Int,
    val longestRoadVp: Int,
    val largestArmyVp: Int,
    val harbormasterVp: Int,
    val harborPoints: Int,
    val hasOldBoot: Boolean,
    val metropolisVp: Int,
    val expansionBonusVp: Int,
    val secretVp: Int,
    val roadLen: Int,
    val knights: Int,
    val activeKnightStrength: Int,
    val defenderVp: Int,
    val foreignIslandVp: Int,
    val merchantVp: Int
) {
    val totalVp: Int
        get() = settlementVp + cityVp + longestRoadVp + largestArmyVp + harbormasterVp + metropolisVp + expansionBonusVp + secretVp
}

private data class VpBarSegment(
    val label: String,
    val value: Int,
    val color: Color
)

@Composable
fun VictoryPointsModalContent(
    state: AppUiState,
    showHeaderSubtitle: Boolean = true
) {
    var activeTab by remember { mutableIntStateOf(0) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(AncientShapes.Button)
            .background(ObsidianMatteDeep)
            .border(1.dp, BronzeHairlineDim, AncientShapes.Button)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        val tabs = listOf(
            Triple(0, "Victory Points", "vp_tab_summary"),
            Triple(1, "Dice & Ledger", "vp_tab_dice_ledger")
        )
        tabs.forEach { (idx, label, tag) ->
            val selected = activeTab == idx
            Row(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 38.dp)
                    .clip(AncientShapes.Small)
                    .background(if (selected) ObsidianMatteSelected else Color.Transparent)
                    .border(
                        width = if (selected) 1.dp else 0.dp,
                        color = if (selected) BronzeGoldTrim else Color.Transparent,
                        shape = AncientShapes.Small
                    )
                    .clickable { activeTab = idx }
                    .testTag(tag)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AncientGlyphIcon(
                    glyph = if (idx == 0) AncientGlyph.TROPHY else AncientGlyph.DICE,
                    tint = if (selected) BronzeGoldTrim else Slate400,
                    size = 13.dp
                )
                Text(
                    text = label,
                    color = if (selected) Amber200 else Slate300,
                    fontSize = 11.sp,
                    fontWeight = if (selected) FontWeight.Black else FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }

    if (activeTab == 1) {
        DiceAndResourceLedgerContent(state = state)
        return
    }

    val revealAllSecrets = state.phase == GamePhase.GAMEOVER
    val expansion = state.board.expansionMode
    val breakdowns = remember(
        state.players,
        state.buildings,
        state.longestRoadOwner,
        state.largestArmyOwner,
        state.harbormasterOwner,
        state.oldBootHolderId,
        state.metropolises,
        state.merchant,
        state.knights,
        state.localSeatId,
        revealAllSecrets
    ) {
        state.players.map { p ->
            var settlements = 0
            var cities = 0
            state.buildings.values.forEach { b ->
                if (b.owner == p.id) {
                    if (b.type == BuildingType.SETTLEMENT) settlements++ else cities++
                }
            }
            val lrVp = if (state.longestRoadOwner == p.id) 2 else 0
            val laVp = if (state.largestArmyOwner == p.id) 2 else 0
            val hmVp = if (state.harbormasterOwner == p.id) 2 else 0
            val harborPts = if (state.tradersConfig.enableHarbormaster) {
                com.example.domain.TradersRulesEngine.calcHarborPoints(p.id, state.board, state.buildings)
            } else 0
            val metroVp = state.metropolises.values.count { it.ownerId == p.id } * 2
            val merchantVp = if (state.merchant?.ownerId == p.id) 1 else 0
            val progVp = p.allVpProgressCards.size
            val expBonus = p.defenderVp + p.foreignIslandVp + merchantVp + progVp
            val canSeeSecrets = p.id == state.localSeatId || revealAllSecrets
            val vpCards = if (canSeeSecrets) {
                (p.dev + p.newDev).count { it == DevCardType.VP }
            } else {
                0
            }
            val activeStrength = com.example.domain.ExpansionRulesEngine.computePlayerActiveKnightStrength(
                p.id,
                state.knights
            )
            PlayerVpBreakdown(
                playerId = p.id,
                name = p.name,
                isHuman = p.isHuman,
                canSeeSecrets = canSeeSecrets,
                settlementsCount = settlements,
                citiesCount = cities,
                settlementVp = settlements,
                cityVp = cities * 2,
                longestRoadVp = lrVp,
                largestArmyVp = laVp,
                harbormasterVp = hmVp,
                harborPoints = harborPts,
                hasOldBoot = state.oldBootHolderId == p.id,
                metropolisVp = metroVp,
                expansionBonusVp = expBonus,
                secretVp = vpCards,
                roadLen = p.longestRoadLen,
                knights = p.knights,
                activeKnightStrength = activeStrength,
                defenderVp = p.defenderVp,
                foreignIslandVp = p.foreignIslandVp,
                merchantVp = merchantVp
            )
        }
    }

    val defaultSelectedId = remember(breakdowns) {
        breakdowns.maxByOrNull { it.totalVp }?.playerId ?: 0
    }
    var selectedPlayerId by remember { mutableIntStateOf(defaultSelectedId) }

    if (showHeaderSubtitle) {
        Text(
            text = "Stacked Victory Points progress toward ${state.vpTarget} VP (${expansion.title}). Tap any player's bar to inspect their breakdown.",
            color = Slate300,
            fontSize = 11.5.sp,
            lineHeight = 16.sp
        )
    }

    // Architectural Stacked Bar Chart Container
    RechartsVictoryPointsBarChart(
        breakdowns = breakdowns,
        players = state.players,
        vpTarget = state.vpTarget,
        selectedPlayerId = selectedPlayerId,
        hasSeafarers = expansion.hasSeafarers,
        hasCitiesAndKnights = expansion.hasCitiesAndKnights,
        hasHarbormaster = state.tradersConfig.enableHarbormaster,
        onSelectPlayer = { selectedPlayerId = it }
    )

    // Interactive Tooltip Inspector Slab for the selected player
    val selected = breakdowns.firstOrNull { it.playerId == selectedPlayerId } ?: breakdowns.firstOrNull()
    if (selected != null) {
        VpTooltipInspectorCard(
            breakdown = selected,
            players = state.players,
            vpTarget = state.vpTarget,
            hasSeafarers = expansion.hasSeafarers,
            hasCitiesAndKnights = expansion.hasCitiesAndKnights,
            hasHarbormaster = state.tradersConfig.enableHarbormaster
        )
    }

    // Current Award Holders Summary Slabs
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val lrHolder = state.longestRoadOwner?.let { id -> state.players.getOrNull(id) }
        val laHolder = state.largestArmyOwner?.let { id -> state.players.getOrNull(id) }

        AwardStatusSummaryCard(
            glyph = if (expansion.hasSeafarers) AncientGlyph.SHIP else AncientGlyph.ROAD,
            title = if (expansion.hasSeafarers) "Longest Trade Route" else "Longest Road",
            accentColor = ColorLongestRoad,
            holderName = lrHolder?.name,
            holderId = lrHolder?.id,
            players = state.players,
            detailText = if (lrHolder != null) "${lrHolder.longestRoadLen} links • +2 VP" else "Unclaimed (5+)",
            modifier = Modifier.weight(1f)
        )
        if (!expansion.hasCitiesAndKnights) {
            AwardStatusSummaryCard(
                glyph = AncientGlyph.SWORD,
                title = "Largest Army",
                accentColor = ColorLargestArmy,
                holderName = laHolder?.name,
                holderId = laHolder?.id,
                players = state.players,
                detailText = if (laHolder != null) "${laHolder.knights} knights • +2 VP" else "Unclaimed (3+)",
                modifier = Modifier.weight(1f)
            )
        } else {
            val metroCount = state.metropolises.size
            val merchantOwner = state.merchant?.let { state.players.getOrNull(it.ownerId) }
            AwardStatusSummaryCard(
                glyph = AncientGlyph.METROPOLIS,
                title = "Metropolises & Merchant",
                accentColor = ColorMetropolis,
                holderName = merchantOwner?.name ?: if (metroCount > 0) "$metroCount Claimed" else null,
                holderId = merchantOwner?.id,
                players = state.players,
                detailText = "$metroCount/3 Metros • Merchant: ${merchantOwner?.name ?: "None"}",
                modifier = Modifier.weight(1f)
            )
        }
    }

    if (state.tradersConfig.enableHarbormaster || state.oldBootHolderId != null) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (state.tradersConfig.enableHarbormaster) {
                val hmHolder = state.harbormasterOwner?.let { id -> state.players.getOrNull(id) }
                val hmPts = hmHolder?.let {
                    com.example.domain.TradersRulesEngine.calcHarborPoints(it.id, state.board, state.buildings)
                } ?: 0
                AwardStatusSummaryCard(
                    glyph = AncientGlyph.HARBOR_PORT,
                    title = "Harbormaster",
                    accentColor = ColorHarbormaster,
                    holderName = hmHolder?.name,
                    holderId = hmHolder?.id,
                    players = state.players,
                    detailText = if (hmHolder != null) "$hmPts harbor pts • +2 VP" else "Unclaimed (3+)",
                    modifier = Modifier.weight(1f)
                )
            }
            if (state.oldBootHolderId != null) {
                val bootHolder = state.players.getOrNull(state.oldBootHolderId)
                AwardStatusSummaryCard(
                    glyph = AncientGlyph.OLD_BOOT,
                    title = "Old Boot",
                    accentColor = Rose400,
                    holderName = bootHolder?.name,
                    holderId = bootHolder?.id,
                    players = state.players,
                    detailText = "Needs ${state.vpTarget + 1} VP to win (+1 goal)",
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RechartsVictoryPointsBarChart(
    breakdowns: List<PlayerVpBreakdown>,
    players: List<PlayerState>,
    vpTarget: Int,
    selectedPlayerId: Int,
    hasSeafarers: Boolean,
    hasCitiesAndKnights: Boolean,
    hasHarbormaster: Boolean,
    onSelectPlayer: (Int) -> Unit
) {
    var playAnim by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { playAnim = true }
    val animProgress by animateFloatAsState(
        targetValue = if (playAnim) 1f else 0f,
        animationSpec = tween(durationMillis = 680, easing = FastOutSlowInEasing),
        label = "vp_bar_grow"
    )

    val maxPlayerVp = breakdowns.maxOfOrNull { it.totalVp } ?: 0
    val yMax = max(vpTarget, ceil(maxPlayerVp / 2.0).toInt() * 2).coerceAtLeast(10)

    val axisPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            color = android.graphics.Color.rgb(163, 148, 130) // Aged Sandstone
        }
    }
    val valueLabelPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            color = android.graphics.Color.rgb(232, 193, 112) // Antique Gold
        }
    }
    val targetLabelPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            color = android.graphics.Color.rgb(214, 159, 76) // Burnished Bronze
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(AncientShapes.Panel)
            .background(ObsidianMatteDeep)
            .border(1.dp, BronzeHairlineDim, AncientShapes.Panel)
            .padding(top = 12.dp, start = 10.dp, end = 12.dp, bottom = 10.dp)
            .testTag("vp_bar_chart_card"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(215.dp)
                .pointerInput(breakdowns) {
                    detectTapGestures { offset ->
                        if (breakdowns.isEmpty()) return@detectTapGestures
                        val leftPad = 32.dp.toPx()
                        val rightPad = 10.dp.toPx()
                        val chartW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                        val relX = (offset.x - leftPad).coerceIn(0f, chartW - 0.01f)
                        val colIdx = ((relX / chartW) * breakdowns.size).toInt()
                            .coerceIn(0, breakdowns.lastIndex)
                        onSelectPlayer(breakdowns[colIdx].playerId)
                    }
                }
                .testTag("vp_bar_chart_canvas")
        ) {
            val leftPad = 32.dp.toPx()
            val rightPad = 10.dp.toPx()
            val topPad = 24.dp.toPx()
            val bottomPad = 34.dp.toPx()

            val chartLeft = leftPad
            val chartRight = size.width - rightPad
            val chartTop = topPad
            val chartBottom = size.height - bottomPad
            val chartWidth = (chartRight - chartLeft).coerceAtLeast(1f)
            val chartHeight = (chartBottom - chartTop).coerceAtLeast(1f)

            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
            val tickStep = if (yMax <= 12) 2 else 3

            // 1. Grid lines + YAxis ticks
            axisPaint.textAlign = Paint.Align.RIGHT
            axisPaint.textSize = 10.sp.toPx()

            var yVal = 0
            while (yVal <= yMax) {
                val frac = yVal.toFloat() / yMax.toFloat()
                val yPos = chartBottom - frac * chartHeight
                drawLine(
                    color = if (yVal == 0) BronzeHairline else Slate800.copy(alpha = 0.85f),
                    start = Offset(chartLeft, yPos),
                    end = Offset(chartRight, yPos),
                    strokeWidth = if (yVal == 0) 1.2.dp.toPx() else 1.dp.toPx(),
                    pathEffect = if (yVal == 0) null else dashEffect
                )
                drawContext.canvas.nativeCanvas.drawText(
                    yVal.toString(),
                    chartLeft - 6.dp.toPx(),
                    yPos + 3.5.dp.toPx(),
                    axisPaint
                )
                yVal += tickStep
            }

            // YAxis vertical spine
            drawLine(
                color = BronzeHairlineDim,
                start = Offset(chartLeft, chartTop),
                end = Offset(chartLeft, chartBottom),
                strokeWidth = 1.dp.toPx()
            )

            // 2. Victory Target Reference Line
            val targetFrac = (vpTarget.toFloat() / yMax.toFloat()).coerceIn(0f, 1f)
            val targetY = chartBottom - targetFrac * chartHeight
            drawLine(
                color = Amber400.copy(alpha = 0.72f),
                start = Offset(chartLeft, targetY),
                end = Offset(chartRight, targetY),
                strokeWidth = 1.2.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f), 0f)
            )
            targetLabelPaint.textSize = 9.sp.toPx()
            drawContext.canvas.nativeCanvas.drawText(
                "WIN: $vpTarget VP",
                chartRight - 2.dp.toPx(),
                targetY - 5.dp.toPx(),
                targetLabelPaint
            )

            // 3. Chiseled Square-Edge Columns & Stacked Bars
            if (breakdowns.isNotEmpty()) {
                val colW = chartWidth / breakdowns.size
                val barW = (colW * 0.54f).coerceAtMost(48.dp.toPx())

                breakdowns.forEachIndexed { idx, item ->
                    val colCenterX = chartLeft + colW * (idx + 0.5f)
                    val isSelected = item.playerId == selectedPlayerId
                    val pal = players.paletteFor(item.playerId)

                    // Subtle matte selection column band
                    if (isSelected) {
                        drawRect(
                            color = Slate700.copy(alpha = 0.22f),
                            topLeft = Offset(colCenterX - colW * 0.42f, chartTop),
                            size = Size(colW * 0.84f, chartHeight)
                        )
                    }

                    val segments = buildList {
                        if (item.settlementVp > 0) add(VpBarSegment("Settlements", item.settlementVp, ColorSettlements))
                        if (item.cityVp > 0) add(VpBarSegment("Cities", item.cityVp, ColorCities))
                        if (item.longestRoadVp > 0) add(VpBarSegment("Longest Road", item.longestRoadVp, ColorLongestRoad))
                        if (item.largestArmyVp > 0) add(VpBarSegment("Largest Army", item.largestArmyVp, ColorLargestArmy))
                        if (item.harbormasterVp > 0) add(VpBarSegment("Harbormaster", item.harbormasterVp, ColorHarbormaster))
                        if (item.metropolisVp > 0) add(VpBarSegment("Metropolis", item.metropolisVp, ColorMetropolis))
                        if (item.expansionBonusVp > 0) add(VpBarSegment("Expansion VP", item.expansionBonusVp, ColorExpansionBonus))
                        if (item.secretVp > 0) add(VpBarSegment("VP Cards", item.secretVp, ColorSecretVp))
                    }

                    var currentBottomY = chartBottom
                    val barLeft = colCenterX - barW / 2f

                    segments.forEachIndexed { segIdx, seg ->
                        val segHeight = (seg.value.toFloat() / yMax.toFloat()) * chartHeight * animProgress
                        val segTopY = (currentBottomY - segHeight).coerceAtLeast(chartTop)
                        val actualH = (currentBottomY - segTopY).coerceAtLeast(0f)

                        if (actualH > 0.5f) {
                            drawRect(
                                color = seg.color,
                                topLeft = Offset(barLeft, segTopY),
                                size = Size(barW, actualH)
                            )

                            // Crisp segment divider line between stacked blocks
                            if (segIdx > 0) {
                                drawLine(
                                    color = ObsidianMatteDeep,
                                    start = Offset(barLeft, currentBottomY),
                                    end = Offset(barLeft + barW, currentBottomY),
                                    strokeWidth = 1.2.dp.toPx()
                                )
                            }
                        }
                        currentBottomY = segTopY
                    }

                    // Hairline bronze highlight outline around selected player's full stacked bar
                    if (isSelected && item.totalVp > 0) {
                        val totalH = (chartBottom - currentBottomY).coerceAtLeast(0f)
                        drawRect(
                            color = BronzeGoldTrim.copy(alpha = 0.9f),
                            topLeft = Offset(barLeft, currentBottomY),
                            size = Size(barW, totalH),
                            style = Stroke(width = 1.4.dp.toPx())
                        )
                    }

                    // Floating total VP label above bar
                    valueLabelPaint.textSize = 11.5.sp.toPx()
                    valueLabelPaint.color = if (isSelected) {
                        android.graphics.Color.rgb(245, 223, 176)
                    } else {
                        android.graphics.Color.rgb(232, 222, 208)
                    }
                    drawContext.canvas.nativeCanvas.drawText(
                        "${item.totalVp}",
                        colCenterX,
                        (currentBottomY - 6.dp.toPx()).coerceAtLeast(12.dp.toPx()),
                        valueLabelPaint
                    )

                    // XAxis Player Indicator Dot & Name
                    val dotY = chartBottom + 11.dp.toPx()
                    drawCircle(
                        color = pal.color,
                        radius = 4.dp.toPx(),
                        center = Offset(colCenterX, dotY)
                    )
                    axisPaint.textAlign = Paint.Align.CENTER
                    axisPaint.textSize = 10.sp.toPx()
                    axisPaint.color = if (isSelected) {
                        android.graphics.Color.rgb(232, 193, 112)
                    } else {
                        android.graphics.Color.rgb(210, 196, 176)
                    }
                    drawContext.canvas.nativeCanvas.drawText(
                        item.name,
                        colCenterX,
                        chartBottom + 27.dp.toPx(),
                        axisPaint
                    )
                }
            }
        }

        // Architectural Legend
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            LegendChip(color = ColorSettlements, label = "Settlements")
            LegendChip(color = ColorCities, label = "Cities")
            LegendChip(color = ColorLongestRoad, label = if (hasSeafarers) "Trade Route (+2)" else "Longest Road (+2)")
            if (!hasCitiesAndKnights) {
                LegendChip(color = ColorLargestArmy, label = "Largest Army (+2)")
                LegendChip(color = ColorSecretVp, label = "VP Cards")
            } else {
                LegendChip(color = ColorMetropolis, label = "Metropolis (+2)")
                LegendChip(color = ColorExpansionBonus, label = "Defender/Merchant/Prog")
            }
            if (hasSeafarers && !hasCitiesAndKnights) {
                LegendChip(color = ColorExpansionBonus, label = "Island Discovery (+2)")
            }
            if (hasHarbormaster) {
                LegendChip(color = ColorHarbormaster, label = "Harbormaster (+2)")
            }
        }
    }
}

@Composable
private fun LegendChip(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(AncientShapes.Micro)
                .background(color)
        )
        Text(
            text = label,
            color = Slate300,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun VpTooltipInspectorCard(
    breakdown: PlayerVpBreakdown,
    players: List<PlayerState>,
    vpTarget: Int,
    hasSeafarers: Boolean,
    hasCitiesAndKnights: Boolean,
    hasHarbormaster: Boolean
) {
    val effectiveGoal = if (breakdown.hasOldBoot) vpTarget + 1 else vpTarget
    val pal = players.paletteFor(breakdown.playerId)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(AncientShapes.Panel)
            .background(ObsidianMatteDeep)
            .border(1.dp, BronzeHairline, AncientShapes.Panel)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("vp_tooltip_card"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(pal.color)
                )
                Text(
                    text = breakdown.name,
                    color = Slate100,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Black
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "•",
                        color = Slate400,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    AncientGlyphIcon(
                        glyph = AncientGlyph.ROAD,
                        tint = Slate400,
                        size = 11.dp
                    )
                    Text(
                        text = "${breakdown.roadLen}",
                        color = Slate400,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    AncientGlyphIcon(
                        glyph = if (hasCitiesAndKnights) AncientGlyph.HELMET else AncientGlyph.SWORD,
                        tint = Slate400,
                        size = 11.dp
                    )
                    Text(
                        text = "${if (hasCitiesAndKnights) breakdown.activeKnightStrength else breakdown.knights}",
                        color = Slate400,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Box(
                modifier = Modifier
                    .clip(AncientShapes.Small)
                    .background(ObsidianMatteSelected)
                    .border(1.dp, BronzeHairline, AncientShapes.Small)
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(
                    text = if (breakdown.hasOldBoot) {
                        "${breakdown.totalVp} / $effectiveGoal VP (Boot +1)"
                    } else {
                        "${breakdown.totalVp} / $effectiveGoal VP"
                    },
                    color = Amber200,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(BronzeHairlineDim)
        )

        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            TooltipRow(
                dotColor = ColorSettlements,
                label = "Settlements (${breakdown.settlementsCount} × 1)",
                value = "${breakdown.settlementVp} VP"
            )
            TooltipRow(
                dotColor = ColorCities,
                label = "Cities (${breakdown.citiesCount} × 2)",
                value = "${breakdown.cityVp} VP"
            )
            TooltipRow(
                dotColor = ColorLongestRoad,
                label = if (hasSeafarers) "Longest Trade Route Bonus" else "Longest Road Bonus",
                value = if (breakdown.longestRoadVp > 0) "+2 VP" else "0 VP",
                dimmed = breakdown.longestRoadVp == 0
            )
            if (!hasCitiesAndKnights) {
                TooltipRow(
                    dotColor = ColorLargestArmy,
                    label = "Largest Army Bonus",
                    value = if (breakdown.largestArmyVp > 0) "+2 VP" else "0 VP",
                    dimmed = breakdown.largestArmyVp == 0
                )
                TooltipRow(
                    dotColor = ColorSecretVp,
                    label = if (breakdown.canSeeSecrets) "Secret VP Cards" else "Secret VP Cards (Hidden)",
                    value = if (breakdown.canSeeSecrets) "${breakdown.secretVp} VP" else "?",
                    dimmed = breakdown.secretVp == 0
                )
            } else {
                TooltipRow(
                    dotColor = ColorMetropolis,
                    label = "Metropolises (+2 each)",
                    value = "+${breakdown.metropolisVp} VP",
                    dimmed = breakdown.metropolisVp == 0
                )
                TooltipRow(
                    dotColor = ColorExpansionBonus,
                    label = "Defender (${breakdown.defenderVp}) / Merchant (${breakdown.merchantVp}) / Prog",
                    value = "+${breakdown.expansionBonusVp - breakdown.foreignIslandVp} VP",
                    dimmed = (breakdown.expansionBonusVp - breakdown.foreignIslandVp) == 0
                )
            }
            if (hasSeafarers) {
                TooltipRow(
                    dotColor = ColorExpansionBonus,
                    label = "Foreign Island Discovery (+2 each)",
                    value = "+${breakdown.foreignIslandVp} VP",
                    dimmed = breakdown.foreignIslandVp == 0
                )
            }
            if (hasHarbormaster) {
                TooltipRow(
                    dotColor = ColorHarbormaster,
                    label = "Harbormaster (${breakdown.harborPoints} harbor pts)",
                    value = if (breakdown.harbormasterVp > 0) "+2 VP" else "0 VP",
                    dimmed = breakdown.harbormasterVp == 0
                )
            }
        }
    }
}

@Composable
private fun TooltipRow(
    dotColor: Color,
    label: String,
    value: String,
    dimmed: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(AncientShapes.Micro)
                    .background(if (dimmed) dotColor.copy(alpha = 0.35f) else dotColor)
            )
            Text(
                text = label,
                color = if (dimmed) Slate400 else Slate200,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
        }
        Text(
            text = value,
            color = if (dimmed) Slate400 else Amber300,
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

@Composable
private fun AwardStatusSummaryCard(
    glyph: AncientGlyph,
    title: String,
    accentColor: Color,
    holderName: String?,
    holderId: Int?,
    players: List<PlayerState>,
    detailText: String,
    modifier: Modifier = Modifier
) {
    val holderPal = holderId?.let { players.paletteFor(it) }
    Column(
        modifier = modifier
            .clip(AncientShapes.Button)
            .background(ObsidianMatteDeep)
            .border(
                width = 1.dp,
                color = if (holderName != null) accentColor.copy(alpha = 0.65f) else BronzeHairlineDim,
                shape = AncientShapes.Button
            )
            .padding(horizontal = 9.dp, vertical = 7.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            AncientGlyphIcon(
                glyph = glyph,
                tint = accentColor,
                size = 13.dp
            )
            Text(
                text = title,
                color = accentColor,
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (holderPal != null) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(holderPal.color)
                )
            }
            Text(
                text = holderName ?: "None",
                color = if (holderName != null) Slate100 else Slate400,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = detailText,
            color = Slate400,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
