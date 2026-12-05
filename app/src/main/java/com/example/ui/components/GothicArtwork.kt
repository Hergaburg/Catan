package com.example.ui.components

import android.graphics.BitmapFactory
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import com.example.R
import com.example.model.CommodityType
import com.example.model.ResourceType
import com.example.model.TerrainType

/**
 * Shared Gothic Dark Fantasy oil-painting artwork mappings and high-contrast gothic-engraved
 * classic Catan silhouettes for base + expansion hexes, harbor medallions, hand cards, and modals.
 */
@DrawableRes
fun gothicResourceArtDrawable(resource: ResourceType): Int = when (resource) {
    ResourceType.LUMBER -> R.drawable.img_gothic_lumber
    ResourceType.BRICK -> R.drawable.img_gothic_brick
    ResourceType.WOOL -> R.drawable.img_gothic_wool
    ResourceType.GRAIN -> R.drawable.img_gothic_grain
    ResourceType.ORE -> R.drawable.img_gothic_ore
}

@DrawableRes
fun gothicCommodityArtDrawable(commodity: CommodityType): Int = when (commodity) {
    CommodityType.CLOTH -> R.drawable.img_gothic_cloth
    CommodityType.COIN -> R.drawable.img_gothic_coin
    CommodityType.PAPER -> R.drawable.img_gothic_paper
}

@DrawableRes
fun gothicTerrainArtDrawable(terrain: TerrainType): Int? = when (terrain) {
    TerrainType.FOREST -> R.drawable.img_gothic_lumber
    TerrainType.HILLS -> R.drawable.img_gothic_brick
    TerrainType.PASTURE -> R.drawable.img_gothic_wool
    TerrainType.FIELDS -> R.drawable.img_gothic_grain
    TerrainType.MOUNTAINS -> R.drawable.img_gothic_ore
    TerrainType.DESERT -> R.drawable.img_gothic_desert
    TerrainType.GOLD -> R.drawable.img_gothic_gold
    TerrainType.LAKE -> R.drawable.img_gothic_lake
    TerrainType.SEA -> null
}

@DrawableRes
fun gothicFogArtDrawable(): Int = R.drawable.img_gothic_fog

@DrawableRes
fun gothicGoldArtDrawable(): Int = R.drawable.img_gothic_gold

@DrawableRes
fun gothicLakeArtDrawable(): Int = R.drawable.img_gothic_lake

/**
 * High-contrast gothic biome signature accents aligned with classic Catan color recognition.
 */
fun gothicResourceAccent(resource: ResourceType): Color = when (resource) {
    ResourceType.LUMBER -> Color(0xFF48AD6E)
    ResourceType.BRICK -> Color(0xFFDC6244)
    ResourceType.WOOL -> Color(0xFF9EC762)
    ResourceType.GRAIN -> Color(0xFFEEC34F)
    ResourceType.ORE -> Color(0xFFAEBBD0)
}

fun gothicCommodityAccent(commodity: CommodityType): Color = when (commodity) {
    CommodityType.CLOTH -> Color(0xFFE4AA4F)
    CommodityType.COIN -> Color(0xFF8BC4EA)
    CommodityType.PAPER -> Color(0xFF64C8A2)
}

fun gothicTerrainAccent(terrain: TerrainType): Color = when (terrain) {
    TerrainType.FOREST -> gothicResourceAccent(ResourceType.LUMBER)
    TerrainType.HILLS -> gothicResourceAccent(ResourceType.BRICK)
    TerrainType.PASTURE -> gothicResourceAccent(ResourceType.WOOL)
    TerrainType.FIELDS -> gothicResourceAccent(ResourceType.GRAIN)
    TerrainType.MOUNTAINS -> gothicResourceAccent(ResourceType.ORE)
    TerrainType.DESERT -> Color(0xFFC2AE8E)
    TerrainType.GOLD -> Color(0xFFF5CA52)
    TerrainType.LAKE -> Color(0xFF62B8CC)
    TerrainType.SEA -> Color(0xFF4E6B8A)
}

