package hr.lukasaric.hrwordle

import hr.lukasaric.hrwordle.controller.GameController
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GameControllerTest {
    @Test fun victoryRequiresFiveCorrectTiles() {
        assertTrue(GameController.isVictory(listOf(2, 2, 2, 2, 2)))
        assertFalse(GameController.isVictory(listOf(2, 2, 1, 2, 2)))
        assertFalse(GameController.isVictory(listOf(0, 2, 2, 2, 2)))
    }

    @Test fun incompleteOrInvalidScoresCannotWin() {
        assertFalse(GameController.isVictory(emptyList()))
        assertFalse(GameController.isVictory(listOf(2, 2, 2, 2)))
        assertFalse(GameController.isVictory(listOf(2, 2, 2, 2, 3)))
    }
}
