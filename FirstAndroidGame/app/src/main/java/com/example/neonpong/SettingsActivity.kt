package com.example.neonpong

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.widget.*

class SettingsActivity : Activity() {
    
    private lateinit var settingsManager: SettingsManager
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        settingsManager = SettingsManager(this)
        
        val mainLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.BLACK)
            setPadding(60, 80, 60, 80)
            gravity = Gravity.CENTER_HORIZONTAL
        }
        
        // Title
        val title = TextView(this).apply {
            text = "⚙️ SETTINGS"
            textSize = 42f
            setTextColor(Color.WHITE)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            setShadowLayer(15f, 0f, 0f, Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 50)
        }
        
        // Sound Setting
        val soundLayout = createSettingRow(
            "🔊 SOUND",
            settingsManager.isSoundEnabled
        ) { isChecked ->
            settingsManager.isSoundEnabled = isChecked
        }
        
        // Vibration Setting
        val vibrationLayout = createSettingRow(
            "📳 VIBRATION",
            settingsManager.isVibrationEnabled
        ) { isChecked ->
            settingsManager.isVibrationEnabled = isChecked
        }
        
        // Music Setting
        val musicLayout = createSettingRow(
            "🎵 MUSIC",
            settingsManager.isMusicEnabled
        ) { isChecked ->
            settingsManager.isMusicEnabled = isChecked
        }
        
        // AI Difficulty Section
        val difficultyTitle = TextView(this).apply {
            text = "🤖 AI DIFFICULTY"
            textSize = 24f
            setTextColor(Color.CYAN)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            gravity = Gravity.CENTER
            setPadding(0, 40, 0, 20)
        }
        
        val difficultyGroup = RadioGroup(this).apply {
            orientation = RadioGroup.VERTICAL
            setPadding(20, 0, 20, 20)
        }
        
        val currentDifficulty = settingsManager.aiDifficulty
        
        AIDifficulty.values().forEach { difficulty ->
            val radioButton = RadioButton(this).apply {
                text = difficulty.displayName.uppercase()
                textSize = 20f
                setTextColor(Color.WHITE)
                isChecked = (difficulty == currentDifficulty)
                setPadding(20, 15, 20, 15)
                
                val description = when (difficulty) {
                    AIDifficulty.EASY -> "Slow and makes mistakes"
                    AIDifficulty.NORMAL -> "Balanced challenge"
                    AIDifficulty.HARD -> "Fast and accurate"
                }
                
                setOnClickListener {
                    settingsManager.aiDifficulty = difficulty
                    Toast.makeText(context, "AI set to ${difficulty.displayName} - $description", Toast.LENGTH_SHORT).show()
                }
            }
            difficultyGroup.addView(radioButton)
        }
        
        // Reset Button
        val btnReset = Button(this).apply {
            text = "RESET TO DEFAULTS"
            textSize = 18f
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#aa6600"))
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            setPadding(40, 25, 40, 25)
            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            params.setMargins(0, 40, 0, 20)
            layoutParams = params
        }
        
        btnReset.setOnClickListener {
            settingsManager.resetToDefaults()
            Toast.makeText(this, "Settings reset to defaults", Toast.LENGTH_SHORT).show()
            recreate() // Reload activity to show new values
        }
        
        // Back Button
        val btnBack = Button(this).apply {
            text = "BACK"
            textSize = 20f
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#00aa00"))
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            setPadding(40, 30, 40, 30)
            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            params.setMargins(0, 20, 0, 0)
            layoutParams = params
        }
        
        btnBack.setOnClickListener {
            finish()
        }
        
        // Add all views
        mainLayout.addView(title)
        mainLayout.addView(soundLayout)
        mainLayout.addView(vibrationLayout)
        mainLayout.addView(musicLayout)
        mainLayout.addView(difficultyTitle)
        mainLayout.addView(difficultyGroup)
        mainLayout.addView(btnReset)
        mainLayout.addView(btnBack)
        
        setContentView(mainLayout)
    }
    
    private fun createSettingRow(
        label: String,
        initialValue: Boolean,
        onToggle: (Boolean) -> Unit
    ): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(20, 20, 20, 20)
            setBackgroundColor(Color.parseColor("#1a1a1a"))
            
            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            params.setMargins(0, 10, 0, 10)
            layoutParams = params
            
            val textView = TextView(context).apply {
                text = label
                textSize = 22f
                setTextColor(Color.WHITE)
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                layoutParams = LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1f
                )
            }
            
            val switch = Switch(context).apply {
                isChecked = initialValue
                scaleX = 1.3f
                scaleY = 1.3f
                setOnCheckedChangeListener { _, isChecked ->
                    onToggle(isChecked)
                }
            }
            
            addView(textView)
            addView(switch)
        }
    }
}