data class GothicBoardArtCache(
    val terrainBitmaps: Map<TerrainType, ImageBitmap>,
    val resourceBitmaps: Map<ResourceType, ImageBitmap>,
    val fogBitmap: ImageBitmap? = null
)

@Composable
fun rememberGothicBoardArtCache(): GothicBoardArtCache {
    val resources = LocalContext.current.resources
    return remember(resources) {
        val decodedByResId = HashMap<Int, ImageBitmap>(10)
        fun decode(@DrawableRes resId: Int): ImageBitmap? {
            decodedByResId[resId]?.let { return it }
            val opts = BitmapFactory.Options().apply {
                inScaled = false
            }
            val bmp = runCatching {
                BitmapFactory.decodeResource(resources, resId, opts)?.asImageBitmap()
            }.getOrNull()
            if (bmp != null) decodedByResId[resId] = bmp
            return bmp
        }

        val terrainMap = buildMap<TerrainType, ImageBitmap> {
            TerrainType.entries.forEach { terrain ->
                val resId = gothicTerrainArtDrawable(terrain) ?: return@forEach
                decode(resId)?.let { put(terrain, it) }
            }
        }
        val resourceMap = buildMap<ResourceType, ImageBitmap> {
            ResourceType.entries.forEach { res ->
                decode(gothicResourceArtDrawable(res))?.let { put(res, it) }
            }
        }
        val fogBmp = decode(gothicFogArtDrawable())
        GothicBoardArtCache(
            terrainBitmaps = terrainMap,
            resourceBitmaps = resourceMap,
            fogBitmap = fogBmp
        )
    }
}

/**
 * Draws a crisp, instantly recognizable gothic-engraved classic Catan resource silhouette
 * centered at (cx, cy) within the given radius.
 */
