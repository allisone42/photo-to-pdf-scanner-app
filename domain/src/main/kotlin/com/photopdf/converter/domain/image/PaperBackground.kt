package com.photopdf.converter.domain.image

import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * An estimate of the bare paper colour at every point of a page photo.
 *
 * Phone photos of paper are rarely evenly lit: there are shadows, gradients and colour casts.
 * Dividing each pixel by the local paper colour removes all of these at once and turns the paper white,
 * while ink, which is much darker than the paper around it, stays dark.
 *
 * The estimate is computed on a coarse grid: in every cell, the pixels nearly as bright as the cell's brightest
 * one are averaged. Ink is far darker than the paper around it and is left out, while paper in a shadow
 * gradient is included evenly. Remaining small dark spots, such as bold headings, are then removed with a
 * morphological closing, which leaves smooth lighting gradients exactly as they are, and the grid is smoothed.
 * Beyond the grid's borders, the lighting is assumed to continue its trend, so a shadow that deepens towards
 * the edge of the page is followed right up to the edge.
 */
internal class PaperBackground private constructor(
    private val cellSize: Int,
    private val red: Grid,
    private val green: Grid,
    private val blue: Grid,
) {

    /** Returns the image with the paper colour divided out: paper becomes white, lighting becomes even. */
    fun normalize(image: RgbImage): RgbImage {
        val width = image.width
        val columns = red.columns
        val target = IntArray(image.pixels.size)
        val rowRed = FloatArray(columns)
        val rowGreen = FloatArray(columns)
        val rowBlue = FloatArray(columns)
        val columnPositions = FloatArray(width) { x -> gridPosition(x, columns) }

        for (y in 0 until image.height) {
            val rowPosition = gridPosition(y, red.rows)
            red.interpolateRow(rowPosition, rowRed)
            green.interpolateRow(rowPosition, rowGreen)
            blue.interpolateRow(rowPosition, rowBlue)
            val rowStart = y * width
            for (x in 0 until width) {
                val position = columnPositions[x]
                val left = position.toInt()
                val right = min(left + 1, columns - 1)
                val fraction = position - left
                val color = image.pixels[rowStart + x]
                target[rowStart + x] = Argb.opaque(
                    divide(Argb.red(color), lerp(rowRed[left], rowRed[right], fraction)),
                    divide(Argb.green(color), lerp(rowGreen[left], rowGreen[right], fraction)),
                    divide(Argb.blue(color), lerp(rowBlue[left], rowBlue[right], fraction)),
                )
            }
        }
        return RgbImage(width, image.height, target)
    }

    /**
     * Maps a pixel coordinate to a fractional coordinate between the centres of the grid's cells.
     * The grids are extended by one cell on each side, so pixels near the edge lie between two cell centres too.
     */
    private fun gridPosition(pixel: Int, cells: Int): Float =
        ((pixel + 0.5f) / cellSize - 0.5f + INTERPOLATION_BORDER).coerceIn(0f, (cells - 1).toFloat())

    companion object {
        private const val CELLS_ALONG_LONG_SIDE = 40
        private const val MIN_CELL_SIZE = 4
        private const val CLOSING_RADIUS = 1
        private const val SMOOTHING_RADIUS = 1
        private const val REFERENCE_PERCENTILE = 0.95f

        /** Pixels at least this share as bright as the brightest pixel of their cell count as paper. */
        private const val PAPER_SHARE = 0.75f

        /** Cells added on each side before refining, so the cells at the border are refined like all others. */
        private const val REFINING_BORDER = 2 * CLOSING_RADIUS + SMOOTHING_RADIUS

        /** Cells added on each side of the refined grid for interpolating the outermost pixels. */
        private const val INTERPOLATION_BORDER = 1

        /**
         * Lower limit for the paper estimate, relative to the brightest paper. It keeps large dark areas
         * such as photos on the page from being brightened as if they were shadows.
         */
        private const val MIN_RELATIVE_BRIGHTNESS = 0.4f
        private const val WHITE = 255f

        fun estimate(image: RgbImage): PaperBackground {
            val cellSize = max(MIN_CELL_SIZE, ceilDiv(max(image.width, image.height), CELLS_ALONG_LONG_SIDE))
            val cells = PaperCells(image, cellSize)
            return PaperBackground(
                cellSize = cellSize,
                red = refine(cells.red),
                green = refine(cells.green),
                blue = refine(cells.blue),
            )
        }

        /**
         * Removes remaining dark spots with a closing (the maximum of the neighbours, then the minimum),
         * smooths the result, enforces the lower limit and extends the grid for interpolation.
         */
        private fun refine(paper: Grid): Grid {
            val smoothed = paper.extended(REFINING_BORDER)
                .neighbourhood(CLOSING_RADIUS) { it.max() }
                .neighbourhood(CLOSING_RADIUS) { it.min() }
                .neighbourhood(SMOOTHING_RADIUS) { it.average().toFloat() }
                .shrunk(REFINING_BORDER)
            val floor = max(1f, MIN_RELATIVE_BRIGHTNESS * smoothed.percentile(REFERENCE_PERCENTILE))
            return smoothed.extended(INTERPOLATION_BORDER).atLeast(floor)
        }

        private fun divide(value: Int, paper: Float): Int = min(WHITE, value * WHITE / paper).roundToInt()

        private fun lerp(start: Float, end: Float, fraction: Float): Float = start + (end - start) * fraction
    }

    /** Per-cell paper colour: the average of the pixels nearly as bright as the cell's brightest pixel. */
    private class PaperCells(private val image: RgbImage, private val cellSize: Int) {
        private val columns = ceilDiv(image.width, cellSize)
        private val rows = ceilDiv(image.height, cellSize)
        val red: Grid
        val green: Grid
        val blue: Grid

        init {
            val paperThreshold = brightestLuminancePerCell().map { it * PAPER_SHARE }
            val sumRed = FloatArray(columns * rows)
            val sumGreen = FloatArray(columns * rows)
            val sumBlue = FloatArray(columns * rows)
            val counts = IntArray(columns * rows)
            forEachPixel { cell, color ->
                if (Argb.luminance(color) >= paperThreshold[cell]) {
                    sumRed[cell] += Argb.red(color).toFloat()
                    sumGreen[cell] += Argb.green(color).toFloat()
                    sumBlue[cell] += Argb.blue(color).toFloat()
                    counts[cell]++
                }
            }
            // The brightest pixel of every cell always counts, so counts are never zero.
            red = Grid(columns, rows, FloatArray(counts.size) { sumRed[it] / counts[it] })
            green = Grid(columns, rows, FloatArray(counts.size) { sumGreen[it] / counts[it] })
            blue = Grid(columns, rows, FloatArray(counts.size) { sumBlue[it] / counts[it] })
        }

        private fun brightestLuminancePerCell(): IntArray {
            val brightest = IntArray(columns * rows)
            forEachPixel { cell, color -> brightest[cell] = max(brightest[cell], Argb.luminance(color)) }
            return brightest
        }

        private inline fun forEachPixel(action: (cell: Int, color: Int) -> Unit) {
            for (y in 0 until image.height) {
                val firstCellOfRow = (y / cellSize) * columns
                val rowStart = y * image.width
                for (x in 0 until image.width) {
                    action(firstCellOfRow + x / cellSize, image.pixels[rowStart + x])
                }
            }
        }
    }
}

