package com.example.neonpong

import android.content.Context
import android.content.SharedPreferences
import android.os.Vibrator
import android.os.VibrationEffect
import android.os.Build

/**
 * Manages game settings with SharedPreferences
 * Handles sound, vibration, music, and AI difficulty settings
 */
class SettingsManager(private val context: Context) {
    
    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val vibrator: Vibrator? = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    
    companion object {
        private const val PREFS_NAME = "NeonPongSettings"
        private const val KEY_SOUND = "sound_enabled"
        private const val KEY_VIBRATION = "vibration_enabled"
        private const val KEY_MUSIC = "music_enabled"
        private const val KEY_DIFFICULTY = "ai_difficulty"
        
        // Default values
        private const val DEFAULT_SOUND = true
        private const val DEFAULT_VIBRATION = true
        private const val DEFAULT_MUSIC = false
        private const val DEFAULT_DIFFICULTY = "NORMAL"
    }
    
    // Sound Settings
    var isSoundEnabled: Boolean
        get() = prefs.getBoolean(KEY_SOUND, DEFAULT_SOUND)
        set(value) = prefs.edit().putBoolean(KEY_SOUND, value).apply()
    
    // Vibration Settings
    var isVibrationEnabled: Boolean
        get() = prefs.getBoolean(KEY_VIBRATION, DEFAULT_VIBRATION)
        set(value) = prefs.edit().putBoolean(KEY_VIBRATION, value).apply()
    
    // Music Settings
    var isMusicEnabled: Boolean
        get() = prefs.getBoolean(KEY_MUSIC, DEFAULT_MUSIC)
        set(value) = prefs.edit().putBoolean(KEY_MUSIC, value).apply()
    
    // AI Difficulty
    var aiDifficulty: AIDifficulty
        get() {
            val difficultyString = prefs.getString(KEY_DIFFICULTY, DEFAULT_DIFFICULTY) ?: DEFAULT_DIFFICULTY
            return try {
                AIDifficulty.valueOf(difficultyString)
            } catch (e: IllegalArgumentException) {
                AIDifficulty.NORMAL
            }
        }
        set(value) = prefs.edit().putString(KEY_DIFFICULTY, value.name).apply()
    
    /**
     * Vibrate device when someone scores (only if enabled)
     */
    fun vibrateOnScore() {
        if (!isVibrationEnabled) return
        
        vibrator?.let {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                it.vibrate(VibrationEffect.createOneShot(200, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                it.vibrate(200)
            }
        }
    }
    
    /**
     * Reset all settings to defaults
     */
    fun resetToDefaults() {
        isSoundEnabled = DEFAULT_SOUND
        isVibrationEnabled = DEFAULT_VIBRATION
        isMusicEnabled = DEFAULT_MUSIC
        aiDifficulty = AIDifficulty.NORMAL
    }
}

/**
 * AI Difficulty Levels
 */
enum class AIDifficulty(
    val displayName: String,
    val reactionSpeed: Float,      // Lower = faster reaction (frames between updates)
    val accuracy: Float,            // 0.0 to 1.0 (prediction accuracy)
    val speed: Float,               // Paddle movement speed multiplier
    val errorMargin: Float          // Random error in positioning (0.0 to 1.0)
) {
    EASY(
        displayName = "Easy",
        reactionSpeed = 4f,         // Slow reaction (4 frames)
        accuracy = 0.7f,            // 70% accurate
        speed = 0.65f,              // 65% speed
        errorMargin = 0.25f         // 25% error margin
    ),
    NORMAL(
        displayName = "Normal",
        reactionSpeed = 2f,         // Medium reaction (2 frames)
        accuracy = 0.85f,           // 85% accurate
        speed = 0.85f,              // 85% speed
        errorMargin = 0.10f         // 10% error margin
    ),
    HARD(
        displayName = "Hard",
        reactionSpeed = 1f,         // Fast reaction (1 frame)
        accuracy = 0.98f,           // 98% accurate
        speed = 1.0f,               // 100% speed
        errorMargin = 0.03f         // 3% error margin
    )
}