fun DrawScope.drawGothicResourceSilhouette(
    resource: ResourceType,
    cx: Float,
    cy: Float,
    radius: Float,
    accentColor: Color = gothicResourceAccent(resource),
    outlineColor: Color = Color(0xFF0A080E)
) {
    val r = radius
    val strokeW = (r * 0.14f).coerceIn(0.8f, 2.2f)
    when (resource) {
        ResourceType.LUMBER -> {
            // Iconic gothic two-tier evergreen pine tree + trunk
            val trunkW = r * 0.28f
            val trunkH = r * 0.42f
            drawRoundRect(
                color = Color(0xFF8B6242),
                topLeft = Offset(cx - trunkW / 2f, cy + r * 0.34f),
                size = Size(trunkW, trunkH),
                cornerRadius = CornerRadius(r * 0.08f, r * 0.08f)
            )
            val lower = Path().apply {
                moveTo(cx, cy - r * 0.28f)
                lineTo(cx - r * 0.72f, cy + r * 0.44f)
                lineTo(cx + r * 0.72f, cy + r * 0.44f)
                close()
            }
            drawPath(lower, color = outlineColor, style = Stroke(width = strokeW * 1.3f, join = StrokeJoin.Round))
            drawPath(lower, color = accentColor)
            drawPath(lower, color = Color(0xFFE7F6EC).copy(alpha = 0.72f), style = Stroke(width = strokeW * 0.55f, join = StrokeJoin.Round))

            val upper = Path().apply {
                moveTo(cx, cy - r * 0.84f)
                lineTo(cx - r * 0.56f, cy + r * 0.02f)
                lineTo(cx + r * 0.56f, cy + r * 0.02f)
                close()
            }
            drawPath(upper, color = outlineColor, style = Stroke(width = strokeW * 1.2f, join = StrokeJoin.Round))
            drawPath(upper, color = Color(0xFF5DC483))
            drawPath(upper, color = Color(0xFFF0FAF3).copy(alpha = 0.82f), style = Stroke(width = strokeW * 0.55f, join = StrokeJoin.Round))
        }

        ResourceType.BRICK -> {
            // Iconic staggered 3-brick kiln stack with dark mortar lines
            val bw = r * 0.74f
            val bh = r * 0.42f
            val cr = CornerRadius(r * 0.10f, r * 0.10f)
            val bricks = listOf(
                Triple(cx - bw - r * 0.05f, cy + r * 0.06f, Color(0xFFC44D34)),
                Triple(cx + r * 0.05f, cy + r * 0.06f, Color(0xFFA93C27)),
                Triple(cx - bw / 2f, cy - bh - r * 0.03f, accentColor)
            )
            bricks.forEach { (bx, by, fill) ->
                drawRoundRect(
                    color = outlineColor,
                    topLeft = Offset(bx - strokeW * 0.5f, by - strokeW * 0.5f),
                    size = Size(bw + strokeW, bh + strokeW),
                    cornerRadius = cr
                )
                drawRoundRect(
                    color = fill,
                    topLeft = Offset(bx, by),
                    size = Size(bw, bh),
                    cornerRadius = cr
                )
                drawLine(
                    color = Color(0xFFF9D7C8).copy(alpha = 0.85f),
                    start = Offset(bx + bw * 0.16f, by + bh * 0.25f),
                    end = Offset(bx + bw * 0.84f, by + bh * 0.25f),
                    strokeWidth = (r * 0.10f).coerceIn(0.6f, 1.5f),
                    cap = StrokeCap.Round
                )
            }
        }

        ResourceType.WOOL -> {
            // Iconic highland sheep silhouette on sage pasture turf
            drawOval(
                color = accentColor.copy(alpha = 0.85f),
                topLeft = Offset(cx - r * 0.74f, cy + r * 0.34f),
                size = Size(r * 1.48f, r * 0.42f)
            )
            // Legs
            drawLine(
                color = Color(0xFF1F1A24),
                start = Offset(cx - r * 0.26f, cy + r * 0.18f),
                end = Offset(cx - r * 0.28f, cy + r * 0.62f),
                strokeWidth = (r * 0.18f).coerceIn(1.1f, 2.6f),
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color(0xFF1F1A24),
                start = Offset(cx + r * 0.32f, cy + r * 0.18f),
                end = Offset(cx + r * 0.34f, cy + r * 0.62f),
                strokeWidth = (r * 0.18f).coerceIn(1.1f, 2.6f),
                cap = StrokeCap.Round
            )
            // Fleecy wool clouds (bone-ivory with obsidian shadow rim)
            val puffs = listOf(
                Triple(cx - r * 0.22f, cy - r * 0.04f, r * 0.36f),
                Triple(cx + r * 0.14f, cy - r * 0.18f, r * 0.40f),
                Triple(cx + r * 0.42f, cy + r * 0.02f, r * 0.31f),
                Triple(cx + r * 0.04f, cy + r * 0.14f, r * 0.34f)
            )
            puffs.forEach { (px, py, pr) ->
                drawCircle(color = outlineColor, radius = pr + strokeW * 0.7f, center = Offset(px, py))
            }
            puffs.forEach { (px, py, pr) ->
                drawCircle(color = Color(0xFFF2EAE0), radius = pr, center = Offset(px, py))
            }
            // Dark sheep head & ear facing left
            drawOval(
                color = Color(0xFF1E1A24),
                topLeft = Offset(cx - r * 0.76f, cy - r * 0.22f),
                size = Size(r * 0.48f, r * 0.38f)
            )
            drawOval(
                color = Color(0xFFD6CEC2).copy(alpha = 0.65f),
                topLeft = Offset(cx - r * 0.76f, cy - r * 0.22f),
                size = Size(r * 0.48f, r * 0.38f),
                style = Stroke(width = strokeW * 0.5f)
            )
            drawCircle(
                color = Color(0xFFF2EAE0),
                radius = (r * 0.07f).coerceAtLeast(0.7f),
                center = Offset(cx - r * 0.56f, cy - r * 0.08f)
            )
        }

        ResourceType.GRAIN -> {
            // Iconic classic Catan wheat stalk with angled harvest kernels
            drawLine(
                color = outlineColor,
                start = Offset(cx, cy + r * 0.80f),
                end = Offset(cx, cy - r * 0.78f),
                strokeWidth = (r * 0.28f).coerceIn(1.5f, 3.6f),
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color(0xFFFBE698),
                start = Offset(cx, cy + r * 0.78f),
                end = Offset(cx, cy - r * 0.74f),
                strokeWidth = (r * 0.14f).coerceIn(0.9f, 2.0f),
                cap = StrokeCap.Round
            )
            val kernels = listOf(
                Triple(cx - r * 0.28f, cy - r * 0.36f, -32f),
                Triple(cx + r * 0.28f, cy - r * 0.36f, 32f),
                Triple(cx - r * 0.32f, cy + r * 0.08f, -34f),
                Triple(cx + r * 0.32f, cy + r * 0.08f, 34f),
                Triple(cx - r * 0.26f, cy + r * 0.46f, -32f),
                Triple(cx + r * 0.26f, cy + r * 0.46f, 32f)
            )
            val kw = r * 0.36f
            val kh = r * 0.52f
            kernels.forEachIndexed { idx, (kx, ky, deg) ->
                rotate(degrees = deg, pivot = Offset(kx, ky)) {
                    drawOval(
                        color = outlineColor,
                        topLeft = Offset(kx - kw / 2f - strokeW * 0.45f, ky - kh / 2f - strokeW * 0.45f),
                        size = Size(kw + strokeW * 0.9f, kh + strokeW * 0.9f)
                    )
                    drawOval(
                        color = if (idx % 2 == 0) accentColor else Color(0xFFD9A334),
                        topLeft = Offset(kx - kw / 2f, ky - kh / 2f),
                        size = Size(kw, kh)
                    )
                    drawOval(
                        color = Color(0xFFFFF3C2).copy(alpha = 0.8f),
                        topLeft = Offset(kx - kw / 2f, ky - kh / 2f),
                        size = Size(kw, kh),
                        style = Stroke(width = strokeW * 0.45f)
                    )
                }
            }
        }

        ResourceType.ORE -> {
            // Iconic craggy twin gothic mountain peaks with moonlit snow/ore facets
            val leftPeak = Path().apply {
                moveTo(cx - r * 0.80f, cy + r * 0.64f)
                lineTo(cx - r * 0.20f, cy - r * 0.66f)
                lineTo(cx + r * 0.40f, cy + r * 0.64f)
                close()
            }
            val rightPeak = Path().apply {
                moveTo(cx - r * 0.14f, cy + r * 0.64f)
                lineTo(cx + r * 0.36f, cy - r * 0.42f)
                lineTo(cx + r * 0.84f, cy + r * 0.64f)
                close()
            }
            drawPath(rightPeak, color = outlineColor, style = Stroke(width = strokeW * 1.25f, join = StrokeJoin.Round))
            drawPath(rightPeak, color = Color(0xFF6B7990))
            drawPath(leftPeak, color = outlineColor, style = Stroke(width = strokeW * 1.25f, join = StrokeJoin.Round))
            drawPath(leftPeak, color = accentColor)

            // Sunlit/moonlit silver-ivory crest caps
            val leftCap = Path().apply {
                moveTo(cx - r * 0.20f, cy - r * 0.66f)
                lineTo(cx - r * 0.44f, cy - r * 0.12f)
                lineTo(cx - r * 0.16f, cy - r * 0.22f)
                lineTo(cx + r * 0.05f, cy - r * 0.10f)
                close()
            }
            drawPath(leftCap, color = Color(0xFFF2F5FA))
            val rightCap = Path().apply {
                moveTo(cx + r * 0.36f, cy - r * 0.42f)
                lineTo(cx + r * 0.18f, cy - r * 0.02f)
                lineTo(cx + r * 0.54f, cy - r * 0.02f)
                close()
            }
            drawPath(rightCap, color = Color(0xFFDCE4F0))
            drawPath(leftPeak, color = Color(0xFFE6ECF5).copy(alpha = 0.72f), style = Stroke(width = strokeW * 0.5f, join = StrokeJoin.Round))
            drawPath(rightPeak, color = Color(0xFFD2DCEB).copy(alpha = 0.65f), style = Stroke(width = strokeW * 0.5f, join = StrokeJoin.Round))
        }
    }
}

