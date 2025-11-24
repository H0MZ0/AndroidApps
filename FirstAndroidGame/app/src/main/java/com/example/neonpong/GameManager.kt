package com.example.neonpong

import android.graphics.Color

/**
 * Manages game state, scores, and game logic
 * Separates game logic from UI rendering
 */
class GameManager(
    private val screenX: Int,
    private val screenY: Int,
    private val gameMode: GameMode,
    private val settingsManager: SettingsManager,
    private val isHost: Boolean = false,
    private val opponentIp: String = ""
) {
    // Game Objects
    var playerPaddle: Paddle? = null
    var aiPaddle: Paddle? = null
    var ball: Ball? = null
    val particleSystem = ParticleSystem()
    
    // Score
    var playerScore = 0
        private set
    var aiScore = 0
        private set
    
    // Game State
    var isGameOver = false
        private set
    var isPaused = false
    var isDelayActive = false
    var scoreDelayCounter = 0
    
    // Constants
    private val winningScore = 5
    private val scoreDelayFrames = 120 // 2 seconds at 60 FPS
    
    // Local multiplayer
    var player2TouchX = 0f
    
    // WiFi multiplayer
    var wifiNetworking: WiFiGameNetworking? = null
    private var opponentPaddleX = 0f
    
    init {
        initializeGameObjects()
        
        // Initialize WiFi networking if in multiplayer mode
        if (gameMode == GameMode.WIFI_MULTIPLAYER) {
            wifiNetworking = WiFiGameNetworking(isHost, opponentIp)
            wifiNetworking?.connect(
                onConnected = {
                    // Start receiving data
                    wifiNetworking?.startReceiving(
                        onPaddlePosition = { x -> opponentPaddleX = x },
                        onBallPosition = { x, y, vx, vy ->
                            if (!isHost) {
                                // Client receives ball position from host
                                ball?.rect?.offsetTo(x, y)
                                ball?.dxdy?.set(0, vx)
                                ball?.dxdy?.set(1, vy)
                            }
                        },
                        onScore = { p, o ->
                            playerScore = p
                            aiScore = o
                        }
                    )
                },
                onError = { error ->
                    // Handle connection error
                }
            )
        }
    }
    
    private fun initializeGameObjects() {
        playerPaddle = Paddle(screenX, screenY, isPlayer = true, settingsManager.aiDifficulty)
        aiPaddle = Paddle(screenX, screenY, isPlayer = false, settingsManager.aiDifficulty)
        ball = Ball(screenX, screenY)
    }
    
    /**
     * Update game logic (called every frame)
     */
    fun update(gameView: GameView?) {
        if (isGameOver || isPaused) return
        
        val paddle = playerPaddle ?: return
        val aiP = aiPaddle ?: return
        val gameBall = ball ?: return
        
        // Handle scoring delay
        if (isDelayActive) {
            scoreDelayCounter++
            if (scoreDelayCounter >= scoreDelayFrames) {
                isDelayActive = false
                scoreDelayCounter = 0
                gameBall.reset()
            }
            particleSystem.update()
            return
        }
        
        // Update ball
        gameBall.update(aiP, paddle, particleSystem, gameView)
        
        // Update AI/Player2 paddle based on game mode
        when (gameMode) {
            GameMode.VS_AI -> {
                // Pass all ball data for AI prediction
                aiP.updateAI(
                    gameBall.rect.centerX(),
                    gameBall.dxdy[1],
                    gameBall.dxdy[0],
                    gameBall.rect.centerY()
                )
            }
            GameMode.LOCAL_2P -> {
                if (player2TouchX > 0) {
                    aiP.update(player2TouchX)
                }
            }
            GameMode.WIFI_MULTIPLAYER -> {
                // Update opponent paddle from network data
                if (opponentPaddleX > 0) {
                    aiP.update(opponentPaddleX)
                }
                
                // Host manages ball physics and sends to client
                if (isHost) {
                    wifiNetworking?.sendBallPosition(
                        gameBall.rect.left,
                        gameBall.rect.top,
                        gameBall.dxdy[0],
                        gameBall.dxdy[1]
                    )
                }
            }
        }
        
        particleSystem.update()
        
        // Check scoring - FIXED LOGIC
        // Player is at BOTTOM, AI is at TOP
        // When ball goes past TOP → Player scores (AI failed to defend)
        // When ball goes past BOTTOM → AI scores (Player failed to defend)
        
        if (gameBall.rect.top < 0) {
            // Ball went past TOP (AI's goal) - PLAYER SCORES!
            onPlayerScored(gameView)
        } else if (gameBall.rect.bottom > screenY) {
            // Ball went past BOTTOM (Player's goal) - AI SCORES!
            onAIScored(gameView)
        }
    }
    
    private fun onPlayerScored(gameView: GameView?) {
        playerScore++
        gameView?.playScoreSound()
        settingsManager.vibrateOnScore()
        checkWin()
        if (!isGameOver) {
            isDelayActive = true
            scoreDelayCounter = 0
        }
    }
    
    private fun onAIScored(gameView: GameView?) {
        aiScore++
        gameView?.playScoreSound()
        settingsManager.vibrateOnScore()
        checkWin()
        if (!isGameOver) {
            isDelayActive = true
            scoreDelayCounter = 0
        }
    }
    
    private fun checkWin() {
        if (playerScore >= winningScore || aiScore >= winningScore) {
            isGameOver = true
            particleSystem.createExplosion(screenX / 2f, screenY / 2f, Color.WHITE)
        }
    }
    
    /**
     * Reset the game to initial state
     */
    fun resetGame() {
        playerScore = 0
        aiScore = 0
        isGameOver = false
        isPaused = false
        isDelayActive = false
        scoreDelayCounter = 0
        player2TouchX = 0f
        
        // Reset game objects
        ball?.reset()
        playerPaddle?.reset()
        aiPaddle?.reset()
    }
    
    /**
     * Restart match (keep game mode)
     */
    fun restartMatch() {
        resetGame()
    }
    
    /**
     * Get winner text
     */
    fun getWinnerText(): String {
        return when {
            playerScore > aiScore -> "YOU WIN!"
            aiScore > playerScore -> {
                when (gameMode) {
                    GameMode.VS_AI -> "AI WINS!"
                    GameMode.LOCAL_2P -> "PLAYER 2 WINS!"
                    GameMode.WIFI_MULTIPLAYER -> "OPPONENT WINS!"
                }
            }
            else -> "DRAW!"
        }
    }
    
    /**
     * Get player name based on game mode
     */
    fun getPlayerName(): String {
        return when (gameMode) {
            GameMode.VS_AI -> "PLAYER"
            GameMode.LOCAL_2P -> "P1"
            GameMode.WIFI_MULTIPLAYER -> "YOU"
        }
    }
    
    /**
     * Get opponent name based on game mode
     */
    fun getOpponentName(): String {
        return when (gameMode) {
            GameMode.VS_AI -> "AI"
            GameMode.LOCAL_2P -> "P2"
            GameMode.WIFI_MULTIPLAYER -> "OPP"
        }
    }
}
