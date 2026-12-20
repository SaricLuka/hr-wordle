package hr.lukasaric.hrwordle.controller

import android.content.res.ColorStateList
import android.widget.GridLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import hr.lukasaric.hrwordle.R
import hr.lukasaric.hrwordle.view.AlphabetView

internal object CroatianTiles {
    const val COUNT = 5
    val alphabet = "A B C Č Ć D DŽ Đ E F G H I J K L LJ M N NJ O P R S Š T U V Z Ž".split(" ")
    private val tile = Regex("DŽ|LJ|NJ|.", RegexOption.DOT_MATCHES_ALL)

    fun split(input: String): List<String> =
        tile.findAll(input.uppercase()).map { it.value }.toList()

    fun isComplete(input: String) = split(input).size == COUNT
}

internal class LetterHistory {
    private val best = mutableMapOf<String, Int>()

    fun record(word: String, scores: List<Int>) {
        CroatianTiles.split(word).zip(scores).forEach { (letter, score) ->
            // A gray duplicate does not rule out a yellow or green copy.
            best[letter] = maxOf(best[letter] ?: 0, score)
        }
    }

    fun isAbsent(letter: String) = best[letter] == 0
}

class GameController(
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

    fun scoreRow(word: String, wordCorrectness: List<Int>) {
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
