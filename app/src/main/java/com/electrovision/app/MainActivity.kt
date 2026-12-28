package com.electrovision.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val AppBackground = Color(0xFFF5F8FE)
private val SurfaceWhite = Color(0xFFFFFFFF)
private val Ink = Color(0xFF14243B)
private val SecondaryText = Color(0xFF718096)
private val Blue = Color(0xFF2563EB)
private val PaleBlue = Color(0xFFEAF2FF)
private val BorderBlue = Color(0xFFE5ECF6)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(245, 248, 254)
        window.decorView.systemUiVisibility = window.decorView.systemUiVisibility or
            android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
        setContent { ElectroVisionApp() }
    }
}

@Composable
private fun ElectroVisionApp() {
    var selected by remember { mutableStateOf("Home") }
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Blue,
            onPrimary = Color.White,
            background = AppBackground,
            onBackground = Ink,
            surface = SurfaceWhite,
            onSurface = Ink,
            secondary = Color(0xFF38A3E8)
        )
    ) {
        Scaffold(
            containerColor = AppBackground,
            bottomBar = {
                NavigationBar(
                    containerColor = SurfaceWhite,
                    contentColor = Ink,
                    tonalElevation = 8.dp
                ) {
                    val tabs = listOf(
                        Triple("Home", Icons.Default.Home, "Home"),
                        Triple("Projects", Icons.Default.Memory, "Projects"),
                        Triple("Components", Icons.Default.DeveloperBoard, "Parts"),
                        Triple("AI Lab", Icons.Default.AutoAwesome, "AI Lab"),
                        Triple("PCB Studio", Icons.Default.DeveloperBoard, "PCB")
                    )
                    tabs.forEach { (label, icon, short) ->
                        NavigationBarItem(
                            selected = selected == label,
                            onClick = { selected = label },
                            icon = { Icon(icon, contentDescription = label) },
                            label = { Text(short, fontSize = 10.sp, fontWeight = FontWeight.Medium) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Blue,
                                selectedTextColor = Blue,
                                indicatorColor = PaleBlue,
                                unselectedIconColor = SecondaryText,
                                unselectedTextColor = SecondaryText
                            )
                        )
                    }
                }
            }
        ) { padding ->
            AnimatedContent(
                targetState = selected,
                modifier = Modifier.padding(padding),
                transitionSpec = {
                    (fadeIn(tween(220)) + slideInVertically(tween(220)) { it / 18 })
                        .togetherWith(fadeOut(tween(140)) + slideOutVertically(tween(140)) { -it / 24 })
                },
                label = "main_screen_transition"
            ) { page ->
                when (page) {
                    "Home" -> HomeScreen()
                    "Projects" -> SimpleScreen("My Projects", "Your electronics projects will appear here.", Icons.Default.Memory)
                    "Components" -> SimpleScreen("Component Library", "Explore boards, sensors, wires and modules.", Icons.Default.DeveloperBoard)
                    "AI Lab" -> SimpleScreen("AI Lab", "Your electronics AI assistant workspace is coming in a future phase.", Icons.Default.AutoAwesome)
                    "PCB Studio" -> PcbStudioScreen(onBack = { selected = "Home" })
                }
            }
        }
    }
}

