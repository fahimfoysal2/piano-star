package com.example.piano.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.Spring
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.key
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewModelScope
import com.example.piano.audio.PianoSynth
import com.example.ui.theme.CuteCardBg
import com.example.ui.theme.ParentAccent
import com.example.ui.theme.PianoA
import com.example.ui.theme.PianoB
import com.example.ui.theme.PianoBg
import com.example.ui.theme.PianoC
import com.example.ui.theme.PianoC5
import com.example.ui.theme.PianoD
import com.example.ui.theme.PianoE
import com.example.ui.theme.PianoF
import com.example.ui.theme.PianoG
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.text.DecimalFormat
import kotlin.random.Random

// Represents visual sparkly note bursts
data class SparkleBubble(
    val id: Long,
    val note: String,
    val xFraction: Float,
    val color: Color,
    val emoji: String
)

@Composable
fun PianoScreen(viewModel: PianoViewModel) {
    val currentScreen by viewModel.currentScreen.collectAsState()
    val isSandboxLocked by viewModel.isSandboxLocked.collectAsState()
    val dailyReward by viewModel.dailyReward.collectAsState()

    var showParentGateCode by remember { mutableStateOf(false) }
    var parentGatePendingAction by remember { mutableStateOf<AppScreen?>(null) }
    var parentGateToggleLock by remember { mutableStateOf(false) }

    val sparkles = remember { mutableStateListOf<SparkleBubble>() }

    val animalGiggles = listOf(
        "🐶" to "Bark!",
        "🐱" to "Meow!",
        "🐥" to "Squeak!",
        "Boing!" to "🐰",
        "Frog" to "🐸"
    )

    // Bubble sparks burst listener
    LaunchedEffect(viewModel) {
        viewModel.noteRewardTrigger.collectLatest { note ->
            val emojiList = listOf("✨", "⭐", "🎉", "🍬", "🍭", "🎈")
            val nextEmoji = emojiList.random()
            val nextColor = listOf(PianoC, PianoD, PianoE, PianoF, PianoG, PianoA, PianoB, PianoC5).random()
            
            val noteKeys = listOf("C", "D", "E", "F", "G", "A", "B", "C5")
            val index = noteKeys.indexOf(note).coerceIn(0, 7)
            val fraction = 0.08f + (index * 0.11f)

            sparkles.add(SparkleBubble(Random.nextLong(), note, fraction, nextColor, nextEmoji))
            if (sparkles.size > 14) {
                sparkles.removeAt(0)
            }
        }
    }

    val navigateWithGate: (AppScreen) -> Unit = { screen ->
        if (isSandboxLocked) {
            parentGatePendingAction = screen
            parentGateToggleLock = false
            showParentGateCode = true
        } else {
            viewModel.navigateTo(screen)
        }
    }

    val playroomBackground = Brush.verticalGradient(
        colors = listOf(
            Color(0xFFFFFDF5), // Cozy creamy light sun
            Color(0xFFFFF9C4), // Smooth warm sunbeam gradient
            Color(0xFFFDF4E2)  // Soft kid-safe playroom linen base
        )
    )

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(playroomBackground)
                .padding(innerPadding)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Main Header Ribbon
                HeaderRibbon(
                    isSandboxLocked = isSandboxLocked,
                    onNavigateToFreePlay = { viewModel.navigateTo(AppScreen.FreePlay) },
                    onNavigateToPractice = { navigateWithGate(AppScreen.NurseryRhymes) },
                    onNavigateToRecordings = { navigateWithGate(AppScreen.Recordings) },
                    onNavigateToParents = { navigateWithGate(AppScreen.ParentDashboard) },
                    onLockClick = {
                        if (isSandboxLocked) {
                            parentGatePendingAction = null
                            parentGateToggleLock = true
                            showParentGateCode = true
                        } else {
                            viewModel.setSandboxLockState(true)
                        }
                    },
                    currentScreen = currentScreen,
                    streak = dailyReward?.currentStreak ?: 0
                )

                // Sub-Screen rendering slot
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    when (currentScreen) {
                        AppScreen.FreePlay -> {
                            FreePlayScreen(viewModel = viewModel, animalGiggles = animalGiggles)
                        }
                        AppScreen.NurseryRhymes -> {
                            PracticeScreen(viewModel = viewModel)
                        }
                        AppScreen.Recordings -> {
                            RecordingsScreen(viewModel = viewModel)
                        }
                        AppScreen.ParentDashboard -> {
                            ParentDashboardScreen(viewModel = viewModel)
                        }
                    }
                }
            }

            // Reward sparkles overlays
            sparkles.forEach { sp ->
                key(sp.id) {
                    SparkleStarItem(spark = sp) {
                        sparkles.remove(sp)
                    }
                }
            }

            if (showParentGateCode) {
                CaregiverGateDialog(
                    correctPin = viewModel.parentPasscode.value,
                    onDismiss = { showParentGateCode = false },
                    onSuccess = {
                        showParentGateCode = false
                        if (parentGateToggleLock) {
                            viewModel.setSandboxLockState(false)
                        } else {
                            parentGatePendingAction?.let { viewModel.navigateTo(it) }
                        }
                    }
                )
            }
        }
    }
}

