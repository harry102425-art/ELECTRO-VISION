package com.electrovision.app

import android.content.Context
import android.content.Intent
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import java.util.Locale
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import org.json.JSONArray

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ElectricalServices
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class AssistantMessage(val fromUser: Boolean, val text: String)
private data class AssistantReply(val text: String, val suggestions: List<String>)

/** Local rule-based electronics helper; it is not a generative AI model. */
@Composable
internal fun OfflineAssistantScreen(
    padding: PaddingValues,
    accent: Color,
    surface: Color,
    foreground: Color,
    muted: Color
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember { context.getSharedPreferences("ev_assistant", Context.MODE_PRIVATE) }
    fun saveConversation(items: List<AssistantMessage>) {
        val data = JSONArray()
        items.takeLast(80).forEach { item ->
            data.put(org.json.JSONObject().put("user", item.fromUser).put("text", item.text))
        }
        prefs.edit().putString("messages", data.toString()).apply()
    }
    val messages = remember {
        val restored = mutableStateListOf<AssistantMessage>()
        val raw = prefs.getString("messages", null)
        if (!raw.isNullOrBlank()) {
            runCatching {
                val data = JSONArray(raw)
                for (index in 0 until data.length()) {
                    val item = data.getJSONObject(index)
                    restored.add(AssistantMessage(item.optBoolean("user"), item.optString("text")))
                }
            }
        }
        if (restored.isEmpty()) restored.add(AssistantMessage(false,
            "Namaste! 👋 Main ELECTRO VISION ka offline electronics assistant hoon.\n\n" +
            "Circuit, microcontroller, components aur beginner code ke baare mein poochho. " +
            "Best guidance ke liye board model, supply voltage aur project goal bhi bata dena."))
        restored
    }
    val chatListState = rememberLazyListState()
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) chatListState.animateScrollToItem(messages.lastIndex)
    }
    var draft by remember { mutableStateOf("") }
    var selectedVoice by remember { mutableStateOf(prefs.getString("voice_gender", "Female") ?: "Female") }
    var selectedLanguage by remember { mutableStateOf(prefs.getString("assistant_language", "hi") ?: "hi") }
    var languageMenu by remember { mutableStateOf(false) }
    var voiceConversation by remember { mutableStateOf(false) }
    var voiceReady by remember { mutableStateOf(false) }
    var availableVoices by remember { mutableStateOf<List<Voice>>(emptyList()) }
    var voiceMenu by remember { mutableStateOf(false) }
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    DisposableEffect(context) {
        val engine = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val current = tts
                current?.language = Locale(selectedLanguage, "IN")
                availableVoices = current?.voices?.filter { it.locale.language in listOf("en", "hi", "pa") } ?: emptyList()
                voiceReady = current != null
            }
        }
        tts = engine
        onDispose { engine.stop(); engine.shutdown(); tts = null }
    }
    fun speak(text: String) {
        val engine = tts ?: return
        val voices = (availableVoices.ifEmpty { engine.voices?.toList() ?: emptyList() }).filter { it.locale.language == selectedLanguage }
        engine.language = Locale(selectedLanguage, "IN")
        val genderTokens = if (selectedVoice == "Female") listOf("female", "woman", "sfg", "slt", "fem") else listOf("male", "man", "tpf", "m1", "masc")
        val preferred = voices.filter { voice -> genderTokens.any { voice.name.lowercase().contains(it) } }
            .sortedWith(compareByDescending<Voice> { it.quality }.thenBy { it.latency })
        val alternate = voices.filter { it.locale.language == selectedLanguage && it.name != preferred.firstOrNull()?.name }
            .sortedWith(compareByDescending<Voice> { it.quality }.thenBy { it.latency })
        val chosen = preferred.firstOrNull() ?: alternate.firstOrNull()
        if (chosen != null) engine.voice = chosen
        engine.setSpeechRate(0.88f)
        engine.setPitch(if (selectedVoice == "Female") 1.08f else 0.88f)
        engine.speak(text.take(3500), TextToSpeech.QUEUE_FLUSH, null, "ev-assistant-reply")
    }
    var suggestions by remember { mutableStateOf(listOf("ESP32 project ideas", "LED blink circuit", "Ohm's law samjhao")) }

    fun sendQuestion(question: String, fromVoice: Boolean = false) {
        val clean = question.trim()
        if (clean.isEmpty()) return
        messages.add(AssistantMessage(true, clean))
        val reply = answerElectronicsQuestion(clean, messages.toList())
        messages.add(AssistantMessage(false, reply.text))
        if (voiceConversation) speak(reply.text)
        saveConversation(messages)
        suggestions = reply.suggestions
        draft = ""
    }

    val speechLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spoken.isNullOrBlank()) sendQuestion(spoken, fromVoice = true)
        }
    }

    Column(Modifier.fillMaxSize().padding(padding).padding(horizontal=14.dp, vertical=12.dp)) {
        Row(verticalAlignment=Alignment.CenterVertically) {
            Box(Modifier.size(45.dp).background(accent.copy(alpha=.13f), RoundedCornerShape(14.dp)), contentAlignment=Alignment.Center) {
                Icon(Icons.Default.AutoAwesome, null, tint=accent, modifier=Modifier.size(25.dp))
            }
            Column(Modifier.weight(1f).padding(start=10.dp)) {
                Text("ELECTRO VISION AI", color=accent, fontSize=10.sp, fontWeight=FontWeight.Bold, letterSpacing=1.2.sp)
                Text("Electronics assistant", color=foreground, fontSize=20.sp, fontWeight=FontWeight.ExtraBold)
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Box(Modifier.size(6.dp).background(Color(0xFF16A36A), CircleShape))
                    Text("  Electronics assistant • ${if (voiceReady) "Voice ready" else "Loading voice"}", color=muted, fontSize=10.sp)
                }
            }
            TextButton(onClick={ voiceMenu = true }) { Text(if(selectedVoice == "Female") "♀ Female" else "♂ Male", color=accent, fontSize=11.sp) }
            DropdownMenu(expanded=voiceMenu,onDismissRequest={voiceMenu=false}) {
                DropdownMenuItem(text={Text("Female voice")},onClick={selectedVoice="Female";voiceMenu=false})
                DropdownMenuItem(text={Text("Male voice")},onClick={selectedVoice="Male";voiceMenu=false})
            }
            IconButton(onClick={
                messages.clear()
                messages.add(AssistantMessage(false, "Chat reset ho gayi. 😊 Aaj kya banana hai?"))
                saveConversation(messages)
                suggestions = listOf("New project idea", "Arduino help", "ESP32 help")
            }) { Icon(Icons.Default.DeleteOutline, "Clear chat", tint=muted) }
        }
        Spacer(Modifier.height(10.dp))
        Surface(color=accent.copy(alpha=.09f), shape=RoundedCornerShape(13.dp)) {
            Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment=Alignment.CenterVertically) {
                Icon(Icons.Default.Lightbulb, null, tint=accent, modifier=Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Quick start: apna project, board aur voltage share karo.", color=foreground, fontSize=11.sp, lineHeight=15.sp)
            }
        }
        Spacer(Modifier.height(10.dp))
        Text("START WITH A TOPIC", color=muted, fontSize=9.sp, fontWeight=FontWeight.Bold, letterSpacing=1.1.sp)
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement=Arrangement.spacedBy(7.dp), modifier=Modifier.fillMaxWidth()) {
            listOf(Triple(Icons.Default.Memory,"Boards","ESP32 project ideas"),Triple(Icons.Default.ElectricalServices,"Circuits","LED blink circuit"),Triple(Icons.Default.Code,"Code","Arduino blink code do")).forEach { item ->
                Card(onClick={sendQuestion(item.third)},colors=CardDefaults.cardColors(containerColor=surface),shape=RoundedCornerShape(12.dp),modifier=Modifier.weight(1f)) {
                    Column(Modifier.fillMaxWidth().padding(9.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(4.dp)) {
                        Icon(item.first,null,tint=accent,modifier=Modifier.size(20.dp))
                        Text(item.second,color=foreground,fontSize=10.sp,fontWeight=FontWeight.Bold)
                    }
                }
            }
        }
        Spacer(Modifier.height(9.dp))
        LazyColumn(state=chatListState,modifier=Modifier.weight(1f).fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(8.dp),contentPadding=PaddingValues(vertical=5.dp)) {
            items(messages) { message ->
                Row(Modifier.fillMaxWidth(),horizontalArrangement=if(message.fromUser) Arrangement.End else Arrangement.Start) {
                    Surface(
                        color=if(message.fromUser) accent.copy(alpha=.15f) else surface,
                        shape=RoundedCornerShape(topStart=16.dp,topEnd=16.dp,bottomStart=if(message.fromUser)16.dp else 4.dp,bottomEnd=if(message.fromUser)4.dp else 16.dp),
                        tonalElevation=if(message.fromUser)0.dp else 1.dp,
                        modifier=Modifier.widthIn(max=320.dp)
                    ) {
                        Column(Modifier.padding(horizontal=12.dp,vertical=9.dp)) {
                            Text(message.text,color=foreground,fontSize=12.sp,lineHeight=18.sp)
                            if (!message.fromUser) {
                                TextButton(onClick={speak(message.text)},contentPadding=PaddingValues(horizontal=0.dp,vertical=0.dp)) {
                                    Icon(Icons.Default.VolumeUp,null,tint=accent,modifier=Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Listen",color=accent,fontSize=10.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
        Text("SUGGESTED PROMPTS",color=muted,fontSize=9.sp,fontWeight=FontWeight.Bold,letterSpacing=1.sp)
        Spacer(Modifier.height(4.dp))
        androidx.compose.foundation.lazy.LazyRow(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
            items(suggestions) { prompt ->
                AssistChip(onClick={sendQuestion(prompt)},label={Text(prompt,fontSize=10.sp)},colors=AssistChipDefaults.assistChipColors(labelColor=foreground))
            }
        }
        Spacer(Modifier.height(7.dp))
        Surface(color=surface,shape=RoundedCornerShape(16.dp),tonalElevation=2.dp) {
            Row(verticalAlignment=Alignment.CenterVertically,modifier=Modifier.padding(start=8.dp,end=4.dp)) {
                OutlinedTextField(value=draft,onValueChange={draft=it},modifier=Modifier.weight(1f),placeholder={Text("Ask about your electronics project…",fontSize=11.sp)},maxLines=3,colors=OutlinedTextFieldDefaults.colors(focusedBorderColor=Color.Transparent,unfocusedBorderColor=Color.Transparent))
                IconButton(onClick={
                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE, when (selectedLanguage) { "pa" -> "pa-IN"; "en" -> "en-IN"; else -> "hi-IN" })
                        putExtra(RecognizerIntent.EXTRA_PROMPT, "Apna electronics project bolo")
                    }
                    runCatching { speechLauncher.launch(intent) }
                }) { Icon(Icons.Default.Mic,"Voice input",tint=accent) }
                IconButton(onClick={sendQuestion(draft)},enabled=draft.isNotBlank()) { Icon(Icons.Default.Send,"Send",tint=if(draft.isNotBlank())accent else muted) }
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment=Alignment.CenterVertically, horizontalArrangement=Arrangement.spacedBy(6.dp)) {
            FilterChip(selected=voiceConversation,onClick={voiceConversation=!voiceConversation},label={Text(if(voiceConversation) "Voice replies ON" else "Voice replies OFF",fontSize=10.sp)})
            Box {
                TextButton(onClick={languageMenu=true},contentPadding=PaddingValues(horizontal=5.dp,vertical=0.dp)) { Text(when(selectedLanguage) { "pa" -> "ਪੰਜਾਬੀ"; "en" -> "English"; else -> "हिन्दी" },color=accent,fontSize=10.sp) }
                DropdownMenu(expanded=languageMenu,onDismissRequest={languageMenu=false}) {
                    DropdownMenuItem(text={Text("हिन्दी")},onClick={selectedLanguage="hi";prefs.edit().putString("assistant_language","hi").apply();languageMenu=false})
                    DropdownMenuItem(text={Text("English")},onClick={selectedLanguage="en";prefs.edit().putString("assistant_language","en").apply();languageMenu=false})
                    DropdownMenuItem(text={Text("ਪੰਜਾਬੀ")},onClick={selectedLanguage="pa";prefs.edit().putString("assistant_language","pa").apply();languageMenu=false})
                }
            }
            Text(if(voiceReady) "Tap Listen or enable voice replies." else "Loading speech voices…",color=muted,fontSize=9.sp)
        }
    }
}


/** Requirement-first offline planner; deterministic, not a generative model. */
private fun buildRequirementAwareProjectReply(question: String, history: List<AssistantMessage>): AssistantReply {
    val context = (history.filter { it.fromUser }.map { it.text } + question).joinToString(" ").lowercase()
    val board = when {
        "esp32" in context -> "ESP32"
        "arduino uno" in context || "uno" in context -> "Arduino Uno"
        "arduino nano" in context || "nano" in context -> "Arduino Nano"
        "arduino" in context -> "Arduino (exact model pending)"
        "raspberry pi" in context -> "Raspberry Pi"
        else -> null
    }
    val goal = when {
        listOf("home automation", "smart home", "automation").any { it in context } -> "home automation"
        listOf("robot", "obstacle", "line follower").any { it in context } -> "robotics"
        listOf("solar", "energy", "power monitor", "battery").any { it in context } -> "power monitoring"
        listOf("sensor", "temperature", "humidity", "weather").any { it in context } -> "sensor monitoring"
        listOf("security", "alarm", "door").any { it in context } -> "security"
        else -> null
    }
    val hasPartsInfo = listOf("components", "parts", "mere paas", "available", "nahi hain").any { it in context }
    val hasBudget = context.contains("₹") || context.contains("rs ") || context.contains("rupees")
    val nextQuestion = when {
        goal == null -> "Project ka main goal kya hai—robotics, home automation, sensor monitoring, security, ya kuch aur?"
        board == null -> "Tumhare paas kaunsa controller hai—ESP32, Arduino Uno/Nano, Raspberry Pi, ya abhi koi board nahi?"
        !hasPartsInfo -> "Tumhare paas kaun-se components available hain? List nahi pata to 'components nahi hain' likh do."
        !hasBudget -> "Approximate budget kitna rakhna hai (₹ mein)?"
        else -> null
    }
    if (nextQuestion != null) {
        val summary = "Ab tak samjha: " + (goal ?: "goal pending") + " • " + (board ?: "board pending")
        return AssistantReply("Main random ideas nahi dunga—requirements match karke suggest karunga.\n\n$summary\n\n$nextQuestion",
            listOf("Beginner project", "ESP32 hai", "Arduino Nano hai", "Components nahi hain"))
    }
    val project = when (goal) {
        "home automation" -> if (board == "ESP32") "Wi-Fi based 2-channel home automation controller" else "Low-voltage automatic room-light controller"
        "robotics" -> "Obstacle-avoiding robot with adjustable speed"
        "power monitoring" -> "DC voltage, current and power monitor"
        "sensor monitoring" -> "Temperature and humidity monitor with live display"
        "security" -> "Door-open alert and local security alarm"
        else -> "Modular electronics project matched to your board and parts"
    }
    return AssistantReply("Recommended project: $project\nController: $board\n\nMain next step mein exact component list, pin-to-pin wiring, circuit diagram aur board-specific code banaunga. Voltage/current ratings aur exact pinout verify kiye bina circuit power nahi karna.\n\nNote: yeh first offline requirement planner hai; downloaded generative AI model abhi integrate nahi hua hai.",
        listOf("Generate component list", "Create wiring diagram", "Write project code", "Change project idea"))
}

private fun answerElectronicsQuestion(question: String, history: List<AssistantMessage> = emptyList()): AssistantReply {
    val q = question.lowercase()
    if (listOf("suggest", "idea", "project", "kya bana", "recommend", "banana hai", "build a").any { it in q }) return buildRequirementAwareProjectReply(question, history)
    return when {
        listOf("hello", "hi", "namaste", "hey", "kaise ho", "how are you").any { it in q } ->
            AssistantReply(
                "Main badhiya hoon! 😊 Tumhara electronics assistant ready hai. Aaj kis project par kaam karna hai? " +
                    "Agar idea clear nahi hai to main beginner-friendly project suggest kar sakta hoon.",
                listOf("Beginner project suggest karo", "ESP32 se kya bana sakta hoon?", "PCB kaise start karun?")
            )
        listOf("suggest", "idea", "project", "kya bana", "recommend").any { it in q } ->
            AssistantReply(
                "Meri suggestion: pehle ek practical project choose karte hain.\n\n" +
                    "1. ESP32 Wi-Fi sensor monitor — temperature/humidity display.\n" +
                    "2. Arduino automatic night lamp — LDR + LED + resistor.\n" +
                    "3. USB 5V power monitor — voltage divider + display.\n\n" +
                    "Mera pick: ESP32 sensor monitor, kyunki isse coding, wiring aur PCB teeno practice honge. " +
                    "Tumhare paas kaunsa board hai?",
                listOf("ESP32 DevKit hai", "Arduino Nano hai", "Parts list banao")
            )
        listOf("ohm", "resistance", "resistor").any { it in q } ->
            AssistantReply(
                "Bilkul, simple way mein samjho 🙂 Ohm's law: V = I × R. Current I = V/R aur resistance R = V/I. " +
                    "Example: 5V supply aur 1kΩ resistor se ideal current 5mA hoga.\n\n" +
                    "Suggestion: resistor choose karte waqt power rating bhi check karo. Tum kis circuit ke liye resistor calculate kar rahe ho?",
                listOf("5V LED ke liye resistor", "12V LED ke liye resistor", "Series-parallel samjhao")
            )
        listOf("led", "light emitting", "blink").any { it in q } ->
            AssistantReply(
                "LED circuit banane ke liye series resistor use karo. Formula: R = (Vsupply − Vf) / I. " +
                    "Example: 5V supply, red LED Vf ≈ 2V aur 10mA target par R ≈ 300Ω; 330Ω standard value ek practical starting point hai.\n\n" +
                    "Connection: supply positive → resistor → LED anode; LED cathode → GND. " +
                    "Meri suggestion: pehle 330Ω se test karo aur LED polarity verify karo. Supply kitne volt ki hai?",
                listOf("Arduino LED blink code", "ESP32 LED blink code", "LED circuit diagram")
            )
        listOf("arduino", "uno", "nano").any { it in q } ->
            AssistantReply(
                "Arduino project mein pehle exact board (Uno/Nano), operating voltage aur pinout confirm karte hain. " +
                    "LED test: digital pin → 330Ω resistor → LED anode; cathode → GND. Code mein pinMode(pin, OUTPUT) aur digitalWrite() use hota hai.\n\n" +
                    "Suggestion: external load ko GPIO se direct power mat do; zarurat par driver transistor/MOSFET use karo. Kaunsa Arduino board hai?",
                listOf("Arduino blink code do", "Arduino Nano pinout", "Relay control circuit")
            )
        listOf("esp32", "esp-32").any { it in q } ->
            AssistantReply(
                "ESP32 GPIO generally 3.3V logic use karta hai—GPIO par 5V directly mat lagana. Board ka exact variant aur pinout check karna zaroori hai.\n\n" +
                    "Meri suggestion: pehle USB power + onboard LED test karo, phir sensors add karo. Tumhare paas ESP32 DevKit V1 hai ya koi aur model?",
                listOf("ESP32 blink code", "ESP32 sensor project", "ESP32 PCB footprint")
            )
        listOf("capacitor", "capacitance").any { it in q } ->
            AssistantReply(
                "Capacitor electrical charge store karta hai. Electrolytic capacitor polarized hota hai, isliye +/− direction aur voltage rating check karo. " +
                    "IC ke supply pins ke paas decoupling capacitor lagana noise reduce karne mein help karta hai.\n\n" +
                    "Suggestion: capacitor ki voltage rating circuit voltage se safely higher rakho. Kis circuit mein use kar rahe ho?",
                listOf("100nF capacitor ka use", "Capacitor polarity", "Power supply filtering")
            )
        listOf("pcb", "track", "copper", "via", "board design").any { it in q } ->
            AssistantReply(
                "PCB banane ka recommended flow: 1) schematic aur nets define karo, 2) footprints assign karo, " +
                    "3) board outline set karo, 4) components place karo, 5) tracks route karo, 6) ground plane add karo, " +
                    "7) ERC/DRC run karke Gerber verify karo.\n\n" +
                    "Meri suggestion: power tracks ko signal tracks se alag plan karo, decoupling capacitors IC ke paas rakho, " +
                    "aur manufacturing house ki clearance/track-width rules follow karo. Tum 1-layer ya 2-layer PCB bana rahe ho?",
                listOf("2-layer PCB tips", "Track width kaise choose karein?", "DRC kya hota hai?")
            )
        listOf("transistor", "mosfet", "bjt", "relay", "motor").any { it in q } ->
            AssistantReply(
                "Transistor/MOSFET load switching ke liye useful hai. BJT mein base resistor chahiye; MOSFET ke liye logic-level gate specification, VDS aur current rating verify karo. " +
                    "Motor/relay jaise inductive load par suitable flyback diode consider karo.\n\n" +
                    "Suggestion: load ka voltage aur current batao, main driver stage choose karne mein help karunga.",
                listOf("12V motor driver", "Relay driver circuit", "MOSFET vs BJT")
            )
        listOf("voltage", "regulator", "power supply", "power", "battery").any { it in q } ->
            AssistantReply(
                "Power supply design mein input range, output voltage/current, regulator dropout, heat dissipation aur polarity check karte hain. " +
                    "Linear regulator loss ka estimate P = (Vin − Vout) × I hai.\n\n" +
                    "Meri suggestion: load ka maximum current pehle calculate karo. Input voltage aur required output voltage kya hai?",
                listOf("12V to 5V supply", "Buck converter samjhao", "Battery runtime calculate karo")
            )
        listOf("thank", "thanks", "shukriya", "dhanyavaad").any { it in q } ->
            AssistantReply("You're welcome! 😊 Main yahin hoon. Agla step plan karte hain—tum apne project ka naam ya problem bhej do.", listOf("New project idea", "PCB help", "Code help"))
        else ->
            AssistantReply(
                "Samajh gaya—main help karta hoon. 🙂 Mujhe bas 2–3 details chahiye: project ka goal kya hai, kaunsa board/component use kar rahe ho, aur supply voltage kitni hai? " +
                    "Phir main wiring, code aur PCB ke next steps suggest karunga.\n\n" +
                    "Abhi meri offline knowledge base electronics fundamentals par based hai; agar topic advanced hai to exact part number/model share karo.",
                listOf("Project idea suggest karo", "Arduino help", "ESP32 help", "PCB design help")
            )
    }
}
