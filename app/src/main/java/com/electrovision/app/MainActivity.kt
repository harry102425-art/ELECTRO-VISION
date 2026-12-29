package com.electrovision.app

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Ink = Color(0xFF17243A)
private val Subtle = Color(0xFF718096)
private val CanvasBg = Color(0xFFF4F7FB)
private val AccentOptions = listOf(
    Color(0xFF2563EB), Color(0xFF0891B2), Color(0xFF0F9D78),
    Color(0xFF7C3AED), Color(0xFFE05A47), Color(0xFFDB8B18)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { ElectroVisionApp(applicationContext) }
    }
}

@Composable
private fun ElectroVisionApp(context: Context) {
    val prefs = remember { context.getSharedPreferences("ev_preferences", Context.MODE_PRIVATE) }
    var selectedTab by remember { mutableStateOf("Home") }
    var darkMode by remember { mutableStateOf(prefs.getBoolean("dark_mode", false)) }
    var accentIndex by remember { mutableIntStateOf(prefs.getInt("accent", 0).coerceIn(0, AccentOptions.lastIndex)) }
    val accent = AccentOptions[accentIndex]
    BackHandler(enabled = selectedTab == "PCB") { selectedTab = "Home" }
    val bg = if (darkMode) Color(0xFF101827) else CanvasBg
    val surface = if (darkMode) Color(0xFF1B293B) else Color.White
    val foreground = if (darkMode) Color(0xFFF5F7FB) else Ink
    val muted = if (darkMode) Color(0xFFACB9CA) else Subtle

    MaterialTheme(colorScheme = if (darkMode) darkColorScheme(primary=accent, background=bg, surface=surface) else lightColorScheme(primary=accent, background=bg, surface=surface)) {
        Scaffold(
            containerColor = bg,
            bottomBar = {
                if (selectedTab != "PCB") {
                    NavigationBar(containerColor=surface, tonalElevation=8.dp) {
                        val tabs = listOf(
                            Triple("Home", Icons.Default.Home, "Home"),
                            Triple("Projects", Icons.Default.Folder, "Projects"),
                            Triple("PCB", Icons.Default.DeveloperBoard, "PCB"),
                            Triple("Parts", Icons.Default.Memory, "Parts"),
                            Triple("AI Lab", Icons.Default.AutoAwesome, "AI Lab")
                        )
                        tabs.forEach { (name, icon, label) ->
                            NavigationBarItem(
                                selected=selectedTab==name,
                                onClick={selectedTab=name},
                                icon={ Icon(icon, contentDescription=label) },
                                label={ Text(label, fontSize=10.sp) },
                                colors=NavigationBarItemDefaults.colors(selectedIconColor=accent, selectedTextColor=accent, indicatorColor=accent.copy(alpha=.13f), unselectedIconColor=muted, unselectedTextColor=muted)
                            )
                        }
                    }
                }
            }
        ) { padding ->
            AnimatedContent(targetState=selectedTab, label="screen-transition") { tab ->
                when(tab) {
                    "Home" -> HomeScreen(padding, accent, surface, foreground, muted, darkMode, accentIndex, { value -> darkMode=value; prefs.edit().putBoolean("dark_mode", value).apply() }, { value -> accentIndex=value; prefs.edit().putInt("accent", value).apply() }) { selectedTab=it }
                    "Projects" -> ProjectsScreen(padding, accent, surface, foreground, muted)
                    "PCB" -> PcbEditorScreen(PaddingValues(0.dp), accent, surface, foreground, muted) { selectedTab = "Home" }
                    "Parts" -> ComponentLibraryScreen(padding, accent, surface, foreground, muted)
                    else -> OfflineAssistantScreen(padding, accent, surface, foreground, muted)
                }
            }
        }
        if (selectedTab == "Home") {
            // Settings are available from the home screen header.
        }
    }
}

@Composable
private fun PageHeader(title: String, subtitle: String, accent: Color, foreground: Color, trailing: (@Composable () -> Unit)? = null) {
    Row(verticalAlignment=Alignment.CenterVertically, modifier=Modifier.fillMaxWidth()) {
        Column(Modifier.weight(1f)) {
            Text(title, color=accent, fontSize=11.sp, fontWeight=FontWeight.Bold, letterSpacing=1.7.sp)
            Text(subtitle, color=foreground, fontSize=25.sp, fontWeight=FontWeight.Bold, lineHeight=30.sp)
        }
        trailing?.invoke()
    }
}

