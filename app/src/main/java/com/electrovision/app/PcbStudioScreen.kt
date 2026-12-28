package com.electrovision.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.max
import kotlin.math.min

@Composable
fun PcbStudioScreen(onBack: () -> Unit) {
    var boardWidth by remember { mutableFloatStateOf(50f) }
    var boardHeight by remember { mutableFloatStateOf(35f) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var gridVisible by remember { mutableStateOf(true) }

    Column(
        Modifier.fillMaxSize().background(Color(0xFFF5F8FE)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Back") }
            Column(Modifier.weight(1f)) {
                Text("PCB DESIGN STUDIO", color = Color(0xFF2563EB), fontSize = 11.sp)
                Text("Board workspace", color = Color(0xFF14243B), style = MaterialTheme.typography.titleLarge)
            }
            Text("PHASE 1", color = Color(0xFF2563EB), fontSize = 10.sp)
        }
        Surface(color = Color.White, shape = RoundedCornerShape(16.dp), tonalElevation = 1.dp) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("BOARD SETUP", color = Color(0xFF14243B), style = MaterialTheme.typography.labelLarge)
                Text("Width: ${boardWidth.toInt()} mm     Height: ${boardHeight.toInt()} mm", color = Color(0xFF718096))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Width", modifier = Modifier.width(48.dp), fontSize = 12.sp)
                    Slider(boardWidth, { boardWidth = it }, valueRange = 20f..120f, modifier = Modifier.weight(1f))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Height", modifier = Modifier.width(48.dp), fontSize = 12.sp)
                    Slider(boardHeight, { boardHeight = it }, valueRange = 20f..100f, modifier = Modifier.weight(1f))
                }
            }
        }
        Surface(Modifier.weight(1f).fillMaxWidth(), color = Color.White, shape = RoundedCornerShape(16.dp)) {
            Box(Modifier.fillMaxSize().padding(8.dp)) {
                Canvas(Modifier.fillMaxSize()) {
                    val ppm = min(size.width / (boardWidth + 18f), size.height / (boardHeight + 18f)) * zoom
                    val bw = boardWidth * ppm
                    val bh = boardHeight * ppm
                    val left = (size.width - bw) / 2f
                    val top = (size.height - bh) / 2f
                    if (gridVisible) {
                        val step = max(5f, ppm * 2.5f)
                        var x = left
                        while (x <= left + bw) {
                            drawLine(Color(0xFFE7EDF5), Offset(x, top), Offset(x, top + bh), 1f)
                            x += step
                        }
                        var y = top
                        while (y <= top + bh) {
                            drawLine(Color(0xFFE7EDF5), Offset(left, y), Offset(left + bw, y), 1f)
                            y += step
                        }
                    }
                    drawRect(Color(0xFFF0F6F9), Offset(left, top), Size(bw, bh))
                    drawRect(Color(0xFF1596BD), Offset(left, top), Size(bw, bh), style = Stroke(2.dp.toPx()))
                    drawCircle(Color(0xFF1596BD), radius = 4.dp.toPx(), center = Offset(left, top))
                    drawCircle(Color(0xFF1596BD), radius = 4.dp.toPx(), center = Offset(left + bw, top + bh))
                }
                Text("BOARD OUTLINE  •  ${boardWidth.toInt()} × ${boardHeight.toInt()} mm", Modifier.align(Alignment.TopCenter).padding(8.dp), color = Color(0xFF60758B), fontSize = 10.sp)
            }
        }
        Surface(color = Color.White, shape = RoundedCornerShape(14.dp)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { zoom = max(.5f, zoom - .1f) }) { Icon(Icons.Default.ZoomOut, "Zoom out") }
                Text("${(zoom * 100).toInt()}%", modifier = Modifier.weight(1f), color = Color(0xFF14243B))
                IconButton(onClick = { zoom = min(2f, zoom + .1f) }) { Icon(Icons.Default.ZoomIn, "Zoom in") }
                IconButton(onClick = { gridVisible = !gridVisible }) { Icon(Icons.Default.GridOn, "Toggle grid", tint = if (gridVisible) Color(0xFF2563EB) else Color.Gray) }
            }
        }
        Text("Units: mm  •  Internal precision target: 1 nm  •  Phase 1 canvas foundation", color = Color(0xFF718096), fontSize = 10.sp)
    }
}
