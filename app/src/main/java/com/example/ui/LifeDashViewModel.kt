package com.example.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class LifeDashViewModel(application: Application) : AndroidViewModel(application) {

    private val database = HabitDatabase.getDatabase(application)
    private val repository = HabitRepository(database.habitDao())

    private val sharedPrefs = application.getSharedPreferences("lifedash_prefs", Context.MODE_PRIVATE)

    // --- Profile State ---
    private val _userName = MutableStateFlow(sharedPrefs.getString("user_name", "Champion") ?: "Champion")
    val userName = _userName.asStateFlow()

    private val _userCountry = MutableStateFlow(sharedPrefs.getString("user_country", "USA") ?: "USA")
    val userCountry = _userCountry.asStateFlow()

    private val _dailyGoal = MutableStateFlow(sharedPrefs.getInt("daily_goal", 3))
    val dailyGoal = _dailyGoal.asStateFlow()

    // --- Selected Date State ---
    private val _selectedDate = MutableStateFlow(getTodayDateString())
    val selectedDate = _selectedDate.asStateFlow()

    // --- Flow Collections ---
    val activeHabits: StateFlow<List<Habit>> = repository.activeHabits
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allLogs: StateFlow<List<HabitLog>> = repository.allLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allMoodEntries: StateFlow<List<MoodEntry>> = repository.allMoodEntries
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Seed default habits if none exist when the viewmodel is initialized
    init {
        viewModelScope.launch {
            val currentHabits = repository.getAllHabitsDirect()
            if (currentHabits.isEmpty()) {
                seedDefaultHabits()
            }
        }
    }

    private suspend fun seedDefaultHabits() {
        val defaults = listOf(
            Habit(name = "Drink 8 glasses of water 💧", category = "Health", description = "Stay hydrated throughout the day"),
            Habit(name = "15 mins morning meditation 🧘", category = "Mindfulness", description = "Focus on breathing and mental clarity"),
            Habit(name = "Read a book for 15 minutes 📚", category = "Learning", description = "Gain knowledge or relax with fiction"),
            Habit(name = "Daily exercise or stretching 🏃‍♂️", category = "Fitness", description = "At least a short workout or stretch"),
            Habit(name = "Sleep by 11:00 PM 😴", category = "Sleep", description = "Maintain a consistent sleep hygiene schedule")
        )
        for (habit in defaults) {
            repository.insertHabit(habit)
        }
    }

    // --- Habit Operations ---
    fun addHabit(name: String, category: String, description: String) {
        viewModelScope.launch {
            repository.insertHabit(
                Habit(
                    name = name,
                    category = category,
                    description = description
                )
            )
        }
    }

    fun deleteHabit(habit: Habit) {
        viewModelScope.launch {
            repository.deleteHabit(habit)
        }
    }

    fun toggleHabitCompletion(habitId: Int, date: String, isCompletedNow: Boolean) {
        viewModelScope.launch {
            if (isCompletedNow) {
                repository.uncompleteHabit(habitId, date)
            } else {
                repository.completeHabit(habitId, date)
            }
        }
    }

    // --- Mood Operations ---
    fun logMood(date: String, moodIndex: Int, note: String) {
        viewModelScope.launch {
            repository.insertMoodEntry(
                MoodEntry(
                    date = date,
                    moodIndex = moodIndex,
                    note = note
                )
            )
        }
    }

    fun removeMood(date: String) {
        viewModelScope.launch {
            repository.deleteMoodEntryForDate(date)
        }
    }

    // --- Profile Operations ---
    fun updateProfile(name: String, country: String, goal: Int) {
        _userName.value = name
        _userCountry.value = country
        _dailyGoal.value = goal
        sharedPrefs.edit()
            .putString("user_name", name)
            .putString("user_country", country)
            .putInt("daily_goal", goal)
            .apply()
    }

    // --- Date Operations ---
    fun setSelectedDate(date: String) {
        _selectedDate.value = date
    }

    // --- Dynamic Stats Calculations (Exposed as flows) ---

    // 1. Current streak calculation (Consecutive days with at least 4 habits completed, or all if less than 4)
    val currentStreak: StateFlow<Int> = allLogs.combine(activeHabits) { logs, habits ->
        calculateStreak(logs, habits.size)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    // 2. Best streak calculation
    val bestStreak: StateFlow<Int> = allLogs.combine(activeHabits) { logs, habits ->
        calculateBestStreak(logs, habits.size)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    // 3. Overall completion rate (%)
    val overallCompletionRate: StateFlow<Float> = allLogs.combine(activeHabits) { logs, habits ->
        if (habits.isEmpty() || logs.isEmpty()) return@combine 0f
        // Let's find unique dates tracked
        val uniqueDates = logs.map { it.date }.distinct().size
        if (uniqueDates == 0) return@combine 0f
        val totalExpectedChecklistItems = habits.size * uniqueDates
        val completedCount = logs.size
        (completedCount.toFloat() / totalExpectedChecklistItems.toFloat()).coerceIn(0f, 1f)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0f)

    // Helper: calculate live/current streak
    private fun calculateStreak(logs: List<HabitLog>, activeCount: Int): Int {
        if (logs.isEmpty() || activeCount == 0) return 0
        
        // Group logs by date to count completions per day
        val logsByDate = logs.filter { it.completed }.groupBy { it.date }
        val qualifiedDates = logsByDate.filter { (_, dayLogs) ->
            val numCompleted = dayLogs.size
            if (activeCount >= 4) {
                numCompleted >= 4
            } else {
                numCompleted >= activeCount
            }
        }.keys.sortedDescending() // Sort descending (e.g. today, yesterday, ...)

        if (qualifiedDates.isEmpty()) return 0

        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val todayStr = getTodayDateString()
        val yesterdayStr = getYesterdayDateString()

        // If neither today nor yesterday is qualified, streak is 0
        if (!qualifiedDates.contains(todayStr) && !qualifiedDates.contains(yesterdayStr)) {
            return 0
        }

        var streak = 0
        val calendar = Calendar.getInstance()
        
        // Start from today if qualified, otherwise yesterday
        if (qualifiedDates.contains(todayStr)) {
            streak++
            calendar.add(Calendar.DAY_OF_YEAR, -1)
        } else {
            streak++
            calendar.time = sdf.parse(yesterdayStr) ?: Date()
            calendar.add(Calendar.DAY_OF_YEAR, -1)
        }

        while (true) {
            val dateStrToCheck = sdf.format(calendar.time)
            if (qualifiedDates.contains(dateStrToCheck)) {
                streak++
                calendar.add(Calendar.DAY_OF_YEAR, -1)
            } else {
                break
            }
        }
        return streak
    }

    // Helper: calculate absolute historical best streak
    private fun calculateBestStreak(logs: List<HabitLog>, activeCount: Int): Int {
        if (logs.isEmpty() || activeCount == 0) return 0
        
        val logsByDate = logs.filter { it.completed }.groupBy { it.date }
        val qualifiedDates = logsByDate.filter { (_, dayLogs) ->
            val numCompleted = dayLogs.size
            if (activeCount >= 4) {
                numCompleted >= 4
            } else {
                numCompleted >= activeCount
            }
        }.keys.sorted() // Sorted ascending

        if (qualifiedDates.isEmpty()) return 0

        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        var maxStreak = 0
        var currentStreakCount = 0
        var previousDate: Date? = null

        for (dateStr in qualifiedDates) {
            val currentDate = sdf.parse(dateStr) ?: continue
            if (previousDate == null) {
                currentStreakCount = 1
            } else {
                val diffTime = currentDate.time - previousDate.time
                val diffDays = diffTime / (1000 * 60 * 60 * 24)
                if (diffDays == 1L) {
                    currentStreakCount++
                } else if (diffDays > 1L) {
                    maxStreak = maxOf(maxStreak, currentStreakCount)
                    currentStreakCount = 1
                }
            }
            previousDate = currentDate
        }
        maxStreak = maxOf(maxStreak, currentStreakCount)
        return maxStreak
    }

    // Helper: get ISO date strings
    fun getTodayDateString(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Date())
    }

    private fun getYesterdayDateString(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -1)
        return sdf.format(cal.time)
    }

    // Helper: format user display dates
    fun formatDisplayDate(dateStr: String): String {
        try {
            val sdfInput = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val date = sdfInput.parse(dateStr) ?: return dateStr
            // Clean format based on regional expectations (USA/UK/Australia)
            val sdfOutput = SimpleDateFormat("EEEE, d MMM yyyy", Locale.US)
            return sdfOutput.format(date)
        } catch (e: Exception) {
            return dateStr
        }
    }
}
