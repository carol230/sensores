package ec.edu.epn.laberintoloco.game

/** Tipos de casilla del laberinto. */
enum class Cell { WALL, FLOOR, HOLE, GOAL }

/**
 * Un nivel se define como una lista de textos:
 *  '#' muro, '.' piso, 'S' salida, 'G' meta, 'O' hoyo, '*' estrella.
 */
class Level(
    val name: String,
    val hint: String,
    val cols: Int,
    val rows: Int,
    private val cells: Array<Cell>,
    val startCol: Int,
    val startRow: Int,
    val stars: List<Pair<Int, Int>>,
) {
    fun cellAt(col: Int, row: Int): Cell =
        if (col < 0 || row < 0 || col >= cols || row >= rows) Cell.WALL
        else cells[row * cols + col]

    companion object {
        fun parse(name: String, hint: String, map: List<String>): Level {
            val rows = map.size
            val cols = map.first().length
            require(map.all { it.length == cols }) { "Las filas del nivel $name deben medir $cols" }
            val cells = Array(rows * cols) { Cell.FLOOR }
            var startCol = 1
            var startRow = 1
            val stars = mutableListOf<Pair<Int, Int>>()
            map.forEachIndexed { r, line ->
                line.forEachIndexed { c, ch ->
                    cells[r * cols + c] = when (ch) {
                        '#' -> Cell.WALL
                        'O' -> Cell.HOLE
                        'G' -> Cell.GOAL
                        else -> Cell.FLOOR
                    }
                    if (ch == 'S') {
                        startCol = c
                        startRow = r
                    }
                    if (ch == '*') stars.add(c to r)
                }
            }
            return Level(name, hint, cols, rows, cells, startCol, startRow, stars)
        }
    }
}

object Levels {
    val all: List<Level> = listOf(
        Level.parse(
            name = "Calentamiento",
            hint = "Inclina el teléfono y lleva la bolita a la meta verde.",
            map = listOf(
                "#########",
                "#S....#.#",
                "#.###.#.#",
                "#...#...#",
                "###.###.#",
                "#*..#...#",
                "#.###.###",
                "#...#..*#",
                "#.#.###.#",
                "#.#.....#",
                "#.#####.#",
                "#*....#G#",
                "#########",
            ),
        ),
        Level.parse(
            name = "Zona de hoyos",
            hint = "Esquiva los hoyos o gira la muñeca para saltarlos.",
            map = listOf(
                "#########",
                "#S..O...#",
                "#.#.#.#.#",
                "#.#...#.#",
                "#.#####.#",
                "#...O...#",
                "###.#.###",
                "#*O.#.O*#",
                "#.#.#.#.#",
                "#...O...#",
                "#.#####.#",
                "#...*..G#",
                "#########",
            ),
        ),
        Level.parse(
            name = "Gran final",
            hint = "Aquí no hay camino sin saltar. ¡Gira con fuerza!",
            map = listOf(
                "#########",
                "#S.O.O..#",
                "#.#####.#",
                "#.O...#.#",
                "#.#.#.#.#",
                "#...#O..#",
                "#####.#.#",
                "#*.O..#.#",
                "#.###.#.#",
                "#.O.*...#",
                "#.#####O#",
                "#..O...G#",
                "#########",
            ),
        ),
    )
}