/** One brightness value (0..255) per grid cell, stored row by row. */
internal class Grid(val columns: Int, val rows: Int, private val values: FloatArray) {

    init {
        require(values.size == columns * rows) { "Expected ${columns * rows} values, got ${values.size}" }
    }

    operator fun get(column: Int, row: Int): Float = values[row * columns + column]

    /**
     * Adds [cells] cells on every side. Their values continue the trend of the two outermost cells
     * (linear extrapolation), so gradients run on smoothly across the border.
     */
    fun extended(cells: Int): Grid {
        val widerColumns = columns + 2 * cells
        val wider = Grid(widerColumns, rows, FloatArray(widerColumns * rows) { index ->
            val row = index / widerColumns
            extrapolated(index % widerColumns - cells, columns) { this[it, row] }
        })
        val tallerRows = rows + 2 * cells
        return Grid(widerColumns, tallerRows, FloatArray(widerColumns * tallerRows) { index ->
            val column = index % widerColumns
            extrapolated(index / widerColumns - cells, rows) { wider[column, it] }
        })
    }

    /** Removes [cells] cells from every side: the opposite of [extended]. */
    fun shrunk(cells: Int): Grid {
        val narrowerColumns = columns - 2 * cells
        val shorterRows = rows - 2 * cells
        return Grid(narrowerColumns, shorterRows, FloatArray(narrowerColumns * shorterRows) { index ->
            this[index % narrowerColumns + cells, index / narrowerColumns + cells]
        })
    }

    /** Combines every cell with its neighbours within [radius] cells (as far as the grid reaches). */
    fun neighbourhood(radius: Int, combine: (List<Float>) -> Float): Grid =
        Grid(columns, rows, FloatArray(values.size) { index ->
            val column = index % columns
            val row = index / columns
            val neighbours = buildList {
                for (y in max(0, row - radius)..min(rows - 1, row + radius)) {
                    for (x in max(0, column - radius)..min(columns - 1, column + radius)) {
                        add(this@Grid[x, y])
                    }
                }
            }
            combine(neighbours)
        })

    fun atLeast(floor: Float): Grid = Grid(columns, rows, FloatArray(values.size) { max(values[it], floor) })

    fun percentile(fraction: Float): Float {
        val sorted = values.sorted()
        return sorted[((sorted.size - 1) * fraction).toInt()]
    }

    /** Fills [target] with the value of every column, interpolated at the fractional row [position]. */
    fun interpolateRow(position: Float, target: FloatArray) {
        val top = position.toInt()
        val bottom = min(top + 1, rows - 1)
        val fraction = position - top
        for (column in 0 until columns) {
            target[column] = this[column, top] + (this[column, bottom] - this[column, top]) * fraction
        }
    }

    private companion object {
        private const val MAX_VALUE = 255f

        /** The value at [index] of a line of [length] values, extrapolated linearly beyond both ends. */
        inline fun extrapolated(index: Int, length: Int, valueAt: (Int) -> Float): Float {
            val value = when {
                index in 0 until length -> return valueAt(index)
                length == 1 -> valueAt(0)
                index < 0 -> valueAt(0) + (valueAt(0) - valueAt(1)) * -index
                else -> valueAt(length - 1) + (valueAt(length - 1) - valueAt(length - 2)) * (index - length + 1)
            }
            return value.coerceIn(0f, MAX_VALUE)
        }
    }
}
