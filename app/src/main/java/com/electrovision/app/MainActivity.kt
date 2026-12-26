package com.electrovision.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Navy = Color(0xFF081426)
private val Panel = Color(0xFF12243A)
private val Cyan = Color(0xFF35D6E8)
private val Muted = Color(0xFF9CB0C6)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { ElectroVisionApp() }
    }
}

@Composable
private fun ElectroVisionApp() {
    var selected by remember { mutableStateOf("Home") }
    MaterialTheme(colorScheme = darkColorScheme(background=Navy, surface=Panel, primary=Cyan, onBackground=Color.White, onSurface=Color.White)) {
        Scaffold(containerColor=Navy, bottomBar={
            NavigationBar(containerColor=Color(0xFF0D1C2E)) {
                val tabs = listOf(Triple("Home", Icons.Default.Home, "Home"), Triple("Projects", Icons.Default.Memory, "Projects"), Triple("Components", Icons.Default.DeveloperBoard, "Parts"), Triple("AI Lab", Icons.Default.AutoAwesome, "AI Lab"))
                tabs.forEach { (label, icon, short) -> NavigationBarItem(selected=selected==label, onClick={selected=label}, icon={Icon(icon, contentDescription=label)}, label={Text(short,fontSize=10.sp)}, colors=NavigationBarItemDefaults.colors(selectedIconColor=Cyan,selectedTextColor=Cyan,indicatorColor=Color(0xFF18364A),unselectedIconColor=Muted,unselectedTextColor=Muted)) }
            }
        }) { padding ->
            when(selected) {
                "Home" -> HomeScreen(Modifier.padding(padding))
                "Projects" -> ProjectsScreen(Modifier.padding(padding))
                "Components" -> SimpleScreen("Component Library","Explore boards, sensors, wires and modules.",Icons.Default.DeveloperBoard,Modifier.padding(padding))
                else -> SimpleScreen("AI Lab","Your electronics AI assistant workspace is coming in a future phase.",Icons.Default.AutoAwesome,Modifier.padding(padding))
            }
        }
    }
}

@Composable
private fun HomeScreen(modifier: Modifier = Modifier) {
    LazyColumn(modifier=modifier.fillMaxSize().padding(horizontal=20.dp), contentPadding=PaddingValues(top=28.dp,bottom=24.dp), verticalArrangement=Arrangement.spacedBy(18.dp)) {
        item { Row(verticalAlignment=Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("ELECTRO VISION",color=Cyan,fontSize=12.sp,fontWeight=FontWeight.Bold,letterSpacing=2.sp)
                Text("Build something\nbrilliant.",color=Color.White,fontSize=30.sp,lineHeight=36.sp,fontWeight=FontWeight.Bold)
                Text("Your electronics project studio",color=Muted,fontSize=14.sp)
            }
            Surface(shape=RoundedCornerShape(18.dp),color=Panel) { Icon(Icons.Default.Bolt,null,tint=Cyan,modifier=Modifier.padding(16.dp).size(34.dp)) }
        } }
        item { Box(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(Color(0xFF123C55),Color(0xFF172A49))),RoundedCornerShape(24.dp)).padding(20.dp)) {
            Column(verticalArrangement=Arrangement.spacedBy(10.dp)) {
                Text("YOUR WORKSPACE",color=Cyan,fontSize=11.sp,fontWeight=FontWeight.Bold,letterSpacing=1.5.sp)
                Text("Turn ideas into\nreal-world projects.",color=Color.White,fontSize=23.sp,fontWeight=FontWeight.Bold)
                Text("Plan • Build • Code • Learn",color=Muted,fontSize=13.sp)
                Surface(color=Cyan,shape=RoundedCornerShape(12.dp)) { Text("GET STARTED",color=Navy,fontWeight=FontWeight.Bold,fontSize=12.sp,modifier=Modifier.padding(horizontal=16.dp,vertical=10.dp)) }
            }
        } }
        item { Text("QUICK ACCESS",color=Muted,fontSize=11.sp,fontWeight=FontWeight.Bold,letterSpacing=1.5.sp) }
        item { Column(verticalArrangement=Arrangement.spacedBy(12.dp)) {
            FeatureCard(Icons.Default.AddCircle,"New Project","Start a fresh electronics idea")
            FeatureCard(Icons.Default.Code,"Code Studio","Write and manage project code")
            FeatureCard(Icons.Default.AccountTree,"Circuit Designer","Plan component connections")
            FeatureCard(Icons.Default.ViewInAr,"3D Simulator","Explore interactive project simulation")
        } }
        item { Text("PHASE 1 • FOUNDATION",color=Cyan,fontSize=11.sp,fontWeight=FontWeight.Bold,letterSpacing=1.2.sp); Text("The app foundation is ready to grow. More tools will be added step by step.",color=Muted,fontSize=13.sp) }
    }
}

