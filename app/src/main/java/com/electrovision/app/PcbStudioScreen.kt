package com.electrovision.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.ui.geometry.CornerRadius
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

private val pcbComponentTools = listOf(
    "Select", "Resistor", "Capacitor", "LED", "Diode", "Transistor",
    "IC", "Connector", "Crystal", "Switch", "GND", "VCC", "Via", "Track"
)
private val microcontrollerTools = listOf(
    "Arduino Uno", "Arduino Nano", "Arduino Mega", "ESP32 DevKit",
    "ESP32-WROOM", "ESP32-S3", "ESP8266 NodeMCU", "Raspberry Pi Pico",
    "RP2040", "STM32 Blue Pill", "STM32 Nucleo", "ATmega328P",
    "ATmega2560", "PIC16F877A", "PIC18F4550", "8051", "Teensy 4.1",
    "nRF52840", "Seeed XIAO"
)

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
    var status by remember { mutableStateOf("Select a symbol or microcontroller, then tap the board.") }

    Column(Modifier.fillMaxSize().background(Color(0xFFF5F8FE)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Back") }
            Column(Modifier.weight(1f)) {
                Text("PCB DESIGN STUDIO", color = Color(0xFF2563EB), fontSize = 11.sp)
                Text("Symbols & component library", color = Color(0xFF14243B), style = MaterialTheme.typography.titleLarge)
            }
            Text("PHASE 3", color = Color(0xFF2563EB), fontSize = 10.sp)
        }
        Surface(color = Color.White, shape = RoundedCornerShape(14.dp)) {
            Column(Modifier.padding(horizontal = 10.dp, vertical = 5.dp)) {
                Text("BOARD SIZE   ${boardWidth.toInt()} × ${boardHeight.toInt()} mm", color = Color(0xFF14243B), fontSize = 11.sp)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("W", fontSize = 10.sp)
                    Slider(boardWidth, { boardWidth = it }, valueRange = 20f..120f, modifier = Modifier.weight(1f))
                    Text("H", fontSize = 10.sp)
                    Slider(boardHeight, { boardHeight = it }, valueRange = 20f..100f, modifier = Modifier.weight(1f))
                }
            }
        }
        Text("SCHEMATIC / PCB SYMBOLS", color = Color(0xFF718096), fontSize = 10.sp)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            pcbComponentTools.forEach { tool ->
                FilterChip(selected = activeTool == tool, onClick = {
                    activeTool = tool; routeStart = null
                    status = if (tool == "Track") "Tap start and end points to draw a copper track." else if (tool == "Select") "Tap a component to inspect it." else "Selected $tool. Tap board to place."
                }, label = { Text(tool, fontSize = 10.sp) })
            }
        }
        Text("MICROCONTROLLER LIBRARY", color = Color(0xFF718096), fontSize = 10.sp)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            microcontrollerTools.forEach { tool ->
                FilterChip(selected = activeTool == tool, onClick = {
                    activeTool = tool; routeStart = null
                    status = "$tool selected. Tap the board to place its footprint."
                }, label = { Text(tool, fontSize = 10.sp) })
            }
        }
        Surface(Modifier.weight(1f).fillMaxWidth(), color = Color(0xFFFCFDFE), shape = RoundedCornerShape(16.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFDCE6F2))) {
            Box(Modifier.fillMaxSize().padding(8.dp)) {
                Canvas(Modifier.fillMaxSize().pointerInput(activeTool, boardWidth, boardHeight, zoom) {
                    detectTapGestures { tap ->
                        val ppm = min(size.width / (boardWidth + 18f), size.height / (boardHeight + 18f)) * zoom
                        val bw = boardWidth * ppm; val bh = boardHeight * ppm
                        val left = (size.width - bw) / 2f; val top = (size.height - bh) / 2f
                        val x = ((tap.x - left) / ppm).coerceIn(0f, boardWidth)
                        val y = ((tap.y - top) / ppm).coerceIn(0f, boardHeight)
                        when (activeTool) {
                            "Track" -> {
                                val point = PcbPoint(x, y); val first = routeStart
                                if (first == null) { routeStart = point; status = "Track start set. Tap end point." }
                                else { tracks.add(first to point); routeStart = null; status = "Copper track added." }
                            }
                            "Select" -> {
                                val nearest = parts.minByOrNull { (it.x-x)*(it.x-x)+(it.y-y)*(it.y-y) }
                                status = nearest?.let { "${it.kind} at ${it.x.toInt()}, ${it.y.toInt()} mm" } ?: "Board selected."
                            }
                            else -> { parts.add(PcbPart(activeTool, x, y)); status = "$activeTool placed at ${x.toInt()}, ${y.toInt()} mm." }
                        }
                    }
                }) {
                    val ppm = min(size.width / (boardWidth + 18f), size.height / (boardHeight + 18f)) * zoom
                    val bw = boardWidth * ppm; val bh = boardHeight * ppm
                    val left = (size.width - bw) / 2f; val top = (size.height - bh) / 2f
                    if (gridVisible) {
                        val step = max(5f, ppm * 2.5f)
                        var gx = left
                        while (gx <= left+bw) { drawLine(Color(0xFFE3EAF2), Offset(gx,top), Offset(gx,top+bh), 1f); gx += step }
                        var gy = top
                        while (gy <= top+bh) { drawLine(Color(0xFFE3EAF2), Offset(left,gy), Offset(left+bw,gy), 1f); gy += step }
                    }
                    drawRect(Color(0xFFE9F3E9), Offset(left,top), Size(bw,bh))
                    drawRect(Color(0xFF1596BD), Offset(left,top), Size(bw,bh), style=Stroke(2.dp.toPx()))
                    tracks.forEach { (a,b) -> drawLine(Color(0xFFD18A28), Offset(left+a.x*ppm,top+a.y*ppm), Offset(left+b.x*ppm,top+b.y*ppm), 3.dp.toPx(), cap=StrokeCap.Round) }
                    parts.forEach { part ->
                        val c = Offset(left+part.x*ppm, top+part.y*ppm)
                        val u = 1.dp.toPx()
                        when {
                            part.kind == "Resistor" -> {
                                drawLine(Color(0xFF80552D), Offset(c.x-17*u,c.y), Offset(c.x-9*u,c.y), 1.5f*u)
                                drawRoundRect(Color(0xFFD5A15E), Offset(c.x-9*u,c.y-5*u), Size(18*u,10*u), CornerRadius(2*u))
                                drawLine(Color(0xFF80552D), Offset(c.x+9*u,c.y), Offset(c.x+17*u,c.y), 1.5f*u)
                            }
                            part.kind == "Capacitor" -> {
                                drawLine(Color(0xFF2563EB), Offset(c.x-13*u,c.y), Offset(c.x-3*u,c.y), 1.5f*u)
                                drawLine(Color(0xFF2563EB), Offset(c.x-3*u,c.y-9*u), Offset(c.x-3*u,c.y+9*u), 2*u)
                                drawLine(Color(0xFF2563EB), Offset(c.x+3*u,c.y-9*u), Offset(c.x+3*u,c.y+9*u), 2*u)
                                drawLine(Color(0xFF2563EB), Offset(c.x+3*u,c.y), Offset(c.x+13*u,c.y), 1.5f*u)
                            }
                            part.kind == "LED" || part.kind == "Diode" -> {
                                drawLine(Color(0xFF16A34A), Offset(c.x-14*u,c.y), Offset(c.x+14*u,c.y), 1.5f*u)
                                drawLine(Color(0xFF16A34A), Offset(c.x+3*u,c.y-8*u), Offset(c.x+3*u,c.y+8*u), 2*u)
                                drawCircle(if(part.kind=="LED") Color(0xFF16A34A) else Color(0xFF64748B), 7*u, c, style=Stroke(1.5f*u))
                            }
                            part.kind == "Transistor" -> {
                                drawCircle(Color(0xFF7C3AED), 10*u, c, style=Stroke(1.5f*u))
                                drawLine(Color(0xFF7C3AED), Offset(c.x-14*u,c.y), Offset(c.x+8*u,c.y), 2*u)
                                drawLine(Color(0xFF7C3AED), Offset(c.x+8*u,c.y), Offset(c.x+14*u,c.y-8*u), 2*u)
                                drawLine(Color(0xFF7C3AED), Offset(c.x+8*u,c.y), Offset(c.x+14*u,c.y+8*u), 2*u)
                            }
                            part.kind == "GND" -> {
                                drawLine(Color(0xFF334155), Offset(c.x,c.y-9*u), Offset(c.x,c.y), 2*u)
                                drawLine(Color(0xFF334155), Offset(c.x-9*u,c.y), Offset(c.x+9*u,c.y), 2*u)
                                drawLine(Color(0xFF334155), Offset(c.x-6*u,c.y+4*u), Offset(c.x+6*u,c.y+4*u), 2*u)
                                drawLine(Color(0xFF334155), Offset(c.x-3*u,c.y+8*u), Offset(c.x+3*u,c.y+8*u), 2*u)
                            }
                            part.kind == "VCC" -> {
                                drawLine(Color(0xFFDC2626), Offset(c.x,c.y), Offset(c.x,c.y-12*u), 2*u)
                                drawLine(Color(0xFFDC2626), Offset(c.x-7*u,c.y-6*u), Offset(c.x+7*u,c.y-6*u), 2*u)
                            }
                            part.kind == "Via" -> drawCircle(Color(0xFF7C3AED), 6*u, c, style=Stroke(2*u))
                            part.kind in microcontrollerTools || part.kind == "IC" || part.kind == "Connector" -> {
                                val w = if (part.kind in microcontrollerTools) 32*u else 22*u
                                val h = if (part.kind in microcontrollerTools) 23*u else 17*u
                                drawRoundRect(Color(0xFF26364A), Offset(c.x-w,c.y-h), Size(w*2,h*2), CornerRadius(3*u))
                                val pins = if (part.kind in microcontrollerTools) 5 else 3
                                for (i in -pins..pins) {
                                    val py = c.y + i * (h*1.5f/pins)
                                    drawLine(Color(0xFF64748B), Offset(c.x-w-5*u,py), Offset(c.x-w,py), 2*u)
                                    drawLine(Color(0xFF64748B), Offset(c.x+w,py), Offset(c.x+w+5*u,py), 2*u)
                                }
                                drawCircle(Color(0xFF93C5FD), 2*u, Offset(c.x-w+5*u,c.y-h+5*u))
                            }
                            part.kind == "Crystal" -> drawRoundRect(Color(0xFF94A3B8), Offset(c.x-10*u,c.y-5*u), Size(20*u,10*u), CornerRadius(3*u))
                            part.kind == "Switch" -> {
                                drawCircle(Color(0xFF0F766E), 3*u, Offset(c.x-8*u,c.y))
                                drawCircle(Color(0xFF0F766E), 3*u, Offset(c.x+8*u,c.y))
                                drawLine(Color(0xFF0F766E), Offset(c.x-7*u,c.y), Offset(c.x+5*u,c.y-7*u), 2*u)
                            }
                            else -> drawCircle(Color(0xFF64748B), 6*u, c, style=Stroke(2*u))
                        }
                    }
                    routeStart?.let { drawCircle(Color(0xFFDC2626), 5.dp.toPx(), Offset(left+it.x*ppm,top+it.y*ppm)) }
                }
                Text("TOP COPPER • ${parts.size} PARTS • ${tracks.size} TRACKS", Modifier.align(Alignment.TopCenter).padding(5.dp), color=Color(0xFF60758B), fontSize=9.sp)
            }
        }
        Surface(color=Color.White, shape=RoundedCornerShape(12.dp)) {
            Column(Modifier.fillMaxWidth().padding(horizontal=10.dp, vertical=5.dp)) {
                Text(status, color=Color(0xFF14243B), fontSize=11.sp)
                Row(verticalAlignment=Alignment.CenterVertically) {
                    IconButton(onClick={zoom=max(.5f,zoom-.1f)}) { Icon(Icons.Default.ZoomOut,"Zoom out") }
                    Text("${(zoom*100).toInt()}%", Modifier.weight(1f), color=Color(0xFF14243B), fontSize=11.sp)
                    IconButton(onClick={zoom=min(2f,zoom+.1f)}) { Icon(Icons.Default.ZoomIn,"Zoom in") }
                    IconButton(onClick={gridVisible=!gridVisible}) { Icon(Icons.Default.GridOn,"Toggle grid", tint=if(gridVisible) Color(0xFF2563EB) else Color.Gray) }
                    TextButton(onClick={parts.clear(); tracks.clear(); routeStart=null; status="Board cleared."}) { Text("Clear", fontSize=11.sp) }
                }
            }
        }
        Text("Library includes common MCU families and visual symbols. Footprint dimensions, pin mapping, ERC/DRC and manufacturing exports are still to be implemented.", color=Color(0xFF718096), fontSize=9.sp)
    }
}
