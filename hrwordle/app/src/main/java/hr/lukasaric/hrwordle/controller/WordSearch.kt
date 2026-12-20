package hr.lukasaric.hrwordle.controller

import hr.lukasaric.hrwordle.model.entity.Word
import java.text.Collator
import java.util.Locale

internal class WordSearch(words: List<Word>) {
    private val sortedWords = Collator.getInstance(Locale.forLanguageTag("hr")).let { order ->
        words.sortedWith { a, b -> order.compare(a.rijec, b.rijec) }
    }

    fun find(query: String): List<Word> {
        val term = query.trim()
        if (term.isEmpty()) return sortedWords
        return sortedWords.filter { it.rijec.contains(term, ignoreCase = true) }
    }
}
