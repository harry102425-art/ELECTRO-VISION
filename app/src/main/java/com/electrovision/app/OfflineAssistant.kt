package com.electrovision.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class AssistantMessage(val fromUser: Boolean, val text: String)

/**
 * First offline assistant milestone: answers common electronics questions locally.
 * This is a deterministic on-device knowledge assistant, not an embedded LLM yet.
 */
@Composable
internal fun OfflineAssistantScreen(
    padding: PaddingValues,
    accent: Color,
    surface: Color,
    foreground: Color,
    muted: Color
) {
    val messages = remember {
        mutableStateListOf(
            AssistantMessage(
                false,
                "Namaste! Main ELECTRO VISION ka offline electronics helper hoon. " +
                    "LED, resistor, Ohm's law, Arduino, ESP32, capacitors aur PCB basics ke baare mein poochho. " +
                    "Yeh version bina internet ke kaam karta hai."
            )
        )
    }
    var draft by remember { mutableStateOf("") }

    fun sendQuestion(question: String) {
        val clean = question.trim()
        if (clean.isEmpty()) return
        messages.add(AssistantMessage(true, clean))
        messages.add(AssistantMessage(false, answerElectronicsQuestion(clean)))
        draft = ""
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp, vertical = 16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = accent, modifier = Modifier.size(28.dp))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("ELECTRONICS AI", color = accent, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                Text("Offline assistant", color = foreground, fontSize = 23.sp, fontWeight = FontWeight.Bold)
            }
            Surface(color = accent.copy(alpha = .12f), shape = RoundedCornerShape(50)) {
                Text("OFFLINE", color = accent, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
            }
        }
        Spacer(Modifier.height(8.dp))
        Text("Local electronics knowledge • No internet required", color = muted, fontSize = 12.sp)
        Spacer(Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            listOf("Ohm's law", "LED resistor", "Arduino").forEach { prompt ->
                AssistChip(
                    onClick = { sendQuestion(prompt) },
                    label = { Text(prompt, fontSize = 10.sp) },
                    colors = AssistChipDefaults.assistChipColors(labelColor = foreground)
                )
            }
        }
        Spacer(Modifier.height(10.dp))

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 8.dp)
        ) {
            items(messages) { message ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (message.fromUser) Arrangement.End else Arrangement.Start
                ) {
                    Surface(
                        color = if (message.fromUser) accent.copy(alpha = .14f) else surface,
                        shape = RoundedCornerShape(
                            topStart = 18.dp, topEnd = 18.dp,
                            bottomStart = if (message.fromUser) 18.dp else 5.dp,
                            bottomEnd = if (message.fromUser) 5.dp else 18.dp
                        ),
                        modifier = Modifier.widthIn(max = 310.dp)
                    ) {
                        Text(
                            message.text,
                            color = foreground,
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp)
                        )
                    }
                }
            }
        }

        Surface(color = surface, shape = RoundedCornerShape(18.dp), tonalElevation = 2.dp) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 12.dp, end = 6.dp)) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Ask an electronics question…", fontSize = 12.sp) },
                    maxLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent
                    )
                )
                IconButton(onClick = { sendQuestion(draft) }, enabled = draft.isNotBlank()) {
                    Icon(Icons.Default.Send, contentDescription = "Send", tint = if (draft.isNotBlank()) accent else muted)
                }
            }
        }
        Spacer(Modifier.height(5.dp))
        Text(
            "Starter knowledge engine. A downloadable on-device language model is a later milestone.",
            color = muted,
            fontSize = 10.sp
        )
    }
}

private fun answerElectronicsQuestion(question: String): String {
    val q = question.lowercase()
    return when {
        listOf("ohm", "resistance", "resistor").any { it in q } ->
            "Ohm's law: V = I × R. Current I = V/R aur resistance R = V/I. " +
                "Example: 5 V supply par 1 kΩ resistor ho to current 5 mA hoga. " +
                "Circuit ke actual voltage/current ratings verify zaroor karo."
        listOf("led", "light emitting").any { it in q } ->
            "LED ke saath series resistor lagao. Formula: R = (Vsupply − Vf) / I. " +
                "Example: 5 V supply, red LED Vf ≈ 2 V, target 10 mA: R = 300 Ω; " +
                "nearest standard value 330 Ω choose kar sakte ho. LED polarity bhi check karo."
        listOf("arduino", "uno", "nano").any { it in q } ->
            "Arduino ke liye pehle board model aur pin voltage confirm karo. LED test mein pin → " +
                "330 Ω resistor → LED anode, LED cathode → GND connect karo. Code mein pin ko OUTPUT " +
                "set karke HIGH/LOW toggle karo."
        listOf("esp32", "esp-32").any { it in q } ->
            "ESP32 GPIO generally 3.3 V logic use karta hai; GPIO par 5 V directly mat lagao. " +
                "Board ka exact model, power input limits aur pinout verify karo. USB se power dete waqt " +
                "external supply ko galat tarah parallel mat jodo."
        listOf("capacitor", "capacitance").any { it in q } ->
            "Capacitor charge store karta hai. DC circuits mein polarity (electrolytic capacitor), " +
                "voltage rating aur capacitance check karo. Power rails par decoupling ke liye IC ke " +
                "supply pins ke paas suitable capacitor lagaya jata hai."
        listOf("pcb", "track", "copper", "via").any { it in q } ->
            "PCB design ke basic steps: schematic banao, footprints assign karo, board outline set karo, " +
                "tracks route karo, ground plane add karo, phir ERC/DRC aur manufacturing files verify karo. " +
                "Current, copper thickness, clearance aur board-house rules ke hisaab se track width choose karo."
        listOf("transistor", "mosfet", "bjt").any { it in q } ->
            "Transistor switching ke liye use ho sakta hai. BJT mein base resistor zaroori hota hai; " +
                "MOSFET choose karte waqt logic-level gate specification, VDS aur current rating check karo. " +
                "Inductive load ke liye suitable flyback protection bhi consider karo."
        listOf("voltage", "regulator", "power supply", "power").any { it in q } ->
            "Power supply design mein input range, output voltage/current, regulator dropout, heat dissipation " +
                "aur polarity check karo. Linear regulator ka approximate loss P = (Vin − Vout) × I hai."
        else ->
            "Is topic ke liye mujhe component ya board ka exact naam, supply voltage aur aapka goal batao. " +
                "Main is offline starter knowledge base mein abhi Ohm's law, LED/resistor, Arduino, ESP32, " +
                "capacitor, transistor, power aur PCB basics cover karta hoon."
    }
}
