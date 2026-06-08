package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.*
import com.example.ui.LifeDashViewModel
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.MintGreen
import com.example.ui.theme.LightMint
import com.example.ui.theme.FireOrange
import com.example.ui.theme.BorderColor
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                LifeDashApp()
            }
        }
    }
}

enum class Tab(val title: String) {
    HOME("Home"),
    STATS("Stats"),
    PROFILE("Profile")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LifeDashApp() {
    val viewModel: LifeDashViewModel = viewModel()
    
    var currentTab by remember { mutableStateOf(Tab.HOME) }
    
    val selectedDate by viewModel.selectedDate.collectAsStateWithLifecycle()
    val habits by viewModel.activeHabits.collectAsStateWithLifecycle()
    val logs by viewModel.allLogs.collectAsStateWithLifecycle()
    val moods by viewModel.allMoodEntries.collectAsStateWithLifecycle()
    val streak by viewModel.currentStreak.collectAsStateWithLifecycle()
    val bestStreak by viewModel.bestStreak.collectAsStateWithLifecycle()
    val userName by viewModel.userName.collectAsStateWithLifecycle()
    val userCountry by viewModel.userCountry.collectAsStateWithLifecycle()
    val dailyGoal by viewModel.dailyGoal.collectAsStateWithLifecycle()
    val overallRate by viewModel.overallCompletionRate.collectAsStateWithLifecycle()

    var showAddHabitDialog by remember { mutableStateOf(false) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 8.dp
            ) {
                NavigationBarItem(
                    selected = currentTab == Tab.HOME,
                    onClick = { currentTab = Tab.HOME },
                    icon = { 
                        Icon(
                            imageVector = if (currentTab == Tab.HOME) Icons.Filled.CheckCircle else Icons.Outlined.CheckCircle, 
                            contentDescription = "Home"
                        ) 
                    },
                    label = { Text("Home") }
                )
                NavigationBarItem(
                    selected = currentTab == Tab.STATS,
                    onClick = { currentTab = Tab.STATS },
                    icon = { 
                        Icon(
                            imageVector = if (currentTab == Tab.STATS) Icons.Filled.BarChart else Icons.Outlined.BarChart, 
                            contentDescription = "Stats"
                        ) 
                    },
                    label = { Text("Stats") }
                )
                NavigationBarItem(
                    selected = currentTab == Tab.PROFILE,
                    onClick = { currentTab = Tab.PROFILE },
                    icon = { 
                        Icon(
                            imageVector = if (currentTab == Tab.PROFILE) Icons.Filled.Person else Icons.Outlined.Person, 
                            contentDescription = "Profile"
                        ) 
                    },
                    label = { Text("Profile") }
                )
            }
        },
        floatingActionButton = {
            if (currentTab == Tab.HOME) {
                FloatingActionButton(
                    onClick = { showAddHabitDialog = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(imageVector = Icons.Filled.Add, contentDescription = "Add Habit")
                }
            }
        },
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
        ) {
            when (currentTab) {
                Tab.HOME -> {
                    HomeScreen(
                        viewModel = viewModel,
                        userName = userName,
                        userCountry = userCountry,
                        selectedDate = selectedDate,
                        habits = habits,
                        logs = logs,
                        moods = moods,
                        streak = streak
                    )
                }
                Tab.STATS -> {
                    StatsScreen(
                        habits = habits,
                        logs = logs,
                        moods = moods,
                        streak = streak,
                        bestStreak = bestStreak,
                        overallRate = overallRate,
                        dailyGoal = dailyGoal
                    )
                }
                Tab.PROFILE -> {
                    ProfileScreen(
                        viewModel = viewModel,
                        userName = userName,
                        userCountry = userCountry,
                        dailyGoal = dailyGoal
                    )
                }
            }

            if (showAddHabitDialog) {
                AddHabitDialog(
                    onDismiss = { showAddHabitDialog = false },
                    onConfirm = { name, category, description ->
                        viewModel.addHabit(name, category, description)
                        showAddHabitDialog = false
                    }
                )
            }
        }
    }
}

