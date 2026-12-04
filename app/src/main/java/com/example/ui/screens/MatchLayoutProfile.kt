package com.example.ui.screens

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ExpansionMode
import kotlin.math.max
import kotlin.math.min

/**
 * Adaptive density tiers for in-match chrome. Lighter game modes (e.g. Base Game)
 * and roomier viewports scale up controls and resource cards to eliminate dead space,
 * while dense combined-expansion matches stay crisp and unclipped.
 */
enum class MatchDensityTier {
    SPACIOUS,
    BALANCED,
    COMPACT
}

/**
 * Computed responsive layout metrics for a single match viewport.
 * Derived purely from BoxWithConstraints container dimensions and match configuration
 * (never LocalConfiguration.current) so foldables, split-screen, and rotations adapt cleanly.
 */
data class MatchLayoutProfile(
    val isLandscape: Boolean,
    val densityTier: MatchDensityTier,
    // Portrait structure toggles
    val useTwoRowPortraitActions: Boolean,
    val portraitPlayerGridRows: Int,
    // Landscape adaptive side rail widths
    val landscapeLeftRailWidth: Dp,
    val landscapeRightRailWidth: Dp,
    // Top / Left HUD metrics
    val hudOuterPadH: Dp,
    val hudOuterPadV: Dp,
    val hudRowGap: Dp,
    val hudButtonMinHeight: Dp,
    val hudButtonPadH: Dp,
    val hudButtonGlyphSize: Dp,
    val hudButtonFontSize: TextUnit,
    val turnBadgeFontSize: TextUnit,
    val turnBadgePadV: Dp,
    val playerSlabPadH: Dp,
    val playerSlabPadV: Dp,
    val playerNameFontSize: TextUnit,
    val playerVpFontSize: TextUnit,
    val playerStatFontSize: TextUnit,
    val playerStatGlyphSize: Dp,
    val tickerFontSize: TextUnit,
    val tickerPadV: Dp,
    // Bottom Dock / Right Rail metrics
    val dockOuterPadH: Dp,
    val dockOuterPadV: Dp,
    val dockSectionGap: Dp,
    val dockMaxContentWidth: Dp,
    val handHeaderFontSize: TextUnit,
    val handChipFontSize: TextUnit,
    val handCounterGlyphSize: Dp,
    val resourceCardMinHeight: Dp,
    val resourceEmblemSize: Dp,
    val resourceLabelFontSize: TextUnit,
    val resourceCountFontSize: TextUnit,
    val resourceBadgeFontSize: TextUnit,
    val resourceCardPadV: Dp,
    val resourceCardGap: Dp,
    val resourceCardShortLabel: Boolean,
    val commodityCardMinHeight: Dp,
    val commodityEmblemSize: Dp,
    val commodityCountFontSize: TextUnit,
    val actionButtonHeight: Dp,
    val primaryCtaHeight: Dp,
    val actionButtonFontSize: TextUnit,
    val primaryCtaFontSize: TextUnit,
    val actionButtonGlyphSize: Dp,
    val primaryCtaGlyphSize: Dp,
    val actionButtonGap: Dp,
    val actionButtonCompact: Boolean,
    val landscapeRailDistributeVertically: Boolean
)

/**
 * Pure factory that computes [MatchLayoutProfile] for any screen size, orientation,
 * expansion set, player count, and board shape.
 */