@Composable
private fun HomeScreen(padding: PaddingValues, accent: Color, surface: Color, foreground: Color, muted: Color, darkMode:Boolean, accentIndex:Int, onDarkChange:(Boolean)->Unit, onAccentChange:(Int)->Unit, onNavigate: (String)->Unit) {
    var showSettings by remember { mutableStateOf(false) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember { context.getSharedPreferences("ev_preferences", Context.MODE_PRIVATE) }
    val projectCount = prefs.getStringSet("projects", emptySet())?.size ?: 0
    LazyColumn(Modifier.fillMaxSize().padding(padding).padding(horizontal=18.dp), contentPadding=PaddingValues(top=18.dp,bottom=24.dp), verticalArrangement=Arrangement.spacedBy(15.dp)) {
        item {
            Row(verticalAlignment=Alignment.CenterVertically, modifier=Modifier.fillMaxWidth()) {
                Image(painter=painterResource(id=R.drawable.ic_electro_vision), contentDescription="ELECTRO VISION logo", modifier=Modifier.size(48.dp))
                Column(Modifier.weight(1f).padding(start=10.dp)) {
                    Text("ELECTRO VISION", color=foreground, fontSize=16.sp, fontWeight=FontWeight.ExtraBold, letterSpacing=1.sp)
                    Text("YOUR ELECTRONICS WORKSPACE", color=muted, fontSize=9.sp, fontWeight=FontWeight.Bold, letterSpacing=1.sp)
                }
                IconButton(onClick={showSettings=true}) { Icon(Icons.Default.Tune, "Appearance settings", tint=accent) }
            }
        }
        item {
            Card(shape=RoundedCornerShape(25.dp), colors=CardDefaults.cardColors(containerColor=accent), modifier=Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp), verticalArrangement=Arrangement.spacedBy(10.dp)) {
                    Text("IDEA  •  DESIGN  •  BUILD", color=Color.White.copy(alpha=.82f), fontSize=10.sp, fontWeight=FontWeight.Bold, letterSpacing=1.5.sp)
                    Text("Turn your ideas\ninto real projects.", color=Color.White, fontSize=27.sp, fontWeight=FontWeight.ExtraBold, lineHeight=32.sp)
                    Text("Plan circuits, explore components and get guided electronics help.", color=Color.White.copy(alpha=.88f), fontSize=12.sp, lineHeight=17.sp)
                    Button(onClick={onNavigate("Projects")}, colors=ButtonDefaults.buttonColors(containerColor=Color.White, contentColor=accent), shape=RoundedCornerShape(12.dp)) {
                        Text("Open my workspace", fontWeight=FontWeight.Bold); Spacer(Modifier.width(5.dp)); Icon(Icons.Default.ArrowForward,null)
                    }
                }
            }
        }
        item {
            Row(horizontalArrangement=Arrangement.spacedBy(9.dp), modifier=Modifier.fillMaxWidth()) {
                HomeStat("PROJECTS", projectCount.toString(), Icons.Default.Folder, accent, surface, foreground, muted, Modifier.weight(1f))
                HomeStat("COMPONENTS", "28", Icons.Default.Memory, accent, surface, foreground, muted, Modifier.weight(1f))
                HomeStat("AI MODE", "Offline", Icons.Default.AutoAwesome, accent, surface, foreground, muted, Modifier.weight(1f))
            }
        }
        item { Text("QUICK ACCESS", color=muted, fontSize=10.sp, fontWeight=FontWeight.Bold, letterSpacing=1.5.sp) }
        item {
            Column(verticalArrangement=Arrangement.spacedBy(9.dp)) {
                ToolCard(Icons.Default.AutoAwesome, "Electronics AI", "Ask about circuits, code and components", accent, surface, foreground, muted) { onNavigate("AI Lab") }
                ToolCard(Icons.Default.Folder, "My Projects", "Create and organise your builds", accent, surface, foreground, muted) { onNavigate("Projects") }
                ToolCard(Icons.Default.Memory, "Component Library", "Search boards, sensors, ICs and modules", accent, surface, foreground, muted) { onNavigate("Parts") }
                ToolCard(Icons.Default.DeveloperBoard, "PCB Design Studio", "Paused for a fresh rebuild", accent, surface, foreground, muted) { onNavigate("PCB") }
            }
        }
        item {
            Card(colors=CardDefaults.cardColors(containerColor=surface), shape=RoundedCornerShape(17.dp), modifier=Modifier.fillMaxWidth()) {
                Column(Modifier.padding(15.dp), verticalArrangement=Arrangement.spacedBy(5.dp)) {
                    Text("WORKSPACE STATUS", color=accent, fontWeight=FontWeight.Bold, fontSize=10.sp, letterSpacing=1.sp)
                    Text("Your project hub is ready. AI guidance and component references are available offline. PCB Studio is temporarily paused while its next version is planned.", color=muted, fontSize=11.sp, lineHeight=16.sp)
                }
            }
        }
    }
    if(showSettings) AppearanceDialog(darkMode=darkMode, selectedAccent=accentIndex, onDarkChange=onDarkChange, onAccentChange=onAccentChange, onDismiss={showSettings=false}, accent=accent, foreground=foreground, surface=surface)
}

