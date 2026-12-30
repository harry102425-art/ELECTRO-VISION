package com.electrovision.app

import android.content.Context
import android.content.Intent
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
                HomeStat("COMPONENTS", componentCatalog.size.toString(), Icons.Default.Memory, accent, surface, foreground, muted, Modifier.weight(1f))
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
    var showCreate by remember { mutableStateOf(false) }
    var createName by remember { mutableStateOf("") }
    var query by remember { mutableStateOf("") }
    var menuFor by remember { mutableStateOf<String?>(null) }
    var renameTarget by remember { mutableStateOf<String?>(null) }
    var renameName by remember { mutableStateOf("") }
    var deleteTarget by remember { mutableStateOf<String?>(null) }
    fun persist() { prefs.edit().putStringSet("projects", projects.toSet()).apply() }
    val filtered = projects.filter { it.contains(query, true) }.sortedBy { it.lowercase() }
    Column(Modifier.fillMaxSize().padding(padding).padding(horizontal=17.dp, vertical=14.dp)) {
        PageHeader("WORKSPACE", "My projects", accent, foreground)
        Spacer(Modifier.height(5.dp))
        Text("Create, organise and share your electronics builds.", color=muted, fontSize=12.sp)
        Spacer(Modifier.height(13.dp))
        Card(colors=CardDefaults.cardColors(containerColor=accent),shape=RoundedCornerShape(20.dp),modifier=Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth().padding(17.dp),verticalAlignment=Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement=Arrangement.spacedBy(4.dp)) {
                    Text("YOUR BUILD WORKSPACE",color=Color.White.copy(alpha=.82f),fontSize=9.sp,fontWeight=FontWeight.Bold,letterSpacing=1.2.sp)
                    Text("\${projects.size} saved projects",color=Color.White,fontSize=22.sp,fontWeight=FontWeight.ExtraBold)
                    Text("Ideas organised. Ready to build.",color=Color.White.copy(alpha=.86f),fontSize=11.sp)
                }
                Box(Modifier.size(48.dp).background(Color.White.copy(alpha=.16f),CircleShape),contentAlignment=Alignment.Center) {
                    Icon(Icons.Default.FolderSpecial,null,tint=Color.White,modifier=Modifier.size(27.dp))
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Button(onClick={createName="";showCreate=true}, modifier=Modifier.fillMaxWidth().height(50.dp), colors=ButtonDefaults.buttonColors(containerColor=accent),shape=RoundedCornerShape(14.dp)) {
            Icon(Icons.Default.Add,null); Spacer(Modifier.width(8.dp)); Text("CREATE NEW PROJECT",fontWeight=FontWeight.Bold)
        }
        if(projects.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(value=query,onValueChange={query=it},modifier=Modifier.fillMaxWidth(),singleLine=true,placeholder={Text("Search projects…")},leadingIcon={Icon(Icons.Default.Search,null)},trailingIcon={if(query.isNotEmpty()) IconButton(onClick={query=""}){Icon(Icons.Default.Close,"Clear search")} else null},shape=RoundedCornerShape(14.dp))
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                Text("YOUR PROJECTS",color=muted,fontSize=10.sp,fontWeight=FontWeight.Bold,letterSpacing=1.2.sp)
                Spacer(Modifier.weight(1f))
                Text("\${filtered.size} shown",color=muted,fontSize=10.sp)
            }
        }
        Spacer(Modifier.height(8.dp))
        if(filtered.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(),contentAlignment=Alignment.Center) {
                Column(horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.size(68.dp).background(accent.copy(alpha=.10f),CircleShape),contentAlignment=Alignment.Center) {
                        Icon(if(projects.isEmpty()) Icons.Default.FolderOpen else Icons.Default.SearchOff,null,tint=accent,modifier=Modifier.size(34.dp))
                    }
                    Text(if(projects.isEmpty()) "Start your first build" else "No matching projects",color=foreground,fontWeight=FontWeight.Bold,fontSize=16.sp)
                    Text(if(projects.isEmpty()) "Create a project to keep it in your workspace." else "Try a different project name.",color=muted,fontSize=11.sp)
                }
            }
        } else {
            LazyColumn(modifier=Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(9.dp),contentPadding=PaddingValues(bottom=18.dp)) {
                items(filtered, key={it}) { project ->
                    Card(colors=CardDefaults.cardColors(containerColor=surface),shape=RoundedCornerShape(16.dp),modifier=Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth().padding(start=13.dp,top=12.dp,bottom=12.dp,end=5.dp),verticalAlignment=Alignment.CenterVertically) {
                            Box(Modifier.size(42.dp).background(accent.copy(alpha=.12f),RoundedCornerShape(12.dp)),contentAlignment=Alignment.Center){Icon(Icons.Default.Memory,null,tint=accent)}
                            Column(Modifier.weight(1f).padding(horizontal=11.dp),verticalArrangement=Arrangement.spacedBy(3.dp)) {
                                Text(project,color=foreground,fontSize=13.sp,fontWeight=FontWeight.Bold)
                                Text("ELECTRO VISION project",color=muted,fontSize=10.sp)
                            }
                            Box {
                                IconButton(onClick={menuFor=project}) { Icon(Icons.Default.MoreVert,"Project options",tint=muted) }
                                DropdownMenu(expanded=menuFor==project,onDismissRequest={menuFor=null}) {
                                    DropdownMenuItem(text={Text("Rename")},leadingIcon={Icon(Icons.Default.Edit,null)},onClick={renameName=project;renameTarget=project;menuFor=null})
                                    DropdownMenuItem(text={Text("Share summary")},leadingIcon={Icon(Icons.Default.Share,null)},onClick={
                                        menuFor=null
                                        val send=Intent(Intent.ACTION_SEND).apply { type="text/plain"; putExtra(Intent.EXTRA_SUBJECT,"ELECTRO VISION • $project"); putExtra(Intent.EXTRA_TEXT,"Project: $project\nCreated in ELECTRO VISION\nUse the app's Projects workspace to organise your electronics build.") }
                                        context.startActivity(Intent.createChooser(send,"Share project"))
                                    })
                                    DropdownMenuItem(text={Text("Delete",color=Color(0xFFCF4545))},leadingIcon={Icon(Icons.Default.DeleteOutline,null,tint=Color(0xFFCF4545))},onClick={deleteTarget=project;menuFor=null})
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    if(showCreate) AlertDialog(onDismissRequest={showCreate=false},containerColor=surface,title={Text("Create project",color=foreground,fontWeight=FontWeight.Bold)},text={
        OutlinedTextField(value=createName,onValueChange={createName=it},label={Text("Project name")},singleLine=true,shape=RoundedCornerShape(12.dp))
    },confirmButton={TextButton(onClick={
        val clean=createName.trim()
        if(clean.isNotEmpty() && !projects.any{it.equals(clean,true)}) { projects.add(clean);persist();showCreate=false }
    },enabled=createName.isNotBlank() && !projects.any{it.equals(createName.trim(),true)}){Text("CREATE",color=accent)}},dismissButton={TextButton(onClick={showCreate=false}){Text("CANCEL")}})
    renameTarget?.let { old ->
        AlertDialog(onDismissRequest={renameTarget=null},containerColor=surface,title={Text("Rename project",color=foreground,fontWeight=FontWeight.Bold)},text={
            OutlinedTextField(value=renameName,onValueChange={renameName=it},label={Text("New project name")},singleLine=true,shape=RoundedCornerShape(12.dp))
        },confirmButton={TextButton(onClick={
            val clean=renameName.trim()
            if(clean.isNotEmpty() && !projects.any{it!=old && it.equals(clean,true)}) {
                val index=projects.indexOf(old)
                if(index>=0) projects[index]=clean
                persist()
                renameTarget=null
            }
        },enabled=renameName.isNotBlank() && !projects.any{it!=old && it.equals(renameName.trim(),true)}){Text("SAVE",color=accent)}},dismissButton={TextButton(onClick={renameTarget=null}){Text("CANCEL")}})
    }
    deleteTarget?.let { target ->
        AlertDialog(onDismissRequest={deleteTarget=null},containerColor=surface,title={Text("Delete project?",color=foreground,fontWeight=FontWeight.Bold)},text={Text("“$target” will be removed from this project list. This cannot be undone.",color=muted)},confirmButton={TextButton(onClick={projects.remove(target);persist();deleteTarget=null}){Text("DELETE",color=Color(0xFFCF4545))}},dismissButton={TextButton(onClick={deleteTarget=null}){Text("KEEP")}})
    }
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


private data class LibraryComponent(
    val name:String, val category:String, val details:String, val voltage:String,
    val packageType:String, val pins:String, val useCase:String, val caution:String, val maker:String
)

private val componentCatalog = listOf(
    LibraryComponent("Arduino Uno R3","Microcontrollers","ATmega328P • 16 MHz • 32 KB flash","5V logic","DIP-28 / SMD","14 digital (6 PWM), 6 analog","Learning, control and prototyping","GPIO current is limited; use drivers for motors and relays.","Arduino"),
    LibraryComponent("Arduino Nano","Microcontrollers","ATmega328P • compact board","5V logic","Nano module","14 digital (6 PWM), 8 analog","Compact embedded projects","Check Nano clone USB/bootloader variant.","Arduino"),
    LibraryComponent("Arduino Mega 2560","Microcontrollers","ATmega2560 • 16 MHz • large I/O count","5V logic","Mega board","54 digital (15 PWM), 16 analog","Robotics and multi-sensor systems","Check board dimensions and current budget.","Arduino"),
    LibraryComponent("ESP32 DevKit V1","Microcontrollers","Wi-Fi + Bluetooth • dual-core MCU","3.3V GPIO","38-pin DevKit (variant-dependent)","GPIO varies by module; ADC and touch pins","IoT, wireless control and sensors","Never apply 5V to GPIO; pin mapping varies by board.","Espressif / board vendor"),
    LibraryComponent("ESP32-C3 SuperMini","Microcontrollers","RISC-V • Wi-Fi + BLE 5","3.3V GPIO","Compact module","GPIO count varies by revision","Small IoT devices","Confirm USB and pinout revision before wiring.","Espressif / board vendor"),
    LibraryComponent("ESP8266 NodeMCU","Microcontrollers","Wi-Fi development board","3.3V GPIO","NodeMCU board","Usable GPIO depends on boot pins","Wi-Fi sensors and automation","GPIO is not 5V tolerant; boot-strapping pins matter.","Espressif / board vendor"),
    LibraryComponent("Raspberry Pi Pico","Microcontrollers","RP2040 dual-core MCU • 264 KB SRAM","3.3V GPIO","40-pin board","26 multifunction GPIO","USB, control and sensor projects","GPIO is not 5V tolerant; board has no built-in Wi-Fi.","Raspberry Pi"),
    LibraryComponent("Raspberry Pi Pico W","Microcontrollers","RP2040 with wireless connectivity","3.3V GPIO","40-pin board","26 multifunction GPIO","Wireless embedded projects","Check wireless library and pin requirements.","Raspberry Pi"),
    LibraryComponent("STM32 Blue Pill","Microcontrollers","STM32F103C8 • ARM Cortex-M3","3.3V GPIO","48-pin board","GPIO mapping varies by board","Real-time control and learning ARM","Clone boards and bootloader details vary; verify markings.","STMicroelectronics"),
    LibraryComponent("ATtiny85","Microcontrollers","8-bit AVR microcontroller","2.7–5.5V (variant-dependent)","DIP-8 / SOIC-8","5 usable I/O (reset pin configurable)","Tiny low-power controllers","Check clock, fuse and programming setup.","Microchip"),
    LibraryComponent("DHT11","Sensors","Digital temperature and humidity sensor","3–5V (module-dependent)","4-pin sensor / module","VCC, DATA, NC, GND","Basic room monitoring","Slow response and limited accuracy; check pull-up requirement.","Various"),
    LibraryComponent("DHT22 / AM2302","Sensors","Digital temperature and humidity sensor","3.3–5V (variant-dependent)","4-pin sensor / module","VCC, DATA, NC, GND","Weather and environment monitoring","Observe timing and pull-up requirements.","Various"),
    LibraryComponent("BME280","Sensors","Temperature, humidity and pressure","1.8–3.6V sensor (module varies)","LGA / breakout","I²C or SPI","Weather station and altitude estimates","Bare sensor is not 5V tolerant; breakout specs differ.","Bosch"),
    LibraryComponent("BMP280","Sensors","Barometric pressure and temperature","1.8–3.6V sensor (module varies)","LGA / breakout","I²C or SPI","Pressure and altitude projects","Humidity is not measured; check breakout level shifting.","Bosch"),
    LibraryComponent("MPU6050","Sensors","3-axis accelerometer + 3-axis gyroscope","3.3V sensor (module varies)","QFN / breakout","I²C: SDA, SCL","Motion, tilt and balancing","Module regulator/level shifting varies; calibrate sensor.","TDK InvenSense"),
    LibraryComponent("HC-SR04","Sensors","Ultrasonic distance module","5V","4-pin module","VCC, TRIG, ECHO, GND","Distance measurement","Echo output is typically 5V; level-shift for 3.3V GPIO.","Various"),
    LibraryComponent("PIR HC-SR501","Sensors","Passive infrared motion detector","5V module supply (commonly)","3-pin module","VCC, OUT, GND","Motion-triggered lighting","Warm-up and sensitivity/time settings affect output.","Various"),
    LibraryComponent("LDR GL5528","Sensors","Light-dependent resistor","Passive","Radial 5 mm","2 terminals","Light sensing with voltage divider","Resistance varies widely; calibrate for ambient light.","Various"),
    LibraryComponent("DS18B20","Sensors","1-Wire digital temperature sensor","3–5.5V","TO-92 / waterproof probe","DQ, VDD, GND","Temperature probes","Use correct pull-up; waterproof probe wiring colours vary.","Analog Devices / Maxim"),
    LibraryComponent("MQ-2 Gas Sensor","Sensors","Combustible gas / smoke sensor module","5V heater supply","Sensor + module","VCC, AO, DO, GND","Gas trend experiments","Needs warm-up and calibration; not a certified safety alarm.","Various"),
    LibraryComponent("OLED SSD1306 0.96","Displays","128×64 monochrome OLED","3.3–5V module (check)","4-pin I²C module","VCC, GND, SDA, SCL","Compact status display","Address and supply compatibility vary by breakout.","Various"),
    LibraryComponent("LCD 16×2 I²C","Displays","16 columns × 2 rows character LCD","5V module (common)","I²C backpack","VCC, GND, SDA, SCL","Text output and menus","I²C backpack may pull lines to 5V; level-shift if needed.","Various"),
    LibraryComponent("TFT ILI9341","Displays","2.4-inch 240×320 colour display controller","3.3V logic","SPI display module","SPI + control pins","Graphics and touch interfaces","Many modules need 3.3V logic; confirm touch controller separately.","Various"),
    LibraryComponent("TM1637 4-digit","Displays","4-digit 7-segment display driver","3.3–5V module (check)","4-pin module","VCC, GND, DIO, CLK","Clocks and numeric readouts","Check module supply and brightness limits.","Titan Micro / various"),
    LibraryComponent("NE555","ICs","Timer / oscillator IC","4.5–16V (classic bipolar)","DIP-8 / SOIC-8","8 pins","Astable, monostable and pulse circuits","CMOS 555 variants have different limits and pin behaviour.","Texas Instruments / various"),
    LibraryComponent("LM358","ICs","Dual operational amplifier","3–32V single supply (variant-specific)","DIP-8 / SOIC-8","2 op-amps, 8 pins","Amplifiers and signal conditioning","Input/output are not rail-to-rail on classic LM358.","Texas Instruments / various"),
    LibraryComponent("LM393","ICs","Dual voltage comparator","2–36V (variant-specific)","DIP-8 / SOIC-8","2 comparators","Threshold and sensor circuits","Open-collector outputs require pull-up resistors.","Texas Instruments / various"),
    LibraryComponent("74HC595","ICs","8-bit serial-in parallel-out shift register","2–6V","DIP-16 / SOIC-16","SER, SRCLK, RCLK, QA–QH","Expand digital outputs","Output current is limited; use transistor drivers for loads.","Nexperia / TI"),
    LibraryComponent("CD4017","ICs","Decade counter / divider","3–18V (family-dependent)","DIP-16 / SOIC-16","Clock, reset, 10 outputs","LED chasers and counters","Check exact CD4017 family voltage limits.","Texas Instruments / various"),
    LibraryComponent("L293D","Drivers","Dual H-bridge motor driver IC","Logic 5V; motor supply varies","DIP-16","2 motor channels","Small DC motors and robotics","Voltage drop and thermal limits reduce usable motor power.","STMicroelectronics"),
    LibraryComponent("L298N Module","Drivers","Dual H-bridge motor driver module","Module-dependent","Heatsink module","IN1–IN4, ENA/ENB, motor outputs","DC motor direction control","High voltage drop and heat; verify board regulator jumper.","STMicroelectronics / module vendor"),
    LibraryComponent("TB6612FNG","Drivers","Dual MOSFET H-bridge driver","2.7–5.5V logic; motor supply per datasheet","SSOP / breakout","AIN/BIN, PWMA/B, STBY","Efficient small motor control","Check peak/stall current and thermal limits.","Toshiba"),
    LibraryComponent("A4988","Drivers","Bipolar stepper motor driver","Logic 3–5.5V; motor supply 8–35V","Stepper driver module","STEP, DIR, ENABLE, VMOT","3D printer and CNC stepper control","Set current limit; heatsinking and VMOT capacitor matter.","Allegro"),
    LibraryComponent("AMS1117-3.3","Power","3.3V linear regulator","Input/output and thermal limits are variant-specific","SOT-223 / module","IN, GND, OUT","Low-cost 3.3V rail","Thermal dissipation can be high; check dropout and genuine part.","Various"),
    LibraryComponent("7805","Power","5V linear regulator","Input typically above 7V; check exact part","TO-220","IN, GND, OUT","Regulated 5V supply","Use heatsink when power dissipation requires it.","Various"),
    LibraryComponent("LM2596 Buck Module","Power","Adjustable step-down DC-DC converter","Input/output range depends on module","Module","IN+, IN−, OUT+, OUT−","Efficient DC power conversion","Set and measure output before connecting electronics.","Texas Instruments / module vendor"),
    LibraryComponent("TP4056 Charger Module","Power","Single-cell Li-ion charging controller board","5V input; 1-cell Li-ion","Module with/without protection","IN+/−, B+/−, OUT+/− (variant)","Charging one Li-ion cell","Not for multi-cell packs; protection version differs; battery safety critical.","Various"),
    LibraryComponent("BC547","Transistors","NPN general-purpose BJT","Check exact datasheet","TO-92","E, B, C (orientation varies)","Small signal switching/amplification","Pin order differs among manufacturers; verify datasheet.","Various"),
    LibraryComponent("2N2222","Transistors","NPN switching transistor","Check exact datasheet","TO-92 / metal can","E, B, C (variant-dependent)","Relay and small load driver","Use base resistor; check package pinout and current limits.","Various"),
    LibraryComponent("IRLZ44N","Transistors","N-channel logic-level power MOSFET","VDS 55V (check manufacturer)","TO-220","G, D, S (front view datasheet)","Low-side switching","Logic-level does not mean every gate voltage/current is suitable; heatsink as needed.","Infineon / various"),
    LibraryComponent("2N7000","Transistors","N-channel small-signal MOSFET","Check exact datasheet","TO-92","G, D, S (verify maker)","Low-current logic switching","Not a high-current motor MOSFET.","Various"),
    LibraryComponent("1N4007","Diodes","General-purpose rectifier diode","1000V repetitive reverse rating (family)","DO-41","Anode, cathode (band)","Rectification and flyback (slow switching)","Observe polarity and surge/current limits.","Various"),
    LibraryComponent("1N4148","Diodes","Fast small-signal switching diode","Check exact datasheet","DO-35 / SMD","Anode, cathode (band)","Signal and logic protection","Not intended for high-current power rectification.","Various"),
    LibraryComponent("SS14 Schottky","Diodes","Schottky rectifier diode","40V reverse rating (family)","SMA","Anode, cathode (band)","Low-voltage power paths","Check forward current and thermal limits.","Various"),
    LibraryComponent("LED 5mm Red","LEDs","Indicator LED • forward voltage/current vary","Typically ~1.8–2.2V","5 mm through-hole","Anode (+), cathode (−)","Status indicators","Always use a current-limiting resistor or suitable driver.","Various"),
    LibraryComponent("WS2812B","LEDs","Addressable RGB LED","5V supply; data logic variant-dependent","5050 SMD / strip","5V, GND, DIN, DOUT","Pixel lighting","Use common ground; level shifter and bulk capacitor may be needed.","Worldsemi"),
    LibraryComponent("Resistor 220Ω","Passives","Through-hole fixed resistor","Passive","Axial","2 terminals","LED current limiting","Choose resistance and power rating from circuit calculation.","Various"),
    LibraryComponent("Resistor 1kΩ","Passives","Through-hole fixed resistor","Passive","Axial","2 terminals","Pull-up, bias and signal limiting","Confirm tolerance and power rating.","Various"),
    LibraryComponent("Resistor 10kΩ","Passives","Through-hole fixed resistor","Passive","Axial","2 terminals","Pull-up/down and dividers","Check divider loading and tolerance.","Various"),
    LibraryComponent("Capacitor 100nF","Passives","Ceramic bypass / decoupling capacitor","Voltage rating varies","Radial / SMD","Non-polarized","IC supply decoupling","Place close to IC supply pins; verify dielectric and voltage rating.","Various"),
    LibraryComponent("Electrolytic 100µF","Passives","Polarized bulk capacitor","Voltage rating varies","Radial can","Positive and negative","Supply smoothing and bulk storage","Observe polarity; voltage rating and ripple current matter.","Various"),
    LibraryComponent("Potentiometer 10kΩ","Passives","Three-terminal adjustable resistor","Passive","Panel / PCB mount","End, wiper, end","Adjustable voltage divider","Wiper failure can open the circuit; wire safely.","Various"),
    LibraryComponent("SG90 Servo","Motors & Actuators","Micro positional servo","Typically 4.8–6V","Micro servo","V+, GND, signal","Robotics and mechanisms","Use a suitable supply; don't power servo from MCU GPIO.","TowerPro / compatible"),
    LibraryComponent("28BYJ-48 + ULN2003","Motors & Actuators","5-wire geared stepper + driver board","Motor commonly 5V; board varies","Stepper + driver","IN1–IN4, VCC, GND","Small positioning projects","Verify motor voltage and driver board variant.","Various"),
    LibraryComponent("HC-05 Bluetooth","Modules","Bluetooth Classic serial module","Module supply often 5V; UART logic 3.3V","Breakout module","VCC, GND, TXD, RXD, KEY, STATE","Wireless serial link","RX logic is often 3.3V; use divider/level shifting from 5V TX.","Various"),
    LibraryComponent("Relay Module 5V","Modules","Electromechanical relay board","5V coil module (variant-dependent)","1-channel module","VCC, GND, IN, COM, NO, NC","Switching isolated loads","Mains voltage is hazardous; use rated enclosure and qualified practices.","Various"),
    LibraryComponent("MicroSD SPI Module","Modules","SPI microSD card interface","3.3V card; module varies","Breakout","CS, SCK, MOSI, MISO, VCC, GND","Data logging","Confirm onboard level shifter/regulator and card voltage.","Various")
)

@Composable
private fun ComponentLibraryScreen(padding:PaddingValues, accent:Color, surface:Color, foreground:Color, muted:Color) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember { context.getSharedPreferences("ev_preferences", Context.MODE_PRIVATE) }
    var favoritesOnly by remember { mutableStateOf(false) }
    var favorites by remember { mutableStateOf(prefs.getStringSet("component_favorites", emptySet())?.toSet() ?: emptySet()) }
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("All") }
    var selected by remember { mutableStateOf<LibraryComponent?>(null) }
    val categories = listOf("All") + componentCatalog.map { it.category }.distinct()
    val filtered = componentCatalog.filter {
        (category=="All" || it.category==category) &&
        (!favoritesOnly || favorites.contains(it.name)) &&
        (query.isBlank() || listOf(it.name,it.details,it.category,it.voltage,it.packageType,it.pins,it.useCase,it.maker).any { field -> field.contains(query,true) })
    }
    Column(Modifier.fillMaxSize().padding(padding).padding(horizontal=16.dp, vertical=12.dp)) {
        PageHeader("PARTS DATABASE", "Component library", accent, foreground)
        Spacer(Modifier.height(5.dp))
        Text("${componentCatalog.size} component records • specs, package, pins and safe-use notes",color=muted,fontSize=11.sp)
        Spacer(Modifier.height(9.dp))
        OutlinedTextField(value=query,onValueChange={query=it},modifier=Modifier.fillMaxWidth(),singleLine=true,placeholder={Text("Search ESP32, 3.3V, I2C, package…")},leadingIcon={Icon(Icons.Default.Search,null)},trailingIcon={if(query.isNotEmpty()) IconButton(onClick={query=""}){Icon(Icons.Default.Close,"Clear")} else null},shape=RoundedCornerShape(14.dp))
        Spacer(Modifier.height(7.dp))
        Row(verticalAlignment=Alignment.CenterVertically, horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            FilterChip(selected=favoritesOnly,onClick={favoritesOnly=!favoritesOnly},label={Text("★ Saved parts")})
            Text("${filtered.size} of ${componentCatalog.size} results",color=muted,fontSize=10.sp)
        }
        Spacer(Modifier.height(5.dp))
        androidx.compose.foundation.lazy.LazyRow(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
            items(categories) { item ->
                val count = if (item=="All") componentCatalog.size else componentCatalog.count { it.category==item }
                FilterChip(selected=category==item,onClick={category=item},label={Text("$item · $count",fontSize=10.sp)})
            }
        }
        Spacer(Modifier.height(8.dp))
        LazyColumn(verticalArrangement=Arrangement.spacedBy(8.dp),contentPadding=PaddingValues(bottom=18.dp)) {
            items(filtered, key={it.name}) { part ->
                Card(onClick={selected=part},colors=CardDefaults.cardColors(containerColor=surface),shape=RoundedCornerShape(14.dp),modifier=Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth().padding(12.dp),verticalAlignment=Alignment.CenterVertically) {
                        Box(Modifier.size(38.dp).background(accent.copy(alpha=.12f),RoundedCornerShape(11.dp)),contentAlignment=Alignment.Center) {
                            Icon(when(part.category){"Microcontrollers"->Icons.Default.Memory;"Sensors"->Icons.Default.Sensors;"Displays"->Icons.Default.SmartDisplay;"Power"->Icons.Default.Bolt;"Motors & Actuators"->Icons.Default.Settings;"Diodes","LEDs"->Icons.Default.Lightbulb;else->Icons.Default.DeveloperBoard},null,tint=accent)
                        }
                        Column(Modifier.weight(1f).padding(start=11.dp)) {
                            Text(part.name,color=foreground,fontSize=13.sp,fontWeight=FontWeight.Bold)
                            Text(part.details,color=muted,fontSize=10.sp,maxLines=2)
                            Text("${part.category}  •  ${part.voltage}",color=accent,fontSize=9.sp,fontWeight=FontWeight.SemiBold)
                        }
                        Icon(if(favorites.contains(part.name)) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,null,tint=if(favorites.contains(part.name)) accent else muted)
                    }
                }
            }
            if(filtered.isEmpty()) item { Text("No matching component. Search clear karo ya category change karo.",color=muted,modifier=Modifier.padding(20.dp)) }
        }
    }
    selected?.let { part ->
        val saved = favorites.contains(part.name)
        AlertDialog(onDismissRequest={selected=null},containerColor=surface,title={Text(part.name,color=foreground,fontWeight=FontWeight.Bold)},text={
            Column(verticalArrangement=Arrangement.spacedBy(7.dp),modifier=Modifier.heightIn(max=390.dp)) {
                Text(part.category,color=accent,fontWeight=FontWeight.SemiBold)
                Text(part.details,color=foreground,fontSize=13.sp)
                HorizontalDivider()
                Text("SUPPLY / LOGIC",color=muted,fontSize=9.sp,fontWeight=FontWeight.Bold)
                Text(part.voltage,color=foreground,fontSize=12.sp)
                Text("PACKAGE",color=muted,fontSize=9.sp,fontWeight=FontWeight.Bold)
                Text(part.packageType,color=foreground,fontSize=12.sp)
                Text("PINS / INTERFACE",color=muted,fontSize=9.sp,fontWeight=FontWeight.Bold)
                Text(part.pins,color=foreground,fontSize=12.sp)
                Text("COMMON USE",color=muted,fontSize=9.sp,fontWeight=FontWeight.Bold)
                Text(part.useCase,color=foreground,fontSize=12.sp)
                Text("MAKER / FAMILY",color=muted,fontSize=9.sp,fontWeight=FontWeight.Bold)
                Text(part.maker,color=foreground,fontSize=12.sp)
                Surface(color=Color(0xFFFFF3D9),shape=RoundedCornerShape(9.dp)) {
                    Text("SAFETY NOTE: ${part.caution}",color=Color(0xFF79520A),fontSize=11.sp,modifier=Modifier.padding(9.dp))
                }
                Text("Reference data only. Confirm exact part marking, revision and manufacturer datasheet before wiring or powering.",color=muted,fontSize=10.sp)
            }
        },confirmButton={
            Row(horizontalArrangement=Arrangement.spacedBy(4.dp),verticalAlignment=Alignment.CenterVertically) {
                TextButton(onClick={
                    val details = "${part.name}\nCategory: ${part.category}\nDetails: ${part.details}\nSupply / logic: ${part.voltage}\nPackage: ${part.packageType}\nPins / interface: ${part.pins}\nUse: ${part.useCase}\nMaker / family: ${part.maker}\nSafety note: ${part.caution}"
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                    clipboard.setPrimaryClip(android.content.ClipData.newPlainText(part.name, details))
                }) { Icon(Icons.Default.ContentCopy,null); Text("COPY",color=accent) }
                TextButton(onClick={
                    val next=if(saved) favorites-part.name else favorites+part.name
                    favorites=next
                    prefs.edit().putStringSet("component_favorites",next).apply()
                }) { Text(if(saved) "REMOVE SAVED" else "SAVE",color=accent) }
            }
        },dismissButton={TextButton(onClick={selected=null}){Text("CLOSE")}})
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
