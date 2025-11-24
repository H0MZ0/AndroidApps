package com.example.neonpong

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF

class Paddle(
    private val screenX: Int,
    private val screenY: Int,
    private val isPlayer: Boolean, // True = Bottom (Player), False = Top (AI)
    private val difficulty: AIDifficulty = AIDifficulty.NORMAL
) {
    // Dimensions - Horizontal paddle for portrait mode
    val width = screenX / 4f  // Paddle width (horizontal)
    val height = screenY / 40f  // Paddle thickness
    
    // Position
    val rect: RectF
    private val baseSpeed = screenX / 60f // Base speed per frame
    private val speed: Float = if (isPlayer) baseSpeed else baseSpeed * difficulty.speed

    // Styling
    private val paint = Paint()
    
    // Initial position for reset
    private val initialX: Float
    private val initialY: Float

    init {
        // Set initial position - Player at BOTTOM, AI at TOP
        initialX = screenX / 2f - width / 2f
        initialY = if (isPlayer) screenY - 100f - height else 80f
        rect = RectF(initialX, initialY, initialX + width, initialY + height)

        // Neon Style - Player is MAGENTA (bottom), AI is CYAN (top)
        paint.color = if (isPlayer) Color.MAGENTA else Color.CYAN
        paint.style = Paint.Style.FILL
        // Add a glow effect
        paint.setShadowLayer(20f, 0f, 0f, paint.color)
    }
    
    /**
     * Reset paddle to initial position
     */
    fun reset() {
        rect.offsetTo(initialX, initialY)
    }

    // Move paddle based on touch (Player) - horizontal movement
    fun update(x: Float) {
        // Center paddle on finger
        var newLeft = x - width / 2f
        
        // Screen bounds check
        if (newLeft < 0) newLeft = 0f
        if (newLeft + width > screenX) newLeft = screenX - width

        rect.offsetTo(newLeft, rect.top)
    }

    // AI Logic: Smart AI with ball path prediction
    private var aiReactionDelay = 0
    private var aiTargetX = 0f
    private var aiReactionFrames = difficulty.reactionSpeed.toInt()
    
    /**
     * Advanced AI that predicts ball trajectory
     * @param ballX Current ball X position
     * @param ballVelocityY Ball's Y velocity (vertical speed)
     * @param ballVelocityX Ball's X velocity (horizontal speed)
     * @param ballY Current ball Y position
     */
    fun updateAI(ballX: Float, ballVelocityY: Float, ballVelocityX: Float = 0f, ballY: Float = 0f) {
        // Only react if ball is moving towards AI (at top)
        if (ballVelocityY < 0) return // Ball moving away from AI
        
        // Reaction delay based on difficulty
        aiReactionDelay++
        if (aiReactionDelay >= aiReactionFrames) {
            aiReactionDelay = 0
            
            // PREDICTION: Calculate where ball will be when it reaches paddle
            val predictedX = if (difficulty.accuracy > 0.8f && ballVelocityX != 0f && ballY > 0f) {
                // Calculate time until ball reaches paddle height
                val distanceY = rect.top - ballY
                val timeToReach = if (ballVelocityY != 0f) distanceY / ballVelocityY else 0f
                
                // Predict X position
                var predicted = ballX + (ballVelocityX * timeToReach * difficulty.accuracy)
                
                // Account for wall bounces (simplified)
                if (predicted < 0) predicted = -predicted
                if (predicted > screenX) predicted = screenX - (predicted - screenX)
                
                predicted
            } else {
                // Simpler prediction for easy mode - just follow ball
                ballX
            }
            
            // Add error margin based on difficulty
            val errorMargin = width * difficulty.errorMargin * (Math.random().toFloat() - 0.5f)
            aiTargetX = predictedX + errorMargin
        }
        
        val centerX = rect.centerX()
        val deadZone = width * 0.1f * (1f - difficulty.accuracy) // Smaller dead zone for harder difficulty

        // Move towards target
        if (aiTargetX < centerX - deadZone) {
            rect.left -= speed
            rect.right -= speed
        } else if (aiTargetX > centerX + deadZone) {
            rect.left += speed
            rect.right += speed
        }

        // Screen bounds check for AI
        if (rect.left < 0) rect.offsetTo(0f, rect.top)
        if (rect.right > screenX) rect.offsetTo(screenX - width, rect.top)
    }

    fun draw(canvas: Canvas) {
        canvas.drawRoundRect(rect, 10f, 10f, paint)
    }
}