@Composable
private fun HomeStat(label:String, value:String, icon:androidx.compose.ui.graphics.vector.ImageVector, accent:Color, surface:Color, foreground:Color, muted:Color, modifier:Modifier=Modifier) {
    Card(modifier=modifier, colors=CardDefaults.cardColors(containerColor=surface), shape=RoundedCornerShape(15.dp)) {
        Column(Modifier.fillMaxWidth().padding(11.dp), verticalArrangement=Arrangement.spacedBy(5.dp)) {
            Icon(icon,null,tint=accent,modifier=Modifier.size(18.dp))
            Text(value,color=foreground,fontSize=16.sp,fontWeight=FontWeight.ExtraBold)
            Text(label,color=muted,fontSize=8.sp,fontWeight=FontWeight.Bold,letterSpacing=.4.sp)
        }
    }
}

@Composable
private fun AppearanceDialog(darkMode:Boolean, selectedAccent:Int, onDarkChange:(Boolean)->Unit, onAccentChange:(Int)->Unit, onDismiss:()->Unit, accent:Color, foreground:Color, surface:Color) {
    AlertDialog(
        onDismissRequest=onDismiss,
        containerColor=surface,
        title={Text("Appearance", color=foreground, fontWeight=FontWeight.Bold)},
        text={
            Column(verticalArrangement=Arrangement.spacedBy(16.dp)) {
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Dark theme", color=foreground, fontWeight=FontWeight.SemiBold)
                        Text("Switch between light and dark", color=Subtle, fontSize=12.sp)
                    }
                    Switch(checked=darkMode, onCheckedChange=onDarkChange)
                }
                Text("Accent colour", color=foreground, fontWeight=FontWeight.SemiBold)
                Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                    AccentOptions.forEachIndexed { index, color ->
                        Box(Modifier.size(34.dp).background(color, CircleShape).clickable { onAccentChange(index) }, contentAlignment=Alignment.Center) {
                            if (index==selectedAccent) Icon(Icons.Default.Check, null, tint=Color.White, modifier=Modifier.size(19.dp))
                        }
                    }
                }
            }
        },
        confirmButton={TextButton(onClick=onDismiss){Text("DONE", color=accent)}}
    )
}

@Composable
private fun ToolCard(icon: androidx.compose.ui.graphics.vector.ImageVector, title:String, subtitle:String, accent:Color, surface:Color, foreground:Color, muted:Color, onClick:()->Unit) {
    Card(onClick=onClick, shape=RoundedCornerShape(18.dp), colors=CardDefaults.cardColors(containerColor=surface), modifier=Modifier.fillMaxWidth().animateContentSize()) {
        Row(Modifier.padding(15.dp), verticalAlignment=Alignment.CenterVertically) {
            Box(Modifier.size(46.dp).background(accent.copy(alpha=.12f), RoundedCornerShape(14.dp)), contentAlignment=Alignment.Center) { Icon(icon,null,tint=accent) }
            Column(Modifier.weight(1f).padding(start=13.dp)) {
                Text(title, color=foreground, fontWeight=FontWeight.SemiBold, fontSize=14.sp)
                Text(subtitle, color=muted, fontSize=11.sp)
            }
            Icon(Icons.Default.ChevronRight, null, tint=muted)
        }
    }
}

