package com.example.neonpong

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView

/**
 * Main game view - handles rendering and input
 * Game logic is managed by GameManager
 */
class GameView(
    context: Context,
    private var gameMode: GameMode = GameMode.VS_AI,
    private var isHost: Boolean = false,
    private var opponentIp: String = ""
) : SurfaceView(context), Runnable {

    private var thread: Thread? = null
    private var isPlaying = false
    private val surfaceHolder: SurfaceHolder = holder
    
    // Managers
    private val settingsManager = SettingsManager(context)
    private lateinit var gameManager: GameManager
    
    // Screen Size
    private var screenX = 0
    private var screenY = 0
    
    // UI Constants
    private val pauseButtonSize = 100f
    private var pauseButtonX = 0f
    private var pauseButtonY = 0f
    
    // Pause Menu
    private var showPauseMenu = false
    private val pauseMenuButtons = mutableListOf<PauseMenuButton>()
    
    // Paints
    private val textPaint = Paint()
    private val centerLinePaint = Paint()
    private val pauseMenuPaint = Paint()
    
    // FPS Control
    private var lastFrameTime = System.currentTimeMillis()

    init {
        initializePaints()
    }
    
    private fun initializePaints() {
        textPaint.color = Color.WHITE
        textPaint.textSize = 100f
        textPaint.textAlign = Paint.Align.CENTER
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textPaint.setShadowLayer(10f, 0f, 0f, Color.WHITE)

        centerLinePaint.color = Color.DKGRAY
        centerLinePaint.strokeWidth = 5f
        
        pauseMenuPaint.color = Color.BLACK
        pauseMenuPaint.alpha = 200
    }
    
    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        screenX = w
        screenY = h
        
        // Initialize game manager with WiFi parameters
        gameManager = GameManager(screenX, screenY, gameMode, settingsManager, isHost, opponentIp)
        
        // Pause button position (top-right corner)
        pauseButtonX = screenX - pauseButtonSize - 20f
        pauseButtonY = 20f
        
        // Initialize pause menu buttons
        initializePauseMenu()
    }
    
    private fun initializePauseMenu() {
        pauseMenuButtons.clear()
        
        val centerX = screenX / 2f
        val startY = screenY / 2f - 200f
        val buttonWidth = screenX * 0.7f
        val buttonHeight = 80f
        val spacing = 100f
        
        pauseMenuButtons.add(
            PauseMenuButton(
                "▶️ RESUME",
                RectF(centerX - buttonWidth/2, startY, centerX + buttonWidth/2, startY + buttonHeight),
                Color.parseColor("#00aa00")
            ) { resumeGame() }
        )
        
        pauseMenuButtons.add(
            PauseMenuButton(
                "🔄 RESTART",
                RectF(centerX - buttonWidth/2, startY + spacing, centerX + buttonWidth/2, startY + spacing + buttonHeight),
                Color.parseColor("#0088ff")
            ) { restartGame() }
        )
        
        pauseMenuButtons.add(
            PauseMenuButton(
                "⚙️ SETTINGS",
                RectF(centerX - buttonWidth/2, startY + spacing * 2, centerX + buttonWidth/2, startY + spacing * 2 + buttonHeight),
                Color.parseColor("#aa6600")
            ) { openSettings() }
        )
        
        pauseMenuButtons.add(
            PauseMenuButton(
                "🏠 MAIN MENU",
                RectF(centerX - buttonWidth/2, startY + spacing * 3, centerX + buttonWidth/2, startY + spacing * 3 + buttonHeight),
                Color.parseColor("#aa0000")
            ) { goToMainMenu() }
        )
    }

    override fun run() {
        while (isPlaying) {
            update()
            draw()
            control()
        }
    }

    private fun update() {
        if (!::gameManager.isInitialized) return
        gameManager.update(this)
    }

    private fun draw() {
        if (!surfaceHolder.surface.isValid) return
        
        val canvas: Canvas = surfaceHolder.lockCanvas() ?: return
        
        try {
            // Clear screen
            canvas.drawColor(Color.BLACK)
            
            val paddle = gameManager.playerPaddle
            val aiP = gameManager.aiPaddle
            val gameBall = gameManager.ball
            
            if (paddle != null && aiP != null && gameBall != null) {
                // Draw center line
                canvas.drawLine(0f, screenY / 2f, screenX.toFloat(), screenY / 2f, centerLinePaint)

                // Draw scores with player names
                textPaint.textSize = 80f
                canvas.drawText("${gameManager.getOpponentName()}: ${gameManager.aiScore}", 
                    screenX / 2f, 100f, textPaint)
                canvas.drawText("${gameManager.getPlayerName()}: ${gameManager.playerScore}", 
                    screenX / 2f, screenY - 50f, textPaint)
                textPaint.textSize = 100f

                // Draw game entities
                paddle.draw(canvas)
                aiP.draw(canvas)
                gameBall.draw(canvas)
                gameManager.particleSystem.draw(canvas)

                // Draw pause button
                if (!gameManager.isGameOver && !showPauseMenu) {
                    drawPauseButton(canvas)
                }
                
                // Draw pause menu
                if (showPauseMenu && !gameManager.isGameOver) {
                    drawPauseMenu(canvas)
                }

                // Draw game over
                if (gameManager.isGameOver) {
                    drawGameOver(canvas)
                }
            }
        } finally {
            surfaceHolder.unlockCanvasAndPost(canvas)
        }
    }
    
    private fun drawPauseButton(canvas: Canvas) {
        val buttonPaint = Paint().apply {
            color = Color.WHITE
            style = Paint.Style.FILL
            alpha = 180
        }
        canvas.drawRoundRect(
            pauseButtonX, pauseButtonY,
            pauseButtonX + pauseButtonSize, pauseButtonY + pauseButtonSize,
            15f, 15f, buttonPaint
        )
        
        val symbolPaint = Paint().apply {
            color = Color.BLACK
            style = Paint.Style.FILL
        }
        
        // Draw pause bars
        canvas.drawRect(pauseButtonX + 30f, pauseButtonY + 25f,
            pauseButtonX + 42f, pauseButtonY + 75f, symbolPaint)
        canvas.drawRect(pauseButtonX + 58f, pauseButtonY + 25f,
            pauseButtonX + 70f, pauseButtonY + 75f, symbolPaint)
    }
    
    private fun drawPauseMenu(canvas: Canvas) {
        // Semi-transparent overlay
        canvas.drawRect(0f, 0f, screenX.toFloat(), screenY.toFloat(), pauseMenuPaint)
        
        // Title
        textPaint.textSize = 100f
        canvas.drawText("PAUSED", screenX / 2f, screenY / 4f, textPaint)
        
        // Draw buttons
        val buttonPaint = Paint().apply {
            style = Paint.Style.FILL
            textAlign = Paint.Align.CENTER
        }
        
        val buttonTextPaint = Paint().apply {
            color = Color.WHITE
            textSize = 35f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        
        pauseMenuButtons.forEach { button ->
            buttonPaint.color = button.color
            canvas.drawRoundRect(button.rect, 15f, 15f, buttonPaint)
            canvas.drawText(button.text, button.rect.centerX(), 
                button.rect.centerY() + 12f, buttonTextPaint)
        }
        
        textPaint.textSize = 100f // Reset
    }
    
    private fun drawGameOver(canvas: Canvas) {
        // Semi-transparent overlay
        canvas.drawRect(0f, 0f, screenX.toFloat(), screenY.toFloat(), pauseMenuPaint)
        
        textPaint.textSize = 120f
        canvas.drawText(gameManager.getWinnerText(), screenX / 2f, screenY / 2f - 100f, textPaint)
        
        textPaint.textSize = 50f
        canvas.drawText("Tap to restart", screenX / 2f, screenY / 2f + 50f, textPaint)
        canvas.drawText("or press ⏸ for menu", screenX / 2f, screenY / 2f + 120f, textPaint)
        
        textPaint.textSize = 100f // Reset
    }

    private fun control() {
        val targetTime = 1000 / 60L
        val timeMillis = System.currentTimeMillis()
        val timeElapsed = timeMillis - lastFrameTime
        val timeToSleep = targetTime - timeElapsed
        
        if (timeToSleep > 0) {
            try {
                Thread.sleep(timeToSleep)
            } catch (e: InterruptedException) {
                e.printStackTrace()
            }
        }
        lastFrameTime = System.currentTimeMillis()
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.action and MotionEvent.ACTION_MASK) {
            MotionEvent.ACTION_DOWN -> {
                val touchX = event.x
                val touchY = event.y
                
                // Check pause button
                if (touchX >= pauseButtonX && touchX <= pauseButtonX + pauseButtonSize &&
                    touchY >= pauseButtonY && touchY <= pauseButtonY + pauseButtonSize && 
                    !gameManager.isGameOver) {
                    togglePause()
                    return true
                }
                
                // Check pause menu buttons
                if (showPauseMenu && !gameManager.isGameOver) {
                    pauseMenuButtons.forEach { button ->
                        if (button.contains(touchX, touchY)) {
                            button.onClick()
                            return true
                        }
                    }
                    return true
                }
                
                // Game over - restart
                if (gameManager.isGameOver) {
                    gameManager.resetGame()
                    return true
                }
            }
            
            MotionEvent.ACTION_MOVE, MotionEvent.ACTION_POINTER_DOWN -> {
                if (gameManager.isPaused || gameManager.isGameOver || showPauseMenu) return true
                
                // Handle paddle movement
                if (gameMode == GameMode.LOCAL_2P) {
                    for (i in 0 until event.pointerCount) {
                        val x = event.getX(i)
                        val y = event.getY(i)
                        
                        if (y < screenY / 2) {
                            gameManager.player2TouchX = x
                        } else {
                            gameManager.playerPaddle?.update(x)
                        }
                    }
                } else {
                    val paddleX = event.x
                    gameManager.playerPaddle?.update(paddleX)
                    
                    // Send paddle position over WiFi
                    if (gameMode == GameMode.WIFI_MULTIPLAYER) {
                        gameManager.wifiNetworking?.sendPaddlePosition(paddleX)
                    }
                }
            }
        }
        return true
    }
    
    private fun togglePause() {
        showPauseMenu = !showPauseMenu
        gameManager.isPaused = showPauseMenu
    }
    
    private fun resumeGame() {
        showPauseMenu = false
        gameManager.isPaused = false
    }
    
    private fun restartGame() {
        gameManager.resetGame()
        showPauseMenu = false
        gameManager.isPaused = false
    }
    
    private fun openSettings() {
        pause()
        val intent = Intent(context, SettingsActivity::class.java)
        context.startActivity(intent)
    }
    
    private fun goToMainMenu() {
        pause()
        (context as? MainActivity)?.finish()
    }

    // Sound functions
    fun playPaddleSound() {
        if (!settingsManager.isSoundEnabled) return
        try {
            val toneGen = android.media.ToneGenerator(android.media.AudioManager.STREAM_MUSIC, 80)
            toneGen.startTone(android.media.ToneGenerator.TONE_PROP_BEEP, 50)
        } catch (e: Exception) {
            // Ignore
        }
    }
    
    fun playWallSound() {
        if (!settingsManager.isSoundEnabled) return
        try {
            val toneGen = android.media.ToneGenerator(android.media.AudioManager.STREAM_MUSIC, 60)
            toneGen.startTone(android.media.ToneGenerator.TONE_PROP_BEEP, 30)
        } catch (e: Exception) {
            // Ignore
        }
    }
    
    fun playScoreSound() {
        if (!settingsManager.isSoundEnabled) return
        try {
            val toneGen = android.media.ToneGenerator(android.media.AudioManager.STREAM_MUSIC, 100)
            toneGen.startTone(android.media.ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 200)
        } catch (e: Exception) {
            // Ignore
        }
    }

    fun resume() {
        isPlaying = true
        thread = Thread(this)
        thread?.start()
    }

    fun pause() {
        try {
            isPlaying = false
            thread?.join()
        } catch (e: InterruptedException) {
            e.printStackTrace()
        }
    }
}

/**
 * Pause menu button data class
 */
data class PauseMenuButton(
    val text: String,
    val rect: RectF,
    val color: Int,
    val onClick: () -> Unit
) {
    fun contains(x: Float, y: Float): Boolean = rect.contains(x, y)
}
