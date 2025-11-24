package com.example.neonpong

import java.io.*
import java.net.ServerSocket
import java.net.Socket

/**
 * Handles WiFi multiplayer networking
 * Host runs server, Client connects to host
 */
class WiFiGameNetworking(
    private val isHost: Boolean,
    private val opponentIp: String = ""
) {
    private var socket: Socket? = null
    private var serverSocket: ServerSocket? = null
    private var outputStream: DataOutputStream? = null
    private var inputStream: DataInputStream? = null
    private var isConnected = false
    private var isRunning = false
    
    companion object {
        const val GAME_PORT = 8889
        
        // Message types
        const val MSG_PADDLE_POS = 1
        const val MSG_BALL_POS = 2
        const val MSG_SCORE = 3
        const val MSG_GAME_OVER = 4
    }
    
    /**
     * Start networking (host or client)
     */
    fun connect(onConnected: () -> Unit, onError: (String) -> Unit) {
        Thread {
            try {
                if (isHost) {
                    // Host: Create server and wait for client
                    serverSocket = ServerSocket(GAME_PORT)
                    socket = serverSocket?.accept()
                } else {
                    // Client: Connect to host
                    socket = Socket(opponentIp, GAME_PORT)
                }
                
                socket?.let {
                    outputStream = DataOutputStream(it.getOutputStream())
                    inputStream = DataInputStream(it.getInputStream())
                    isConnected = true
                    isRunning = true
                    onConnected()
                }
            } catch (e: Exception) {
                onError("Connection failed: ${e.message}")
                e.printStackTrace()
            }
        }.start()
    }
    
    /**
     * Send paddle position
     */
    fun sendPaddlePosition(x: Float) {
        if (!isConnected) return
        
        Thread {
            try {
                outputStream?.let {
                    synchronized(it) {
                        it.writeInt(MSG_PADDLE_POS)
                        it.writeFloat(x)
                        it.flush()
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }.start()
    }
    
    /**
     * Send ball position (only host sends this)
     */
    fun sendBallPosition(x: Float, y: Float, velocityX: Float, velocityY: Float) {
        if (!isConnected || !isHost) return
        
        Thread {
            try {
                outputStream?.let {
                    synchronized(it) {
                        it.writeInt(MSG_BALL_POS)
                        it.writeFloat(x)
                        it.writeFloat(y)
                        it.writeFloat(velocityX)
                        it.writeFloat(velocityY)
                        it.flush()
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }.start()
    }
    
    /**
     * Send score update
     */
    fun sendScore(playerScore: Int, opponentScore: Int) {
        if (!isConnected) return
        
        Thread {
            try {
                outputStream?.let {
                    synchronized(it) {
                        it.writeInt(MSG_SCORE)
                        it.writeInt(playerScore)
                        it.writeInt(opponentScore)
                        it.flush()
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }.start()
    }
    
    /**
     * Receive data from opponent
     */
    fun startReceiving(
        onPaddlePosition: (Float) -> Unit,
        onBallPosition: (Float, Float, Float, Float) -> Unit,
        onScore: (Int, Int) -> Unit
    ) {
        Thread {
            while (isRunning && isConnected) {
                try {
                    inputStream?.let { input ->
                        val messageType = input.readInt()
                        
                        when (messageType) {
                            MSG_PADDLE_POS -> {
                                val x = input.readFloat()
                                onPaddlePosition(x)
                            }
                            MSG_BALL_POS -> {
                                val x = input.readFloat()
                                val y = input.readFloat()
                                val velocityX = input.readFloat()
                                val velocityY = input.readFloat()
                                onBallPosition(x, y, velocityX, velocityY)
                            }
                            MSG_SCORE -> {
                                val playerScore = input.readInt()
                                val opponentScore = input.readInt()
                                onScore(playerScore, opponentScore)
                            }
                        }
                    }
                } catch (e: Exception) {
                    if (isRunning) {
                        e.printStackTrace()
                        isConnected = false
                    }
                    break
                }
            }
        }.start()
    }
    
    /**
     * Check if connected
     */
    fun isConnected(): Boolean = isConnected
    
    /**
     * Disconnect
     */
    fun disconnect() {
        isRunning = false
        isConnected = false
        
        try {
            outputStream?.close()
            inputStream?.close()
            socket?.close()
            serverSocket?.close()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
