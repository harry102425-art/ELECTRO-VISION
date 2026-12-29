package com.electrovision.app

import androidx.activity.compose.BackHandler

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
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

private data class BoardPart(val name: String, val x: Float, val y: Float, val ref: String)
private data class BoardTrack(val from: Offset, val to: Offset, val layer: String)

// PCB workspace preview: placement checks are advisory and do not replace a full DRC engine.

@Composable
internal fun PcbEditorScreen(
    padding: PaddingValues,
    accent: Color,
    surface: Color,
    foreground: Color,
    muted: Color,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val boardBg = Color(0xFF123D35)
    val boardGrid = Color(0xFF2B6659)
    val gold = Color(0xFFE7B75B)
    var activeTool by remember { mutableStateOf("Select") }
    var selectedPart by remember { mutableStateOf("ESP32 DevKit") }
    var activeLayer by remember { mutableStateOf("F.Cu") }
    var lastPoint by remember { mutableStateOf<Offset?>(null) }
    var selectedRef by remember { mutableStateOf<String?>(null) }
    var boardName by remember { mutableStateOf("EV-CONTROLLER-01") }
    var showLayers by remember { mutableStateOf(false) }
    var showParts by remember { mutableStateOf(false) }
    var libraryQuery by remember { mutableStateOf("") }
    var showDrc by remember { mutableStateOf(false) }
    var gridOn by remember { mutableStateOf(true) }
    val parts = remember { mutableStateListOf<BoardPart>() }
    val tracks = remember { mutableStateListOf<BoardTrack>() }
    val tools = listOf("Select", "Place", "Move", "Track", "Via", "Zone")
    val library = listOf("ESP32 DevKit", "ESP32-WROOM", "Arduino Uno R3", "Arduino Nano", "Raspberry Pi Pico", "STM32 Blue Pill", "ATmega328P", "NE555 Timer", "LM358 Op-Amp", "74HC595 Shift Register", "L298N Motor Driver", "Resistor", "Capacitor", "Electrolytic Capacitor", "LED", "Diode", "NPN Transistor", "PNP Transistor", "MOSFET", "Crystal", "Inductor", "Fuse", "Push Button", "Relay", "Buzzer", "LDR", "DHT11 Sensor", "HC-SR04 Ultrasonic", "OLED 0.96", "USB-C", "Header", "Battery", "GND", "VCC")
    val drcMessages = buildList<String> {
        if (parts.isEmpty()) add("No components placed. Add footprints before checking the board.")
        parts.forEach { part -> if (part.x < .08f || part.x > .92f || part.y < .08f || part.y > .92f) add(part.ref + " is close to the board edge. Check edge clearance.") }
        for (i in parts.indices) for (j in i + 1 until parts.size) {
            val a = parts[i]; val b = parts[j]
            val dx = a.x - b.x; val dy = a.y - b.y
            if (dx * dx + dy * dy < .0064f) add(a.ref + " and " + b.ref + " may overlap. Move the footprints apart.")
        }
        if (tracks.isEmpty() && parts.size > 1) add("No copper tracks found. Route the required connections.")
        if (isEmpty()) add("No basic placement warnings found. This is not a full electrical DRC.")
    }

    Column(
        Modifier.fillMaxSize().padding(padding).background(Color(0xFFF1F4F8)).padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.size(42.dp)) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Back to ELECTRO VISION", tint = Color(0xFF15243A))
            }
            Column(Modifier.weight(1f)) {
                Text("ELECTRO VISION  /  PCB", color = accent, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.1.sp)
                Text("PCB Design Studio", color = Color(0xFF15243A), fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
            }
            Surface(color = Color(0xFFE4F5EF), shape = RoundedCornerShape(20.dp)) {
                Row(Modifier.padding(horizontal = 9.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(7.dp).background(Color(0xFF15966B), CircleShape))
                    Spacer(Modifier.width(5.dp))
                    Text("LOCAL PROJECT", color = Color(0xFF147A5C), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(13.dp)) {
            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.DeveloperBoard, null, tint = accent, modifier = Modifier.size(19.dp))
                    Spacer(Modifier.width(7.dp))
                    Column(Modifier.weight(1f)) {
                        Text(boardName, color = Color(0xFF1B2A40), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text("2-layer • 50 × 50 mm • 1.6 mm FR-4", color = Color(0xFF778397), fontSize = 9.sp)
                    }
                    IconButton(onClick = { showLayers = true }, modifier = Modifier.size(34.dp)) { Icon(Icons.Default.Layers, "Layers", tint = accent) }
                    IconButton(onClick = { showDrc = true }, modifier = Modifier.size(34.dp)) { Icon(Icons.Default.Rule, "Design checks", tint = accent) }
                    IconButton(onClick = { gridOn = !gridOn }, modifier = Modifier.size(34.dp)) { Icon(Icons.Default.GridOn, "Grid", tint = if (gridOn) accent else muted) }
                    IconButton(onClick = { parts.clear(); tracks.clear(); selectedRef = null; lastPoint = null }, modifier = Modifier.size(34.dp)) { Icon(Icons.Default.DeleteOutline, "Clear", tint = Color(0xFFB84C4C)) }
                }
                Divider(color = Color(0xFFE9EDF2))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(tools) { tool ->
                        FilterChip(
                            selected = activeTool == tool,
                            onClick = { activeTool = tool; lastPoint = null; if (tool == "Place") showParts = true },
                            label = { Text(tool, fontSize = 10.sp, fontWeight = FontWeight.SemiBold) },
                            leadingIcon = if (activeTool == tool) ({ Icon(Icons.Default.Check, null, modifier = Modifier.size(14.dp)) }) else null
                        )
                    }
                }
            }
        }

        Card(Modifier.fillMaxWidth().weight(1f), colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.fillMaxSize().padding(9.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("BOARD EDITOR", color = Color(0xFF526176), fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, modifier = Modifier.weight(1f))
                    Text(activeLayer, color = if (activeLayer == "F.Cu") Color(0xFFB77A17) else Color(0xFF2776B9), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(5.dp))
                    Text("100%", color = Color(0xFF8792A2), fontSize = 9.sp)
                }
                Spacer(Modifier.height(7.dp))
                Box(Modifier.fillMaxSize().background(boardBg, RoundedCornerShape(10.dp)).border(1.dp, Color(0xFF2B6659), RoundedCornerShape(10.dp))) {
                    Canvas(
                        Modifier.fillMaxSize().pointerInput(activeTool, selectedPart, activeLayer) {
                            detectTapGestures { tap ->
                                val p = Offset((tap.x / size.width).coerceIn(.04f, .96f), (tap.y / size.height).coerceIn(.04f, .96f))
                                when (activeTool) {
                                    "Place" -> {
                                        val prefix = when {
                                            selectedPart.contains("ESP32") || selectedPart.contains("Arduino") -> "U"
                                            selectedPart == "Resistor" -> "R"
                                            selectedPart == "LED" || selectedPart == "Diode" -> "D"
                                            selectedPart == "Capacitor" -> "C"
                                            selectedPart == "USB-C" || selectedPart == "Header" -> "J"
                                            selectedPart == "Op-Amp" || selectedPart.contains("IC") -> "U"
                                            selectedPart == "Battery" -> "BT"
                                            selectedPart == "Push Button" -> "SW"
                                            selectedPart == "GND" || selectedPart == "VCC" -> "P"
                                            else -> "Q"
                                        }
                                        val nextNumber = (parts.mapNotNull { it.ref.removePrefix(prefix).toIntOrNull() }.maxOrNull() ?: 0) + 1
                                        val ref = prefix + nextNumber
                                        parts.add(BoardPart(selectedPart, p.x, p.y, ref))
                                        selectedRef = ref
                                    }
                                    "Move" -> {
                                        val ref = selectedRef
                                        val index = parts.indexOfFirst { it.ref == ref }
                                        if (index >= 0) parts[index] = parts[index].copy(x = p.x, y = p.y)
                                        else selectedRef = parts.minByOrNull { (it.x-p.x)*(it.x-p.x)+(it.y-p.y)*(it.y-p.y) }?.ref
                                    }
                                    "Track" -> {
                                        val old = lastPoint
                                        if (old != null) tracks.add(BoardTrack(old, p, activeLayer))
                                        lastPoint = p
                                    }
                                    "Via" -> tracks.add(BoardTrack(p, Offset(p.x + .001f, p.y + .001f), "Via"))
                                    else -> selectedRef = parts.minByOrNull { (it.x-p.x)*(it.x-p.x)+(it.y-p.y)*(it.y-p.y) }?.ref
                                }
                            }
                        }
                    ) {
                        if (gridOn) {
                            val sx = size.width / 24f
                            val sy = size.height / 30f
                            for (x in 0..24) for (y in 0..30) drawCircle(boardGrid, 1.4f, Offset(x*sx, y*sy))
                        }
                        val copper = if (activeLayer == "F.Cu") gold else Color(0xFF61B7E8)
                        tracks.forEach { t ->
                            drawLine(if (t.layer == "Via") Color(0xFFE7D7A1) else if (t.layer == "F.Cu") gold else Color(0xFF61B7E8),
                                Offset(t.from.x*size.width,t.from.y*size.height), Offset(t.to.x*size.width,t.to.y*size.height), 5f, cap = StrokeCap.Round)
                        }
                        parts.forEach { p ->
                            val c = Offset(p.x*size.width,p.y*size.height)
                            drawDetailedFootprint(p.name, p.ref, c, selectedRef == p.ref, copper)
                        }
                        lastPoint?.let { drawCircle(Color.White, 7f, Offset(it.x*size.width,it.y*size.height), style=Stroke(2f)) }
                    }
                    Column(Modifier.align(Alignment.TopStart).padding(8.dp)) {
                        Text("F.Cu  •  B.Cu", color=Color(0xFFD1E9DF), fontSize=8.sp, fontWeight=FontWeight.Bold)
                        Text("Grid 1.00 mm", color=Color(0xFF9CC3B6), fontSize=8.sp)
                    }
                    Text("X 0.00   Y 0.00", Modifier.align(Alignment.BottomStart).padding(8.dp), color=Color(0xFFB8D7CC), fontSize=8.sp)
                }
                Spacer(Modifier.height(7.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${parts.size} footprints  •  ${tracks.size} segments", color=Color(0xFF6C788A), fontSize=9.sp, modifier=Modifier.weight(1f))
                    Text("Undo", color=accent, fontSize=10.sp, modifier=Modifier.clickable { if (tracks.isNotEmpty()) tracks.removeAt(tracks.lastIndex) else if(parts.isNotEmpty()) parts.removeAt(parts.lastIndex) })
                    Spacer(Modifier.width(14.dp))
                    Text("Fit board", color=accent, fontSize=10.sp)
                }
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(13.dp)) {
            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("COMPONENTS & INSPECTOR", color=Color(0xFF526176), fontSize=9.sp, fontWeight=FontWeight.Bold, letterSpacing=.8.sp, modifier=Modifier.weight(1f))
                    Text("Library  ›", color=accent, fontSize=10.sp, modifier=Modifier.clickable { showParts=true })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("ESP32 DevKit","Resistor","LED","Capacitor").forEach { name ->
                        Surface(color=if(selectedPart==name) accent.copy(alpha=.12f) else Color(0xFFF1F4F8), shape=RoundedCornerShape(8.dp), modifier=Modifier.clickable { selectedPart=name; activeTool="Place"; showParts=true }) {
                            Text(name, color=if(selectedPart==name) accent else Color(0xFF657286), fontSize=9.sp, modifier=Modifier.padding(horizontal=8.dp,vertical=7.dp))
                        }
                    }
                }
                val inspected = parts.firstOrNull { it.ref == selectedRef }
                if (inspected != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("${inspected.ref}  •  ${inspected.name}", color=Color(0xFF26364B), fontSize=11.sp, fontWeight=FontWeight.Bold)
                            Text("Board position: X ${(inspected.x * 50f).formatBoard()} mm  Y ${(inspected.y * 50f).formatBoard()} mm", color=Color(0xFF7B8797), fontSize=9.sp)
                        }
                        IconButton(onClick={ parts.removeAll { it.ref == selectedRef }; selectedRef=null }, modifier=Modifier.size(32.dp)) {
                            Icon(Icons.Default.DeleteOutline, "Delete selected footprint", tint=Color(0xFFB84C4C))
                        }
                    }
                } else {
                    Text("No footprint selected. Tap a placed component to inspect or delete it.", color=Color(0xFF7B8797), fontSize=9.sp)
                }
            }
        }
        Text("DESIGN PREVIEW  •  Electrical netlist, DRC and Gerber fabrication export are not implemented yet.", color=Color(0xFF8792A2), fontSize=8.sp)
    }

    if (showDrc) {
        AlertDialog(onDismissRequest = { showDrc = false }, title = { Text("PCB design checks") }, text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Basic visual checks only. Not a substitute for electrical-rule checking or manufacturing DRC.", color = Color(0xFF778397), fontSize = 11.sp)
                drcMessages.forEach { message -> Row(verticalAlignment = Alignment.Top) {
                    Icon(Icons.Default.Info, null, tint = accent, modifier = Modifier.size(17.dp)); Spacer(Modifier.width(7.dp)); Text(message, fontSize = 12.sp, color = Color(0xFF26364B))
                } }
            }
        }, confirmButton = { TextButton(onClick = { showDrc = false }) { Text("DONE") } })
    }
    if (showLayers) {
        AlertDialog(onDismissRequest={showLayers=false}, title={Text("Layer manager")}, text={
            Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
                listOf("F.Cu","B.Cu","F.Silkscreen","Edge.Cuts").forEach { name ->
                    Row(Modifier.fillMaxWidth().clickable { activeLayer=name; showLayers=false }.padding(6.dp), verticalAlignment=Alignment.CenterVertically) {
                        RadioButton(selected=activeLayer==name,onClick={activeLayer=name;showLayers=false})
                        Text(name, fontSize=13.sp)
                    }
                }
            }
        }, confirmButton={TextButton(onClick={showLayers=false}){Text("Done")}})
    }
    if (showParts) {
        AlertDialog(onDismissRequest={showParts=false}, title={Text("Footprint library")}, text={
            Column(verticalArrangement=Arrangement.spacedBy(7.dp), modifier=Modifier.heightIn(max=480.dp)) {
                Text("Search and choose a component. Verify footprint dimensions against datasheets before fabrication.", color=Color(0xFF778397), fontSize=10.sp)
                OutlinedTextField(value=libraryQuery, onValueChange={libraryQuery=it}, modifier=Modifier.fillMaxWidth(), singleLine=true, placeholder={Text("Search footprints", fontSize=12.sp)}, leadingIcon={Icon(Icons.Default.Search, contentDescription="Search footprints")})
                val filteredLibrary = library.filter { it.contains(libraryQuery, ignoreCase=true) }
                androidx.compose.foundation.lazy.LazyColumn(verticalArrangement=Arrangement.spacedBy(4.dp)) {
                    items(filteredLibrary) { name ->
                        Row(
                            Modifier.fillMaxWidth()
                                .background(Color(0xFFF4F7FA), RoundedCornerShape(9.dp))
                                .clickable { selectedPart=name; activeTool="Place"; showParts=false }
                                .padding(horizontal=8.dp, vertical=6.dp),
                            verticalAlignment=Alignment.CenterVertically
                        ) {
                            SymbolPreview(name, accent)
                            Text(name, color=Color(0xFF26364B), fontSize=12.sp, modifier=Modifier.weight(1f).padding(start=9.dp))
                            Icon(Icons.Default.AddCircleOutline, null, tint=accent, modifier=Modifier.size(19.dp))
                        }
                    }
                }
            }
        }, confirmButton={TextButton(onClick={showParts=false}){Text("Close")}})
    }
}