@Composable
private fun ProjectsScreen(padding:PaddingValues, accent:Color, surface:Color, foreground:Color, muted:Color) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember { context.getSharedPreferences("ev_preferences", Context.MODE_PRIVATE) }
    val projects = remember { mutableStateListOf<String>().also { list -> list.addAll(prefs.getStringSet("projects", emptySet())?.toList()?.sorted() ?: emptyList()) } }
    var showDialog by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var query by remember { mutableStateOf("") }
    fun persist() { prefs.edit().putStringSet("projects", projects.toSet()).apply() }
    val filtered = projects.filter { it.contains(query, true) }
    Column(Modifier.fillMaxSize().padding(padding).padding(horizontal=17.dp, vertical=14.dp)) {
        PageHeader("WORKSPACE", "My projects", accent, foreground)
        Spacer(Modifier.height(6.dp))
        Text("Your electronics ideas, organised in one place.", color=muted, fontSize=12.sp)
        Spacer(Modifier.height(13.dp))
        Card(colors=CardDefaults.cardColors(containerColor=accent),shape=RoundedCornerShape(18.dp),modifier=Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth().padding(15.dp),verticalAlignment=Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("PROJECT WORKSPACE",color=Color.White.copy(alpha=.8f),fontSize=9.sp,fontWeight=FontWeight.Bold,letterSpacing=1.sp)
                    Text("${projects.size} saved projects",color=Color.White,fontSize=19.sp,fontWeight=FontWeight.Bold)
                }
                Icon(Icons.Default.FolderSpecial,null,tint=Color.White,modifier=Modifier.size(34.dp))
            }
        }
        Spacer(Modifier.height(12.dp))
        Button(onClick={name="";showDialog=true}, modifier=Modifier.fillMaxWidth(), colors=ButtonDefaults.buttonColors(containerColor=accent),shape=RoundedCornerShape(13.dp)) { Icon(Icons.Default.Add,null); Spacer(Modifier.width(8.dp)); Text("CREATE NEW PROJECT",fontWeight=FontWeight.Bold) }
        if(projects.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(value=query,onValueChange={query=it},modifier=Modifier.fillMaxWidth(),singleLine=true,placeholder={Text("Search your projects…")},leadingIcon={Icon(Icons.Default.Search,null)},shape=RoundedCornerShape(13.dp))
        }
        Spacer(Modifier.height(12.dp))
        if(filtered.isEmpty()) {
            Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center) {
                Column(horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(7.dp)) {
                    Icon(if(projects.isEmpty()) Icons.Default.FolderOpen else Icons.Default.SearchOff,null,tint=accent,modifier=Modifier.size(48.dp))
                    Text(if(projects.isEmpty()) "Start your first build" else "No matching projects",color=foreground,fontWeight=FontWeight.Bold)
                    Text(if(projects.isEmpty()) "Create a project to keep its name saved here." else "Try another project name.",color=muted,fontSize=11.sp)
                }
            }
        } else {
            LazyColumn(verticalArrangement=Arrangement.spacedBy(9.dp),contentPadding=PaddingValues(bottom=18.dp)) {
                items(filtered) { project ->
                    Card(colors=CardDefaults.cardColors(containerColor=surface),shape=RoundedCornerShape(15.dp),modifier=Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth().padding(start=13.dp,top=10.dp,bottom=10.dp,end=5.dp),verticalAlignment=Alignment.CenterVertically) {
                            Box(Modifier.size(39.dp).background(accent.copy(alpha=.12f),RoundedCornerShape(11.dp)),contentAlignment=Alignment.Center){Icon(Icons.Default.Memory,null,tint=accent)}
                            Column(Modifier.weight(1f).padding(horizontal=11.dp)) {
                                Text(project,color=foreground,fontSize=13.sp,fontWeight=FontWeight.Bold)
                                Text("Electronics project",color=muted,fontSize=10.sp)
                            }
                            IconButton(onClick={projects.remove(project);persist()}) { Icon(Icons.Default.DeleteOutline,"Delete project",tint=muted) }
                        }
                    }
                }
            }
        }
    }
    if(showDialog) AlertDialog(onDismissRequest={showDialog=false},containerColor=surface,title={Text("Create project",color=foreground)},text={OutlinedTextField(value=name,onValueChange={name=it},label={Text("Project name")},singleLine=true)},confirmButton={TextButton(onClick={if(name.isNotBlank() && !projects.any{it.equals(name.trim(),true)}) { projects.add(name.trim()); persist() };showDialog=false}){Text("CREATE",color=accent)}},dismissButton={TextButton(onClick={showDialog=false}){Text("CANCEL")}})
}

