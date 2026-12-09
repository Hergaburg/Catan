package com.example.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AncientGlyph
import com.example.model.BuildingType
import com.example.model.MatchAwardHighlight
import com.example.model.PlayerMatchStats
import com.example.model.paletteFor
import com.example.ui.theme.Amber200
import com.example.ui.theme.Amber300
import com.example.ui.theme.Amber500
import com.example.ui.theme.AncientShapes
import com.example.ui.theme.BronzeGoldTrim
import com.example.ui.theme.BronzeHairline
import com.example.ui.theme.BronzeHairlineDim
import com.example.ui.theme.Emerald400
import com.example.ui.theme.Emerald500
import com.example.ui.theme.ObsidianMatteDeep
import com.example.ui.theme.ObsidianMattePanel
import com.example.ui.theme.ObsidianMatteRaised
import com.example.ui.theme.ObsidianMatteSelected
import com.example.ui.theme.Rose400
import com.example.ui.theme.Rose600
import com.example.ui.theme.Rose950
import com.example.ui.theme.SeaTeal200
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate300
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate800
import com.example.viewmodel.AppUiState
import com.example.viewmodel.GameViewModel
import kotlin.math.max

private val EXPECTED_WEIGHTS_2D6 = mapOf(
    2 to 1f, 3 to 2f, 4 to 3f, 5 to 4f, 6 to 5f,
    7 to 6f,
    8 to 5f, 9 to 4f, 10 to 3f, 11 to 2f, 12 to 1f
)