private fun Float.formatBoard(): String = String.format(java.util.Locale.US, "%.2f", this)


@Composable
private fun SymbolPreview(name: String, accent: Color) {
    Canvas(Modifier.size(width=58.dp, height=38.dp).background(Color(0xFFF3F6FA), RoundedCornerShape(6.dp)).padding(4.dp)) {
        val ink = accent
        val midY = size.height / 2f
        val left = 5f
        val right = size.width - 5f
        when {
            name == "Resistor" -> {
                drawLine(ink, Offset(left,midY), Offset(15f,midY), 2f)
                val pts = listOf(15f,20f,25f,30f,35f,40f,45f).mapIndexed { i,x -> Offset(x, if(i%2==0) midY-7f else midY+7f) }
                var prev = Offset(15f,midY)
                pts.forEach { drawLine(ink,prev,it,2f); prev=it }
                drawLine(ink,prev,Offset(right,midY),2f)
            }
            name == "Capacitor" -> {
                drawLine(ink,Offset(left,midY),Offset(size.width*.43f,midY),2f)
                drawLine(ink,Offset(size.width*.43f,5f),Offset(size.width*.43f,size.height-5f),2.5f)
                drawLine(ink,Offset(size.width*.57f,5f),Offset(size.width*.57f,size.height-5f),2.5f)
                drawLine(ink,Offset(size.width*.57f,midY),Offset(right,midY),2f)
            }
            name == "LED" || name == "Diode" -> {
                drawLine(ink,Offset(left,midY),Offset(17f,midY),2f)
                val path = androidx.compose.ui.graphics.Path().apply { moveTo(17f,6f); lineTo(17f,size.height-6f); lineTo(35f,midY); close() }
                drawPath(path,ink,style=Stroke(2f))
                drawLine(ink,Offset(37f,6f),Offset(37f,size.height-6f),2f)
                drawLine(ink,Offset(37f,midY),Offset(right,midY),2f)
                if(name=="LED") { drawLine(ink,Offset(27f,7f),Offset(34f,1f),1.5f); drawLine(ink,Offset(31f,9f),Offset(38f,3f),1.5f) }
            }
            name.contains("Transistor") || name=="MOSFET" -> {
                drawCircle(ink,9f,Offset(size.width/2f,midY),style=Stroke(2f))
                drawLine(ink,Offset(size.width/2f-5f,midY-7f),Offset(size.width/2f-5f,midY+7f),2f)
                drawLine(ink,Offset(left,midY),Offset(size.width/2f-5f,midY),2f)
                drawLine(ink,Offset(size.width/2f-5f,midY-4f),Offset(size.width/2f+8f,5f),2f)
                drawLine(ink,Offset(size.width/2f-5f,midY+4f),Offset(size.width/2f+8f,size.height-5f),2f)
            }
            name=="GND" -> {
                drawLine(ink,Offset(size.width/2f,3f),Offset(size.width/2f,17f),2f)
                drawLine(ink,Offset(15f,17f),Offset(size.width-15f,17f),2f)
                drawLine(ink,Offset(19f,22f),Offset(size.width-19f,22f),2f)
                drawLine(ink,Offset(23f,27f),Offset(size.width-23f,27f),2f)
            }
            name=="VCC" || name=="Battery" -> {
                drawLine(ink,Offset(size.width/2f,midY+8f),Offset(size.width/2f,4f),2f)
                drawLine(ink,Offset(size.width/2f,4f),Offset(size.width/2f-5f,10f),2f)
                drawLine(ink,Offset(size.width/2f,4f),Offset(size.width/2f+5f,10f),2f)
            }
            else -> {
                drawRoundRect(ink,Offset(15f,5f),Size(size.width-30f,size.height-10f),androidx.compose.ui.geometry.CornerRadius(3f),style=Stroke(2f))
                for(i in 0..2) {
                    val y=9f+i*8f
                    drawLine(ink,Offset(5f,y),Offset(15f,y),1.5f)
                    drawLine(ink,Offset(size.width-15f,y),Offset(right,y),1.5f)
                }
            }
        }
    }
}