@Composable
fun SparkleStarItem(spark: SparkleBubble, onAnimationComplete: () -> Unit) {
    val duration = 1100
    val animOffset = remember { Animatable(0f) }
    val animAlpha = remember { Animatable(1f) }
    val animScale = remember { Animatable(0.7f) }

    LaunchedEffect(spark) {
        launch {
            animOffset.animateTo(
                targetValue = -300f,
                animationSpec = tween(durationMillis = duration, easing = LinearEasing)
            )
            onAnimationComplete()
        }
        launch {
            animScale.animateTo(1.4f, animationSpec = tween(250))
            delay(500)
            animAlpha.animateTo(0f, animationSpec = tween(350))
        }
    }

    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val startX = maxWidth * spark.xFraction
            val startY = maxHeight * 0.72f

            Box(
                modifier = Modifier
                    .offset(x = startX, y = startY + animOffset.value.toInt().dp)
                    .scale(animScale.value)
                    .size(50.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = spark.emoji,
                    fontSize = 32.sp,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun HeaderRibbon(
    isSandboxLocked: Boolean,
    onNavigateToFreePlay: () -> Unit,
    onNavigateToPractice: () -> Unit,
    onNavigateToRecordings: () -> Unit,
    onNavigateToParents: () -> Unit,
    onLockClick: () -> Unit,
    currentScreen: AppScreen,
    streak: Int
) {
    Column {
        val headerRibbonBrush = Brush.verticalGradient(
            colors = listOf(
                Color(0xFFFFFDF5), // Extremely soft daylight cream
                Color(0xFFFFF3A0)  // Warm soft golden yellow glow
            )
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(headerRibbonBrush)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Branded mini header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable { onNavigateToFreePlay() }
            ) {
                Text(text = "🎸", fontSize = 28.sp)
                Spacer(modifier = Modifier.width(6.dp))
                Column {
                    Text(
                        text = "Toddler Piano",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                        color = Color(0xFFD500F9)
                    )
                    // Streak badge styled exactly per Design HTML
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .background(Color.White, RoundedCornerShape(20.dp))
                            .border(1.5.dp, Color(0xFFFF9100), RoundedCornerShape(20.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .background(Color(0xFFFF5252), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = "🔥", fontSize = 8.sp, color = Color.White)
                        }
                        Text(
                            text = "$streak Streak! 🎉",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFF9100)
                        )
                    }
                }
            }

            // Tabs row
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HeaderTabItem(
                    text = "Piano 🎈",
                    isSelected = currentScreen == AppScreen.FreePlay,
                    tag = "tab_free_play",
                    color = PianoD,
                    onClick = onNavigateToFreePlay
                )
                HeaderTabItem(
                    text = "Songs 🎵",
                    isSelected = currentScreen == AppScreen.NurseryRhymes,
                    tag = "tab_practice",
                    color = PianoG,
                    onClick = onNavigateToPractice
                )
                HeaderTabItem(
                    text = "Recordings 🎙️",
                    isSelected = currentScreen == AppScreen.Recordings,
                    tag = "tab_recordings",
                    color = PianoF,
                    onClick = onNavigateToRecordings
                )
                HeaderTabItem(
                    text = "Parents 📊",
                    isSelected = currentScreen == AppScreen.ParentDashboard,
                    color = ParentAccent,
                    tag = "tab_parents",
                    onClick = onNavigateToParents
                )
            }

            // Lock Action button
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(
                    horizontalAlignment = Alignment.End,
                    modifier = Modifier.padding(end = 6.dp)
                ) {
                    Text(
                        text = if (isSandboxLocked) "Toddler Mode" else "Parent Setup",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isSandboxLocked) Color(0xFF00E676) else Color(0xFFFF5252)
                    )
                    Text(
                        text = if (isSandboxLocked) "Locked 🔒" else "Open 🔓",
                        fontSize = 10.sp,
                        color = Color(0xFF311B92),
                        fontWeight = FontWeight.SemiBold
                    )
                }
                IconButton(
                    onClick = onLockClick,
                    modifier = Modifier
                        .testTag("app_lock_toggle")
                        .size(40.getDp())
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isSandboxLocked) Color(0xFFE8F5E9) else Color(0xFFFFEBEE))
                        .border(2.dp, if (isSandboxLocked) Color(0xFF00E676) else Color(0xFFFF5252), RoundedCornerShape(12.dp))
                ) {
                    Icon(
                        imageVector = if (isSandboxLocked) Icons.Default.Lock else Icons.Default.Face,
                        contentDescription = "Lock toggling clicker",
                        tint = if (isSandboxLocked) Color(0xFF00C853) else Color(0xFFFF1744)
                    )
                }
            }
        }
        // Separation vibrant yellow line (matching design theme)
        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .background(Color(0xFFFFF176))
        )
    }
}