@Composable
fun DiceAndResourceLedgerContent(
    state: AppUiState,
    modifier: Modifier = Modifier
) {
    val totalRolls = state.rollCounts.values.sum()
    val hottest = (2..12).maxByOrNull { state.rollCounts[it] ?: 0 }?.takeIf { totalRolls > 0 }
    val hottestCount = hottest?.let { state.rollCounts[it] ?: 0 } ?: 0
    val sevensRolled = state.rollCounts[7] ?: 0
    val coldestNonSeven = (2..12).filter { it != 7 }
        .minByOrNull { state.rollCounts[it] ?: 0 }
        ?.takeIf { totalRolls >= 6 }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. 2-12 Dice Distribution Histogram vs Expected 2d6 Bell Curve
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(AncientShapes.Panel)
                .background(ObsidianMatteDeep)
                .border(1.dp, BronzeHairlineDim, AncientShapes.Panel)
                .padding(11.dp)
                .testTag("dice_distribution_card"),
            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                    AncientGlyphIcon(
                        glyph = if (state.tradersConfig.enableEventCards) AncientGlyph.EVENT_CARD else AncientGlyph.DICE,
                        tint = BronzeGoldTrim,
                        size = 14.dp
                    )
                    Text(
                        text = if (state.tradersConfig.enableEventCards) "EVENT DECK DISTRIBUTION" else "DICE DISTRIBUTION (2–12)",
                        color = Amber300,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.7.sp
                    )
                }
                Text(
                    text = "$totalRolls rolls",
                    color = Slate300,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            if (totalRolls == 0) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AncientGlyphIcon(
                        glyph = AncientGlyph.DICE,
                        tint = Slate400,
                        size = 24.dp
                    )
                    Text(
                        text = "No rolls recorded yet.",
                        color = Slate200,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Roll the dice to track live 2–12 frequency against expected 2d6 odds.",
                        color = Slate400,
                        fontSize = 10.5.sp,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                DiceHistogramCanvas(
                    rollCounts = state.rollCounts,
                    totalRolls = totalRolls
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LedgerStatChip(
                        label = "Hottest",
                        value = if (hottest != null) "#$hottest (${hottestCount}×)" else "—",
                        valueColor = Amber200,
                        modifier = Modifier.weight(1f)
                    )
                    LedgerStatChip(
                        label = "Robber 7s",
                        value = "${sevensRolled}×",
                        valueColor = Rose400,
                        modifier = Modifier.weight(1f)
                    )
                    LedgerStatChip(
                        label = "Coldest",
                        value = if (coldestNonSeven != null) {
                            "#$coldestNonSeven (${state.rollCounts[coldestNonSeven] ?: 0}×)"
                        } else "—",
                        valueColor = Slate200,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 2. Resource & Robber Ledger Table
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(AncientShapes.Panel)
                .background(ObsidianMatteDeep)
                .border(1.dp, BronzeHairlineDim, AncientShapes.Panel)
                .padding(11.dp)
                .testTag("resource_robber_ledger_card"),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AncientGlyphIcon(
                    glyph = AncientGlyph.BALANCE_SCALES,
                    tint = BronzeGoldTrim,
                    size = 14.dp
                )
                Text(
                    text = "HARVEST & ROBBER LEDGER",
                    color = Amber300,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.7.sp
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "SETTLER",
                    color = Slate400,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier.weight(1.45f)
                )
                Text(
                    text = "HARVEST",
                    color = Emerald400,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(0.85f)
                )
                Text(
                    text = "LOST 7/ROB",
                    color = Rose400,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(0.95f)
                )
                Text(
                    text = "STOLE",
                    color = Amber300,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(0.75f)
                )
                Text(
                    text = "TRADES",
                    color = SeaTeal200,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(0.75f)
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(BronzeHairlineDim)
            )

            state.players.forEach { p ->
                val pal = state.players.paletteFor(p.id)
                val st = state.playerMatchStats[p.id] ?: PlayerMatchStats()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(AncientShapes.Small)
                        .background(if (p.id == state.localSeatId) ObsidianMatteSelected.copy(alpha = 0.7f) else Color.Transparent)
                        .padding(horizontal = 4.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1.45f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(pal.color)
                        )
                        Text(
                            text = p.name,
                            color = Slate100,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "${st.totalHarvested}",
                        color = if (st.totalHarvested > 0) Emerald400 else Slate400,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(0.85f)
                    )
                    Text(
                        text = if (st.totalRobberLoss > 0) "-${st.totalRobberLoss}" else "0",
                        color = if (st.totalRobberLoss > 0) Rose400 else Slate400,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(0.95f)
                    )
                    Text(
                        text = "${st.cardsStolenByMe}",
                        color = if (st.cardsStolenByMe > 0) Amber200 else Slate400,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(0.75f)
                    )
                    Text(
                        text = "${st.tradesCompleted}",
                        color = if (st.tradesCompleted > 0) SeaTeal200 else Slate400,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(0.75f)
                    )
                }
            }

            Text(
                text = "Lost 7/Rob combines Robber-blocked yields, cards stolen from you, and 7-roll discards.",
                color = Slate400,
                fontSize = 9.5.sp,
                lineHeight = 13.sp
            )
        }
    }
}

