package com.example.data

import kotlinx.coroutines.flow.Flow

class HabitRepository(private val habitDao: HabitDao) {

    val activeHabits: Flow<List<Habit>> = habitDao.getAllActiveHabitsFlow()
    val allLogs: Flow<List<HabitLog>> = habitDao.getAllLogsFlow()
    val allMoodEntries: Flow<List<MoodEntry>> = habitDao.getAllMoodEntriesFlow()

    suspend fun getAllHabitsDirect() = habitDao.getAllHabitsDirect()
    suspend fun getAllLogsDirect() = habitDao.getAllLogsDirect()
    suspend fun getAllMoodEntriesDirect() = habitDao.getAllMoodEntriesDirect()

    suspend fun insertHabit(habit: Habit): Long {
        return habitDao.insertHabit(habit)
    }

    suspend fun updateHabit(habit: Habit) {
        habitDao.updateHabit(habit)
    }

    suspend fun deleteHabit(habit: Habit) {
        habitDao.deleteHabit(habit)
    }

    suspend fun archiveHabit(habitId: Int) {
        habitDao.archiveHabit(habitId)
    }

    fun getLogsForDate(date: String): Flow<List<HabitLog>> {
        return habitDao.getLogsForDateFlow(date)
    }

    suspend fun completeHabit(habitId: Int, date: String) {
        val log = HabitLog(habitId = habitId, date = date, completed = true)
        habitDao.insertLog(log)
    }

    suspend fun uncompleteHabit(habitId: Int, date: String) {
        habitDao.deleteLog(habitId, date)
    }

    fun getMoodForDate(date: String): Flow<MoodEntry?> {
        return habitDao.getMoodForDateFlow(date)
    }

    suspend fun insertMoodEntry(entry: MoodEntry) {
        habitDao.insertMoodEntry(entry)
    }

    suspend fun deleteMoodEntryForDate(date: String) {
        habitDao.deleteMoodEntryForDate(date)
    }
}