/**
 * Draws a crisp, instantly recognizable gothic-engraved Cities & Knights commodity silhouette
 * (Cloth bolt, Sovereign Coin stack, Wax-Sealed Paper scroll).
 */
fun DrawScope.drawGothicCommoditySilhouette(
    commodity: CommodityType,
    cx: Float,
    cy: Float,
    radius: Float,
    accentColor: Color = gothicCommodityAccent(commodity),
    outlineColor: Color = Color(0xFF0A080E)
) {
    val r = radius
    val strokeW = (r * 0.14f).coerceIn(0.8f, 2.1f)
    when (commodity) {
        CommodityType.CLOTH -> {
            // Draped crimson-velvet & gold-trimmed bolt of cloth
            val drape = Path().apply {
                moveTo(cx - r * 0.56f, cy + r * 0.04f)
                lineTo(cx + r * 0.46f, cy + r * 0.04f)
                lineTo(cx + r * 0.68f, cy + r * 0.66f)
                quadraticTo(cx + r * 0.05f, cy + r * 0.48f, cx - r * 0.44f, cy + r * 0.68f)
                close()
            }
            drawPath(drape, color = outlineColor, style = Stroke(width = strokeW * 1.2f, join = StrokeJoin.Round))
            drawPath(drape, color = Color(0xFF9F1E2F))
            drawPath(drape, color = accentColor, style = Stroke(width = strokeW * 0.7f, join = StrokeJoin.Round))

            // Rolled velvet cylinder on top
            drawRoundRect(
                color = outlineColor,
                topLeft = Offset(cx - r * 0.68f - strokeW * 0.5f, cy - r * 0.56f - strokeW * 0.5f),
                size = Size(r * 1.36f + strokeW, r * 0.64f + strokeW),
                cornerRadius = CornerRadius(r * 0.30f, r * 0.30f)
            )
            drawRoundRect(
                color = Color(0xFFB8283A),
                topLeft = Offset(cx - r * 0.68f, cy - r * 0.56f),
                size = Size(r * 1.36f, r * 0.64f),
                cornerRadius = CornerRadius(r * 0.30f, r * 0.30f)
            )
            // Gold-embroidered trim band & spiral roll end
            drawLine(
                color = accentColor,
                start = Offset(cx - r * 0.24f, cy - r * 0.52f),
                end = Offset(cx - r * 0.24f, cy + r * 0.04f),
                strokeWidth = (r * 0.16f).coerceIn(1.0f, 2.2f)
            )
            drawLine(
                color = accentColor,
                start = Offset(cx + r * 0.26f, cy - r * 0.52f),
                end = Offset(cx + r * 0.26f, cy + r * 0.04f),
                strokeWidth = (r * 0.16f).coerceIn(1.0f, 2.2f)
            )
            drawCircle(
                color = Color(0xFFF2D69B),
                radius = r * 0.22f,
                center = Offset(cx - r * 0.44f, cy - r * 0.24f),
                style = Stroke(width = strokeW * 0.65f)
            )
        }

        CommodityType.COIN -> {
            // Overlapping minted silver & antique-gold sovereign coins
            val backCx = cx + r * 0.22f
            val backCy = cy - r * 0.18f
            val coinR = r * 0.52f
            drawCircle(color = outlineColor, radius = coinR + strokeW * 0.7f, center = Offset(backCx, backCy))
            drawCircle(color = Color(0xFFD6A446), radius = coinR, center = Offset(backCx, backCy))
            drawCircle(color = Color(0xFFFFF0C2), radius = coinR * 0.72f, center = Offset(backCx, backCy), style = Stroke(width = strokeW * 0.5f))

            val frontCx = cx - r * 0.18f
            val frontCy = cy + r * 0.16f
            drawCircle(color = outlineColor, radius = coinR + strokeW * 0.75f, center = Offset(frontCx, frontCy))
            drawCircle(color = accentColor, radius = coinR, center = Offset(frontCx, frontCy))
            drawCircle(color = Color(0xFFECF6FF), radius = coinR * 0.72f, center = Offset(frontCx, frontCy), style = Stroke(width = strokeW * 0.6f))
            // Engraved crown / diamond center mint mark
            val mint = Path().apply {
                moveTo(frontCx, frontCy - coinR * 0.40f)
                lineTo(frontCx + coinR * 0.30f, frontCy)
                lineTo(frontCx, frontCy + coinR * 0.40f)
                lineTo(frontCx - coinR * 0.30f, frontCy)
                close()
            }
            drawPath(mint, color = Color(0xFF102A43))
            drawPath(mint, color = Color(0xFFF5FAFF), style = Stroke(width = strokeW * 0.45f))
        }

        CommodityType.PAPER -> {
            // Rolled bone-ivory parchment scroll with crimson wax seal & ruled ink lines
            val bodyW = r * 1.12f
            val bodyH = r * 1.16f
            val cr = CornerRadius(r * 0.16f, r * 0.16f)
            drawRoundRect(
                color = outlineColor,
                topLeft = Offset(cx - bodyW / 2f - strokeW * 0.5f, cy - bodyH / 2f - strokeW * 0.5f),
                size = Size(bodyW + strokeW, bodyH + strokeW),
                cornerRadius = cr
            )
            drawRoundRect(
                color = Color(0xFFEBE0CC),
                topLeft = Offset(cx - bodyW / 2f, cy - bodyH / 2f),
                size = Size(bodyW, bodyH),
                cornerRadius = cr
            )
            drawRoundRect(
                color = accentColor,
                topLeft = Offset(cx - bodyW / 2f, cy - bodyH / 2f),
                size = Size(bodyW, bodyH),
                cornerRadius = cr,
                style = Stroke(width = strokeW * 0.7f)
            )
            // Scroll roll top & bottom bars
            drawRoundRect(
                color = Color(0xFFCBBBA0),
                topLeft = Offset(cx - bodyW * 0.58f, cy - bodyH * 0.56f),
                size = Size(bodyW * 1.16f, r * 0.26f),
                cornerRadius = CornerRadius(r * 0.12f, r * 0.12f)
            )
            // Ruled manuscript lines
            for (i in -1..1) {
                val ly = cy + i * r * 0.22f - r * 0.04f
                drawLine(
                    color = Color(0xFF2B2430).copy(alpha = 0.72f),
                    start = Offset(cx - bodyW * 0.30f, ly),
                    end = Offset(cx + bodyW * 0.30f, ly),
                    strokeWidth = (r * 0.10f).coerceIn(0.6f, 1.4f),
                    cap = StrokeCap.Round
                )
            }
            // Crimson wax seal in lower-right corner
            drawCircle(
                color = Color(0xFFC92C3D),
                radius = r * 0.24f,
                center = Offset(cx + bodyW * 0.24f, cy + bodyH * 0.28f)
            )
            drawCircle(
                color = Color(0xFFF6C2C8),
                radius = r * 0.12f,
                center = Offset(cx + bodyW * 0.24f, cy + bodyH * 0.28f),
                style = Stroke(width = strokeW * 0.4f)
            )
        }
    }
}

