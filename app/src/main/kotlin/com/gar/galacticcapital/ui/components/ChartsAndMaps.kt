package com.gar.galacticcapital.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gar.galacticcapital.sim.model.*
import com.gar.galacticcapital.ui.theme.GarColors
import com.gar.galacticcapital.ui.theme.fmtPrice
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Professional Bloomberg-style Candlestick Chart with SMA20, Bollinger Bands, and Volume bars.
 */
@Composable
fun CandlestickChart(
    candles: List<Candle>,
    indicators: TechnicalIndicators,
    modifier: Modifier = Modifier
) {
    if (candles.isEmpty()) {
        Box(
            modifier = modifier
                .background(GarColors.Obsidian)
                .border(1.dp, GarColors.BorderHairline),
            contentAlignment = Alignment.Center
        ) {
            Text("Keine Kursdaten", color = GarColors.TextMuted, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
        }
        return
    }

    val visible = candles.takeLast(50)
    val startOffset = (candles.size - visible.size).coerceAtLeast(0)
    val maxPrice = visible.maxOf { it.high } * 1.02
    val minPrice = (visible.minOf { it.low } * 0.98).coerceAtLeast(0.01)
    val range = (maxPrice - minPrice).coerceAtLeast(0.01)
    val maxVol = visible.maxOf { it.volume }.coerceAtLeast(1L)

    Box(
        modifier = modifier
            .background(GarColors.Obsidian, RoundedCornerShape(2.dp))
            .border(1.dp, GarColors.BorderHairline, RoundedCornerShape(2.dp))
            .padding(6.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val chartH = h * 0.78f
            val volTop = h * 0.82f
            val volH = h * 0.16f
            val stepX = w / visible.size.coerceAtLeast(1)

            // Horizontal terminal grid lines
            for (g in 0..4) {
                val y = (chartH / 4f) * g
                drawLine(GarColors.BorderHairline.copy(alpha = 0.4f), Offset(0f, y), Offset(w, y), 1f)
            }

            fun priceY(p: Double): Float = (chartH - ((p - minPrice) / range * chartH)).toFloat().coerceIn(0f, chartH)

            // Draw Candlesticks + Volume
            visible.forEachIndexed { idx, c ->
                val cx = idx * stepX + stepX * 0.5f
                val isUp = c.close >= c.open
                val color = if (isUp) GarColors.MarketGreen else GarColors.MarketRed

                // Wick
                drawLine(color, Offset(cx, priceY(c.high)), Offset(cx, priceY(c.low)), strokeWidth = 1.6f)
                // Body
                val topY = priceY(maxOf(c.open, c.close))
                val botY = priceY(minOf(c.open, c.close))
                val bodyW = (stepX * 0.62f).coerceAtLeast(2.5f)
                drawRect(
                    color = color,
                    topLeft = Offset(cx - bodyW / 2f, topY),
                    size = Size(bodyW, (botY - topY).coerceAtLeast(1.8f))
                )
                // Volume bar
                val vh = ((c.volume.toDouble() / maxVol.toDouble()) * volH).toFloat()
                drawRect(
                    color = color.copy(alpha = 0.35f),
                    topLeft = Offset(cx - bodyW / 2f, volTop + (volH - vh)),
                    size = Size(bodyW, vh.coerceAtLeast(1f))
                )
            }

            // SMA20 overlay
            val smaPath = Path()
            var started = false
            visible.indices.forEach { idx ->
                val v = indicators.sma20.getOrNull(startOffset + idx)
                if (v != null) {
                    val x = idx * stepX + stepX * 0.5f
                    val y = priceY(v)
                    if (!started) { smaPath.moveTo(x, y); started = true } else smaPath.lineTo(x, y)
                }
            }
            if (started) drawPath(smaPath, GarColors.WarningAmber, style = Stroke(width = 1.8f))

            // Bollinger Upper & Lower
            val bbUp = Path()
            val bbLo = Path()
            var bbStarted = false
            visible.indices.forEach { idx ->
                val u = indicators.bollingerUpper.getOrNull(startOffset + idx)
                val l = indicators.bollingerLower.getOrNull(startOffset + idx)
                if (u != null && l != null) {
                    val x = idx * stepX + stepX * 0.5f
                    if (!bbStarted) {
                        bbUp.moveTo(x, priceY(u))
                        bbLo.moveTo(x, priceY(l))
                        bbStarted = true
                    } else {
                        bbUp.lineTo(x, priceY(u))
                        bbLo.lineTo(x, priceY(l))
                    }
                }
            }
            if (bbStarted) {
                drawPath(bbUp, GarColors.HoloBlue.copy(alpha = 0.55f), style = Stroke(width = 1.2f))
                drawPath(bbLo, GarColors.HoloBlue.copy(alpha = 0.55f), style = Stroke(width = 1.2f))
            }
        }

        // Price scale overlay
        Column(modifier = Modifier.align(Alignment.TopEnd).padding(2.dp)) {
            Text(fmtPrice(maxPrice), color = GarColors.TextMuted, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
            Spacer(Modifier.height(2.dp))
            Text("SMA20", color = GarColors.WarningAmber, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
            Text("BB(20,2)", color = GarColors.HoloBlue, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
        }
        Text(
            text = fmtPrice(minPrice),
            color = GarColors.TextMuted,
            fontSize = 9.sp,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.align(Alignment.BottomEnd).padding(bottom = 26.dp, end = 2.dp)
        )
    }
}

/**
 * Live Order Book depth table (Bids vs. Asks + Spread).
 */
@Composable
fun OrderBookDepthView(snapshot: OrderBookSnapshot, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("SPREAD: ${"%.2f".format(snapshot.spread)} Cr (${"%.2f".format(snapshot.spreadPercent)}%)", color = GarColors.HoloBlue, fontSize = 10.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
            Text("BID ${"%.2f".format(snapshot.bestBid)} / ASK ${"%.2f".format(snapshot.bestAsk)}", color = GarColors.TextSecondary, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                Text("KAUF (BIDS)", color = GarColors.MarketGreen, fontSize = 9.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                val maxB = snapshot.bids.maxOfOrNull { it.totalQuantity }?.coerceAtLeast(1L) ?: 1L
                snapshot.bids.take(6).forEach { lvl ->
                    val frac = (lvl.totalQuantity.toFloat() / maxB.toFloat()).coerceIn(0.08f, 1f)
                    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 1.dp)) {
                        Box(modifier = Modifier.fillMaxWidth(frac).height(16.dp).background(GarColors.MarketGreen.copy(alpha = 0.18f)))
                        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${"%.2f".format(lvl.price)}", color = GarColors.MarketGreen, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                            Text("${lvl.totalQuantity}", color = GarColors.TextPrimary, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                        }
                    }
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("VERKAUF (ASKS)", color = GarColors.MarketRed, fontSize = 9.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                val maxA = snapshot.asks.maxOfOrNull { it.totalQuantity }?.coerceAtLeast(1L) ?: 1L
                snapshot.asks.take(6).forEach { lvl ->
                    val frac = (lvl.totalQuantity.toFloat() / maxA.toFloat()).coerceIn(0.08f, 1f)
                    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 1.dp)) {
                        Box(modifier = Modifier.fillMaxWidth(frac).height(16.dp).background(GarColors.MarketRed.copy(alpha = 0.18f)))
                        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${"%.2f".format(lvl.price)}", color = GarColors.MarketRed, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                            Text("${lvl.totalQuantity}", color = GarColors.TextPrimary, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Interactive Galactic Map with zoom/pan, hyperlanes, faction colors, and tap-to-select planets.
 */
@Composable
fun InteractiveGalaxyMap(
    planets: Map<String, Planet>,
    hyperlanes: List<Hyperlane>,
    selectedPlanetId: String?,
    onSelectPlanet: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    Box(
        modifier = modifier
            .background(GarColors.Obsidian, RoundedCornerShape(3.dp))
            .border(1.dp, GarColors.BorderHairline, RoundedCornerShape(3.dp))
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    scale = (scale * zoom).coerceIn(0.8f, 3.0f)
                    offset = Offset(
                        (offset.x + pan.x).coerceIn(-400f, 400f),
                        (offset.y + pan.y).coerceIn(-400f, 400f)
                    )
                }
            }
            .pointerInput(planets, scale, offset) {
                detectTapGestures { tap ->
                    val w = size.width.toFloat()
                    val h = size.height.toFloat()
                    var bestId: String? = null
                    var bestDist = 42f
                    planets.values.forEach { p ->
                        val px = ((p.mapX.toFloat() * w) - w / 2f) * scale + w / 2f + offset.x
                        val py = ((p.mapY.toFloat() * h) - h / 2f) * scale + h / 2f + offset.y
                        val d = hypot(tap.x - px, tap.y - py)
                        if (d < bestDist) {
                            bestDist = d
                            bestId = p.id
                        }
                    }
                    if (bestId != null) onSelectPlanet(bestId!!)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            fun toScreen(nx: Double, ny: Double): Offset {
                val x = ((nx.toFloat() * w) - w / 2f) * scale + w / 2f + offset.x
                val y = ((ny.toFloat() * h) - h / 2f) * scale + h / 2f + offset.y
                return Offset(x, y)
            }

            // Concentric galactic region rings (Core, Inner, Mid, Outer Rim)
            val center = toScreen(0.5, 0.5)
            listOf(0.14f, 0.27f, 0.40f, 0.52f).forEach { r ->
                drawCircle(
                    color = GarColors.BorderHairline.copy(alpha = 0.35f),
                    radius = minOf(w, h) * r * scale,
                    center = center,
                    style = Stroke(width = 1f)
                )
            }

            // Hyperlanes
            hyperlanes.forEach { hl ->
                val a = planets[hl.fromPlanetId] ?: return@forEach
                val b = planets[hl.toPlanetId] ?: return@forEach
                val laneColor = if (hl.dangerLevel > 0.14) GarColors.WarningAmber.copy(alpha = 0.45f) else GarColors.HoloBlue.copy(alpha = 0.35f)
                drawLine(laneColor, toScreen(a.mapX, a.mapY), toScreen(b.mapX, b.mapY), strokeWidth = 1.6f)
            }

            // Planets
            planets.values.forEach { p ->
                val pos = toScreen(p.mapX, p.mapY)
                val color = Color(p.factionId.colorHex)
                val isSelected = p.id == selectedPlanetId
                val radius = (if (p.hasShipyard) 6.5f else 4.5f) * (if (isSelected) 1.5f else 1f)
                if (isSelected) {
                    drawCircle(GarColors.HoloCyan.copy(alpha = 0.35f), radius * 2.2f, pos)
                }
                drawCircle(color, radius, pos)
                drawCircle(Color.White.copy(alpha = 0.8f), radius, pos, style = Stroke(width = 1f))
            }
        }

        // Legend overlay
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(6.dp)
                .background(GarColors.DeepNavy.copy(alpha = 0.85f), RoundedCornerShape(2.dp))
                .padding(horizontal = 6.dp, vertical = 3.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("REP/GAR", color = GarColors.RepublicRed, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
            Text("CIS", color = GarColors.CisIndigo, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
            Text("IGBC", color = GarColors.WarningAmber, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
            Text("TF", color = GarColors.MarketGreen, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
            Text("Pinch-Zoom / Tippen", color = GarColors.TextMuted, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
        }
    }
}

/**
 * Tactical Holographic Military Radar for Battle Operations.
 */
@Composable
fun TacticalBattleRadar(
    attackerShips: Int,
    defenderShips: Int,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .background(GarColors.Obsidian, RoundedCornerShape(3.dp))
            .border(1.dp, GarColors.HoloBlue.copy(alpha = 0.6f), RoundedCornerShape(3.dp)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val maxR = minOf(size.width, size.height) / 2f
            listOf(0.25f, 0.5f, 0.75f, 1.0f).forEach { f ->
                drawCircle(GarColors.HoloBlue.copy(alpha = 0.35f), maxR * f, c, style = Stroke(1f))
            }
            drawLine(GarColors.HoloBlue.copy(alpha = 0.3f), Offset(c.x - maxR, c.y), Offset(c.x + maxR, c.y), 1f)
            drawLine(GarColors.HoloBlue.copy(alpha = 0.3f), Offset(c.x, c.y - maxR), Offset(c.x, c.y + maxR), 1f)

            // Friendly GAR contacts (left arc, holo blue)
            for (i in 0 until attackerShips.coerceAtMost(14)) {
                val angle = Math.toRadians(130.0 + i * 10.0)
                val r = maxR * (0.35f + (i % 3) * 0.18f)
                val pt = Offset(c.x + (cos(angle) * r).toFloat(), c.y + (sin(angle) * r).toFloat())
                drawCircle(GarColors.HoloCyan, 4.5f, pt)
            }
            // Hostile CIS contacts (right arc, crimson)
            for (i in 0 until defenderShips.coerceAtMost(14)) {
                val angle = Math.toRadians(-50.0 + i * 10.0)
                val r = maxR * (0.35f + (i % 3) * 0.18f)
                val pt = Offset(c.x + (cos(angle) * r).toFloat(), c.y + (sin(angle) * r).toFloat())
                drawCircle(GarColors.RepublicRed, 4.5f, pt)
            }
        }
        Text(
            text = "TAKTISCHES RADAR • GAR ($attackerShips) vs. FEIND ($defenderShips)",
            color = GarColors.HoloBlue,
            fontSize = 9.sp,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.align(Alignment.BottomCenter).padding(4.dp)
        )
    }
}
