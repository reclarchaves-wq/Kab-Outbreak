package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.ChapterId
import com.example.model.CharacterChoice
import com.example.model.DisplayLayoutMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.gameDataStore by preferencesDataStore(name = "kabacan_outbreak_prefs")

data class GamePreferences(
    val soundEnabled: Boolean = true,
    val layoutMode: DisplayLayoutMode = DisplayLayoutMode.PC,
    val bestRemainingSeconds: Int? = null,
    val chaptersClearedCount: Int = 0,
    val bestChapter2RemainingSeconds: Int? = null,
    val chapter2ClearedCount: Int = 0,
    val lastCharacter: CharacterChoice = CharacterChoice.OSIAS_MALE
)

class GamePreferencesRepository(private val context: Context) {
    private object Keys {
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val LAYOUT_MODE = stringPreferencesKey("layout_mode_v2")
        val BEST_REMAINING_SECONDS = intPreferencesKey("best_remaining_seconds")
        val CHAPTERS_CLEARED = intPreferencesKey("chapters_cleared")
        val BEST_CH2_REMAINING_SECONDS = intPreferencesKey("best_ch2_remaining_seconds")
        val CH2_CLEARED = intPreferencesKey("ch2_cleared")
        val LAST_CHARACTER = stringPreferencesKey("last_character")
    }

    val preferencesFlow: Flow<GamePreferences> = context.gameDataStore.data.map { prefs ->
        val charName = prefs[Keys.LAST_CHARACTER]
        val character = CharacterChoice.entries.firstOrNull { it.name == charName }
            ?: CharacterChoice.OSIAS_MALE
        val modeName = prefs[Keys.LAYOUT_MODE]
        val layoutMode = DisplayLayoutMode.entries.firstOrNull { it.name == modeName }
            ?: DisplayLayoutMode.PC
        GamePreferences(
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            layoutMode = layoutMode,
            bestRemainingSeconds = prefs[Keys.BEST_REMAINING_SECONDS],
            chaptersClearedCount = prefs[Keys.CHAPTERS_CLEARED] ?: 0,
            bestChapter2RemainingSeconds = prefs[Keys.BEST_CH2_REMAINING_SECONDS],
            chapter2ClearedCount = prefs[Keys.CH2_CLEARED] ?: 0,
            lastCharacter = character
        )
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.gameDataStore.edit { prefs ->
            prefs[Keys.SOUND_ENABLED] = enabled
        }
    }

    suspend fun setLayoutMode(mode: DisplayLayoutMode) {
        context.gameDataStore.edit { prefs ->
            prefs[Keys.LAYOUT_MODE] = mode.name
        }
    }

    suspend fun setLastCharacter(character: CharacterChoice) {
        context.gameDataStore.edit { prefs ->
            prefs[Keys.LAST_CHARACTER] = character.name
        }
    }

    suspend fun recordChapterCleared(chapter: ChapterId, remainingSeconds: Int) {
        context.gameDataStore.edit { prefs ->
            if (chapter == ChapterId.CHAPTER_1) {
                val currentBest = prefs[Keys.BEST_REMAINING_SECONDS]
                if (currentBest == null || remainingSeconds > currentBest) {
                    prefs[Keys.BEST_REMAINING_SECONDS] = remainingSeconds
                }
                val currentCount = prefs[Keys.CHAPTERS_CLEARED] ?: 0
                prefs[Keys.CHAPTERS_CLEARED] = currentCount + 1
            } else {
                val currentBest = prefs[Keys.BEST_CH2_REMAINING_SECONDS]
                if (currentBest == null || remainingSeconds > currentBest) {
                    prefs[Keys.BEST_CH2_REMAINING_SECONDS] = remainingSeconds
                }
                val currentCount = prefs[Keys.CH2_CLEARED] ?: 0
                prefs[Keys.CH2_CLEARED] = currentCount + 1
            }
        }
    }
}