// --- HOME TAB SCREEN ---
@Composable
fun HomeScreen(
    viewModel: LifeDashViewModel,
    userName: String,
    userCountry: String,
    selectedDate: String,
    habits: List<Habit>,
    logs: List<HabitLog>,
    moods: List<MoodEntry>,
    streak: Int
) {
    val dateLogs = logs.filter { it.date == selectedDate && it.completed }
    val totalHabits = habits.size
    val progress = if (totalHabits > 0) dateLogs.size.toFloat() / totalHabits else 0f
    
    val selectedMood = moods.find { it.date == selectedDate }

    // USA/UK/Australia flags indicator
    val countryFlag = when (userCountry.uppercase()) {
        "USA", "US" -> "🇺🇸 USA"
        "UK", "GB" -> "🇬🇧 UK"
        "AUSTRALIA", "AU" -> "🇦🇺 Australia"
        else -> "🇺🇸 USA"
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // 1. Header (Welcome + Streak Counter + Country Pill)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Hey, $userName! 👋",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                        color = LightMint,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = countryFlag,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldGreen,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                
                // Fire Streak counter explicitly styled
                Surface(
                    color = LightMint,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.5.dp, MintGreen),
                    modifier = Modifier.padding(start = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "🔥 $streak",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = FireOrange
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "days",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // 2. Beautiful Row of 5 Calendar Tappable Dates
        item {
            DateSelectorRow(
                selectedDate = selectedDate,
                onDateSelected = { viewModel.setSelectedDate(it) },
                viewModel = viewModel
            )
        }

        // 3. Progress card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = viewModel.formatDisplayDate(selectedDate),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${(progress * 100).toInt()}% Done",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = EmeraldGreen
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(5.dp)),
                        color = EmeraldGreen,
                        trackColor = LightMint,
                    )
                    
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    val encouragementText = when {
                        progress == 1f -> "Outstanding! 🌟 Perfect Day!"
                        progress >= 0.6f -> "Great progress! Keep active!"
                        progress > 0f -> "Off to a good start! Spark it up!"
                        else -> "No habits ticked off. Make small efforts!"
                    }
                    
                    Text(
                        text = "$encouragementText (${dateLogs.size} of $totalHabits completed)",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                    )
                }
            }
        }

        // 4. Mood Tracker 5 Circular Emojis
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, BorderColor)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Track Your Mood on This Day",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.align(Alignment.Start)
                    )
                    
                    Spacer(modifier = Modifier.height(14.dp))
                    
                    val moodEmojis = listOf(
                        Triple(1, "😢", "Awful"),
                        Triple(2, "🙁", "Bad"),
                        Triple(3, "😐", "Neutral"),
                        Triple(4, "🙂", "Good"),
                        Triple(5, "😄", "Great")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        moodEmojis.forEach { (index, emoji, label) ->
                            val isSelected = selectedMood?.moodIndex == index
                            
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(
                                        if (isSelected) EmeraldGreen.copy(alpha = 0.12f)
                                        else Color.Transparent
                                    )
                                    .border(
                                        width = if (isSelected) 1.5.dp else 0.dp,
                                        color = if (isSelected) EmeraldGreen else Color.Transparent,
                                        shape = RoundedCornerShape(16.dp)
                                    )
                                    .clickable {
                                        if (isSelected) {
                                            viewModel.removeMood(selectedDate)
                                        } else {
                                            viewModel.logMood(selectedDate, index, selectedMood?.note ?: "")
                                        }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = emoji,
                                    fontSize = if (isSelected) 36.sp else 28.sp,
                                    modifier = Modifier.animateContentSize()
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) EmeraldGreen else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    var noteValue by remember(selectedDate, selectedMood) {
                        mutableStateOf(selectedMood?.note ?: "")
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = noteValue,
                            onValueChange = { noteValue = it },
                            placeholder = {
                                Text(
                                    text = if (selectedMood == null) "Select a mood emoji above to reflect..."
                                           else "Add daily reflection note..."
                                )
                            },
                            enabled = selectedMood != null,
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = EmeraldGreen,
                                cursorColor = EmeraldGreen,
                                disabledBorderColor = BorderColor.copy(alpha = 0.5f),
                                disabledTextColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                                disabledPlaceholderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                            ),
                            shape = RoundedCornerShape(12.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        IconButton(
                            onClick = {
                                if (selectedMood != null) {
                                    viewModel.logMood(selectedDate, selectedMood.moodIndex, noteValue)
                                }
                            },
                            enabled = selectedMood != null,
                            modifier = Modifier
                                .background(
                                    if (selectedMood != null) LightMint else LightMint.copy(alpha = 0.3f),
                                    RoundedCornerShape(12.dp)
                                )
                                .size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = "Save Note",
                                tint = if (selectedMood != null) EmeraldGreen else EmeraldGreen.copy(alpha = 0.4f)
                            )
                        }
                    }
                }
            }
        }

        // 5. Title for checklist section
        item {
            Text(
                text = "Today's Habit Checklist",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        // 6. Habit Checklist Content
        if (habits.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Assignment,
                        contentDescription = "Empty Habits list",
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Build Your Lifestyle Dash",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Tap '+' to declare a routine to conquer consistently.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            items(habits) { habit ->
                val isCompleted = logs.any { it.habitId == habit.id && it.date == selectedDate && it.completed }
                HabitItemRow(
                    habit = habit,
                    isCompleted = isCompleted,
                    onToggleCompletion = {
                        viewModel.toggleHabitCompletion(habit.id, selectedDate, isCompleted)
                    },
                    onDelete = {
                        viewModel.deleteHabit(habit)
                    }
                )
            }
        }
    }
}

