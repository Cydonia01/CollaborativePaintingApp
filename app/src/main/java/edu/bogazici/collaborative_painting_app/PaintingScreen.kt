package edu.bogazici.collaborative_painting_app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel

/**
 * The main composable screen for the collaborative painting application.
 * It combines the zoomable and pannable canvas with a color palette for user interaction.
 *
 * @param modifier The modifier to be applied to the layout.
 * @param viewModel The [PaintingViewModel] instance responsible for managing the painting state.
 */
@Composable
fun PaintingScreen(
    modifier: Modifier = Modifier,
    viewModel: PaintingViewModel = viewModel()
) {
    val gridState by viewModel.gridState.collectAsState()
    val selectedColor by viewModel.selectedColor.collectAsState()
    val colors = listOf(
        Color.Black, Color.White, Color.Red, Color.Yellow,
        Color.Green, Color.Blue, Color.Magenta, Color.Cyan
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        CanvasBox(
            gridState = gridState,
            onTap = { row, col -> viewModel.updateCellColor(row, col) },
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        )
        ColorPalette(
            colors = colors,
            selectedColor = selectedColor,
            onColorSelected = { color -> viewModel.changeColor(color) }
        )
    }
}

/**
 * A composable that displays the interactive painting canvas, supporting zooming, panning, and tapping.
 *
 * @param gridState The current state of the painting grid, a list of lists of [Color].
 * @param onTap A lambda function invoked when a cell on the canvas is tapped, providing the row and column.
 * @param modifier The modifier to be applied to the layout.
 */
@Composable
private fun CanvasBox(
    gridState: List<List<Color>>,
    onTap: (row: Int, col: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var scale by remember { mutableStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    Box(
        modifier = modifier
            .background(Color.White),
        contentAlignment = Alignment.TopCenter
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 16.dp)
                .pointerInput(Unit) {
                    detectTransformGestures { centroid, pan, zoom, _ ->
                        val oldScale = scale
                        val newScale = (scale * zoom).coerceAtLeast(1f) // Prevent zoom out below 1f
                        
                        // Adjust offset to zoom towards the centroid
                        val focusX = (centroid.x - offset.x) / oldScale
                        val focusY = (centroid.y - offset.y) / oldScale
                        
                        var newOffset = Offset(
                            x = centroid.x - focusX * newScale,
                            y = centroid.y - focusY * newScale
                        ) + pan
                        
                        // Apply boundary constraints
                        val canvasWidth = size.width.toFloat()
                        val canvasHeight = size.height.toFloat()
                        val scaledCanvasWidth = canvasWidth * newScale
                        val scaledCanvasHeight = canvasHeight * newScale
                        val maxOffsetX = (scaledCanvasWidth - canvasWidth).coerceAtLeast(0f)
                        val maxOffsetY = (scaledCanvasHeight - canvasHeight).coerceAtLeast(0f)
                        
                        newOffset = Offset(
                            x = newOffset.x.coerceIn(-maxOffsetX, 0f),
                            y = newOffset.y.coerceIn(-maxOffsetY, 0f)
                        )
                        
                        scale = newScale
                        offset = newOffset
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures { tapOffset ->
                        val canvasWidth = size.width.toFloat()
                        val cellSize = canvasWidth / GRID_SIZE.toFloat()
                        
                        // Transform tap coordinates to grid coordinates
                        val transformedOffset = Offset(
                            x = (tapOffset.x - offset.x) / scale,
                            y = (tapOffset.y - offset.y) / scale
                        )
                        
                        val col = (transformedOffset.x / cellSize).toInt()
                        val row = (transformedOffset.y / cellSize).toInt()

                        if (row in 0 until GRID_ROWS && col in 0 until GRID_SIZE) {
                            onTap(row, col)
                        }
                    }
                }
        ) {
            withTransform({
                translate(left = offset.x, top = offset.y)
                scale(scaleX = scale, scaleY = scale, pivot = Offset.Zero)
            }) {
                val cellSize = size.width / GRID_SIZE
                
                // Draw background
                drawRect(
                    color = Color.White,
                    topLeft = Offset(0f, 0f),
                    size = Size(size.width, size.height)
                )
                
                drawGrid(cellSize)
                drawCells(gridState, cellSize)
            }
        }
    }
}

/**
 * A composable that displays a palette of colors, allowing the user to select a drawing color.
 *
 * @param colors The list of available colors to display in the palette.
 * @param selectedColor The currently selected [Color].
 * @param onColorSelected A lambda function invoked when a new color is selected from the palette.
 */
@Composable
private fun ColorPalette(
    colors: List<Color>,
    selectedColor: Color,
    onColorSelected: (Color) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.Black)
            .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        colors.forEach { color ->
            ColorBox(
                color = color,
                isSelected = color == selectedColor,
                onClick = { onColorSelected(color) }
            )
        }
    }
}

/**
 * Draws the grid lines on the canvas.
 * This is an extension function for [DrawScope] to allow drawing directly within a Canvas composable.
 *
 * @param cellSize The size of each cell in the grid in pixels.
 */
private fun DrawScope.drawGrid(cellSize: Float) {
    val gridWidth = cellSize * GRID_SIZE
    val gridHeight = cellSize * GRID_ROWS
    
    // Draw horizontal lines
    for (i in 0..GRID_ROWS) {
        drawLine(
            color = Color.Gray,
            start = Offset(0f, i * cellSize),
            end = Offset(gridWidth, i * cellSize),
            strokeWidth = 1f
        )
    }
    
    // Draw vertical lines
    for (i in 0..GRID_SIZE) {
        drawLine(
            color = Color.Gray,
            start = Offset(i * cellSize, 0f),
            end = Offset(i * cellSize, gridHeight),
            strokeWidth = 1f
        )
    }
}

/**
 * Draws the colored cells on the canvas based on the [gridState].
 * This is an extension function for [DrawScope] to allow drawing directly within a Canvas composable.
 *
 * @param gridState The current state of the painting grid, a list of lists of [Color].
 * @param cellSize The size of each cell in the grid in pixels.
 */
private fun DrawScope.drawCells(gridState: List<List<Color>>, cellSize: Float) {
    // Draw cells from the grid state
    for (row in 0 until GRID_ROWS) {
        for (col in 0 until GRID_SIZE) {
            if (row < gridState.size && col < gridState[row].size) {
                val color = gridState[row][col]
                if (color != Color.White) { // Only draw if not the default background color
                    drawRect(
                        color = color,
                        topLeft = Offset(col * cellSize, row * cellSize),
                        size = Size(cellSize, cellSize)
                    )
                }
            }
        }
    }
}

/**
 * A composable that represents a single color choice in the [ColorPalette].
 *
 * @param color The [Color] of this box.
 * @param isSelected A boolean indicating if this color is currently selected.
 * @param onClick A lambda function invoked when this color box is clicked.
 */
@Composable
fun ColorBox(color: Color, isSelected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(color)
            .clickable(onClick = onClick)
            .border(
                width = if (isSelected) 4.dp else 2.dp,
                color = if (isSelected) Color.DarkGray else Color.LightGray,
                shape = CircleShape
            )
    )
}