// Detailed, recognizable PCB footprints. Dimensions are illustrative screen units,
// not manufacturing-verified land patterns; exact pad geometry must be checked to datasheets.
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawDetailedFootprint(
    name: String, ref: String, center: Offset, selected: Boolean, copper: Color
) {
    val ink = if (selected) Color(0xFF63D7C3) else copper
    val body = Color(0xFF26394B)
    val pad = Color(0xFFD5B66C)
    val x = center.x
    val y = center.y
    val isEsp = name.contains("ESP32")
    val isArduino = name.contains("Arduino")
    val isPico = name.contains("Pico")
    val isController = isEsp || isArduino || isPico || name.contains("STM32")
    if (isEsp) {
        val w = 184f; val h = 100f
        drawRoundRect(Color(0xFF18242D), Offset(x-w/2,y-h/2), Size(w,h), androidx.compose.ui.geometry.CornerRadius(5f))
        drawRoundRect(ink, Offset(x-w/2,y-h/2), Size(w,h), androidx.compose.ui.geometry.CornerRadius(5f), style=Stroke(if(selected) 3f else 1.8f))
        // Two rows of castellated header pads, with a clear module keep-out.
        for (i in 0 until 15) {
            val px = x-w/2+12f+i*11.4f
            drawRoundRect(pad, Offset(px-3.5f,y-h/2+2f), Size(7f,9f), androidx.compose.ui.geometry.CornerRadius(1.5f))
            drawRoundRect(pad, Offset(px-3.5f,y+h/2-11f), Size(7f,9f), androidx.compose.ui.geometry.CornerRadius(1.5f))
        }
        drawRoundRect(Color(0xFF777E82), Offset(x-48f,y-34f), Size(96f,68f), androidx.compose.ui.geometry.CornerRadius(4f))
        drawRoundRect(Color(0xFF9DA3A5), Offset(x-44f,y-30f), Size(88f,60f), androidx.compose.ui.geometry.CornerRadius(3f), style=Stroke(1.5f))
        // ESP module shield and antenna trace.
        drawRoundRect(Color(0xFFB8BFC0), Offset(x-35f,y-23f), Size(70f,46f), androidx.compose.ui.geometry.CornerRadius(3f))
        for (i in 0..4) drawLine(Color(0xFF697579), Offset(x-35f,y-17f+i*7f), Offset(x-27f,y-17f+i*7f), 2f)
        drawRoundRect(Color(0xFF202A30), Offset(x-16f,y-17f), Size(48f,34f), androidx.compose.ui.geometry.CornerRadius(2f))
        // USB connector, buttons, status LED and small passives.
        drawRoundRect(Color(0xFFB9C1C5), Offset(x+w/2-4f,y-17f), Size(17f,34f), androidx.compose.ui.geometry.CornerRadius(3f))
        drawRoundRect(Color(0xFF56636A), Offset(x+w/2+1f,y-11f), Size(7f,22f), androidx.compose.ui.geometry.CornerRadius(2f))
        drawCircle(Color(0xFF20272C), 5f, Offset(x+62f,y-38f))
        drawCircle(Color(0xFF20272C), 5f, Offset(x+62f,y+38f))
        drawCircle(Color(0xFFE64B4B), 3f, Offset(x+40f,y+34f))
        for (i in 0..3) drawRoundRect(pad, Offset(x+20f+i*9f,y+30f), Size(5f,4f), androidx.compose.ui.geometry.CornerRadius(1f))
    } else if (isController) {
        val w= if(isArduino) 174f else 142f; val h= if(isArduino) 112f else 88f
        drawRoundRect(body,Offset(x-w/2,y-h/2),Size(w,h),androidx.compose.ui.geometry.CornerRadius(5f))
        drawRoundRect(ink,Offset(x-w/2,y-h/2),Size(w,h),androidx.compose.ui.geometry.CornerRadius(5f),style=Stroke(if(selected)3f else 2f))
        val count=if(isArduino) 14 else 10
        for(i in 0 until count) {
            val px=x-w/2+9f+i*(w-18f)/(count-1)
            drawRoundRect(pad,Offset(px-3f,y-h/2+2f),Size(6f,10f),androidx.compose.ui.geometry.CornerRadius(1f))
            drawRoundRect(pad,Offset(px-3f,y+h/2-12f),Size(6f,10f),androidx.compose.ui.geometry.CornerRadius(1f))
        }
        drawRoundRect(Color(0xFF53616A),Offset(x-31f,y-25f),Size(62f,50f),androidx.compose.ui.geometry.CornerRadius(4f))
        drawRoundRect(Color(0xFF111A20),Offset(x-24f,y-18f),Size(48f,36f),androidx.compose.ui.geometry.CornerRadius(2f))
        drawRoundRect(Color(0xFFB8C0C4),Offset(x+w/2-12f,y-12f),Size(22f,24f),androidx.compose.ui.geometry.CornerRadius(3f))
        drawCircle(Color(0xFFE34A4A),4f,Offset(x+40f,y+25f))
    } else {
        val isConnector=name=="USB-C" || name=="Header"
        val isPassive=name=="Resistor" || name=="Capacitor" || name=="Electrolytic Capacitor" || name=="LED" || name=="Diode" || name=="Inductor" || name=="Fuse"
        val isDip=name.contains("NE555") || name.contains("74HC") || name.contains("ATmega") || name.contains("LM358") || name.contains("L298")
        val w=when { isConnector->74f; isDip->76f; isPassive->54f; name=="HC-SR04 Ultrasonic"->108f; else->68f }
        val h=when { isConnector->48f; isDip->42f; isPassive->28f; name=="HC-SR04 Ultrasonic"->52f; else->46f }
        drawRoundRect(body,Offset(x-w/2,y-h/2),Size(w,h),androidx.compose.ui.geometry.CornerRadius(4f))
        drawRoundRect(ink,Offset(x-w/2,y-h/2),Size(w,h),androidx.compose.ui.geometry.CornerRadius(4f),style=Stroke(if(selected)3f else 1.8f))
        if(isDip) {
            for(i in 0..5) {
                val py=y-h/2+5f+i*6.3f
                drawRoundRect(pad,Offset(x-w/2-5f,py),Size(10f,3.5f),androidx.compose.ui.geometry.CornerRadius(1f))
                drawRoundRect(pad,Offset(x+w/2-5f,py),Size(10f,3.5f),androidx.compose.ui.geometry.CornerRadius(1f))
            }
            drawRoundRect(Color(0xFF10191F),Offset(x-24f,y-13f),Size(48f,26f),androidx.compose.ui.geometry.CornerRadius(3f))
            drawArc(ink,180f,180f,false,Offset(x-5f,y-h/2-2f),Size(10f,5f),style=Stroke(1.5f))
        } else if(isPassive) {
            drawRoundRect(Color(0xFFB9BFC1),Offset(x-13f,y-8f),Size(26f,16f),androidx.compose.ui.geometry.CornerRadius(3f))
            drawLine(pad,Offset(x-w/2+3f,y),Offset(x-13f,y),4f)
            drawLine(pad,Offset(x+13f,y),Offset(x+w/2-3f,y),4f)
            if(name=="LED") drawCircle(Color(0xFFE34A4A),5f,Offset(x,y))
            if(name=="Electrolytic Capacitor") drawLine(ink,Offset(x-7f,y-5f),Offset(x-7f,y+5f),2f)
        } else if(isConnector) {
            for(i in 0..4) drawRoundRect(pad,Offset(x-w/2+7f+i*11f,y+h/2-8f),Size(7f,10f),androidx.compose.ui.geometry.CornerRadius(1f))
            drawRoundRect(Color(0xFFB9C1C5),Offset(x-18f,y-14f),Size(36f,28f),androidx.compose.ui.geometry.CornerRadius(4f))
        } else if(name=="HC-SR04 Ultrasonic") {
            drawCircle(Color(0xFFB9C1C5),17f,Offset(x-25f,y-4f),style=Stroke(4f))
            drawCircle(Color(0xFFB9C1C5),17f,Offset(x+25f,y-4f),style=Stroke(4f))
            for(i in 0..3) drawCircle(pad,3f,Offset(x-18f+i*12f,y+h/2-3f))
        } else {
            for(i in 0..3) {
                val py=y-h/2+7f+i*10f
                drawRoundRect(pad,Offset(x-w/2-4f,py),Size(8f,5f),androidx.compose.ui.geometry.CornerRadius(1f))
                drawRoundRect(pad,Offset(x+w/2-4f,py),Size(8f,5f),androidx.compose.ui.geometry.CornerRadius(1f))
            }
            drawRoundRect(Color(0xFF111A20),Offset(x-17f,y-15f),Size(34f,30f),androidx.compose.ui.geometry.CornerRadius(3f))
        }
    }
    if(selected) drawCircle(Color(0xFF63D7C3),4f,Offset(x,y),style=Stroke(1.5f))
}