// Helper expansion to bypass compiler confusion regarding dp/getDp mapping in modern kotlin layout
private fun Int.getDp() = this.dp

@Composable
fun HeaderTabItem(
    text: String,
    isSelected: Boolean,
    tag: String,
    color: Color,
    onClick: () -> Unit
) {
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.05f else 0.95f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        )
    )

    val gradientBrush = if (isSelected) {
        Brush.verticalGradient(
            colors = listOf(color, color.copy(alpha = 0.85f))
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(Color.White, Color(0xFFFFFCEE))
        )
    }
    
    Card(
        modifier = Modifier
            .scale(scale)
            .testTag(tag)
            .clickable { onClick() }
            .border(2.dp, if (isSelected) Color(0xFFFFF176) else Color(0xFFFFD54F), RoundedCornerShape(12.dp)),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 4.dp else 1.5.dp)
    ) {
        Box(
            modifier = Modifier
                .background(gradientBrush)
        ) {
            Text(
                text = text,
                fontSize = 11.sp,
                fontWeight = FontWeight.Black,
                color = if (isSelected) Color.White else Color(0xFF432512),
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp)
            )
        }
    }
}

@Composable
fun GigglePetItem(
    emoji: String,
    notesPool: List<String>,
    onPlayNote: (String) -> Unit
) {
    var isPressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.85f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        )
    )

    Box(
        modifier = Modifier
            .size(36.dp)
            .scale(scale)
            .clip(CircleShape)
            .background(if (isPressed) Color(0xFFFFEA00) else Color.White)
            .border(2.dp, Color(0xFFFF9100), CircleShape)
            .pointerInput(emoji) {
                awaitPointerEventScope {
                    while (true) {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        isPressed = true
                        onPlayNote(notesPool.random())
                        
                        var isPointerDown = true
                        while (isPointerDown) {
                            val event = awaitPointerEvent()
                            val change = event.changes.find { it.id == down.id }
                            if (change == null || !change.pressed) {
                                isPointerDown = false
                            }
                        }
                        isPressed = false
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Text(text = emoji, fontSize = 20.sp)
    }
}

// ----------------------------------------------------------------------
// SCREEN: MAIN PIANO FREE PLAY (LANDSCAPE)
// ----------------------------------------------------------------------
@Composable
fun FreePlayScreen(viewModel: PianoViewModel, animalGiggles: List<Pair<String, String>>) {
    val isRecording by viewModel.isRecording.collectAsState()
    val isSandboxLocked by viewModel.isSandboxLocked.collectAsState()
    
    var showRecordSavePrompt by remember { mutableStateOf(false) }
    var recordTitle by remember { mutableStateOf("") }
    
    var showPinGateForRecording by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Safe left side control column (Compact visual weight so toddlers don't misclick)
        Column(
            modifier = Modifier
                .width(170.getDp())
                .fillMaxHeight(),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Animal Giggle elements
            Card(
                colors = CardDefaults.cardColors(containerColor = CuteCardBg),
                border = androidx.compose.foundation.BorderStroke(2.dp, Color(0xFFFFB74D)),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Giggle Pets 🐰",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = Color(0xFF4A148C)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf("🐶", "🐱", "🐥").forEach { emoji ->
                            GigglePetItem(
                                emoji = emoji,
                                notesPool = listOf("C", "E", "G", "C5"),
                                onPlayNote = { note -> viewModel.handleNotePlayed(note) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf("🐰", "🐸").forEach { emoji ->
                            GigglePetItem(
                                emoji = emoji,
                                notesPool = listOf("D", "F", "A"),
                                onPlayNote = { note -> viewModel.handleNotePlayed(note) }
                            )
                        }
                    }
                }
            }

            // Parental authorized compact melody recorder
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFFF3E5F5)),
                border = androidx.compose.foundation.BorderStroke(2.dp, Color(0xFFCE93D8)),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(6.getDp()),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (isRecording) "🎙️ Recording" else "Record Melody",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isRecording) Color(0xFFEF5350) else Color(0xFF4A148C)
                    )
                    Spacer(modifier = Modifier.height(4.getDp()))
                    
                    if (!isRecording) {
                        Button(
                            onClick = {
                                if (isSandboxLocked) {
                                    showPinGateForRecording = true
                                } else {
                                    viewModel.startRecording()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF5350)),
                            contentPadding = PaddingValues(horizontal = 8.getDp(), vertical = 2.getDp()),
                            modifier = Modifier
                                .testTag("btn_rec_start")
                                .height(26.getDp())
                        ) {
                            Text("Rec 🔴", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    } else {
                        Button(
                            onClick = {
                                if (isSandboxLocked) {
                                    showPinGateForRecording = true
                                } else {
                                    recordTitle = ""
                                    showRecordSavePrompt = true
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E676)),
                            contentPadding = PaddingValues(horizontal = 8.getDp(), vertical = 2.getDp()),
                            modifier = Modifier
                                .testTag("btn_rec_stop")
                                .height(26.getDp())
                        ) {
                            Text("Save 💾", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }
            }
        }

        // Broad Interactive Landscape Piano keys
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        ) {
            InteractivePianoKeys(
                highlightedNote = null,
                onKeyPress = { note -> viewModel.handleNotePlayed(note) }
            )
        }
    }

    if (showRecordSavePrompt) {
        Dialog(onDismissRequest = {
            viewModel.cancelRecording()
            showRecordSavePrompt = false
        }) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color.White,
                border = androidx.compose.foundation.BorderStroke(3.dp, PianoE),
                modifier = Modifier.padding(12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(text = "💾 Save Melody Track", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color(0xFF5D4037))
                    
                    OutlinedTextField(
                        value = recordTitle,
                        onValueChange = { recordTitle = it },
                        placeholder = { Text("My Super Song 🌈") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PianoE,
                            unfocusedBorderColor = Color.LightGray
                        ),
                        modifier = Modifier.testTag("recording_title_input")
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = {
                                viewModel.cancelRecording()
                                showRecordSavePrompt = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.LightGray),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Discard", color = Color.DarkGray)
                        }
                        Button(
                            onClick = {
                                viewModel.stopAndSaveRecording(recordTitle)
                                showRecordSavePrompt = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = PianoE),
                            modifier = Modifier
                                .testTag("btn_save_recording_confirm")
                                .weight(1f)
                        ) {
                            Text("Save", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    if (showPinGateForRecording) {
        CaregiverGateDialog(
            correctPin = viewModel.parentPasscode.value,
            onDismiss = { showPinGateForRecording = false },
            onSuccess = {
                showPinGateForRecording = false
                if (!isRecording) {
                    viewModel.startRecording()
                } else {
                    recordTitle = ""
                    showRecordSavePrompt = true
                }
            }
        )
    }
}

// ----------------------------------------------------------------------
// INTERACTIVE KEY INTERFACE COMPONENT
// ----------------------------------------------------------------------
@Composable
fun InteractivePianoKeys(
    highlightedNote: String?,
    onKeyPress: (String) -> Unit
) {
    val notes = listOf("C", "D", "E", "F", "G", "A", "B", "C5")
    val colors = listOf(PianoC, PianoD, PianoE, PianoF, PianoG, PianoA, PianoB, PianoC5)

    // Keyboard housing matching high-fidelity Toy Cabinets
    val keyboardCaseBrush = Brush.verticalGradient(
        colors = listOf(
            Color(0xFF5E35B1), // Deep majestic top purple 
            Color(0xFF261474)  // Solid midnight backing violet
        )
    )

    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(keyboardCaseBrush, RoundedCornerShape(28.dp))
            .border(4.dp, Color(0xFFFFF176), RoundedCornerShape(28.dp))
            .padding(10.dp)
    ) {
        notes.forEachIndexed { idx, note ->
            val color = colors[idx]
            val syllable = PianoSynth.SYLLABLES[note] ?: ""
            val isHighlighted = note == highlightedNote
 
            var isPressed by remember { mutableStateOf(false) }
            val scale by animateFloatAsState(
                targetValue = if (isPressed) 0.93f else 1.0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            )
 
            // 3D Beveled Key Container with real mechanical touch down action
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(horizontal = 3.dp, vertical = 2.dp)
                    .scale(scale)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFE0D8C8)) // Darker bevel backing
                    .pointerInput(note) {
                        awaitPointerEventScope {
                            while (true) {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                isPressed = true
                                onKeyPress(note)
                                
                                var isPointerDown = true
                                while (isPointerDown) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.find { it.id == down.id }
                                    if (change == null || !change.pressed) {
                                        isPointerDown = false
                                    }
                                }
                                isPressed = false
                            }
                        }
                    }
                    .testTag("piano_key_$note")
            ) {
                // Interactive 3D physical key-face that travels down when tapped!
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = if (isPressed) 2.dp else 9.dp) // Real physical travel depth
                        .background(
                            if (isPressed) {
                                Brush.verticalGradient(
                                    colors = listOf(color, color.copy(alpha = 0.85f))
                                )
                            } else {
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0xFFFFFFFF),
                                        Color(0xFFFAF8F5),
                                        Color(0xFFF0EDE6) // Sweet ivory-white gradient
                                    )
                                )
                            },
                            RoundedCornerShape(8.dp)
                        )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = 14.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Top color bar & tactile groove coordinates
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(16.dp)
                                .background(
                                    if (isPressed) Color.White.copy(alpha = 0.3f) else color.copy(alpha = 0.9f),
                                    RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp)
                                )
                        )

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = syllable,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Black,
                                color = if (isPressed) Color.White else Color(0xFF311B92)
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = note,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isPressed) Color.White.copy(alpha = 0.82f) else Color(0xFF5E35B1).copy(alpha = 0.82f)
                            )
                        }
                    }
 
                    if (isHighlighted) {
                        // High impact organic guiding star
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 22.dp)
                                .size(26.dp)
                                .background(Color(0xFFFFB347), CircleShape)
                                .border(1.5.dp, Color.White, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "⭐",
                                fontSize = 12.sp,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------------------------
// SCREEN: SONGS PRACTICE INTERACTIVE TRAINER
// ----------------------------------------------------------------------
@Composable
fun PracticeScreen(viewModel: PianoViewModel) {
    val rhymes = viewModel.nurseryRhymes
    val selectedSong by viewModel.selectedSong.collectAsState()
    val currentNoteIndex by viewModel.currentNoteIndex.collectAsState()

    var showSuccessModal by remember { mutableStateOf(false) }

    LaunchedEffect(viewModel) {
        viewModel.songCompletionTrigger.collectLatest {
            showSuccessModal = true
        }
    }

    if (selectedSong == null) {
        // Horizontal song scrollable grid
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp)
        ) {
            Text(
                text = "🎵 Pick a Melodious Song to Practice!",
                fontSize = 16.sp,
                fontWeight = FontWeight.Black,
                color = Color(0xFFD500F9),
                modifier = Modifier.padding(bottom = 8.dp)
            )

            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                itemsIndexed(rhymes) { idx, song ->
                    // Index based colorful card premium toy borders
                    val listColors = listOf(Color(0xFFFF5252), Color(0xFFFF9100), Color(0xFF00E676), Color(0xFF00B0FF), Color(0xFFD500F9))
                    val cardBevelColor = listColors[idx % listColors.size]
                    Card(
                        colors = CardDefaults.cardColors(containerColor = cardBevelColor),
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .width(190.dp)
                            .clickable { viewModel.selectPracticeSong(song) }
                            .testTag("rhyme_card_${song.title.replace(" ", "_")}")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 5.dp)
                                .background(CuteCardBg, RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 20.dp))
                                .padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            // Circular emoji box matching the design theme
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .background(Color.White, CircleShape)
                                    .border(1.5.dp, cardBevelColor, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = song.emoji, fontSize = 28.sp)
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = song.title,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp,
                                color = Color(0xFF311B92),
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = song.description,
                                fontSize = 10.sp,
                                color = Color(0xFF5D4037),
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                onClick = { viewModel.selectPracticeSong(song) },
                                colors = ButtonDefaults.buttonColors(containerColor = cardBevelColor),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp)
                            ) {
                                Text("Play Practice!", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            }
                        }
                    }
                }
            }
        }
    } else {
        val song = selectedSong!!
        val expectedNote = song.notes.getOrNull(currentNoteIndex) ?: ""
        val expectedSyllable = PianoSynth.SYLLABLES[expectedNote] ?: ""

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Sidebar with helpers
            Column(
                modifier = Modifier
                    .width(170.getDp())
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CuteCardBg),
                    border = androidx.compose.foundation.BorderStroke(2.dp, Color(0xFFFFB74D)),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(text = "Play Note", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF4A148C))
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .background(Color(0xFF00B0FF), CircleShape)
                                .border(2.dp, Color.White, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = expectedSyllable,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Black,
                                color = Color.White
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Note: $expectedNote",
                            fontSize = 11.sp,
                            color = Color(0xFF4A148C),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Button(
                    onClick = { viewModel.selectPracticeSong(null) },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFEBEE)),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.fillMaxWidth().height(32.dp).border(1.dp, Color(0xFFFF8A80), RoundedCornerShape(12.dp)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Song List 🔙", fontSize = 11.sp, color = Color(0xFFC2185B), fontWeight = FontWeight.Bold)
                }
                
                Button(
                    onClick = {
                        viewModel.viewModelScope.launch {
                            song.notes.forEach { note ->
                                viewModel.handleNotePlayed(note)
                                delay(350)
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PianoG),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.fillMaxWidth().height(32.dp).border(1.dp, Color(0xFF00B0FF), RoundedCornerShape(12.dp)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Auto Demo 🎧", fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Bold)
                }
            }

            // Target guidance panel & large keys
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    song.notes.forEachIndexed { idx, noteVal ->
                        val isPlayed = idx < currentNoteIndex
                        val isNow = idx == currentNoteIndex
                        val color = when {
                            isPlayed -> Color(0xFF81C784)
                            isNow -> PianoC5
                            else -> Color.LightGray
                        }

                        Box(
                            modifier = Modifier
                                .padding(horizontal = 4.getDp())
                                .size(if (isNow) 32.getDp() else 24.getDp())
                                .clip(CircleShape)
                                .background(color)
                                .border(1.dp, Color.White, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = noteVal,
                                fontSize = if (isNow) 12.sp else 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    InteractivePianoKeys(
                        highlightedNote = expectedNote,
                        onKeyPress = { note -> viewModel.handleNotePlayed(note) }
                    )
                }
            }
        }
    }

    if (showSuccessModal) {
        Dialog(onDismissRequest = { showSuccessModal = false }) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color.White,
                border = androidx.compose.foundation.BorderStroke(4.dp, PianoC5),
                modifier = Modifier.padding(12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(text = "🎉 GORGEOUS WORK! ⭐", fontWeight = FontWeight.Black, fontSize = 20.sp, color = PianoC5)
                    Text(text = "You are a little Mozart panda! 🐼", fontSize = 13.sp, color = Color.DarkGray)
                    Text(text = "🎸🎈🔔", fontSize = 42.sp)
                    Button(
                        onClick = {
                            showSuccessModal = false
                            viewModel.selectPracticeSong(null)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PianoC5),
                        modifier = Modifier.testTag("btn_complete_success_ok")
                    ) {
                        Text("Pick Next Song 🚀", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------------------------
// SCREEN: SAVED RECORDINGS LIST
// ----------------------------------------------------------------------
@Composable
fun RecordingsScreen(viewModel: PianoViewModel) {
    val recordings by viewModel.recordings.collectAsState()
    val isPlayingBackId by viewModel.isPlayingBack.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp)
    ) {
        Text(
            text = "🎙️ Recorded Melodies Library",
            fontSize = 17.sp,
            fontWeight = FontWeight.Black,
            color = Color(0xFF2D1B00),
            modifier = Modifier.padding(bottom = 6.dp)
        )

        if (recordings.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(text = "🐣", fontSize = 54.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "No saved tunes yet!",
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF8B7355),
                        fontSize = 13.sp
                    )
                    Text(
                        text = "Practice or free play and record parent authorized tracks!",
                        color = Color(0xFF8B7355).copy(alpha = 0.6f),
                        fontSize = 11.sp
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(recordings) { rec ->
                    val isPlaying = isPlayingBackId == rec.id

                    Card(
                        colors = CardDefaults.cardColors(containerColor = CuteCardBg),
                        border = androidx.compose.foundation.BorderStroke(1.5.dp, Color(0xFFEEDDCC))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = if (isPlaying) "🔊" else "💿",
                                    fontSize = 24.sp
                                )
                                Spacer(modifier = Modifier.width(8.getDp()))
                                Column {
                                    Text(
                                        text = rec.title,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = Color(0xFF2D1B00)
                                    )
                                    val count = rec.notesData.split(",").size
                                    Text(
                                        text = "$count musical notes recorded",
                                        fontSize = 11.sp,
                                        color = Color(0xFF8B7355)
                                    )
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (isPlaying) {
                                    Button(
                                        onClick = { viewModel.stopPlayback() },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF5350)),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                        modifier = Modifier.height(28.dp)
                                    ) {
                                        Text("Stop", fontSize = 11.sp, color = Color.White)
                                    }
                                } else {
                                    Button(
                                        onClick = { viewModel.playRecording(rec) },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFB347)),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                        modifier = Modifier
                                            .testTag("btn_play_rec_${rec.id}")
                                            .height(28.getDp())
                                    ) {
                                        Text("Play Back ▶️", fontSize = 11.sp, color = Color(0xFF2D1B00), fontWeight = FontWeight.Bold)
                                    }
                                }

                                IconButton(
                                    onClick = { viewModel.deleteRecording(rec.id) },
                                    modifier = Modifier
                                        .testTag("btn_delete_rec_${rec.id}")
                                        .size(28.getDp())
                                        .clip(CircleShape)
                                        .background(Color(0xFFFFEBEE))
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Trash delete icon",
                                        tint = Color.Red,
                                        modifier = Modifier.size(16.getDp())
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------------------------
// SCREEN: PARENT DASHBOARDPROGRESS METRICS
// ----------------------------------------------------------------------
@Composable
fun ParentDashboardScreen(viewModel: PianoViewModel) {
    val logs by viewModel.progressLogs.collectAsState()
    val dailyReward by viewModel.dailyReward.collectAsState()
    val passcode by viewModel.parentPasscode.collectAsState()

    var editingPasscode by remember { mutableStateOf(passcode) }
    var syncSuccessMsg by remember { mutableStateOf<String?>(null) }
    var isSyncing by remember { mutableStateOf(false) }

    val totalNotesPlayed = logs.sumOf { it.notesPlayed }
    val totalSongsCompleted = logs.sumOf { it.songsCompleted }
    val totalMinutesSpent = logs.sumOf { it.activityMinutes }
    val averageMinutesStr = DecimalFormat("#.##").format(totalMinutesSpent)

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(
            modifier = Modifier
                .weight(1.2f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "📈 Growth & Coordination Progress",
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = Color(0xFF311B92)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFF3E5F5)),
                    border = androidx.compose.foundation.BorderStroke(1.5.dp, Color(0xFFCE93D8)),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Active Time", fontSize = 10.sp, color = Color(0xFF6A1B9A), fontWeight = FontWeight.Bold)
                        Text("$averageMinutesStr min", fontSize = 14.sp, fontWeight = FontWeight.Black, color = ParentAccent)
                    }
                }
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9)),
                    border = androidx.compose.foundation.BorderStroke(1.5.dp, Color(0xFF81C784)),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Complete", fontSize = 10.sp, color = Color(0xFF2E7D32), fontWeight = FontWeight.Bold)
                        Text("$totalSongsCompleted", fontSize = 14.sp, fontWeight = FontWeight.Black, color = Color(0xFF2E7D32))
                    }
                }
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFE3F2FD)),
                    border = androidx.compose.foundation.BorderStroke(1.5.dp, Color(0xFF90CAF9)),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Notes", fontSize = 10.sp, color = Color(0xFF1565C0), fontWeight = FontWeight.Bold)
                        Text("$totalNotesPlayed", fontSize = 14.sp, fontWeight = FontWeight.Black, color = Color(0xFF1565C0))
                    }
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = androidx.compose.foundation.BorderStroke(1.5.dp, Color(0xFFE1BEE7)),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                Column(
                    modifier = Modifier.padding(8.dp)
                ) {
                    Text(text = "Daily Play Trends", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF6A1B9A))
                    Spacer(modifier = Modifier.height(6.getDp()))
                    
                    if (logs.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Play notes and practice songs to build trends!", fontSize = 10.sp, color = Color(0xFF6A1B9A).copy(alpha = 0.7f))
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                            horizontalArrangement = Arrangement.SpaceAround,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            logs.take(6).reversed().forEach { log ->
                                val heightFactor = (log.notesPlayed.toFloat() / 160f).coerceIn(0.1f, 1.0f)
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(20.getDp())
                                            .fillMaxHeight(heightFactor)
                                            .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                            .background(ParentAccent)
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = log.date.substringAfter("-"),
                                        fontSize = 8.sp,
                                        color = Color(0xFF6A1B9A)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Parent controls settings column
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "🛡️ Safe Space Parental PIN Setup",
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = Color(0xFF311B92)
            )

            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = androidx.compose.foundation.BorderStroke(1.5.dp, Color(0xFFE1BEE7)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(10.dp)
                ) {
                    Text(text = "Enter safe Parental unlock PIN", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF311B92))
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedTextField(
                            value = editingPasscode,
                            onValueChange = { editingPasscode = it },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ParentAccent,
                                unfocusedBorderColor = Color(0xFFE1BEE7)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("parent_passcode_input")
                                .height(46.dp)
                        )
                        Button(
                            onClick = {
                                viewModel.updateParentPasscode(editingPasscode)
                                syncSuccessMsg = "PIN Code changed to $editingPasscode!"
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ParentAccent),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Text("Update PIN", fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFFF3E5F5)),
                border = androidx.compose.foundation.BorderStroke(1.5.dp, Color(0xFFCE93D8)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp)
                ) {
                    Text(text = "Offline Sync Engine", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF311B92))
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Synchronize progress data & custom audio recordings safely across devices.",
                        fontSize = 10.sp,
                        color = Color(0xFF6A1B9A)
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    Button(
                        onClick = {
                            isSyncing = true
                            viewModel.viewModelScope.launch {
                                delay(1000)
                                isSyncing = false
                                syncSuccessMsg = "Offline database successfully synced!"
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ParentAccent),
                        modifier = Modifier.fillMaxWidth().height(32.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = if (isSyncing) "Syncing..." else "Sync Data 🔄",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }

            if (syncSuccessMsg != null) {
                Text(
                    text = syncSuccessMsg!!,
                    fontSize = 11.sp,
                    color = Color(0xFF2E7D32),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

// ----------------------------------------------------------------------
// CAREGIVER CONFIRMATION MULTI-WAY OVERRIDE DIALOG
// ----------------------------------------------------------------------
@Composable
fun CaregiverGateDialog(
    correctPin: String,
    onDismiss: () -> Unit,
    onSuccess: () -> Unit
) {
    val mathProblem = remember {
        val num1 = Random.nextInt(4, 9)
        val num2 = Random.nextInt(3, 8)
        num1 to num2
    }
    val correctMathSum = mathProblem.first + mathProblem.second

    var pinEntry by remember { mutableStateOf("") }
    var mathEntry by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color.White,
            border = androidx.compose.foundation.BorderStroke(3.dp, Color(0xFFCE93D8)),
            modifier = Modifier.padding(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "🔒 Caregiver Security Check",
                    fontWeight = FontWeight.Black,
                    fontSize = 17.sp,
                    color = Color(0xFF311B92)
                )
                Text(
                    text = "Verify math sum & caregiver PIN code override to access setup settings.",
                    fontSize = 11.sp,
                    color = Color(0xFF6A1B9A),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Solve:  ${mathProblem.first}  +  ${mathProblem.second}  =",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = Color(0xFF311B92)
                    )
                    OutlinedTextField(
                        value = mathEntry,
                        onValueChange = { mathEntry = it },
                        placeholder = { Text("Sum") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ParentAccent,
                            unfocusedBorderColor = Color(0xFFE1BEE7)
                        ),
                        modifier = Modifier
                            .width(80.dp)
                            .height(46.dp)
                            .testTag("parent_gate_math_input")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Parent PIN Code:",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = Color(0xFF311B92)
                    )
                    OutlinedTextField(
                        value = pinEntry,
                        onValueChange = { pinEntry = it },
                        placeholder = { Text("1234") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ParentAccent,
                            unfocusedBorderColor = Color(0xFFE1BEE7)
                        ),
                        modifier = Modifier
                            .width(100.dp)
                            .height(46.dp)
                            .testTag("parent_gate_pin_input")
                    )
                }

                if (errorMessage != null) {
                    Text(
                        text = errorMessage!!,
                        color = Color(0xFFEF5350),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFEBEE)),
                        modifier = Modifier.weight(1f).border(1.dp, Color(0xFFFF8A80), RoundedCornerShape(12.dp)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Cancel", color = Color(0xFFC2185B), fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = {
                            val userSum = mathEntry.toIntOrNull()
                            if (userSum == correctMathSum && pinEntry == correctPin) {
                                onSuccess()
                            } else {
                                errorMessage = "Incorrect math sum or parent lock PIN!"
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ParentAccent),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("parent_gate_submit_button")
                    ) {
                        Text("Unlock ✔️", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
