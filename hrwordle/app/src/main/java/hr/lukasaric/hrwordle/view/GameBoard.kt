package hr.lukasaric.hrwordle.view

import android.content.res.ColorStateList
import android.widget.GridLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import hr.lukasaric.hrwordle.R
import hr.lukasaric.hrwordle.controller.CroatianTiles
import hr.lukasaric.hrwordle.controller.LetterHistory
import hr.lukasaric.hrwordle.model.Guess

class GameBoard(
    private val gridLayout: GridLayout,
    private val alphabet: AlphabetView
) {
    private val cols = CroatianTiles.COUNT
    private val history = LetterHistory()
    private var currentRow = 0

    fun fillGrid(input: String) {
        val normalized = CroatianTiles.split(input)
        val startIndex = currentRow * cols

        if (currentRow < gridLayout.rowCount) {
            for (j in 0 until cols) {
                val tile = gridLayout.getChildAt(startIndex + j) as TextView
                tile.text = if (j < normalized.size) normalized[j] else ""
            }
        }
    }

    fun scoreRow(guess: Guess) {
        val (word, wordCorrectness) = guess
        fillGrid(word)
        val startIndex = currentRow * cols
        for (j in 0 until cols) {
            val tile = gridLayout.getChildAt(startIndex + j) as TextView
            val color = when (wordCorrectness[j]) {
                0 -> R.color.wordle_gray
                1 -> R.color.wordle_yellow
                2 -> R.color.wordle_green
                else -> R.color.black
            }
            tile.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(tile.context, color))
            tile.setTextColor(ContextCompat.getColor(tile.context, R.color.white))
        }
        history.record(word, wordCorrectness)
        alphabet.showAbsentLetters(history::isAbsent)
        currentRow++
    }
}
