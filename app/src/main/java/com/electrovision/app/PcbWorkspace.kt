package com.electrovision.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeveloperBoard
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class PlacedPart(val label: String, val x: Float, val y: Float)
private data class CopperTrace(val start: Offset, val end: Offset)

@Composable
internal fun PcbEditorScreen(
    padding: PaddingValues,
    accent: Color,
    surface: Color,
    foreground: Color,
    muted: Color
) {
    var tool by remember { mutableStateOf("Place") }
    var part by remember { mutableStateOf("ESP32") }
    var layer by remember { mutableStateOf("Top copper") }
    val placedParts = remember { mutableStateListOf<PlacedPart>() }
    val traces = remember { mutableStateListOf<CopperTrace>() }
    var lastTracePoint by remember { mutableStateOf<Offset?>(null) }

    Column(
        Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("PCB DESIGN STUDIO", color = accent, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                Text("Interactive board editor", color = foreground, fontSize = 23.sp, fontWeight = FontWeight.Bold)
            }
            Surface(color = accent.copy(alpha = .12f), shape = RoundedCornerShape(30.dp)) {
                Text("BETA", color = accent, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp))
            }
        }
        Text("Choose a tool or component, then tap the board to place it.", color = muted, fontSize = 12.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("Place", "Track").forEach { item ->
                FilterChip(selected = tool == item, onClick = { tool = item; lastTracePoint = null }, label = { Text(item) })
            }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = { placedParts.clear(); traces.clear(); lastTracePoint = null }) {
                Icon(Icons.Default.DeleteOutline, contentDescription = "Clear board", tint = muted)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("ESP32", "Resistor", "LED", "Header").forEach { item ->
                FilterChip(selected = part == item, onClick = { part = item; tool = "Place" }, label = { Text(item, fontSize = 10.sp) })
            }
        }
        Card(
            modifier = Modifier.fillMaxWidth().weight(1f),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF12343A))
        ) {
            Column(Modifier.fillMaxSize().padding(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.DeveloperBoard, null, tint = Color(0xFF8EDBC8))
                    Spacer(Modifier.width(8.dp))
                    Text("EV-BOARD-01", color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text(layer.uppercase(), color = Color(0xFF8EDBC8), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(8.dp))
                Canvas(
                    Modifier.fillMaxWidth().weight(1f)
                        .background(Color(0xFF19464A), RoundedCornerShape(12.dp))
                        .pointerInput(tool, part) {
                            detectTapGestures { tap ->
                                val normalized = Offset(
                                    (tap.x / size.width).coerceIn(.04f, .96f),
                                    (tap.y / size.height).coerceIn(.04f, .96f)
                                )
                                if (tool == "Place") {
                                    placedParts.add(PlacedPart(part, normalized.x, normalized.y))
                                } else {
                                    val previous = lastTracePoint
                                    if (previous != null) traces.add(CopperTrace(previous, normalized))
                                    lastTracePoint = normalized
                                }
                            }
                        }
                ) {
                    val grid = Color(0xFF47736F)
                    val stepX = size.width / 16f
                    val stepY = size.height / 20f
                    for (x in 0..16) for (y in 0..20) {
                        drawCircle(grid, radius = 1.5f, center = Offset(x * stepX, y * stepY))
                    }
                    val copper = if (layer == "Top copper") Color(0xFFE6B85C) else Color(0xFF8BC8E8)
                    traces.forEach { trace ->
                        drawLine(copper, Offset(trace.start.x * size.width, trace.start.y * size.height), Offset(trace.end.x * size.width, trace.end.y * size.height), strokeWidth = 5f, cap = StrokeCap.Round)
                    }
                    placedParts.forEach { placed ->
                        val center = Offset(placed.x * size.width, placed.y * size.height)
                        val width = when (placed.label) { "ESP32" -> 76f; "Header" -> 46f; else -> 34f }
                        val height = when (placed.label) { "ESP32" -> 38f; "Header" -> 16f; else -> 24f }
                        drawRoundRect(Color(0xFF263746), topLeft = Offset(center.x - width / 2, center.y - height / 2), size = Size(width, height), cornerRadius = androidx.compose.ui.geometry.CornerRadius(5f))
                        drawRoundRect(copper, topLeft = Offset(center.x - width / 2, center.y - height / 2), size = Size(width, height), cornerRadius = androidx.compose.ui.geometry.CornerRadius(5f), style = Stroke(width = 2f))
                        drawCircle(Color(0xFFB9C7C6), radius = 3.5f, center = Offset(center.x - width / 2 + 6f, center.y))
                        drawCircle(Color(0xFFB9C7C6), radius = 3.5f, center = Offset(center.x + width / 2 - 6f, center.y))
                        drawContext.canvas.nativeCanvas.drawText(
                            placed.label.take(7), center.x - width / 2 + 9f, center.y + 4f,
                            android.graphics.Paint().apply { color = android.graphics.Color.WHITE; textSize = 9f; isFakeBoldText = true }
                        )
                    }
                    if (tool == "Track" && lastTracePoint != null) {
                        val point = lastTracePoint!!
                        drawCircle(Color(0xFF8EDBC8), radius = 7f, center = Offset(point.x * size.width, point.y * size.height), style = Stroke(width = 3f))
                    }
                }
                Spacer(Modifier.height(7.dp))
                Text(if (tool == "Track") "Track mode: tap two points to draw a copper segment." else "Place mode: tap anywhere to add $part.", color = Color(0xFFB8D5D0), fontSize = 10.sp)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            listOf("Top copper", "Bottom copper").forEach { name ->
                FilterChip(selected = layer == name, onClick = { layer = name }, label = { Text(name, fontSize = 10.sp) })
            }
            Spacer(Modifier.weight(1f))
            Text("${placedParts.size} parts • ${traces.size} tracks", color = muted, fontSize = 10.sp)
        }
        Text("Prototype editor: visual placement only. Electrical connectivity, DRC/ERC and Gerber export are not included yet.", color = muted, fontSize = 10.sp, lineHeight = 14.sp)
    }
}