@Composable
private fun FeatureCard(icon: ImageVector,title:String,subtitle:String) {
    Row(Modifier.fillMaxWidth().background(Panel,RoundedCornerShape(18.dp)).clickable {}.padding(16.dp),verticalAlignment=Alignment.CenterVertically) {
        Surface(color=Color(0xFF1B3B50),shape=RoundedCornerShape(13.dp)) { Icon(icon,null,tint=Cyan,modifier=Modifier.padding(12.dp).size(23.dp)) }
        Column(Modifier.weight(1f).padding(start=14.dp)) { Text(title,color=Color.White,fontWeight=FontWeight.SemiBold,fontSize=15.sp); Text(subtitle,color=Muted,fontSize=12.sp) }
        Icon(Icons.Default.ChevronRight,null,tint=Muted)
    }
}


@Composable
private fun ProjectsScreen(modifier: Modifier = Modifier) {
    val projects = remember { mutableStateListOf<String>() }
    var showDialog by remember { mutableStateOf(false) }
    var projectName by remember { mutableStateOf("") }

    Column(modifier.fillMaxSize().padding(20.dp)) {
        Text("MY PROJECTS", color=Cyan, fontSize=12.sp, fontWeight=FontWeight.Bold, letterSpacing=1.5.sp)
        Text("Your workshop starts here.", color=Color.White, fontSize=25.sp, fontWeight=FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text("Create a project to organise its code, components and circuit plan.", color=Muted, fontSize=14.sp)
        Spacer(Modifier.height(20.dp))
        Button(onClick={ projectName = ""; showDialog = true }, colors=ButtonDefaults.buttonColors(containerColor=Cyan, contentColor=Navy), modifier=Modifier.fillMaxWidth()) {
            Icon(Icons.Default.Add, contentDescription=null)
            Spacer(Modifier.width(8.dp))
            Text("CREATE NEW PROJECT", fontWeight=FontWeight.Bold)
        }
        Spacer(Modifier.height(20.dp))
        if (projects.isEmpty()) {
            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment=Alignment.Center) {
                Column(horizontalAlignment=Alignment.CenterHorizontally) {
                    Icon(Icons.Default.FolderOpen, contentDescription=null, tint=Cyan, modifier=Modifier.size(54.dp))
                    Spacer(Modifier.height(12.dp))
                    Text("No projects yet", color=Color.White, fontSize=18.sp, fontWeight=FontWeight.SemiBold)
                    Text("Tap Create New Project to begin.", color=Muted, fontSize=13.sp)
                }
            }
        } else {
            LazyColumn(verticalArrangement=Arrangement.spacedBy(12.dp)) {
                items(projects.size) { index ->
                    Row(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(16.dp)).padding(16.dp), verticalAlignment=Alignment.CenterVertically) {
                        Icon(Icons.Default.Memory, contentDescription=null, tint=Cyan, modifier=Modifier.size(28.dp))
                        Column(Modifier.weight(1f).padding(start=14.dp)) {
                            Text(projects[index], color=Color.White, fontWeight=FontWeight.SemiBold, fontSize=15.sp)
                            Text("New electronics project", color=Muted, fontSize=12.sp)
                        }
                        IconButton(onClick={ projects.removeAt(index) }) {
                            Icon(Icons.Default.DeleteOutline, contentDescription="Delete project", tint=Muted)
                        }
                    }
                }
            }
        }
    }
    if (showDialog) {
        AlertDialog(
            onDismissRequest={ showDialog = false },
            title={ Text("Create project") },
            text={
                OutlinedTextField(
                    value=projectName,
                    onValueChange={ projectName = it },
                    label={ Text("Project name") },
                    singleLine=true
                )
            },
            confirmButton={
                TextButton(onClick={
                    val cleanName = projectName.trim()
                    if (cleanName.isNotEmpty()) projects.add(cleanName)
                    showDialog = false
                }) { Text("CREATE") }
            },
            dismissButton={ TextButton(onClick={ showDialog = false }) { Text("CANCEL") } }
        )
    }
}

@Composable
private fun SimpleScreen(title:String,description:String,icon:ImageVector,modifier:Modifier=Modifier) {
    Column(modifier.fillMaxSize().padding(24.dp),verticalArrangement=Arrangement.Center,horizontalAlignment=Alignment.CenterHorizontally) {
        Icon(icon,null,tint=Cyan,modifier=Modifier.size(56.dp)); Spacer(Modifier.height(18.dp)); Text(title,color=Color.White,fontSize=24.sp,fontWeight=FontWeight.Bold); Spacer(Modifier.height(8.dp)); Text(description,color=Muted,fontSize=14.sp); Spacer(Modifier.height(18.dp)); Text("Coming in the next development steps",color=Cyan,fontSize=12.sp)
    }
}
