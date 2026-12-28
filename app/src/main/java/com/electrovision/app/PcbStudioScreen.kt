package com.electrovision.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.max
import kotlin.math.min

private data class PcbPart(val kind: String, val x: Float, val y: Float)
private data class PcbPoint(val x: Float, val y: Float)

@Composable
fun PcbStudioScreen(onBack: () -> Unit) {
    var boardWidth by remember { mutableFloatStateOf(50f) }
    var boardHeight by remember { mutableFloatStateOf(35f) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var gridVisible by remember { mutableStateOf(true) }
    var activeTool by remember { mutableStateOf("Select") }
    val parts = remember { mutableStateListOf<PcbPart>() }
    val tracks = remember { mutableStateListOf<Pair<PcbPoint, PcbPoint>>() }
    var routeStart by remember { mutableStateOf<PcbPoint?>(null) }
    var status by remember { mutableStateOf("Choose a tool, then tap on the board.") }

    Column(
        Modifier.fillMaxSize().background(Color(0xFFF5F8FE)).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Back") }
            Column(Modifier.weight(1f)) {
                Text("PCB DESIGN STUDIO", color = Color(0xFF2563EB), fontSize = 11.sp)
                Text("Interactive board editor", color = Color(0xFF14243B), style = MaterialTheme.typography.titleLarge)
            }
            Text("PHASE 2", color = Color(0xFF2563EB), fontSize = 10.sp)
        }
        Surface(color = Color.White, shape = RoundedCornerShape(14.dp)) {
            Column(Modifier.padding(horizontal = 12.dp, vertical = 7.dp)) {
                Text("BOARD SIZE   ${boardWidth.toInt()} × ${boardHeight.toInt()} mm", color = Color(0xFF14243B), fontSize = 11.sp)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("W", fontSize = 11.sp)
                    Slider(boardWidth, { boardWidth = it }, valueRange = 20f..120f, modifier = Modifier.weight(1f))
                    Text("H", fontSize = 11.sp)
                    Slider(boardHeight, { boardHeight = it }, valueRange = 20f..100f, modifier = Modifier.weight(1f))
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text("PCB TOOLS", color = Color(0xFF718096), fontSize = 10.sp)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Select", "R", "LED", "IC", "Track", "Via").forEach { tool ->
                    FilterChip(
                        selected = activeTool == tool,
                        onClick = {
                            activeTool = tool
                            routeStart = null
                            status = when (tool) {
                                "Track" -> "Tap two board points to draw a copper track."
                                "Via" -> "Tap the board to place a via marker."
                                "Select" -> "Tap a component to inspect it."
                                else -> "Tap the board to place $tool."
                            }
                        },
                        label = { Text(if (tool == "R") "Resistor" else tool, fontSize = 11.sp) }
                    )
                }
            }
        }
        Surface(Modifier.weight(1f).fillMaxWidth(), color = Color(0xFFFCFDFE), shape = RoundedCornerShape(16.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFDCE6F2))) {
            BoxWithConstraints(Modifier.fillMaxSize().padding(8.dp)) {
                val canvasWidth = constraints.maxWidth.toFloat()
                val canvasHeight = constraints.maxHeight.toFloat()
                Canvas(
                    Modifier.fillMaxSize().pointerInput(activeTool, boardWidth, boardHeight, zoom) {
                        detectTapGestures { tap ->
                            val ppm = min(size.width / (boardWidth + 18f), size.height / (boardHeight + 18f)) * zoom
                            val bw = boardWidth * ppm
                            val bh = boardHeight * ppm
                            val left = (size.width - bw) / 2f
                            val top = (size.height - bh) / 2f
                            val x = ((tap.x - left) / ppm).coerceIn(0f, boardWidth)
                            val y = ((tap.y - top) / ppm).coerceIn(0f, boardHeight)
                            when (activeTool) {
                                "R", "LED", "IC" -> {
                                    parts.add(PcbPart(activeTool, x, y))
                                    status = "$activeTool placed at ${x.toInt()}, ${y.toInt()} mm."
                                }
                                "Track" -> {
                                    val point = PcbPoint(x, y)
                                    val first = routeStart
                                    if (first == null) {
                                        routeStart = point
                                        status = "Track start set. Tap the end point."
                                    } else {
                                        tracks.add(first to point)
                                        routeStart = null
                                        status = "Copper track added."
                                    }
                                }
                                "Via" -> {
                                    parts.add(PcbPart("Via", x, y))
                                    status = "Via marker placed."
                                }
                                else -> {
                                    val nearest = parts.minByOrNull { (it.x - x) * (it.x - x) + (it.y - y) * (it.y - y) }
                                    status = nearest?.let { "${it.kind} at ${it.x.toInt()}, ${it.y.toInt()} mm" } ?: "Board selected."
                                }
                            }
                        }
                    }
                ) {
                    val ppm = min(size.width / (boardWidth + 18f), size.height / (boardHeight + 18f)) * zoom
                    val bw = boardWidth * ppm
                    val bh = boardHeight * ppm
                    val left = (size.width - bw) / 2f
                    val top = (size.height - bh) / 2f
                    if (gridVisible) {
                        val step = max(5f, ppm * 2.5f)
                        var x = left
                        while (x <= left + bw) {
                            drawLine(Color(0xFFE3EAF2), Offset(x, top), Offset(x, top + bh), 1f)
                            x += step
                        }
                        var y = top
                        while (y <= top + bh) {
                            drawLine(Color(0xFFE3EAF2), Offset(left, y), Offset(left + bw, y), 1f)
                            y += step
                        }
                    }
                    drawRect(Color(0xFFE9F3E9), Offset(left, top), Size(bw, bh))
                    drawRect(Color(0xFF1596BD), Offset(left, top), Size(bw, bh), style = Stroke(2.dp.toPx()))
                    tracks.forEach { (a, b) ->
                        drawLine(Color(0xFFD18A28), Offset(left + a.x * ppm, top + a.y * ppm), Offset(left + b.x * ppm, top + b.y * ppm), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
                    }
                    parts.forEach { part ->
                        val center = Offset(left + part.x * ppm, top + part.y * ppm)
                        when (part.kind) {
                            "R" -> {
                                drawRoundRect(Color(0xFFB77936), Offset(center.x - 10.dp.toPx(), center.y - 5.dp.toPx()), Size(20.dp.toPx(), 10.dp.toPx()))
                                drawLine(Color(0xFF6B4A2B), Offset(center.x - 15.dp.toPx(), center.y), Offset(center.x + 15.dp.toPx(), center.y), 1.dp.toPx())
                            }
                            "LED" -> {
                                drawCircle(Color(0xFF16A34A), 7.dp.toPx(), center)
                                drawCircle(Color.White, 3.dp.toPx(), center)
                            }
                            "IC" -> {
                                drawRoundRect(Color(0xFF26364A), Offset(center.x - 12.dp.toPx(), center.y - 9.dp.toPx()), Size(24.dp.toPx(), 18.dp.toPx()), cornerRadius = androidx.compose.ui.geometry.CornerRadius(3.dp.toPx()))
                                for (pin in -1..1) {
                                    drawLine(Color(0xFF64748B), Offset(center.x - 15.dp.toPx(), center.y + pin * 5.dp.toPx()), Offset(center.x - 11.dp.toPx(), center.y + pin * 5.dp.toPx()), 2.dp.toPx())
                                    drawLine(Color(0xFF64748B), Offset(center.x + 11.dp.toPx(), center.y + pin * 5.dp.toPx()), Offset(center.x + 15.dp.toPx(), center.y + pin * 5.dp.toPx()), 2.dp.toPx())
                                }
                            }
                            else -> {
                                drawCircle(Color(0xFF7C3AED), 5.dp.toPx(), center, style = Stroke(2.dp.toPx()))
                                drawCircle(Color(0xFF7C3AED), 2.dp.toPx(), center)
                            }
                        }
                    }
                    routeStart?.let { drawCircle(Color(0xFFDC2626), 5.dp.toPx(), Offset(left + it.x * ppm, top + it.y * ppm)) }
                }
                Text("TOP COPPER  •  ${parts.size} PARTS  •  ${tracks.size} TRACKS", Modifier.align(Alignment.TopCenter).padding(5.dp), color = Color(0xFF60758B), fontSize = 9.sp)
            }
        }
        Surface(color = Color.White, shape = RoundedCornerShape(12.dp)) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(status, color = Color(0xFF14243B), fontSize = 11.sp)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { zoom = max(.5f, zoom - .1f) }) { Icon(Icons.Default.ZoomOut, "Zoom out") }
                    Text("${(zoom * 100).toInt()}%", modifier = Modifier.weight(1f), color = Color(0xFF14243B), fontSize = 11.sp)
                    IconButton(onClick = { zoom = min(2f, zoom + .1f) }) { Icon(Icons.Default.ZoomIn, "Zoom in") }
                    IconButton(onClick = { gridVisible = !gridVisible }) { Icon(Icons.Default.GridOn, "Toggle grid", tint = if (gridVisible) Color(0xFF2563EB) else Color.Gray) }
                    TextButton(onClick = { parts.clear(); tracks.clear(); routeStart = null; status = "Board cleared." }) { Text("Clear", fontSize = 11.sp) }
                }
            }
        }
        Text("Prototype editor: placement and visual track drawing. Electrical connectivity, DRC and Gerber export are future steps.", color = Color(0xFF718096), fontSize = 9.sp)
    }
}
