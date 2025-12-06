package edu.bogazici.collaborative_painting_app

import android.util.Log
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * The number of columns in the painting grid.
 */
const val GRID_SIZE = 20
/**
 * The fixed number of rows in the painting grid, consistent across all devices.
 */
const val GRID_ROWS = 40

/**
 * [ViewModel] for managing the painting canvas state and handling network communication.
 * This ViewModel holds the current state of the painting grid, the currently selected color,
 * and a Lamport clock for ordering events.
 *
 * @param sendMessage A lambda function used to send [Message] objects over the network.
 */
class PaintingViewModel(private val sendMessage: (Message) -> Unit) : ViewModel() {

    /**
     * The mutable internal state of the painting grid, represented as a list of lists of [Color].
     */
    private val _gridState = MutableStateFlow(emptyGrid())
    /**
     * The exposed [StateFlow] of the painting grid for UI observation.
     */
    val gridState: StateFlow<List<List<Color>>> = _gridState

    /**
     * The mutable internal state of the currently selected drawing color.
     */
    private val _selectedColor = MutableStateFlow(Color.Black)
    /**
     * The exposed [StateFlow] of the currently selected drawing color for UI observation.
     */
    val selectedColor: StateFlow<Color> = _selectedColor

    /**
     * Lamport Logical Clock instance to maintain causality among events in a distributed system.
     * Each client maintains its own clock.
     */
    private val lamportClock = LamportClock()

    /**
     * Creates an empty painting grid initialized with [Color.White] cells.
     *
     * @return A new list of lists representing an empty grid.
     */
    private fun emptyGrid(): List<List<Color>> {
        return List(GRID_ROWS) { List(GRID_SIZE) { Color.White } }
    }

    /**
     * Updates the color of a specific cell on the grid and sends this update to the server.
     * This method increments the Lamport clock before sending the message.
     *
     * @param row The row index of the cell to update.
     * @param col The column index of the cell to update.
     */
    fun updateCellColor(row: Int, col: Int) {
        val newColor = _selectedColor.value

        // Increment Lamport clock before sending
        val logicalClock = lamportClock.tick()
        val messageContent = "$row,$col,${newColor.toHexString()}"

        Log.d("PaintingViewModel", "Sending PAINT: $messageContent with Lamport clock: $logicalClock")

        viewModelScope.launch(Dispatchers.IO) {
            val message = Message("PAINT", messageContent)
            message.timestamp = logicalClock
            sendMessage(message)
        }
    }

    /**
     * Updates the canvas grid state based on a received network message.
     * This function runs on the Main dispatcher to ensure UI updates are safe.
     *
     * @param row The row index of the cell to update.
     * @param col The column index of the cell to update.
     * @param androidColor The new color in Android's `Int` representation.
     */
    private fun updateCanvasFromNetwork(row: Int, col: Int, androidColor: Int) {
        viewModelScope.launch(Dispatchers.Main) {
            if (row < 0 || row >= GRID_ROWS || col < 0 || col >= GRID_SIZE) {
                Log.w("PaintingViewModel", "Out-of-bounds paint ignored: ($row,$col)")
                return@launch
            }

            val currentGrid = _gridState.value.map { it.toMutableList() }
            val composeColor = Color(androidColor)

            currentGrid[row][col] = composeColor
            _gridState.value = currentGrid

            Log.d("PaintingViewModel", "Canvas updated: pixel($row,$col) = ${composeColor.toHexString()}")
        }
    }

    /**
     * Changes the currently selected drawing color.
     *
     * @param color The new [Color] to be selected.
     */
    fun changeColor(color: Color) {
        _selectedColor.value = color
    }

    /**
     * Processes an incoming [Message] received from the network.
     * It dispatches the message to appropriate handlers based on its type.
     *
     * @param message The [Message] object received from the server.
     */
    fun processNetworkMessage(message: Message) {
        try {
            when (message.type) {
                "PAINT" -> {
                    // Update Lamport clock with received timestamp
                    lamportClock.update(message.timestamp)

                    Log.d("PaintingViewModel", "Received PAINT with timestamp ${message.timestamp}, local clock now: ${lamportClock.getTime()}")

                    val parts = message.content.split(",")
                    if (parts.size == 3) {
                        val row = parts[0].toInt()
                        val col = parts[1].toInt()
                        val colorHex = parts[2]
                        val color = android.graphics.Color.parseColor(colorHex)
                        updateCanvasFromNetwork(row, col, color)
                    }
                }

                "SYNC_DATA" -> {
                    // Receiving canvas state from server as individual pixel updates
                    lamportClock.update(message.timestamp)

                    val parts = message.content.split(",")
                    if (parts.size == 3) {
                        val row = parts[0].toInt()
                        val col = parts[1].toInt()
                        val colorHex = parts[2]
                        val color = android.graphics.Color.parseColor(colorHex)
                        updateCanvasFromNetwork(row, col, color)
                    }
                }

                "SYNC_COMPLETE" -> {
                    Log.d("PaintingViewModel", "Canvas sync complete")
                }

                "CLEAR" -> {
                    Log.d("PaintingViewModel", "Canvas cleared by server")
                    clearCanvas()
                }

                "JOIN" -> {
                    Log.d("PaintingViewModel", "User joined")
                }

                "LEAVE" -> {
                    Log.d("PaintingViewModel", "User left")
                }

                "INFO" -> {
                    Log.d("PaintingViewModel", "Server info: ${message.content}")
                }
            }
        } catch (e: Exception) {
            Log.e("PaintingViewModel", "Error processing message: ${e.message}")
        }
    }

    /**
     * Clears the entire painting canvas by resetting the grid state to an empty grid (all white).
     * This function runs on the Main dispatcher.
     */
    private fun clearCanvas() {
        viewModelScope.launch(Dispatchers.Main) {
            _gridState.value = emptyGrid()
            Log.d("PaintingViewModel", "Canvas cleared")
        }
    }
}

/**
 * Extension function to convert a Compose [Color] object to its hexadecimal string representation (e.g., #RRGGBBAA).
 *
 * @return The hexadecimal string representation of the color.
 */
fun Color.toHexString(): String {
    return String.format("#%02x%02x%02x%02x",
        (alpha * 255).toInt(),
        (red * 255).toInt(),
        (green * 255).toInt(),
        (blue * 255).toInt()
    )
}

/**
 * Companion object extension function for [Color] to create a [Color] object from a hexadecimal string.
 * If the hex string is invalid, it defaults to [Color.White] and logs an error.
 *
 * @param hexString The hexadecimal string (e.g., #RRGGBBAA or #RRGGBB).
 * @return A [Color] object parsed from the hex string, or [Color.White] if parsing fails.
 */
fun Color.Companion.fromHexString(hexString: String): Color {
    return try {
        val colorLong = android.graphics.Color.parseColor(hexString).toLong()
        Color(colorLong)
    } catch (e: IllegalArgumentException) {
        Log.e("ColorExtensions", "Invalid hex color: $hexString", e)
        Color.White
    }
}