@Composable
private fun DiceHistogramCanvas(
    rollCounts: Map<Int, Int>,
    totalRolls: Int
) {
    var playAnim by remember { mutableStateOf(false) }
    LaunchedEffect(rollCounts) { playAnim = true }
    val animProgress by animateFloatAsState(
        targetValue = if (playAnim) 1f else 0f,
        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        label = "dice_hist_grow"
    )

    val counts = (2..12).map { rollCounts[it] ?: 0 }
    val expected = (2..12).map { n -> totalRolls * ((EXPECTED_WEIGHTS_2D6[n] ?: 1f) / 36f) }
    val maxActual = counts.maxOrNull() ?: 1
    val maxExpected = expected.maxOrNull() ?: 1f
    val yMax = max(maxActual.toFloat(), maxExpected).coerceAtLeast(2f)

    val axisPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
    }
    val countPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            color = android.graphics.Color.rgb(235, 224, 208)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(155.dp)
                .testTag("dice_histogram_canvas")
        ) {
            val leftPad = 8.dp.toPx()
            val rightPad = 8.dp.toPx()
            val topPad = 18.dp.toPx()
            val bottomPad = 24.dp.toPx()

            val chartLeft = leftPad
            val chartRight = size.width - rightPad
            val chartTop = topPad
            val chartBottom = size.height - bottomPad
            val chartW = (chartRight - chartLeft).coerceAtLeast(1f)
            val chartH = (chartBottom - chartTop).coerceAtLeast(1f)
            val colW = chartW / 11f
            val barW = (colW * 0.62f).coerceAtMost(24.dp.toPx())

            val dash = PathEffect.dashPathEffect(floatArrayOf(5f, 5f), 0f)
            drawLine(
                color = Slate800.copy(alpha = 0.7f),
                start = Offset(chartLeft, chartTop + chartH * 0.5f),
                end = Offset(chartRight, chartTop + chartH * 0.5f),
                strokeWidth = 1.dp.toPx(),
                pathEffect = dash
            )
            drawLine(
                color = BronzeHairline,
                start = Offset(chartLeft, chartBottom),
                end = Offset(chartRight, chartBottom),
                strokeWidth = 1.2.dp.toPx()
            )

            val curvePath = Path()
            (0..10).forEach { idx ->
                val num = idx + 2
                val cnt = counts[idx]
                val cx = chartLeft + colW * (idx + 0.5f)
                val barH = (cnt.toFloat() / yMax) * chartH * animProgress
                val barTop = (chartBottom - barH).coerceAtLeast(chartTop)

                val barColor = when (num) {
                    7 -> Rose600
                    6, 8 -> Color(0xFFD47A38)
                    else -> Amber500
                }

                if (barH > 0.5f) {
                    drawRect(
                        color = barColor,
                        topLeft = Offset(cx - barW / 2f, barTop),
                        size = Size(barW, chartBottom - barTop)
                    )
                    drawRect(
                        color = BronzeGoldTrim.copy(alpha = 0.45f),
                        topLeft = Offset(cx - barW / 2f, barTop),
                        size = Size(barW, chartBottom - barTop),
                        style = Stroke(width = 0.8.dp.toPx())
                    )
                }

                if (cnt > 0) {
                    countPaint.textSize = 9.5.sp.toPx()
                    drawContext.canvas.nativeCanvas.drawText(
                        cnt.toString(),
                        cx,
                        (barTop - 4.dp.toPx()).coerceAtLeast(10.dp.toPx()),
                        countPaint
                    )
                }

                axisPaint.textSize = 10.sp.toPx()
                axisPaint.color = when (num) {
                    7 -> android.graphics.Color.rgb(232, 86, 100)
                    6, 8 -> android.graphics.Color.rgb(232, 196, 128)
                    else -> android.graphics.Color.rgb(184, 172, 160)
                }
                drawContext.canvas.nativeCanvas.drawText(
                    num.toString(),
                    cx,
                    chartBottom + 15.dp.toPx(),
                    axisPaint
                )

                val expY = (chartBottom - (expected[idx] / yMax) * chartH).coerceIn(chartTop, chartBottom)
                if (idx == 0) curvePath.moveTo(cx, expY) else curvePath.lineTo(cx, expY)
            }

            drawPath(
                path = curvePath,
                color = Slate100.copy(alpha = 0.78f),
                style = Stroke(
                    width = 1.6.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 5f), 0f)
                )
            )
            (0..10).forEach { idx ->
                val cx = chartLeft + colW * (idx + 0.5f)
                val expY = (chartBottom - (expected[idx] / yMax) * chartH).coerceIn(chartTop, chartBottom)
                drawCircle(
                    color = Slate100.copy(alpha = 0.9f),
                    radius = 2.4.dp.toPx(),
                    center = Offset(cx, expY)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(AncientShapes.Micro)
                        .background(Amber500)
                )
                Text("Actual Rolls", color = Slate400, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(Slate100.copy(alpha = 0.85f))
                )
                Text("Expected 2d6 Odds", color = Slate400, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun LedgerStatChip(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(AncientShapes.Small)
            .background(ObsidianMattePanel)
            .border(1.dp, BronzeHairlineDim, AncientShapes.Small)
            .padding(horizontal = 8.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label.uppercase(),
            color = Slate400,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.5.sp
        )
        Text(
            text = value,
            color = valueColor,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Pure helper computing fun post-game superlatives from the finished match state.
 */
fun computeMatchAwardHighlights(state: AppUiState): List<MatchAwardHighlight> {
    if (state.players.isEmpty()) return emptyList()
    val awards = mutableListOf<MatchAwardHighlight>()

    val topHarvester = state.players
        .map { p -> p to (state.playerMatchStats[p.id]?.totalHarvested ?: 0) }
        .maxByOrNull { it.second }
    if (topHarvester != null && topHarvester.second > 0) {
        awards.add(
            MatchAwardHighlight(
                title = "Master Harvester",
                subtitle = "Most cards produced",
                winnerName = topHarvester.first.name,
                winnerId = topHarvester.first.id,
                metricText = "${topHarvester.second} cards",
                glyph = AncientGlyph.WHEAT_PLENTY
            )
        )
    }

    val topTrader = state.players
        .map { p -> p to (state.playerMatchStats[p.id]?.tradesCompleted ?: 0) }
        .maxByOrNull { it.second }
    if (topTrader != null && topTrader.second > 0) {
        awards.add(
            MatchAwardHighlight(
                title = "Savvy Merchant",
                subtitle = "Most trades sealed",
                winnerName = topTrader.first.name,
                winnerId = topTrader.first.id,
                metricText = "${topTrader.second} trades",
                glyph = AncientGlyph.BALANCE_SCALES
            )
        )
    }

    val mostRobbed = state.players
        .map { p -> p to (state.playerMatchStats[p.id]?.totalRobberLoss ?: 0) }
        .maxByOrNull { it.second }
    if (mostRobbed != null && mostRobbed.second > 0) {
        awards.add(
            MatchAwardHighlight(
                title = "Robber's Target",
                subtitle = "Most lost to 7s & blocks",
                winnerName = mostRobbed.first.name,
                winnerId = mostRobbed.first.id,
                metricText = "-${mostRobbed.second} cards",
                glyph = AncientGlyph.ROBBER
            )
        )
    }

    val topBandit = state.players
        .map { p -> p to (state.playerMatchStats[p.id]?.cardsStolenByMe ?: 0) }
        .maxByOrNull { it.second }
    if (topBandit != null && topBandit.second > 0) {
        awards.add(
            MatchAwardHighlight(
                title = "Shadow Bandit",
                subtitle = "Most cards pilfered",
                winnerName = topBandit.first.name,
                winnerId = topBandit.first.id,
                metricText = "${topBandit.second} stolen",
                glyph = AncientGlyph.SWORD
            )
        )
    }

    val topCities = state.players
        .map { p -> p to state.buildings.values.count { it.owner == p.id && it.type == BuildingType.CITY } }
        .maxByOrNull { it.second }
    if (topCities != null && topCities.second > 0) {
        awards.add(
            MatchAwardHighlight(
                title = "Grand Architect",
                subtitle = "Most cities raised",
                winnerName = topCities.first.name,
                winnerId = topCities.first.id,
                metricText = "${topCities.second} ${if (topCities.second == 1) "city" else "cities"}",
                glyph = AncientGlyph.CITY
            )
        )
    }

    val totalRolls = state.rollCounts.values.sum()
    if (totalRolls > 0) {
        val hottest = (2..12).maxByOrNull { state.rollCounts[it] ?: 0 } ?: 7
        val hCnt = state.rollCounts[hottest] ?: 0
        awards.add(
            MatchAwardHighlight(
                title = "Favored Roll",
                subtitle = "$totalRolls total rolls",
                winnerName = "Number #$hottest",
                winnerId = null,
                metricText = "Hit ${hCnt}×",
                glyph = AncientGlyph.DICE
            )
        )
    }

    return awards.take(4)
}

@Composable
fun PostGameAwardsSection(
    state: AppUiState,
    modifier: Modifier = Modifier
) {
    val awards = remember(state.players, state.playerMatchStats, state.buildings, state.rollCounts) {
        computeMatchAwardHighlights(state)
    }
    val career = state.careerStats

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (awards.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(AncientShapes.Panel)
                    .background(ObsidianMatteDeep)
                    .border(1.dp, BronzeHairlineDim, AncientShapes.Panel)
                    .padding(10.dp)
                    .testTag("post_game_awards_card"),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AncientGlyphIcon(
                        glyph = AncientGlyph.CROWN,
                        tint = BronzeGoldTrim,
                        size = 13.dp
                    )
                    Text(
                        text = "MATCH HIGHLIGHTS • ${state.turnNumber} TURNS",
                        color = Amber300,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.7.sp
                    )
                }

                awards.chunked(2).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        rowItems.forEach { award ->
                            val pal = award.winnerId?.let { state.players.paletteFor(it) }
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(AncientShapes.Button)
                                    .background(ObsidianMattePanel)
                                    .border(1.dp, BronzeHairlineDim, AncientShapes.Button)
                                    .padding(horizontal = 9.dp, vertical = 7.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    AncientGlyphIcon(
                                        glyph = award.glyph,
                                        tint = BronzeGoldTrim,
                                        size = 12.dp
                                    )
                                    Text(
                                        text = award.title,
                                        color = Amber200,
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
                                    if (pal != null) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(pal.color)
                                        )
                                    }
                                    Text(
                                        text = award.winnerName,
                                        color = Slate100,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = "${award.metricText} • ${award.subtitle}",
                                    color = Slate400,
                                    fontSize = 9.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (rowItems.size == 1) {
                            Box(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        if (career.matchesPlayed > 0) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(AncientShapes.Panel)
                    .background(ObsidianMatteSelected)
                    .border(1.dp, BronzeHairline, AncientShapes.Panel)
                    .padding(horizontal = 10.dp, vertical = 7.dp)
                    .testTag("victory_career_strip"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AncientGlyphIcon(
                        glyph = AncientGlyph.TROPHY,
                        tint = Amber300,
                        size = 13.dp
                    )
                    Text(
                        text = "Career: ${career.matchesWon}W–${career.matchesPlayed - career.matchesWon}L (${career.winRatePercent}%)",
                        color = Slate100,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Text(
                    text = buildString {
                        append("Streak ${career.currentWinStreak}")
                        career.fastestWinTurns?.let { append(" • Best ${it}T") }
                    },
                    color = Amber200,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CareerStatsModalContent(
    state: AppUiState,
    viewModel: GameViewModel
) {
    val career = state.careerStats
    var confirmReset by remember { mutableStateOf(false) }

    if (career.matchesPlayed == 0) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(AncientShapes.Panel)
                .background(ObsidianMatteDeep)
                .border(1.dp, BronzeHairlineDim, AncientShapes.Panel)
                .padding(horizontal = 16.dp, vertical = 22.dp)
                .testTag("career_stats_empty_state"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AncientGlyphIcon(
                glyph = AncientGlyph.TROPHY,
                tint = BronzeGoldTrim,
                size = 30.dp
            )
            Text(
                text = "Your Tavern Chronicle Awaits",
                color = Amber200,
                fontSize = 14.sp,
                fontWeight = FontWeight.Black
            )
            Text(
                text = "Finish your first match to begin tracking local career wins, win streaks, fastest victories, harvest totals, and match history on this device.",
                color = Slate300,
                fontSize = 11.5.sp,
                lineHeight = 16.sp,
                textAlign = TextAlign.Center
            )
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("career_stats_content"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CareerKpiCard(
                label = "Win Rate",
                primary = "${career.winRatePercent}%",
                secondary = "${career.matchesWon}W – ${career.matchesPlayed - career.matchesWon}L (${career.matchesPlayed} played)",
                accent = Emerald400,
                modifier = Modifier.weight(1f)
            )
            CareerKpiCard(
                label = "Win Streak",
                primary = "${career.currentWinStreak}",
                secondary = "Best Streak: ${career.bestWinStreak}",
                accent = Amber300,
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CareerKpiCard(
                label = "Fastest Victory",
                primary = career.fastestWinTurns?.let { "$it Turns" } ?: "—",
                secondary = "Avg ${String.format("%.1f", career.avgVp)} VP / match",
                accent = SeaTeal200,
                modifier = Modifier.weight(1f)
            )
            CareerKpiCard(
                label = "Peak Score",
                primary = "${career.highestVpInMatch} VP",
                secondary = "Total Earned: ${career.totalVpEarned} VP",
                accent = Amber200,
                modifier = Modifier.weight(1f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(AncientShapes.Panel)
                .background(ObsidianMatteDeep)
                .border(1.dp, BronzeHairlineDim, AncientShapes.Panel)
                .padding(11.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "LIFETIME TAVERN LEDGER",
                color = Amber300,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.7.sp
            )
            CareerLedgerRow("Resources & Commodities Harvested", "${career.totalResourcesHarvested}", Emerald400)
            CareerLedgerRow("Trades Completed", "${career.totalTradesCompleted}", SeaTeal200)
            CareerLedgerRow("Cards Stolen with Robber", "${career.totalRobberSteals}", Rose400)
            CareerLedgerRow("Longest Road Titles Held at Finish", "${career.longestRoadAwards}", Amber200)
            CareerLedgerRow("Largest Army Titles Held at Finish", "${career.largestArmyAwards}", Amber200)

            if (career.winsByExpansion.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(BronzeHairlineDim)
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    career.winsByExpansion.entries.sortedByDescending { it.value }.forEach { (exp, wins) ->
                        Box(
                            modifier = Modifier
                                .clip(AncientShapes.Small)
                                .background(ObsidianMatteSelected)
                                .border(1.dp, BronzeHairline, AncientShapes.Small)
                                .padding(horizontal = 7.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "$exp: ${wins}W",
                                color = Amber200,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        }

        if (career.recentMatches.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(AncientShapes.Panel)
                    .background(ObsidianMatteDeep)
                    .border(1.dp, BronzeHairlineDim, AncientShapes.Panel)
                    .padding(11.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "RECENT CHRONICLES",
                    color = Amber300,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.7.sp
                )
                career.recentMatches.forEach { m ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(AncientShapes.Small)
                            .background(ObsidianMattePanel)
                            .border(
                                width = 1.dp,
                                color = if (m.won) Emerald500.copy(alpha = 0.5f) else BronzeHairlineDim,
                                shape = AncientShapes.Small
                            )
                            .padding(horizontal = 9.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(AncientShapes.Micro)
                                    .background(if (m.won) Emerald500.copy(alpha = 0.25f) else Rose950)
                                    .border(
                                        width = 1.dp,
                                        color = if (m.won) Emerald400 else Rose400,
                                        shape = AncientShapes.Micro
                                    )
                                    .padding(horizontal = 5.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = if (m.won) "WIN" else "LOSS",
                                    color = if (m.won) Emerald400 else Rose400,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                            Column {
                                Text(
                                    text = "${m.expansionName} • ${m.playerCount}P ${m.difficultyName}",
                                    color = Slate100,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (m.won) "You won in ${m.turns} turns" else "${m.winnerName} won in ${m.turns} turns",
                                    color = Slate400,
                                    fontSize = 9.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Text(
                            text = "${m.localVp}/${m.vpTarget} VP",
                            color = Amber200,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }
        }

        Button(
            onClick = {
                if (confirmReset) {
                    viewModel.resetCareerStats()
                    confirmReset = false
                } else {
                    confirmReset = true
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 44.dp)
                .testTag("career_stats_reset_button"),
            shape = AncientShapes.Button,
            border = BorderStroke(1.dp, if (confirmReset) Rose400 else BronzeHairlineDim),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (confirmReset) Rose600 else ObsidianMatteRaised,
                contentColor = if (confirmReset) Color.White else Slate300
            )
        ) {
            Text(
                text = if (confirmReset) "Tap Again to Erase Local Career Stats" else "Reset Local Career Stats",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun CareerKpiCard(
    label: String,
    primary: String,
    secondary: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(AncientShapes.Panel)
            .background(ObsidianMatteDeep)
            .border(1.dp, BronzeHairlineDim, AncientShapes.Panel)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = label.uppercase(),
            color = Slate400,
            fontSize = 9.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.6.sp
        )
        Text(
            text = primary,
            color = accent,
            fontSize = 18.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = secondary,
            color = Slate300,
            fontSize = 9.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CareerLedgerRow(
    label: String,
    value: String,
    valueColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = Slate200,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium
        )
        Text(
            text = value,
            color = valueColor,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Black
        )
    }
}