@Composable
private fun HomeScreen() {
    var introVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { introVisible = true }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            AnimatedVisibility(
                visible = introVisible,
                enter = fadeIn(tween(500)) + slideInVertically(tween(500)) { it / 3 }
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "ELECTRO VISION",
                            color = Blue,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 2.sp
                        )
                        Spacer(Modifier.height(7.dp))
                        Text(
                            "Build something\nbrilliant.",
                            color = Ink,
                            fontSize = 30.sp,
                            lineHeight = 36.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(5.dp))
                        Text("Your electronics project studio", color = SecondaryText, fontSize = 13.sp)
                    }
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = SurfaceWhite,
                        border = androidx.compose.foundation.BorderStroke(1.dp, BorderBlue),
                        shadowElevation = 5.dp
                    ) {
                        androidx.compose.foundation.Image(
                            painter = painterResource(id = R.drawable.electro_vision_logo),
                            contentDescription = "ELECTRO VISION logo",
                            modifier = Modifier.padding(7.dp).size(54.dp)
                        )
                    }
                }
            }
        }
        item {
            AnimatedVisibility(
                visible = introVisible,
                enter = fadeIn(tween(650, delayMillis = 100)) + slideInVertically(tween(650, delayMillis = 100)) { it / 4 }
            ) {
                Box(
                    Modifier.fillMaxWidth()
                        .background(
                            Brush.linearGradient(listOf(Color(0xFF2563EB), Color(0xFF4F9CF9), Color(0xFF72B7F4))),
                            RoundedCornerShape(26.dp)
                        )
                        .padding(21.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
                        Surface(color = Color.White.copy(alpha = 0.18f), shape = RoundedCornerShape(50)) {
                            Text(
                                "YOUR WORKSPACE",
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.4.sp,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                            )
                        }
                        Text(
                            "Turn ideas into\nreal-world projects.",
                            color = Color.White,
                            fontSize = 23.sp,
                            lineHeight = 29.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text("Plan  •  Build  •  Code  •  Learn", color = Color.White.copy(alpha = 0.88f), fontSize = 12.sp)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(color = Color.White, shape = RoundedCornerShape(12.dp)) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("GET STARTED", color = Blue, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                    Spacer(Modifier.width(7.dp))
                                    Icon(Icons.Default.ArrowForward, null, tint = Blue, modifier = Modifier.size(15.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("QUICK ACCESS", color = Ink, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Spacer(Modifier.weight(1f))
                Text("Explore tools", color = Blue, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                FeatureCard(Icons.Default.AddCircle, "New Project", "Start a fresh electronics idea", Color(0xFFEAF2FF))
                FeatureCard(Icons.Default.Code, "Code Studio", "Write and manage project code", Color(0xFFEAF7F2))
                FeatureCard(Icons.Default.AccountTree, "Circuit Designer", "Plan component connections", Color(0xFFFFF4E8))
                FeatureCard(Icons.Default.ViewInAr, "3D Simulator", "Explore project simulation", Color(0xFFF2EDFF))
            }
        }
        item {
            Surface(
                color = SurfaceWhite,
                shape = RoundedCornerShape(18.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, BorderBlue),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("PHASE 1  •  FOUNDATION", color = Blue, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.1.sp)
                    Text("Your project studio is ready to grow.", color = Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text("More electronics tools will be added step by step.", color = SecondaryText, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun FeatureCard(icon: ImageVector, title: String, subtitle: String, iconBackground: Color) {
    var pressed by remember { mutableStateOf(false) }
    val iconRotation by animateFloatAsState(
        targetValue = if (pressed) 8f else 0f,
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "feature_icon_rotation"
    )
    Row(
        Modifier.fillMaxWidth()
            .animateContentSize()
            .background(SurfaceWhite, RoundedCornerShape(19.dp))
            .clickable { pressed = !pressed }
            .padding(15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(color = iconBackground, shape = RoundedCornerShape(14.dp)) {
            Icon(icon, null, tint = Blue, modifier = Modifier.padding(12.dp).size(23.dp).rotate(iconRotation))
        }
        Column(Modifier.weight(1f).padding(start = 13.dp)) {
            Text(title, color = Ink, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Spacer(Modifier.height(3.dp))
            Text(subtitle, color = SecondaryText, fontSize = 11.sp)
        }
        Icon(Icons.Default.ChevronRight, null, tint = SecondaryText)
    }
}

@Composable
private fun SimpleScreen(title: String, description: String, icon: ImageVector) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(title) { visible = true }
    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(400)) + slideInVertically(tween(400)) { it / 5 }
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth()
                    .background(SurfaceWhite, RoundedCornerShape(26.dp))
                    .padding(28.dp)
            ) {
                Surface(color = PaleBlue, shape = CircleShape) {
                    Icon(icon, null, tint = Blue, modifier = Modifier.padding(18.dp).size(42.dp))
                }
                Spacer(Modifier.height(20.dp))
                Text(title, color = Ink, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text(description, color = SecondaryText, fontSize = 13.sp)
                Spacer(Modifier.height(18.dp))
                Text("Coming in the next development steps", color = Blue, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