@Composable
private fun PcbScreen(padding:PaddingValues, accent:Color, surface:Color, foreground:Color, muted:Color) {
    var activeLayer by remember { mutableStateOf("Top copper") }
    var selectedTool by remember { mutableStateOf("Select") }
    var showParts by remember { mutableStateOf(false) }
    val layers = listOf("Top copper","Bottom copper","Silkscreen","Board outline")
    Column(Modifier.fillMaxSize().padding(padding).padding(horizontal=16.dp, vertical=18.dp)) {
        PageHeader("PCB DESIGN STUDIO", "Board workspace", accent, foreground)
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp), modifier=Modifier.fillMaxWidth()) {
            listOf("Select","Track","Via","Zone").forEach { tool ->
                FilterChip(selected=selectedTool==tool,onClick={selectedTool=tool},label={Text(tool,fontSize=11.sp)},leadingIcon=if(selectedTool==tool){{Icon(Icons.Default.Check,null,Modifier.size(14.dp))}} else null)
            }
        }
        Spacer(Modifier.height(12.dp))
        Card(colors=CardDefaults.cardColors(containerColor=Color(0xFF102C35)), shape=RoundedCornerShape(20.dp), modifier=Modifier.fillMaxWidth().weight(1f)) {
            Column(Modifier.fillMaxSize().padding(12.dp)) {
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Text("EV • PCB_001", color=Color.White, fontWeight=FontWeight.Bold, modifier=Modifier.weight(1f))
                    Text("2-LAYER", color=Color(0xFF83D7C0), fontSize=10.sp, fontWeight=FontWeight.Bold)
                }
                Spacer(Modifier.height(8.dp))
                Canvas(Modifier.fillMaxSize().weight(1f).background(Color(0xFF163C42), RoundedCornerShape(12.dp)).padding(8.dp)) {
                    val sx=size.width/10f
                    val sy=size.height/14f
                    for (x in 0..10) for (y in 0..14) drawCircle(Color(0xFF47736F), radius=1.4f, center=Offset(x*sx,y*sy))
                    val copper=Color(0xFFE0B45D)
                    drawRoundRect(copper.copy(alpha=.7f), topLeft=Offset(sx*2,sy*3), size=androidx.compose.ui.geometry.Size(sx*6,sy*8), cornerRadius=androidx.compose.ui.geometry.CornerRadius(12f), style=Stroke(width=3f))
                    drawLine(copper, Offset(sx*2,sy*5), Offset(sx*5,sy*5), strokeWidth=5f, cap=StrokeCap.Round)
                    drawLine(copper, Offset(sx*5,sy*5), Offset(sx*5,sy*8), strokeWidth=5f, cap=StrokeCap.Round)
                    drawLine(copper, Offset(sx*5,sy*8), Offset(sx*8,sy*8), strokeWidth=5f, cap=StrokeCap.Round)
                    drawCircle(Color(0xFFB9C7C6), radius=sy*.8f, center=Offset(sx*5,sy*5), style=Stroke(width=4f))
                    drawCircle(Color(0xFFB9C7C6), radius=sy*.8f, center=Offset(sx*5,sy*8), style=Stroke(width=4f))
                    drawRoundRect(Color(0xFF263746), topLeft=Offset(sx*3.5f,sy*6), size=androidx.compose.ui.geometry.Size(sx*3,sy*2), cornerRadius=androidx.compose.ui.geometry.CornerRadius(5f))
                    drawRect(Color(0xFF7BD3BD), topLeft=Offset(sx*4f,sy*6.5f), size=androidx.compose.ui.geometry.Size(sx*2,sy))
                }
                Spacer(Modifier.height(8.dp))
                Text("Preview only • route editing and electrical checks are not implemented yet", color=Color(0xFFB6D1CE), fontSize=10.sp)
            }
        }
        Spacer(Modifier.height(12.dp))
        Text("LAYERS", color=muted, fontSize=10.sp, fontWeight=FontWeight.Bold, letterSpacing=1.4.sp)
        Row(horizontalArrangement=Arrangement.spacedBy(6.dp), modifier=Modifier.fillMaxWidth()) {
            layers.forEach { layer ->
                FilterChip(selected=activeLayer==layer,onClick={activeLayer=layer},label={Text(layer.replace(" copper",""),fontSize=9.sp)})
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick={showParts=true}, modifier=Modifier.weight(1f)) { Icon(Icons.Default.Add,null); Text(" Add part",fontSize=11.sp) }
            Button(onClick={}, modifier=Modifier.weight(1f), colors=ButtonDefaults.buttonColors(containerColor=accent)) { Icon(Icons.Default.Save,null); Text(" Save draft",fontSize=11.sp) }
        }
    }
    if(showParts) AlertDialog(onDismissRequest={showParts=false}, title={Text("Add component")}, text={Text("Component placement is part of the upcoming PCB editor milestone. The current board is a visual workspace preview.")}, confirmButton={TextButton(onClick={showParts=false}){Text("OK")}})
}