fun computeMatchLayoutProfile(
    availableWidth: Dp,
    availableHeight: Dp,
    expansionMode: ExpansionMode,
    playerCount: Int,
    isLan: Boolean,
    boardAspectRatio: Float
): MatchLayoutProfile {
    val isLandscape = availableWidth > availableHeight && availableWidth >= 580.dp
    val hasSeafarers = expansionMode.hasSeafarers
    val hasCK = expansionMode.hasCitiesAndKnights
    val safeAspect = boardAspectRatio.coerceIn(0.65f, 2.2f)
    val isWideBoard = safeAspect >= 1.22f

    if (isLandscape) {
        val leftFraction = when {
            !hasCK && isWideBoard -> 0.195f
            !hasCK -> 0.21f
            hasSeafarers -> 0.215f
            else -> 0.225f
        }
        val rightFraction = when {
            !hasCK && !hasSeafarers && isWideBoard -> 0.24f
            !hasCK && !hasSeafarers -> 0.255f
            !hasCK && hasSeafarers -> 0.245f
            hasCK && hasSeafarers -> 0.255f
            else -> 0.268f
        }
        val leftRailWidth = (availableWidth * leftFraction).coerceIn(
            if (hasCK) 168.dp else 154.dp,
            if (hasCK) 232.dp else 218.dp
        )
        val rightRailWidth = (availableWidth * rightFraction).coerceIn(
            if (hasCK) 208.dp else 194.dp,
            if (hasCK) 284.dp else 268.dp
        )

        // Vertical room inside landscape side rails after accounting for expansion strips
        val railExtraHeight = (if (hasCK) 110f else 0f) + (if (hasSeafarers) 44f else 0f)
        val railHeadroom = availableHeight.value - railExtraHeight
        val tier = when {
            railHeadroom >= 355f -> MatchDensityTier.SPACIOUS
            railHeadroom >= 275f -> MatchDensityTier.BALANCED
            else -> MatchDensityTier.COMPACT
        }
        val wideRightRail = rightRailWidth >= 232.dp

        return when (tier) {
            MatchDensityTier.SPACIOUS -> MatchLayoutProfile(
                isLandscape = true,
                densityTier = tier,
                useTwoRowPortraitActions = false,
                portraitPlayerGridRows = 1,
                landscapeLeftRailWidth = leftRailWidth,
                landscapeRightRailWidth = rightRailWidth,
                hudOuterPadH = 8.dp,
                hudOuterPadV = 7.dp,
                hudRowGap = 7.dp,
                hudButtonMinHeight = 34.dp,
                hudButtonPadH = 8.dp,
                hudButtonGlyphSize = 15.dp,
                hudButtonFontSize = 11.5.sp,
                turnBadgeFontSize = 11.sp,
                turnBadgePadV = 5.dp,
                playerSlabPadH = 8.dp,
                playerSlabPadV = 6.dp,
                playerNameFontSize = 12.sp,
                playerVpFontSize = 12.sp,
                playerStatFontSize = 10.sp,
                playerStatGlyphSize = 11.dp,
                tickerFontSize = 10.5.sp,
                tickerPadV = 6.dp,
                dockOuterPadH = 8.dp,
                dockOuterPadV = 7.dp,
                dockSectionGap = 8.dp,
                dockMaxContentWidth = rightRailWidth,
                handHeaderFontSize = 10.5.sp,
                handChipFontSize = 10.sp,
                handCounterGlyphSize = 11.5.dp,
                resourceCardMinHeight = 68.dp,
                resourceEmblemSize = if (wideRightRail) 23.dp else 20.dp,
                resourceLabelFontSize = 8.sp,
                resourceCountFontSize = 16.sp,
                resourceBadgeFontSize = 7.5.sp,
                resourceCardPadV = 5.dp,
                resourceCardGap = 4.dp,
                resourceCardShortLabel = !wideRightRail,
                commodityCardMinHeight = 52.dp,
                commodityEmblemSize = 17.dp,
                commodityCountFontSize = 14.sp,
                actionButtonHeight = 46.dp,
                primaryCtaHeight = 52.dp,
                actionButtonFontSize = 11.5.sp,
                primaryCtaFontSize = 13.5.sp,
                actionButtonGlyphSize = 14.dp,
                primaryCtaGlyphSize = 16.dp,
                actionButtonGap = 6.dp,
                actionButtonCompact = false,
                landscapeRailDistributeVertically = true
            )

            MatchDensityTier.BALANCED -> MatchLayoutProfile(
                isLandscape = true,
                densityTier = tier,
                useTwoRowPortraitActions = false,
                portraitPlayerGridRows = 1,
                landscapeLeftRailWidth = leftRailWidth,
                landscapeRightRailWidth = rightRailWidth,
                hudOuterPadH = 7.dp,
                hudOuterPadV = 6.dp,
                hudRowGap = 5.dp,
                hudButtonMinHeight = 30.dp,
                hudButtonPadH = 7.dp,
                hudButtonGlyphSize = 14.dp,
                hudButtonFontSize = 11.sp,
                turnBadgeFontSize = 10.5.sp,
                turnBadgePadV = 4.dp,
                playerSlabPadH = 6.dp,
                playerSlabPadV = 4.dp,
                playerNameFontSize = 11.sp,
                playerVpFontSize = 11.sp,
                playerStatFontSize = 9.5.sp,
                playerStatGlyphSize = 10.dp,
                tickerFontSize = 10.sp,
                tickerPadV = 5.dp,
                dockOuterPadH = 7.dp,
                dockOuterPadV = 6.dp,
                dockSectionGap = 6.dp,
                dockMaxContentWidth = rightRailWidth,
                handHeaderFontSize = 10.sp,
                handChipFontSize = 9.5.sp,
                handCounterGlyphSize = 10.5.dp,
                resourceCardMinHeight = 56.dp,
                resourceEmblemSize = 19.dp,
                resourceLabelFontSize = 7.5.sp,
                resourceCountFontSize = 14.5.sp,
                resourceBadgeFontSize = 7.sp,
                resourceCardPadV = 4.dp,
                resourceCardGap = 3.5.dp,
                resourceCardShortLabel = true,
                commodityCardMinHeight = 46.dp,
                commodityEmblemSize = 15.5.dp,
                commodityCountFontSize = 13.sp,
                actionButtonHeight = 40.dp,
                primaryCtaHeight = 48.dp,
                actionButtonFontSize = 10.5.sp,
                primaryCtaFontSize = 12.5.sp,
                actionButtonGlyphSize = 13.dp,
                primaryCtaGlyphSize = 15.dp,
                actionButtonGap = 5.dp,
                actionButtonCompact = true,
                landscapeRailDistributeVertically = false
            )

            MatchDensityTier.COMPACT -> MatchLayoutProfile(
                isLandscape = true,
                densityTier = tier,
                useTwoRowPortraitActions = false,
                portraitPlayerGridRows = 1,
                landscapeLeftRailWidth = leftRailWidth,
                landscapeRightRailWidth = rightRailWidth,
                hudOuterPadH = 6.dp,
                hudOuterPadV = 5.dp,
                hudRowGap = 4.dp,
                hudButtonMinHeight = 28.dp,
                hudButtonPadH = 6.dp,
                hudButtonGlyphSize = 13.dp,
                hudButtonFontSize = 10.5.sp,
                turnBadgeFontSize = 10.sp,
                turnBadgePadV = 3.dp,
                playerSlabPadH = 5.dp,
                playerSlabPadV = 3.dp,
                playerNameFontSize = 10.5.sp,
                playerVpFontSize = 10.5.sp,
                playerStatFontSize = 9.sp,
                playerStatGlyphSize = 9.5.dp,
                tickerFontSize = 9.5.sp,
                tickerPadV = 4.dp,
                dockOuterPadH = 6.dp,
                dockOuterPadV = 5.dp,
                dockSectionGap = 5.dp,
                dockMaxContentWidth = rightRailWidth,
                handHeaderFontSize = 9.5.sp,
                handChipFontSize = 9.sp,
                handCounterGlyphSize = 10.dp,
                resourceCardMinHeight = 48.dp,
                resourceEmblemSize = 17.dp,
                resourceLabelFontSize = 7.sp,
                resourceCountFontSize = 13.sp,
                resourceBadgeFontSize = 6.5.sp,
                resourceCardPadV = 3.dp,
                resourceCardGap = 3.dp,
                resourceCardShortLabel = true,
                commodityCardMinHeight = 44.dp,
                commodityEmblemSize = 15.dp,
                commodityCountFontSize = 12.5.sp,
                actionButtonHeight = 36.dp,
                primaryCtaHeight = 46.dp,
                actionButtonFontSize = 9.5.sp,
                primaryCtaFontSize = 12.sp,
                actionButtonGlyphSize = 11.5.dp,
                primaryCtaGlyphSize = 14.dp,
                actionButtonGap = 4.dp,
                actionButtonCompact = true,
                landscapeRailDistributeVertically = false
            )
        }
    }

    // PORTRAIT MODE: compute available vertical headroom after expansion & multiplayer strips
    val portraitPlayerRows = if (playerCount >= 5 && availableWidth < 470.dp) 2 else 1
    val extraChromeDp =
        (if (hasCK) 108f else 0f) +
            (if (hasSeafarers) 44f else 0f) +
            (if (isLan) 34f else 0f) +
            (if (portraitPlayerRows == 2) 44f else 0f)
    val verticalHeadroom = availableHeight.value - extraChromeDp
    val tier = when {
        verticalHeadroom >= 690f -> MatchDensityTier.SPACIOUS
        verticalHeadroom >= 575f -> MatchDensityTier.BALANCED
        else -> MatchDensityTier.COMPACT
    }

    // Use the bold 2-row Portrait hero grid whenever C&K isn't already occupying a second action row
    // (Base Game & Seafarers-only in Spacious/Balanced), or on tablets with abundant height.
    val useTwoRowPortraitActions = !hasCK && (tier != MatchDensityTier.COMPACT)
    val dockMaxContentWidth = if (availableWidth >= 600.dp) 720.dp else availableWidth

    return when (tier) {
        MatchDensityTier.SPACIOUS -> MatchLayoutProfile(
            isLandscape = false,
            densityTier = tier,
            useTwoRowPortraitActions = useTwoRowPortraitActions,
            portraitPlayerGridRows = portraitPlayerRows,
            landscapeLeftRailWidth = 180.dp,
            landscapeRightRailWidth = 220.dp,
            hudOuterPadH = 10.dp,
            hudOuterPadV = 5.dp,
            hudRowGap = 5.dp,
            hudButtonMinHeight = 34.dp,
            hudButtonPadH = 8.dp,
            hudButtonGlyphSize = 15.dp,
            hudButtonFontSize = 12.sp,
            turnBadgeFontSize = 12.sp,
            turnBadgePadV = 5.dp,
            playerSlabPadH = 7.dp,
            playerSlabPadV = 5.dp,
            playerNameFontSize = 12.sp,
            playerVpFontSize = 12.sp,
            playerStatFontSize = 10.sp,
            playerStatGlyphSize = 11.dp,
            tickerFontSize = 11.5.sp,
            tickerPadV = 4.dp,
            dockOuterPadH = 10.dp,
            dockOuterPadV = 7.dp,
            dockSectionGap = 7.dp,
            dockMaxContentWidth = dockMaxContentWidth,
            handHeaderFontSize = 11.5.sp,
            handChipFontSize = 11.sp,
            handCounterGlyphSize = 12.5.dp,
            resourceCardMinHeight = 72.dp,
            resourceEmblemSize = 27.dp,
            resourceLabelFontSize = 9.sp,
            resourceCountFontSize = 17.5.sp,
            resourceBadgeFontSize = 8.sp,
            resourceCardPadV = 6.dp,
            resourceCardGap = 7.dp,
            resourceCardShortLabel = false,
            commodityCardMinHeight = 54.dp,
            commodityEmblemSize = 23.dp,
            commodityCountFontSize = 16.sp,
            actionButtonHeight = 48.dp,
            primaryCtaHeight = 52.dp,
            actionButtonFontSize = 12.5.sp,
            primaryCtaFontSize = 14.sp,
            actionButtonGlyphSize = 15.5.dp,
            primaryCtaGlyphSize = 17.dp,
            actionButtonGap = 7.dp,
            actionButtonCompact = false,
            landscapeRailDistributeVertically = false
        )

        MatchDensityTier.BALANCED -> MatchLayoutProfile(
            isLandscape = false,
            densityTier = tier,
            useTwoRowPortraitActions = useTwoRowPortraitActions,
            portraitPlayerGridRows = portraitPlayerRows,
            landscapeLeftRailWidth = 180.dp,
            landscapeRightRailWidth = 220.dp,
            hudOuterPadH = 9.dp,
            hudOuterPadV = 3.5.dp,
            hudRowGap = 3.5.dp,
            hudButtonMinHeight = 30.dp,
            hudButtonPadH = 7.dp,
            hudButtonGlyphSize = 14.dp,
            hudButtonFontSize = 11.5.sp,
            turnBadgeFontSize = 11.sp,
            turnBadgePadV = 3.5.dp,
            playerSlabPadH = 6.dp,
            playerSlabPadV = 3.5.dp,
            playerNameFontSize = 11.sp,
            playerVpFontSize = 11.sp,
            playerStatFontSize = 9.5.sp,
            playerStatGlyphSize = 10.dp,
            tickerFontSize = 11.sp,
            tickerPadV = 3.dp,
            dockOuterPadH = 9.dp,
            dockOuterPadV = 5.dp,
            dockSectionGap = 5.dp,
            dockMaxContentWidth = dockMaxContentWidth,
            handHeaderFontSize = 11.sp,
            handChipFontSize = 10.5.sp,
            handCounterGlyphSize = 11.5.dp,
            resourceCardMinHeight = 62.dp,
            resourceEmblemSize = 24.dp,
            resourceLabelFontSize = 8.5.sp,
            resourceCountFontSize = 16.sp,
            resourceBadgeFontSize = 7.5.sp,
            resourceCardPadV = 5.dp,
            resourceCardGap = 6.dp,
            resourceCardShortLabel = false,
            commodityCardMinHeight = 50.dp,
            commodityEmblemSize = 22.dp,
            commodityCountFontSize = 15.sp,
            actionButtonHeight = 44.dp,
            primaryCtaHeight = 48.dp,
            actionButtonFontSize = 11.sp,
            primaryCtaFontSize = 12.5.sp,
            actionButtonGlyphSize = 14.dp,
            primaryCtaGlyphSize = 15.5.dp,
            actionButtonGap = 6.dp,
            actionButtonCompact = false,
            landscapeRailDistributeVertically = false
        )

        MatchDensityTier.COMPACT -> MatchLayoutProfile(
            isLandscape = false,
            densityTier = tier,
            useTwoRowPortraitActions = false,
            portraitPlayerGridRows = portraitPlayerRows,
            landscapeLeftRailWidth = 180.dp,
            landscapeRightRailWidth = 220.dp,
            hudOuterPadH = 8.dp,
            hudOuterPadV = 2.5.dp,
            hudRowGap = 2.5.dp,
            hudButtonMinHeight = 27.dp,
            hudButtonPadH = 6.dp,
            hudButtonGlyphSize = 13.dp,
            hudButtonFontSize = 11.sp,
            turnBadgeFontSize = 10.5.sp,
            turnBadgePadV = 2.5.dp,
            playerSlabPadH = 5.dp,
            playerSlabPadV = 2.5.dp,
            playerNameFontSize = 10.5.sp,
            playerVpFontSize = 10.5.sp,
            playerStatFontSize = 9.sp,
            playerStatGlyphSize = 9.5.dp,
            tickerFontSize = 10.5.sp,
            tickerPadV = 2.dp,
            dockOuterPadH = 8.dp,
            dockOuterPadV = 4.dp,
            dockSectionGap = 3.5.dp,
            dockMaxContentWidth = dockMaxContentWidth,
            handHeaderFontSize = 10.5.sp,
            handChipFontSize = 10.sp,
            handCounterGlyphSize = 11.dp,
            resourceCardMinHeight = 54.dp,
            resourceEmblemSize = 21.dp,
            resourceLabelFontSize = 8.sp,
            resourceCountFontSize = 14.5.sp,
            resourceBadgeFontSize = 7.5.sp,
            resourceCardPadV = 4.dp,
            resourceCardGap = 5.dp,
            resourceCardShortLabel = false,
            commodityCardMinHeight = 48.dp,
            commodityEmblemSize = 21.dp,
            commodityCountFontSize = 14.5.sp,
            actionButtonHeight = 40.dp,
            primaryCtaHeight = 42.dp,
            actionButtonFontSize = 10.sp,
            primaryCtaFontSize = 10.5.sp,
            actionButtonGlyphSize = 12.5.dp,
            primaryCtaGlyphSize = 13.5.dp,
            actionButtonGap = 5.dp,
            actionButtonCompact = false,
            landscapeRailDistributeVertically = false
        )
    }
}

