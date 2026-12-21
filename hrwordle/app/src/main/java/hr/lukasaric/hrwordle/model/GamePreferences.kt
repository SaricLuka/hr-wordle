package hr.lukasaric.hrwordle.model

import android.content.Context
import androidx.core.content.edit
import java.time.LocalDate
import org.json.JSONArray
import org.json.JSONException

data class Guess(val word: String, val scores: List<Int>)

class GamePreferences(context: Context) {
    private val prefs = context.getSharedPreferences("daily_prefs", Context.MODE_PRIVATE)

    private companion object {
        const val DATE = "saved_date"
        const val WORDS = "progress_words"
        const val SCORES = "progress_correctness"
        const val HINT_DATE = "hint_date"
    }

    fun hintUsed() = prefs.getString(HINT_DATE, null) == LocalDate.now().toString()

    fun markHintUsed() {
        prefs.edit { putString(HINT_DATE, LocalDate.now().toString()) }
    }

    fun loadToday(): List<Guess> {
        if (prefs.getString(DATE, null) != LocalDate.now().toString()) return emptyList()
        return try {
            val words = JSONArray(prefs.getString(WORDS, null) ?: return emptyList())
            val scores = JSONArray(prefs.getString(SCORES, null) ?: return emptyList())
            List(minOf(words.length(), scores.length())) { index ->
                val row = scores.getJSONArray(index)
                Guess(words.getString(index), List(row.length()) { row.getInt(it) })
            }
        } catch (_: JSONException) {
            emptyList()
        }
    }

    fun saveToday(guesses: List<Guess>) {
        prefs.edit {
            putString(DATE, LocalDate.now().toString())
            putString(WORDS, JSONArray(guesses.map { it.word }).toString())
            putString(SCORES, JSONArray(guesses.map { it.scores }).toString())
        }
    }
}
