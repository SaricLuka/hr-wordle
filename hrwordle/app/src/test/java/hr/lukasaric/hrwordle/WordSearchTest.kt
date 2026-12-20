package hr.lukasaric.hrwordle

import hr.lukasaric.hrwordle.controller.WordSearch
import hr.lukasaric.hrwordle.model.entity.Word
import org.junit.Assert.assertEquals
import org.junit.Test

class WordSearchTest {
    private val words = listOf("žlica", "ćuk", "čaj", "zora", "čaša", "celer").map {
        Word(rijec = it, vrsta = "imenica", definicija = it)
    }
    private val search = WordSearch(words)

    @Test fun blankQueryReturnsAllWordsInCroatianOrder() {
        assertEquals(listOf("celer", "čaj", "čaša", "ćuk", "zora", "žlica"),
            search.find("  ").map { it.rijec })
    }

    @Test fun matchesSubstringsWithoutChangingTheOriginalEntry() {
        assertEquals(listOf(words[4]), search.find(" AŠ "))
        assertEquals(emptyList<Word>(), search.find("zzz"))
        assertEquals(words.size, search.find("").size)
    }
}