/**
 * Computes the zoom factor needed so the board fills the viewport along its shorter axis
 * (eliminating empty ocean bars on aspect-ratio mismatches such as wide Seafarers maps in Portrait
 * or compact Base maps in widescreen Landscape), capped safely so tiles never over-zoom.
 */
fun computeFillViewportScale(
    canvasSize: Size,
    boardWUnits: Float,
    boardHUnits: Float
): Float {
    if (canvasSize.width <= 1f || canvasSize.height <= 1f || boardWUnits <= 1f || boardHUnits <= 1f) {
        return 1f
    }
    val scaleX = canvasSize.width / boardWUnits
    val scaleY = canvasSize.height / boardHUnits
    val containScale = min(scaleX, scaleY)
    val coverScale = max(scaleX, scaleY)
    if (containScale <= 0f) return 1f
    val ratio = coverScale / containScale
    // If mismatch is negligible (<8%), no Fill mode is needed; otherwise cap to keep playability high.
    return if (ratio < 1.08f) 1f else ratio.coerceIn(1.15f, 1.85f)
}

/**
 * Clamps camera pan strictly to the rendered board's actual pixel boundaries relative to the canvas.
 * Axes where the rendered board already fits inside the canvas stay cleanly centered (maxPan = 0)
 * instead of allowing users to drag into empty ocean void.
 */
fun clampBoardPanOffset(
    panOffset: Offset,
    canvasSize: Size,
    boardWUnits: Float,
    boardHUnits: Float,
    zoomScale: Float,
    edgeBufferPx: Float = 16f
): Offset {
    if (zoomScale <= 1.01f || canvasSize.width <= 1f || canvasSize.height <= 1f ||
        boardWUnits <= 1f || boardHUnits <= 1f
    ) {
        return Offset.Zero
    }
    val baseScale = min(canvasSize.width / boardWUnits, canvasSize.height / boardHUnits)
    val totalScale = baseScale * zoomScale
    val renderedBoardW = boardWUnits * totalScale
    val renderedBoardH = boardHUnits * totalScale
    val maxPanX = if (renderedBoardW > canvasSize.width) {
        (renderedBoardW - canvasSize.width) / 2f + edgeBufferPx
    } else {
        0f
    }
    val maxPanY = if (renderedBoardH > canvasSize.height) {
        (renderedBoardH - canvasSize.height) / 2f + edgeBufferPx
    } else {
        0f
    }
    return Offset(
        x = panOffset.x.coerceIn(-maxPanX, maxPanX),
        y = panOffset.y.coerceIn(-maxPanY, maxPanY)
    )
}
