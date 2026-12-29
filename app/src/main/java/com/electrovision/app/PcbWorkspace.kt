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
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.nativeCanvas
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
    var fullScreen by remember { mutableStateOf(false) }
    val parts = remember { mutableStateListOf<BoardPart>() }
    val tracks = remember { mutableStateListOf<BoardTrack>() }
    val tools = listOf("Select", "Place", "Move", "Track", "Via", "Zone")
    val library = listOf("ESP32 DevKit (38 pin)", "ESP32-WROOM-32", "Arduino Uno R3", "Arduino Nano", "Raspberry Pi Pico", "NodeMCU ESP8266", "STM32 Blue Pill", "ATmega328P DIP-28", "ATmega328P TQFP-32", "RP2040 QFN-56", "NE555 Timer DIP-8", "LM358 SOIC-8", "74HC595 SOIC-16", "L298N Motor Driver", "Resistor 0201 SMD", "Resistor 0402 SMD", "Resistor 0603 SMD", "Resistor 0805 SMD", "Resistor 1206 SMD", "Resistor 1210 SMD", "Resistor 2010 SMD", "Resistor 2512 SMD", "Resistor 1/4W THT", "Resistor 1/2W THT", "Resistor 1W THT", "Resistor 2W THT", "Trimpot 3296W", "Capacitor 0603 SMD", "Capacitor 0805 SMD", "Electrolytic D5 THT", "Electrolytic D6.3 THT", "Electrolytic D8 THT", "Electrolytic D10 THT", "Electrolytic D12.5 THT", "Tantalum A", "Tantalum B", "Ceramic Disc P5", "Diode SOD-123", "Diode SMA DO-214AC", "Diode SMB DO-214AA", "Diode DO-35 THT", "Diode DO-41 THT", "Bridge Rectifier DB107", "LED 3mm THT", "LED 5mm THT", "LED 0603 SMD", "LED 0805 SMD", "WS2812B RGB LED", "7-Segment Display", "BC547 NPN TO-92", "MOSFET SOT-23", "AMS1117 SOT-223", "7805 TO-220", "DIP-8 IC", "DIP-14 IC", "DIP-16 IC", "DIP-28 IC", "SOIC-8 IC", "SOIC-16 IC", "TSSOP-16 IC", "TSSOP-20 IC", "QFN-32 IC", "QFN-48 IC", "QFP-64 IC", "LQFP-100 IC", "BGA-64 IC", "Crystal HC49", "Inductor SMD", "Fuse 5x20 THT", "Push Button 6x6", "Slide Switch SS12D00", "Toggle Switch MTS-102", "DIP Switch 4-way", "Relay SRD-05VDC", "Buzzer THT", "USB-C Connector", "Screw Terminal 2-pin", "Pin Header 1x4", "Pin Header 2x5", "Battery", "GND", "VCC", "Joystick KY-023", "Potentiometer Module", "HC-SR04 Ultrasonic", "DHT11 Sensor", "PIR HC-SR501", "IR Obstacle Sensor", "MPU6050 GY-521", "OLED SSD1306 0.96", "LCD 16x2 I2C", "HC-05 Bluetooth", "1-Channel Relay Module", "L298N Module", "SG90 Servo", "Active Buzzer Module")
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
        Modifier.fillMaxSize().then(if (fullScreen) Modifier else Modifier.padding(padding)).background(Color(0xFFF1F4F8)).padding(if (fullScreen) 3.dp else 14.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        if (!fullScreen) {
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

        if (!fullScreen) {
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
        }
        if (!fullScreen) Text("DESIGN PREVIEW  •  Electrical netlist, DRC and Gerber fabrication export are not implemented yet.", color=Color(0xFF8792A2), fontSize=8.sp)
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


// Detailed visual footprint renderer based on the supplied footprint and pinout references.
// Screen geometry is a preview; dimensions and pin assignments must be verified against each exact datasheet.
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawDetailedFootprint(
    name: String, ref: String, center: Offset, selected: Boolean, copper: Color
) {
    val x=center.x; val y=center.y
    val body=Color(0xFF263640)
    val pad=Color(0xFFD7AD55)
    val pin1=Color(0xFFD64B4B)
    val silk=Color(0xFFE7F0EA)
    val outline=if(selected) Color(0xFF62E0C8) else copper
    val isModule = name.contains("ESP32") || name.contains("Arduino") || name.contains("Pico") || name.contains("NodeMCU") || name.contains("Blue Pill")
    val isDip = name.contains("DIP-") || name.contains("DIP ") || name.contains("NE555")
    val isQfp = name.contains("QFP") || name.contains("LQFP") || name.contains("TQFP")
    val isQfn = name.contains("QFN")
    val isBga = name.contains("BGA")
    val isSmdPassive = name.contains("SMD") && (name.contains("Resistor") || name.contains("Capacitor"))
    val isThtPassive = name.contains("1/4W") || name.contains("1/2W") || name.contains("1W THT") || name.contains("2W THT")
    val isRadialCap = name.startsWith("Electrolytic") || name.startsWith("Tantalum") || name.contains("Ceramic Disc")
    val isDiode = name.startsWith("Diode") || name.contains("Bridge Rectifier")
    val isLed = name.startsWith("LED") || name.contains("WS2812")
    val isSensor = name.contains("HC-SR04") || name.contains("DHT11") || name.contains("PIR") || name.contains("MPU6050") || name.contains("Obstacle")
    val isConnector = name.contains("USB-C") || name.contains("Screw Terminal") || name.contains("Pin Header")
    fun padRect(px:Float,py:Float,w:Float=7f,h:Float=11f,first:Boolean=false) {
        drawRoundRect(if(first) pin1 else pad,Offset(px-w/2,py-h/2),Size(w,h),androidx.compose.ui.geometry.CornerRadius(1.5f))
        drawRoundRect(Color(0xFF27343A),Offset(px-w*.18f,py-h*.18f),Size(w*.36f,h*.36f),androidx.compose.ui.geometry.CornerRadius(1f))
    }
    fun ring(px:Float,py:Float,first:Boolean=false,r:Float=5f) {
        drawCircle(if(first) pin1 else pad,r,Offset(px,py))
        drawCircle(Color(0xFF25343B),r*.43f,Offset(px,py))
    }
    fun label(text:String,px:Float,py:Float,size:Float=7f,color:Color=silk) {
        val p=android.graphics.Paint().apply { this.color=color.toArgb(); textSize=size; textAlign=android.graphics.Paint.Align.CENTER; isAntiAlias=true; typeface=android.graphics.Typeface.create("sans-serif",android.graphics.Typeface.BOLD) }
        drawContext.canvas.nativeCanvas.drawText(text,px,py,p)
    }
    if (isModule) {
        val w=when { name.contains("Arduino Uno")->174f; name.contains("ESP32")->184f; name.contains("NodeMCU")->158f; else->150f }
        val h=when { name.contains("Arduino Uno")->112f; name.contains("ESP32")->100f; else->88f }
        val boardColor=when { name.contains("Arduino Uno")->Color(0xFF078B91); name.contains("Pico")->Color(0xFF17814E); name.contains("Nano")->Color(0xFF1767A5); name.contains("Blue Pill")->Color(0xFF2369A8); else->Color(0xFF17232C) }
        drawRoundRect(boardColor,Offset(x-w/2,y-h/2),Size(w,h),androidx.compose.ui.geometry.CornerRadius(7f))
        drawRoundRect(outline,Offset(x-w/2,y-h/2),Size(w,h),androidx.compose.ui.geometry.CornerRadius(7f),style=Stroke(if(selected)3f else 1.7f))
        val count=if(name.contains("ESP32 DevKit"))19 else if(name.contains("Arduino Uno"))18 else if(name.contains("Pico"))20 else if(name.contains("NodeMCU"))15 else 15
        for(i in 0 until count) {
            val px=x-w/2+12f+i*(w-24f)/(count-1)
            ring(px,y-h/2+7f,i==0,4.1f); ring(px,y+h/2-7f,false,4.1f)
        }
        val chipW=if(name.contains("Arduino Uno"))66f else 60f
        drawRoundRect(Color(0xFF111A20),Offset(x-chipW/2,y-18f),Size(chipW,36f),androidx.compose.ui.geometry.CornerRadius(3f))
        label(when { name.contains("ESP32")->"ESP32-WROOM"; name.contains("Pico")->"RP2040"; name.contains("Nano")->"ATmega328P"; name.contains("NodeMCU")->"ESP-12E"; name.contains("Blue Pill")->"STM32F103"; else->"ATmega328P" },x,y+3f,7f)
        if(name.contains("ESP32")) {
            drawRoundRect(Color(0xFFB9C1C5),Offset(x+w/2-10f,y-17f),Size(20f,34f),androidx.compose.ui.geometry.CornerRadius(3f))
            drawCircle(Color(0xFF171D22),5f,Offset(x+62f,y-35f)); drawCircle(Color(0xFF171D22),5f,Offset(x+62f,y+35f))
            drawRoundRect(Color(0xFF9DA8AC),Offset(x-66f,y-34f),Size(45f,68f),androidx.compose.ui.geometry.CornerRadius(3f))
            label("WiFi",x-44f,y+3f,7f,Color(0xFF24333B))
            label("BOOT",x+62f,y-43f,5f); label("EN",x+62f,y+47f,5f)
        } else {
            drawRoundRect(Color(0xFF9BA5AA),Offset(x-w/2-10f,y-18f),Size(18f,36f),androidx.compose.ui.geometry.CornerRadius(3f))
            drawRoundRect(Color(0xFF141B20),Offset(x-w/2+20f,y-26f),Size(25f,28f),androidx.compose.ui.geometry.CornerRadius(2f))
        }
        val topLabels = when {
            name.contains("ESP32 DevKit") -> listOf("GND","G23","G22","TXD","RXD","G21","GND","G19","G18","G5","G17","G16","G4","G0","G2","G15","SD1","SD0","CLK")
            name.contains("Arduino Uno") -> listOf("SCL","SDA","AREF","GND","13","12","11","10","9","8","7","6","5","4","3","2","TX1","RX0")
            name.contains("Nano") -> listOf("D12","D11","D10","D9","D8","D7","D6","D5","D4","D3","D2","GND","RST","RX0","TX1")
            name.contains("Pico") -> listOf("VBUS","VSYS","GND","3V3EN","3V3","VREF","GP28","AGND","GP27","GP26","RUN","GP22","GND","GP21","GP20","GP19","GP18","GND","GP17","GP16")
            name.contains("NodeMCU") -> listOf("D0","D1","D2","D3","D4","3V3","GND","D5","D6","D7","D8","RX","TX","GND","3V3")
            else -> emptyList()
        }
        val bottomLabels = when {
            name.contains("ESP32 DevKit") -> listOf("3V3","EN","VP","VN","G34","G35","G32","G33","G25","G26","G27","G14","G12","GND","G13","SD2","SD3","CMD","5V")
            name.contains("Arduino Uno") -> listOf("NC","IOREF","RST","3V3","5V","GND","GND","VIN","A0","A1","A2","A3","A4","A5")
            name.contains("Nano") -> listOf("D13","3V3","REF","A0","A1","A2","A3","A4","A5","A6","A7","5V","RST","GND","VIN")
            name.contains("Pico") -> listOf("GP0","GP1","GND","GP2","GP3","GP4","GP5","GND","GP6","GP7","GP8","GP9","GP10","GND","GP11","GP12","GP13","GND","GP14","GP15")
            name.contains("NodeMCU") -> listOf("A0","RSV","RSV","SD3","SD2","SD1","CMD","SD0","CLK","GND","3V3","EN","RST","GND","VIN")
            else -> emptyList()
        }
        topLabels.forEachIndexed { i, pin -> if(i<count) label(pin,x-w/2+12f+i*(w-24f)/(count-1),y-h/2+19f,4.2f) }
        bottomLabels.forEachIndexed { i, pin -> if(i<count) label(pin,x-w/2+12f+i*(w-24f)/(count-1),y+h/2-16f,4.2f) }
        label(name.substringBefore(" ("),x,y+3f,8f)
    } else if(isDip) {
        val pins=when { name.contains("DIP-28") || name.contains("ATmega328P DIP")->28; name.contains("DIP-16")->16; name.contains("DIP-14")->14; else->8 }
        val rows=(pins/2).coerceAtMost(14)
        val h=rows*8f+12f; val w=54f
        drawRoundRect(body,Offset(x-w/2,y-h/2),Size(w,h),androidx.compose.ui.geometry.CornerRadius(4f))
        drawRoundRect(outline,Offset(x-w/2,y-h/2),Size(w,h),androidx.compose.ui.geometry.CornerRadius(4f),style=Stroke(1.5f))
        for(i in 0 until rows) {
            val py=y-h/2+7f+i*8f
            padRect(x-w/2-5f,py,8f,5f,i==0); padRect(x+w/2+5f,py,8f,5f,false)
        }
        drawArc(Color.White,180f,180f,false,Offset(x-5f,y-h/2-2f),Size(10f,5f),style=Stroke(1.5f))
        label(name.take(12),x,y+3f,7f)
    } else if(isQfp || isQfn || isBga || name.contains("SOIC") || name.contains("TSSOP") || name.contains("MSOP")) {
        val n=when { name.contains("100")->25; name.contains("64")->16; name.contains("56")->14; name.contains("48")->12; name.contains("32")->8; name.contains("20")->10; name.contains("16")->8; name.contains("14")->7; else->4 }
        val w=if(isQfp||isQfn||isBga)76f else 62f; val h=if(isQfp||isQfn||isBga)64f else 40f
        drawRoundRect(body,Offset(x-w/2,y-h/2),Size(w,h),androidx.compose.ui.geometry.CornerRadius(3f))
        drawRoundRect(outline,Offset(x-w/2,y-h/2),Size(w,h),androidx.compose.ui.geometry.CornerRadius(3f),style=Stroke(1.4f))
        if(isBga) {
            for(row in 0..7) for(col in 0..7) drawCircle(if(row==0&&col==0)pin1 else pad,2.2f,Offset(x-27f+col*7.7f,y-27f+row*7.7f))
        } else {
            for(i in 0 until n) {
                val t=if(n<=1)0f else i.toFloat()/(n-1)
                if(isQfp) {
                    val px=x-w/2+t*w; val py=y-h/2+t*h
                    padRect(px,y-h/2-4f,5f,8f,i==0); padRect(px,y+h/2+4f,5f,8f)
                    padRect(x-w/2-4f,py,8f,5f); padRect(x+w/2+4f,py,8f,5f)
                } else {
                    val py=y-h/2+7f+t*(h-14f)
                    padRect(x-w/2-4f,py,8f,4f,i==0); padRect(x+w/2+4f,py,8f,4f)
                }
            }
        }
        if(isQfn) drawRoundRect(pad,Offset(x-12f,y-10f),Size(24f,20f),androidx.compose.ui.geometry.CornerRadius(2f))
        drawCircle(pin1,3f,Offset(x-w/2+5f,y-h/2+5f))
        label(name.take(12),x,y+3f,7f)
    } else if(isSmdPassive) {
        val size=when { name.contains("0201")->22f; name.contains("0402")->27f; name.contains("0603")->34f; name.contains("0805")->40f; name.contains("1206")->48f; name.contains("1210")->52f; name.contains("2010")->58f; name.contains("2512")->64f; else->40f }
        drawRoundRect(Color(0xFFBFC5C8),Offset(x-size/2,y-10f),Size(size,20f),androidx.compose.ui.geometry.CornerRadius(3f))
        drawRect(pin1,Offset(x-size/2-12f,y-11f),Size(12f,22f)); drawRect(pad,Offset(x+size/2,y-11f),Size(12f,22f))
        label("1",x-size/2-6f,y+2f,6f); label("2",x+size/2+6f,y+2f,6f)
        drawRoundRect(outline,Offset(x-size/2-13f,y-12f),Size(size+26f,24f),androidx.compose.ui.geometry.CornerRadius(2f),style=Stroke(1f))
    } else if(isThtPassive || isRadialCap || name.contains("Trimpot")) {
        val n=if(name.contains("Trimpot"))3 else 2
        val spacing=if(name.contains("2W"))56f else if(name.contains("1W"))46f else if(name.contains("Trimpot"))18f else 32f
        val bodyW=if(name.contains("2W"))52f else if(name.contains("1W"))42f else 28f
        drawRoundRect(Color(0xFFB6C0C3),Offset(x-bodyW/2,y-12f),Size(bodyW,24f),androidx.compose.ui.geometry.CornerRadius(8f))
        drawRoundRect(outline,Offset(x-bodyW/2,y-12f),Size(bodyW,24f),androidx.compose.ui.geometry.CornerRadius(8f),style=Stroke(1f))
        for(i in 0 until n) ring(x+(i-(n-1)/2f)*spacing,y+22f,i==0,5f)
        if(isRadialCap) drawCircle(outline,bodyW*.65f,Offset(x,y),style=Stroke(1f))
        if(name.contains("Electrolytic")||name.contains("Tantalum")) label("+",x-bodyW/2+5f,y-15f,8f,pin1)
    } else if(isDiode || isLed) {
        val isTht=name.contains("THT") || name.contains("DO-35") || name.contains("DO-41") || name.contains("Bridge")
        if(isTht) {
            drawLine(pad,Offset(x-40f,y),Offset(x+40f,y),2f)
            ring(x-40f,y,true,5f); ring(x+40f,y,false,5f)
            drawRoundRect(Color(0xFFB9C2C5),Offset(x-18f,y-8f),Size(36f,16f),androidx.compose.ui.geometry.CornerRadius(8f))
        } else {
            drawRect(pin1,Offset(x-42f,y-11f),Size(24f,22f)); drawRect(pad,Offset(x+18f,y-11f),Size(24f,22f))
            drawRoundRect(Color(0xFFB9C2C5),Offset(x-18f,y-12f),Size(36f,24f),androidx.compose.ui.geometry.CornerRadius(4f))
        }
        if(isLed) { drawCircle(Color(0xFFE34B52),10f,Offset(x,y-1f)); drawLine(Color.White,Offset(x+9f,y-15f),Offset(x+18f,y-24f),1.5f); drawLine(Color.White,Offset(x+16f,y-13f),Offset(x+25f,y-22f),1.5f) }
        else drawLine(Color(0xFF2D3B40),Offset(x+10f,y-11f),Offset(x+10f,y+11f),3f)
        label("1",x-30f,y+3f,6f); label("2",x+30f,y+3f,6f)
    } else if(isConnector) {
        val count=if(name.contains("2x5"))10 else if(name.contains("1x4"))4 else 2
        drawRoundRect(body,Offset(x-42f,y-22f),Size(84f,44f),androidx.compose.ui.geometry.CornerRadius(3f),style=Stroke(1.5f))
        for(i in 0 until count) ring(x-(count-1)*9f+i*18f,y+25f,i==0,5f)
        drawRoundRect(Color(0xFF9FAEB4),Offset(x-18f,y-15f),Size(36f,30f),androidx.compose.ui.geometry.CornerRadius(3f))
        label(name.take(12),x,y+3f,7f)
    } else if(isSensor || name.contains("Module") || name.contains("Servo") || name.contains("Bluetooth") || name.contains("OLED") || name.contains("LCD")) {
        val w=if(name.contains("HC-SR04"))108f else 84f; val h=if(name.contains("HC-SR04"))52f else 58f
        val board=when { name.contains("DHT")->Color(0xFF2B9BC5); name.contains("PIR")->Color(0xFF27814D); name.contains("OLED")||name.contains("LCD")->Color(0xFF176DA7); else->Color(0xFF246CA7) }
        drawRoundRect(board,Offset(x-w/2,y-h/2),Size(w,h),androidx.compose.ui.geometry.CornerRadius(5f))
        drawRoundRect(outline,Offset(x-w/2,y-h/2),Size(w,h),androidx.compose.ui.geometry.CornerRadius(5f),style=Stroke(1.5f))
        if(name.contains("HC-SR04")) {
            drawCircle(Color(0xFFBBC5C9),15f,Offset(x-25f,y-4f),style=Stroke(5f)); drawCircle(Color(0xFFBBC5C9),15f,Offset(x+25f,y-4f),style=Stroke(5f))
        } else if(name.contains("DHT")) {
            for(row in 0..3) for(col in 0..2) drawRoundRect(Color(0xFFB8D4E0),Offset(x-18f+col*12f,y-17f+row*10f),Size(8f,6f),androidx.compose.ui.geometry.CornerRadius(1f))
        } else if(name.contains("MPU")) {
            drawRoundRect(body,Offset(x-17f,y-16f),Size(34f,32f),androidx.compose.ui.geometry.CornerRadius(2f)); label("MPU6050",x,y+3f,6f)
        } else if(name.contains("OLED")||name.contains("LCD")) {
            drawRoundRect(Color(0xFF08131B),Offset(x-33f,y-17f),Size(66f,34f),androidx.compose.ui.geometry.CornerRadius(2f)); label("DISPLAY",x,y+3f,7f,Color(0xFF6DD7E5))
        } else { drawCircle(Color(0xFF111A20),14f,Offset(x,y-2f)); drawCircle(Color(0xFF9DA8AE),9f,Offset(x,y-2f)) }
        val pinCount=if(name.contains("HC-SR04"))4 else if(name.contains("MPU"))8 else if(name.contains("HC-05"))6 else 3
        for(i in 0 until pinCount) { val px=x-(pinCount-1)*8f+i*16f; ring(px,y+h/2+6f,i==0,4f) }
    } else {
        val w=if(name.contains("Relay"))78f else 58f; val h=if(name.contains("Relay"))48f else 38f
        drawRoundRect(body,Offset(x-w/2,y-h/2),Size(w,h),androidx.compose.ui.geometry.CornerRadius(4f))
        drawRoundRect(outline,Offset(x-w/2,y-h/2),Size(w,h),androidx.compose.ui.geometry.CornerRadius(4f),style=Stroke(1.5f))
        for(i in 0..2) { ring(x-w/2+10f+i*18f,y+h/2+7f,i==0,4.5f); ring(x-w/2+10f+i*18f,y-h/2-7f,false,4.5f) }
        label(name.take(12),x,y+3f,7f)
    }
    label(ref,x,y+82f,7f,if(selected)Color(0xFF63D7C3) else Color(0xFFE7F0EA))
    if(selected) drawCircle(Color(0xFF63D7C3),4f,Offset(x,y),style=Stroke(1.5f))
}
