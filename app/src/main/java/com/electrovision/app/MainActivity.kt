package com.electrovision.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class Palette(val name: String, val primary: Color, val accent: Color, val background: Color, val surface: Color)
private val palettes = listOf(
    Palette("Ocean blue", Color(0xFF0877C9), Color(0xFF39BCEB), Color(0xFFF4F8FC), Color.White),
    Palette("Violet", Color(0xFF6956C8), Color(0xFFAA91F2), Color(0xFFF7F5FC), Color.White),
    Palette("Emerald", Color(0xFF13866B), Color(0xFF58C6A4), Color(0xFFF2F9F6), Color.White),
    Palette("Graphite", Color(0xFF42546A), Color(0xFF83A8C9), Color(0xFFF3F6F9), Color.White)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { ElectroVisionApp() }
    }
}

@Composable
private fun ElectroVisionApp() {
    var selected by remember { mutableStateOf("Home") }
    var paletteIndex by remember { mutableIntStateOf(0) }
    var showPalette by remember { mutableStateOf(false) }
    val palette = palettes[paletteIndex]
    MaterialTheme(colorScheme = lightColorScheme(
        primary = palette.primary, secondary = palette.accent, background = palette.background,
        surface = palette.surface, onPrimary = Color.White, onBackground = Color(0xFF14263A),
        onSurface = Color(0xFF14263A), surfaceVariant = Color(0xFFEAF1F7)
    )) {
        Scaffold(
            containerColor = palette.background,
            bottomBar = {
                NavigationBar(containerColor = Color.White, tonalElevation = 8.dp) {
                    val tabs = listOf(
                        Triple("Home", Icons.Default.Home, "Home"),
                        Triple("Projects", Icons.Default.Memory, "Projects"),
                        Triple("PCB", Icons.Default.DeveloperBoard, "PCB"),
                        Triple("AI Lab", Icons.Default.AutoAwesome, "AI Lab")
                    )
                    tabs.forEach { (label, icon, short) ->
                        NavigationBarItem(selected = selected == label, onClick = { selected = label },
                            icon = { Icon(icon, contentDescription = label) }, label = { Text(short, fontSize = 10.sp) },
                            colors = NavigationBarItemDefaults.colors(selectedIconColor = palette.primary,
                                selectedTextColor = palette.primary, indicatorColor = palette.accent.copy(alpha = .16f),
                                unselectedIconColor = Color(0xFF8795A5), unselectedTextColor = Color(0xFF8795A5)))
                    }
                }
            }
        ) { padding ->
            when (selected) {
                "Home" -> HomeScreen(Modifier.padding(padding), palette, onTheme = { showPalette = true })
                "Projects" -> ToolScreen("My Projects", "Keep every build organised in one place.", Icons.Default.Memory, palette)
                "PCB" -> ToolScreen("PCB Design Studio", "Plan boards, place components and prepare routing tools.", Icons.Default.DeveloperBoard, palette)
                else -> ToolScreen("Offline Electronics AI", "Your private electronics assistant workspace.", Icons.Default.AutoAwesome, palette)
            }
            if (showPalette) {
                AlertDialog(onDismissRequest = { showPalette = false },
                    title = { Text("Choose app colour") },
                    text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        palettes.forEachIndexed { index, item ->
                            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable {
                                paletteIndex = index; showPalette = false
                            }.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(26.dp).clip(CircleShape).background(item.primary))
                                Text(item.name, Modifier.weight(1f).padding(start = 12.dp), fontWeight = FontWeight.Medium)
                                if (paletteIndex == index) Icon(Icons.Default.Check, null, tint = item.primary)
                            }
                        }
                    } },
                    confirmButton = { TextButton(onClick = { showPalette = false }) { Text("Done") } })
            }
        }
    }
}

