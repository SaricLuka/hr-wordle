package hr.lukasaric.hrwordle.controller
import android.content.Context
import hr.lukasaric.hrwordle.model.db.WordDatabase
import hr.lukasaric.hrwordle.model.entity.Word
import hr.lukasaric.hrwordle.model.network.RetrofitInstance
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

class WordController(context: Context) {
    private val wordDao = WordDatabase.getInstance(context).wordDao()

    suspend fun getWordByRijec(input: String): Word? {
        return wordDao.getWordByRijec(input)
    }

    internal suspend fun createWordSearch(): WordSearch = withContext(Dispatchers.Default) {
        WordSearch(wordDao.getAllWords())
    }

    suspend fun loadWords() {
        val rows = RetrofitInstance.api.getWords()
        if (rows.isEmpty() || rows.any { it.size < 4 }) {
            throw IOException("Invalid word list")
        }
        val words = rows.map { row ->
            Word(rijec = row[1].toString(), vrsta = row[2].toString(), definicija = row[3].toString())
        }
        wordDao.replaceWords(words)
    }
}