/**
 * Draws a crisp gothic-engraved silhouette for special expansion/non-resource hexes
 * (Gold nuggets, Desert dune/arch, Fishing Lake fish).
 */
fun DrawScope.drawGothicTerrainSilhouette(
    terrain: TerrainType,
    cx: Float,
    cy: Float,
    radius: Float,
    outlineColor: Color = Color(0xFF0A080E)
) {
    val res = terrain.resource
    if (res != null) {
        drawGothicResourceSilhouette(res, cx, cy, radius, outlineColor = outlineColor)
        return
    }
    val r = radius
    val strokeW = (r * 0.14f).coerceIn(0.8f, 2.0f)
    when (terrain) {
        TerrainType.GOLD -> {
            // Iconic gleaming 3-bar stacked gold ingots + star glint
            val bars = listOf(
                Triple(cx - r * 0.34f, cy + r * 0.28f, Color(0xFFD49E2A)),
                Triple(cx + r * 0.34f, cy + r * 0.28f, Color(0xFFBC861F)),
                Triple(cx, cy - r * 0.20f, Color(0xFFF7CE54))
            )
            bars.forEach { (bx, by, fill) ->
                val bar = Path().apply {
                    moveTo(bx - r * 0.38f, by + r * 0.22f)
                    lineTo(bx - r * 0.26f, by - r * 0.22f)
                    lineTo(bx + r * 0.26f, by - r * 0.22f)
                    lineTo(bx + r * 0.38f, by + r * 0.22f)
                    close()
                }
                drawPath(bar, color = outlineColor, style = Stroke(width = strokeW * 1.2f, join = StrokeJoin.Round))
                drawPath(bar, color = fill)
                drawLine(
                    color = Color(0xFFFFF8D6),
                    start = Offset(bx - r * 0.18f, by - r * 0.10f),
                    end = Offset(bx + r * 0.18f, by - r * 0.10f),
                    strokeWidth = (r * 0.10f).coerceIn(0.6f, 1.4f),
                    cap = StrokeCap.Round
                )
            }
            // Bright 4-point star glint above top bar
            val gx = cx + r * 0.44f
            val gy = cy - r * 0.54f
            val gr = r * 0.26f
            drawLine(Color(0xFFFFF6CC), Offset(gx - gr, gy), Offset(gx + gr, gy), strokeWidth = strokeW * 0.7f, cap = StrokeCap.Round)
            drawLine(Color(0xFFFFF6CC), Offset(gx, gy - gr), Offset(gx, gy + gr), strokeWidth = strokeW * 0.7f, cap = StrokeCap.Round)
        }

        TerrainType.DESERT -> {
            // Iconic desert dune & crescent moon silhouette
            val dune = Path().apply {
                moveTo(cx - r * 0.80f, cy + r * 0.56f)
                quadraticTo(cx - r * 0.18f, cy - r * 0.16f, cx + r * 0.80f, cy + r * 0.56f)
                close()
            }
            drawPath(dune, color = outlineColor, style = Stroke(width = strokeW * 1.2f, join = StrokeJoin.Round))
            drawPath(dune, color = Color(0xFFC2AE8E))
            // Crescent moon above dune
            drawCircle(color = Color(0xFFEBE0CE), radius = r * 0.32f, center = Offset(cx + r * 0.18f, cy - r * 0.34f))
            drawCircle(color = Color(0xFF1A1520), radius = r * 0.27f, center = Offset(cx + r * 0.30f, cy - r * 0.40f))
        }

        TerrainType.LAKE -> {
            // Iconic silver fish silhouette over moonlit ripple
            val fish = Path().apply {
                moveTo(cx - r * 0.56f, cy - r * 0.04f)
                quadraticTo(cx + r * 0.08f, cy - r * 0.54f, cx + r * 0.68f, cy - r * 0.04f)
                quadraticTo(cx + r * 0.08f, cy + r * 0.44f, cx - r * 0.56f, cy - r * 0.04f)
                close()
            }
            val tail = Path().apply {
                moveTo(cx - r * 0.48f, cy - r * 0.04f)
                lineTo(cx - r * 0.86f, cy - r * 0.38f)
                lineTo(cx - r * 0.86f, cy + r * 0.30f)
                close()
            }
            drawPath(tail, color = Color(0xFF7CB4C8))
            drawPath(fish, color = outlineColor, style = Stroke(width = strokeW * 1.15f, join = StrokeJoin.Round))
            drawPath(fish, color = Color(0xFFD6ECF4))
            drawCircle(color = outlineColor, radius = r * 0.09f, center = Offset(cx + r * 0.32f, cy - r * 0.10f))
        }

        else -> Unit
    }
}