@Composable
private fun HomeScreen(modifier: Modifier, palette: Palette, onTheme: () -> Unit) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }
    LazyColumn(modifier = modifier.fillMaxSize().padding(horizontal = 18.dp),
        contentPadding = PaddingValues(top = 22.dp, bottom = 26.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ImageLogo(Modifier.size(48.dp))
                Column(Modifier.weight(1f).padding(start = 11.dp)) {
                    Text("ELECTRO VISION", color = palette.primary, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
                    Text("Electronics project studio", color = Color(0xFF7C8A99), fontSize = 11.sp)
                }
                IconButton(onClick = onTheme) { Icon(Icons.Default.Palette, "Change colours", tint = palette.primary) }
                IconButton(onClick = { }) { Icon(Icons.Default.NotificationsNone, "Notifications", tint = Color(0xFF53677C)) }
            }
        }
        item {
            AnimatedVisibility(visible, enter = fadeIn() + slideInVertically { it / 5 }) {
                Column {
                    Text("THINK IT. BUILD IT.", color = palette.primary, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                    Text("Your next big idea\nstarts here.", color = Color(0xFF14263A), fontSize = 31.sp, lineHeight = 37.sp, fontWeight = FontWeight.ExtraBold)
                    Text("Design, code and bring electronics to life.", color = Color(0xFF718195), fontSize = 13.sp)
                }
            }
        }
        item {
            Box(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(palette.primary, palette.accent)), RoundedCornerShape(24.dp)).padding(20.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text("YOUR WORKSPACE", color = Color.White.copy(alpha = .82f), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.8.sp)
                    Text("From a spark of\nan idea to a project.", color = Color.White, fontSize = 23.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold)
                    Text("Plan  •  Design  •  Code  •  Create", color = Color.White.copy(alpha = .88f), fontSize = 12.sp)
                    Surface(color = Color.White, shape = RoundedCornerShape(12.dp)) {
                        Text("EXPLORE TOOLS  →", color = palette.primary, fontWeight = FontWeight.Bold, fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp))
                    }
                }
                Icon(Icons.Default.Memory, null, tint = Color.White.copy(alpha = .22f), modifier = Modifier.align(Alignment.BottomEnd).size(82.dp))
            }
        }
        item { Row(verticalAlignment = Alignment.CenterVertically) {
            Text("WORKBENCH", color = Color(0xFF526579), fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
            Spacer(Modifier.weight(1f)); Text("Explore all", color = palette.primary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        } }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
                FeatureCard(Icons.Default.AutoAwesome, "Offline Electronics AI", "Ask, learn and generate project ideas", palette)
                FeatureCard(Icons.Default.DeveloperBoard, "PCB Design", "Create and plan printed circuit boards", palette)
                FeatureCard(Icons.Default.AccountTree, "Circuit Designer", "Build schematics and wire connections", palette)
                FeatureCard(Icons.Default.Code, "Code Studio", "Write and organise microcontroller code", palette)
                FeatureCard(Icons.Default.ViewInAr, "3D Simulator", "Preview and test project concepts", palette)
            }
        }
        item {
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color.White).padding(15.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Lightbulb, null, tint = palette.primary, modifier = Modifier.size(26.dp))
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Text("Built for makers", color = Color(0xFF1C3045), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text("More engineering tools are being added in stages.", color = Color(0xFF7C8A99), fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun ImageLogo(modifier: Modifier = Modifier) {
    Surface(modifier = modifier, shape = RoundedCornerShape(13.dp), color = Color.White, shadowElevation = 2.dp) {
        Icon(Icons.Default.ElectricBolt, null, tint = Color(0xFF0877C9), modifier = Modifier.padding(8.dp).fillMaxSize())
    }
}

@Composable
private fun FeatureCard(icon: ImageVector, title: String, subtitle: String, palette: Palette) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color.White)
        .clickable { }.padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(palette.accent.copy(alpha = .16f)),
            contentAlignment = Alignment.Center) { Icon(icon, null, tint = palette.primary, modifier = Modifier.size(24.dp)) }
        Column(Modifier.weight(1f).padding(start = 13.dp)) {
            Text(title, color = Color(0xFF1B2E42), fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text(subtitle, color = Color(0xFF7C8A99), fontSize = 11.sp)
        }
        Icon(Icons.Default.ChevronRight, null, tint = Color(0xFF9AA7B5))
    }
}

@Composable
private fun ToolScreen(title: String, description: String, icon: ImageVector, palette: Palette) {
    Column(Modifier.fillMaxSize().padding(26.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(76.dp).clip(RoundedCornerShape(22.dp)).background(palette.accent.copy(alpha = .18f)), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = palette.primary, modifier = Modifier.size(38.dp))
        }
        Spacer(Modifier.height(20.dp))
        Text(title, color = Color(0xFF14263A), fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(description, color = Color(0xFF718195), fontSize = 14.sp)
        Spacer(Modifier.height(16.dp))
        Text("Feature implementation is planned in the next development steps.", color = palette.primary, fontSize = 12.sp)
    }
}
