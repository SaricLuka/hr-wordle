package hr.lukasaric.hrwordle

import hr.lukasaric.hrwordle.controller.CroatianTiles
import hr.lukasaric.hrwordle.controller.LetterHistory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CroatianTilesTest {
    @Test fun displayAndSubmissionUseTheSameFiveTiles() {
        val examples = mapOf(
            "džoint" to "DŽ O I N T",
            "knjiga" to "K NJ I G A",
            "ljubav" to "LJ U B A V",
            "daljnji" to "D A LJ NJ I",
            "koralj" to "K O R A LJ",
            "kuhar" to "K U H A R"
        )
        for ((word, expected) in examples) {
            for (input in listOf(word, word.uppercase(), word.replaceFirstChar { it.uppercase() })) {
                assertEquals(expected.split(" "), CroatianTiles.split(input))
                assertTrue(CroatianTiles.isComplete(input))
            }
        }
    }

    @Test fun submissionRequiresExactlyFiveTiles() {
        assertFalse(CroatianTiles.isComplete("džoin"))
        assertFalse(CroatianTiles.isComplete("knjigaa"))
        assertFalse(CroatianTiles.isComplete(""))
    }

    @Test fun absentDigraphsDoNotEliminateIndividualLetters() {
        val history = LetterHistory()
        assertEquals(30, CroatianTiles.alphabet.distinct().size)
        history.record("džljnjab", listOf(0, 0, 0, 1, 2))
        assertEquals(listOf("DŽ", "LJ", "NJ"), CroatianTiles.alphabet.filter(history::isAbsent))
    }

    @Test fun grayDuplicatesNeverOverrideConfirmedLetters() {
        val history = LetterHistory()
        history.record("banan", listOf(0, 0, 2, 1, 0))
        assertEquals(listOf("B"), CroatianTiles.alphabet.filter(history::isAbsent))
        history.record("kanal", listOf(0, 1, 2, 0, 0))
        assertEquals(listOf("B", "K", "L"), CroatianTiles.alphabet.filter(history::isAbsent))
    }
}