private data class LibraryComponent(val name:String, val category:String, val details:String, val voltage:String)

@Composable
private fun ComponentLibraryScreen(padding:PaddingValues, accent:Color, surface:Color, foreground:Color, muted:Color) {
    val components = remember {
        listOf(
            LibraryComponent("Arduino Uno R3","Microcontrollers","ATmega328P • 14 digital I/O • 6 analog inputs","5V logic"),
            LibraryComponent("Arduino Nano","Microcontrollers","ATmega328P • compact development board","5V logic"),
            LibraryComponent("ESP32 DevKit V1","Microcontrollers","Wi-Fi + Bluetooth • dual-core MCU","3.3V GPIO"),
            LibraryComponent("ESP8266 NodeMCU","Microcontrollers","Wi-Fi development board","3.3V GPIO"),
            LibraryComponent("Raspberry Pi Pico","Microcontrollers","RP2040 dual-core MCU • 26 GPIO","3.3V GPIO"),
            LibraryComponent("STM32 Blue Pill","Microcontrollers","STM32F103C8 • ARM Cortex-M3","3.3V GPIO"),
            LibraryComponent("DHT11","Sensors","Temperature and humidity sensor","3–5V"),
            LibraryComponent("HC-SR04","Sensors","Ultrasonic distance sensor","5V"),
            LibraryComponent("MPU6050","Sensors","6-axis accelerometer + gyroscope","3.3V–5V module"),
            LibraryComponent("PIR HC-SR501","Sensors","Passive infrared motion sensor","5V"),
            LibraryComponent("LDR","Sensors","Light-dependent resistor","Passive"),
            LibraryComponent("OLED SSD1306","Displays","0.96-inch I2C display • 128×64","3.3V–5V module"),
            LibraryComponent("LCD 16×2 I2C","Displays","16-character × 2-line display","5V module"),
            LibraryComponent("WS2812B","LEDs","Addressable RGB LED","5V"),
            LibraryComponent("NE555","ICs","Timer IC • DIP-8","Check datasheet"),
            LibraryComponent("LM358","ICs","Dual operational amplifier","3–32V"),
            LibraryComponent("74HC595","ICs","8-bit serial-in parallel-out shift register","2–6V"),
            LibraryComponent("L298N","Drivers","Dual H-bridge motor driver module","Module supply varies"),
            LibraryComponent("AMS1117-3.3","Power","3.3V linear regulator","Check thermal limits"),
            LibraryComponent("7805","Power","5V linear regulator • TO-220","Check thermal limits"),
            LibraryComponent("BC547","Transistors","NPN general-purpose transistor","Check datasheet"),
            LibraryComponent("IRLZ44N","Transistors","N-channel logic-level MOSFET","Check gate limits"),
            LibraryComponent("1N4007","Diodes","General-purpose rectifier diode","1000V reverse rating"),
            LibraryComponent("1N4148","Diodes","Small-signal switching diode","Check datasheet"),
            LibraryComponent("Resistor 1kΩ","Passives","Through-hole resistor • verify power rating","Passive"),
            LibraryComponent("Capacitor 100nF","Passives","Ceramic decoupling capacitor","Check voltage rating"),
            LibraryComponent("SG90 Servo","Motors & Actuators","Micro servo motor","Typically 4.8–6V"),
            LibraryComponent("HC-05","Modules","Bluetooth serial module","Module-dependent")
        )
    }
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("All") }
    var selected by remember { mutableStateOf<LibraryComponent?>(null) }
    val categories = listOf("All","Microcontrollers","Sensors","Displays","ICs","Drivers","Power","Transistors","Diodes","Passives","LEDs","Motors & Actuators","Modules")
    val filtered = components.filter { (category=="All" || it.category==category) && (query.isBlank() || it.name.contains(query,true) || it.details.contains(query,true) || it.category.contains(query,true)) }
    Column(Modifier.fillMaxSize().padding(padding).padding(horizontal=16.dp, vertical=12.dp)) {
        PageHeader("PARTS DATABASE","Component library",accent,foreground)
        Spacer(Modifier.height(5.dp))
        Text("${components.size} reference components • Search by name or category",color=muted,fontSize=11.sp)
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(value=query,onValueChange={query=it},modifier=Modifier.fillMaxWidth(),singleLine=true,placeholder={Text("Search ESP32, sensor, resistor…")},leadingIcon={Icon(Icons.Default.Search,null)},trailingIcon={if(query.isNotEmpty()) IconButton(onClick={query=""}){Icon(Icons.Default.Close,"Clear")} else null},shape=RoundedCornerShape(14.dp))
        Spacer(Modifier.height(8.dp))
        androidx.compose.foundation.lazy.LazyRow(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
            items(categories) { item ->
                val count = if (item == "All") components.size else components.count { it.category == item }
                FilterChip(selected=category==item,onClick={category=item},label={Text("$item · $count",fontSize=10.sp)})
            }
        }
        Spacer(Modifier.height(8.dp))
        Text("${filtered.size} results",color=muted,fontSize=10.sp,fontWeight=FontWeight.SemiBold)
        LazyColumn(verticalArrangement=Arrangement.spacedBy(8.dp),contentPadding=PaddingValues(bottom=18.dp)) {
            items(filtered) { part ->
                Card(onClick={selected=part},colors=CardDefaults.cardColors(containerColor=surface),shape=RoundedCornerShape(14.dp),modifier=Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth().padding(12.dp),verticalAlignment=Alignment.CenterVertically) {
                        Box(Modifier.size(38.dp).background(accent.copy(alpha=.12f),RoundedCornerShape(11.dp)),contentAlignment=Alignment.Center) {
                            Icon(when(part.category){"Microcontrollers"->Icons.Default.Memory;"Sensors"->Icons.Default.Sensors;"Displays"->Icons.Default.SmartDisplay;"Power"->Icons.Default.Bolt;"Motors & Actuators"->Icons.Default.Settings;"Diodes","LEDs"->Icons.Default.Lightbulb;else->Icons.Default.DeveloperBoard},null,tint=accent)
                        }
                        Column(Modifier.weight(1f).padding(start=11.dp)) {
                            Text(part.name,color=foreground,fontSize=13.sp,fontWeight=FontWeight.Bold)
                            Text(part.details,color=muted,fontSize=10.sp)
                            Text(part.category,color=accent,fontSize=9.sp,fontWeight=FontWeight.SemiBold)
                        }
                        Icon(Icons.Default.ChevronRight,null,tint=muted)
                    }
                }
            }
            if(filtered.isEmpty()) item { Text("No matching component found.",color=muted,modifier=Modifier.padding(20.dp)) }
        }
    }
    selected?.let { part ->
        AlertDialog(onDismissRequest={selected=null},containerColor=surface,title={Text(part.name,color=foreground,fontWeight=FontWeight.Bold)},text={
            Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
                Text(part.category,color=accent,fontWeight=FontWeight.SemiBold)
                Text(part.details,color=foreground)
                Text("Supply / logic: ${part.voltage}",color=foreground)
                Text("Always verify the exact variant and pinout using its manufacturer datasheet before wiring.",color=muted,fontSize=11.sp)
            }
        },confirmButton={TextButton(onClick={selected=null}){Text("CLOSE",color=accent)}})
    }
}

@Composable
private fun InfoScreen(padding:PaddingValues, title:String, description:String, icon:androidx.compose.ui.graphics.vector.ImageVector, accent:Color, surface:Color, foreground:Color, muted:Color) {
    Column(Modifier.fillMaxSize().padding(padding).padding(24.dp), verticalArrangement=Arrangement.Center, horizontalAlignment=Alignment.CenterHorizontally) {
        Box(Modifier.size(76.dp).background(accent.copy(alpha=.12f),CircleShape),contentAlignment=Alignment.Center) { Icon(icon,null,tint=accent,modifier=Modifier.size(38.dp)) }
        Spacer(Modifier.height(18.dp))
        Text(title,color=foreground,fontSize=24.sp,fontWeight=FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        Text(description,color=muted,fontSize=14.sp)
        Spacer(Modifier.height(18.dp))
        Text("Planned module • not active in this build",color=accent,fontSize=12.sp,fontWeight=FontWeight.SemiBold)
    }
}
