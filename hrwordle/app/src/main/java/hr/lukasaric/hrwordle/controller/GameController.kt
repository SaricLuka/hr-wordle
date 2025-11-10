package hr.lukasaric.hrwordle.controller

import android.content.Context
import android.widget.GridLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import hr.lukasaric.hrwordle.R

class GameController(
    private val context: Context,
    private val gridLayout: GridLayout
) {
    private var currentRow = 0
    private val cols = 5

    fun checkLength(input: String): Boolean {
        return normalizeInput(input).size <= cols
    }

    fun normalizeInput(input: String): List<String> {
        val temp = input.toList()
        val strings = mutableListOf<String>()

        for (i in temp.indices) {
            if (temp[i] == 'J' && i - 1 >= 0 && strings.lastOrNull() in listOf("N", "L")) {
                strings[strings.lastIndex] = strings.last() + temp[i]
            } else if (temp[i] == 'Ž' && i - 1 >= 0 && strings.lastOrNull() == "D") {
                strings[strings.lastIndex] = strings.last() + temp[i]
            } else {
                strings.add(temp[i].toString())
            }
        }

        return strings
    }

    fun fillGrid(input: String) {
        val normalized = normalizeInput(input)
        val startIndex = currentRow * cols

        if(currentRow <= 5) {
            for (j in 0 until cols) {
                val tile = gridLayout.getChildAt(startIndex + j) as TextView
                tile.text = if (j < normalized.size) normalized[j] else ""
            }
        }
    }

    fun colorGrid(wordCorrectness: List<Int>) {
        val startIndex = currentRow * cols
        for (j in 0 until cols) {
            val tile = gridLayout.getChildAt(startIndex + j) as TextView
            val color = when (wordCorrectness[j]) {
                0 -> R.color.wordle_gray
                1 -> R.color.wordle_yellow
                2 -> R.color.wordle_green
                else -> R.color.black
            }
            tile.setBackgroundColor(ContextCompat.getColor(context, color))
        }
    }

    fun advanceRow() {
        currentRow++
    }
}
