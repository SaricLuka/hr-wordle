package hr.lukasaric.hrwordle.controller

import hr.lukasaric.hrwordle.model.GamePreferences
import hr.lukasaric.hrwordle.model.Guess
import hr.lukasaric.hrwordle.model.entity.WordleResponse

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
    private val daily: Boolean,
    private val preferences: GamePreferences,
    private val words: WordController,
    private val api: WordApiController,
    private val rowCount: Int
) {
    companion object {
        fun isVictory(scores: List<Int>) =
            scores.size == CroatianTiles.COUNT && scores.all { it == 2 }
    }

    private val guesses = mutableListOf<Guess>()
    private var submitting = false
    val rows: List<Guess> get() = guesses
    var hintUsed = daily && preferences.hintUsed()
        private set

    init {
        if (daily) {
            guesses += preferences.loadToday().take(rowCount).filter {
                CroatianTiles.isComplete(it.word) && it.scores.size == CroatianTiles.COUNT
            }
        }
    }

    fun restoreRandomHint(used: Boolean) {
        if (!daily) hintUsed = used
    }

    suspend fun hint() = if (daily) api.getWordOfTheDayHint() else api.getRandomWordHint()

    fun markHintUsed() {
        hintUsed = true
        if (daily) preferences.markHintUsed()
    }

    suspend fun submit(input: String): WordleResponse? {
        if (submitting || guesses.size >= rowCount || !CroatianTiles.isComplete(input)) return null
        submitting = true
        try {
            if (words.getWordByRijec(input) == null) return null
            val response = if (daily) api.getWordOfTheDay(input) else api.getRandomWord(input)
            if (response.wordCorrectness.size != CroatianTiles.COUNT) return null
            guesses += Guess(input.uppercase(), response.wordCorrectness)
            if (daily) preferences.saveToday(guesses)
            return response
        } finally {
            submitting = false
        }
    }
}