// Help resolve dateLogs.size issue on compiler
inline val List<HabitLog>.dateLogsSize: Int
    get() = this.size

// --- DATE SELECTOR ROW COMPOSABLE ---
@Composable
fun DateSelectorRow(
    selectedDate: String,
    onDateSelected: (String) -> Unit,
    viewModel: LifeDashViewModel
) {
    val dateList = remember {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val list = mutableListOf<String>()
        val cal = Calendar.getInstance()
        // Today and 4 previous days
        for (i in 0 until 5) {
            list.add(sdf.format(cal.time))
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }
        list // List has today at 0, yesterday at 1, etc. sorted descending
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        dateList.forEach { dateStr ->
            val isSelected = dateStr == selectedDate
            
            // Format labels
            val (dayNum, dayLabel) = remember(dateStr) {
                try {
                    val sdfIn = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                    val date = sdfIn.parse(dateStr) ?: Date()
                    val cal = Calendar.getInstance().apply { time = date }
                    
                    val dayFormat = SimpleDateFormat("d", Locale.US)
                    val labelFormat = SimpleDateFormat("E", Locale.US)
                    
                    Pair(dayFormat.format(date), labelFormat.format(date))
                } catch (e: Exception) {
                    Pair("0", "Day")
                }
            }

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (isSelected) EmeraldGreen else MaterialTheme.colorScheme.surface
                ),
                shape = RoundedCornerShape(16.dp),
                border = if (!isSelected) BorderStroke(1.dp, BorderColor) else null,
                modifier = Modifier
                    .width(62.dp)
                    .clickable { onDateSelected(dateStr) }
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = dayLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = dayNum,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

// --- HABIT CHECKLIST ITEM COMPOSABLE ---
@Composable
fun HabitItemRow(
    habit: Habit,
    isCompleted: Boolean,
    onToggleCompletion: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isCompleted) LightMint else MaterialTheme.colorScheme.surface
        ),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, if (isCompleted) MintGreen else BorderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Checkbox indicator
            IconButton(
                onClick = onToggleCompletion,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = if (isCompleted) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                    contentDescription = if (isCompleted) "Completed" else "Incomplete",
                    tint = if (isCompleted) EmeraldGreen else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                    modifier = Modifier.size(28.dp)
                )
            }
            
            Spacer(modifier = Modifier.width(12.dp))
            
            // Habit details
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = habit.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (habit.description.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = habit.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                // Category Tag
                Surface(
                    color = if (isCompleted) Color.White else LightMint,
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = habit.category,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = EmeraldGreen,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            
            // Delete habit action
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = "Delete Habit",
                    tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

// --- STATS TAB SCREEN ---
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StatsScreen(
    habits: List<Habit>,
    logs: List<HabitLog>,
    moods: List<MoodEntry>,
    streak: Int,
    bestStreak: Int,
    overallRate: Float,
    dailyGoal: Int
) {
    val totalChecked = logs.size
    val averageMood = remember(moods) {
        if (moods.isEmpty()) 0f
        else moods.map { it.moodIndex }.average().toFloat()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Stats General Title
        item {
            Text(
                text = "LifeDash Performance Insights",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        // Stats summary cards grid
        item {
            val past7Days = remember(logs) {
                val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                val list = mutableListOf<String>()
                val cal = Calendar.getInstance()
                for (i in 0 until 7) {
                    list.add(sdf.format(cal.time))
                    cal.add(Calendar.DAY_OF_YEAR, -1)
                }
                list
            }
            val doneThisWeek = remember(logs) {
                logs.filter { it.date in past7Days && it.completed }.size
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                maxItemsInEachRow = 2
            ) {
                // Streak Card
                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, BorderColor)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Icon(imageVector = Icons.Filled.LocalFireDepartment, contentDescription = "Streak", tint = FireOrange)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(text = "🔥 $streak days", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                        Text(text = "Current Streak", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(text = "Record best: 🔥 $bestStreak", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = EmeraldGreen)
                    }
                }

                // Completion Cardinal
                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, BorderColor)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Icon(imageVector = Icons.Filled.AssignmentTurnedIn, contentDescription = "Rate", tint = EmeraldGreen)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(text = "${(overallRate * 100).toInt()}%", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                        Text(text = "Completion Rate", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(text = "$totalChecked total ticks", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = EmeraldGreen)
                    }
                }

                // Weekly Achievements Card
                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, BorderColor)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Icon(imageVector = Icons.Filled.DateRange, contentDescription = "Weekly completed", tint = EmeraldGreen)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(text = "$doneThisWeek habits", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                        Text(text = "Done This Week", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(text = "Goal progress tracker", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = EmeraldGreen)
                    }
                }
            }
        }

        // Custom drawn Canvas Weekly Habit Completion Chart
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, BorderColor)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Last 5 Days Completion Ratio",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    // Render simple custom bar values using native Jetpack Compose rows to ensure reliability and perfection
                    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                    val days = remember {
                        val list = mutableListOf<String>()
                        val cal = Calendar.getInstance()
                        for (i in 0 until 5) {
                            list.add(sdf.format(cal.time))
                            cal.add(Calendar.DAY_OF_YEAR, -1)
                        }
                        list.reversed() // Left to Right chronologically
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .padding(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        days.forEach { dayStr ->
                            val activeLogsCount = logs.filter { it.date == dayStr && it.completed }.size
                            val totalHabitsCount = maxOf(habits.size, 1)
                            val completionFraction = activeLogsCount.toFloat() / totalHabitsCount.toFloat()
                            
                            val displayLabel = remember(dayStr) {
                                try {
                                    val date = sdf.parse(dayStr) ?: Date()
                                    SimpleDateFormat("EEE", Locale.US).format(date)
                                } catch (e: Exception) { "Day" }
                            }

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "${(completionFraction * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = EmeraldGreen
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                // Custom bar block
                                val barHeight = (completionFraction * 80).coerceIn(4f, 80f).dp
                                Box(
                                    modifier = Modifier
                                        .width(22.dp)
                                        .height(barHeight)
                                        .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                        .background(
                                            Brush.verticalGradient(
                                                colors = listOf(MintGreen, EmeraldGreen)
                                            )
                                        )
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = displayLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Emotional Analysis Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, BorderColor)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Emotional Analytics",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (averageMood > 0f) "Average mood: ${"%.1f".format(averageMood)} / 5.0" else "No mood logged yet",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Keep reflecting each day to build an accurate personal emotional overview map.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            )
                        }
                        
                        // Emoji representation of average
                        val moodRepresentingEmoji = when {
                            averageMood >= 4.5f -> "😄 Great"
                            averageMood >= 3.5f -> "🙂 Good"
                            averageMood >= 2.5f -> "😐 Neutral"
                            averageMood >= 1.5f -> "🙁 Bad"
                            averageMood > 0f -> "😢 Awful"
                            else -> "—"
                        }
                        
                        Surface(
                            color = LightMint,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = moodRepresentingEmoji,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldGreen,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

// --- PROFILE TAB SCREEN ---
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    viewModel: LifeDashViewModel,
    userName: String,
    userCountry: String,
    dailyGoal: Int
) {
    var nameInput by remember { mutableStateOf(userName) }
    var selectedCountry by remember { mutableStateOf(userCountry) }
    var goalInput by remember { mutableStateOf(dailyGoal.toString()) }

    var saveConfirmationMessage by remember { mutableStateOf("") }

    val countries = listOf("USA", "UK", "Australia")

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Section Title
        item {
            Text(
                text = "My LifeDash Settings",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        // Profile Avatar Representation
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(90.dp)
                        .clip(CircleShape)
                        .background(LightMint),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (userName.isNotEmpty()) userName.take(1).uppercase() else "C",
                        fontSize = 36.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = EmeraldGreen
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = userName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Input Fields Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, BorderColor)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(text = "Modify Credentials", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(12.dp))

                    // Name Input
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text("Display Name") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = EmeraldGreen,
                            focusedLabelColor = EmeraldGreen,
                            cursorColor = EmeraldGreen
                        )
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Country Selection
                    Text(
                        text = "Current Country Setup",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        countries.forEach { country ->
                            val isSelected = country.uppercase() == selectedCountry.uppercase()
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { selectedCountry = country },
                                color = if (isSelected) EmeraldGreen else LightMint,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = country,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) Color.White else EmeraldGreen,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 10.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Daily Goals Input
                    OutlinedTextField(
                        value = goalInput,
                        onValueChange = { goalInput = it },
                        label = { Text("Daily Complete Habit Goal") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = EmeraldGreen,
                            focusedLabelColor = EmeraldGreen,
                            cursorColor = EmeraldGreen
                        )
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    Button(
                        onClick = {
                            val goalVal = goalInput.toIntOrNull() ?: 3
                            viewModel.updateProfile(nameInput, selectedCountry, goalVal)
                            saveConfirmationMessage = "Changes saved securely in local storage!"
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(text = "Save Profile", fontWeight = FontWeight.Bold, color = Color.White)
                    }

                    if (saveConfirmationMessage.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = saveConfirmationMessage,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldGreen,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // Informative Card about Local Storage and Privacy
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Filled.Lock, contentDescription = "Security", tint = EmeraldGreen)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = "Security & Absolute Offline Privacy", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "LifeDash runs completely on client device storage. Rest assured, your entries—including daily habit completion logs, statistical computations, and custom daily reflection notes—are fully private, locally encapsulated in an encrypted Room SQL Database, and never leave your phone.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                    )
                }
            }
        }
    }
}

// --- ADD HABIT DIALOG COMPOSABLE ---
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddHabitDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("General") }
    var description by remember { mutableStateOf("") }

    val categories = listOf("General", "Health", "Mindfulness", "Fitness", "Learning", "Sleep")

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            tonalElevation = 6.dp,
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "Establish New Habit",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name (e.g., Read a book 📚)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EmeraldGreen,
                        focusedLabelColor = EmeraldGreen,
                        cursorColor = EmeraldGreen
                    )
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Short description") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EmeraldGreen,
                        focusedLabelColor = EmeraldGreen,
                        cursorColor = EmeraldGreen
                    )
                )

                Column {
                    Text(
                        text = "Select Category Tag",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    // Simple flow layout for categories
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        categories.forEach { cat ->
                            val isSelected = cat == category
                            Surface(
                                modifier = Modifier.clickable { category = cat },
                                color = if (isSelected) EmeraldGreen else LightMint,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = cat,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) Color.White else EmeraldGreen,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(text = "Cancel", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (name.trim().isNotEmpty()) {
                                onConfirm(name.trim(), category, description.trim())
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen),
                        shape = RoundedCornerShape(12.dp),
                        enabled = name.trim().isNotEmpty()
                    ) {
                        Text(text = "Create Habit", color = Color.White)
                    }
                }
            }
        }
    }
}
