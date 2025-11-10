package hr.lukasaric.hrwordle.controller
import android.content.Context
import hr.lukasaric.hrwordle.model.db.WordDatabase
import hr.lukasaric.hrwordle.model.entity.Word
import hr.lukasaric.hrwordle.model.network.RetrofitInstance
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class WordController(private val context: Context) {
    private val wordDao = WordDatabase.getInstance(context).wordDao()

    suspend fun getAllWords(): List<Word> {
        return wordDao.getAll()
    }

    suspend fun getWordByRijec(input: String): Word? {
        return wordDao.getWordByRijec(input)
    }

    suspend fun insertWord(word: Word) {
        wordDao.insert(word)
    }

    fun loadWords(
        onComplete: () -> Unit
    ) {
        CoroutineScope(Dispatchers.IO).launch {
            var words = getAllWords()
            if (words.isEmpty()) {
                val response = RetrofitInstance.api.getWords()
                for (word in response) {
                    insertWord(
                        Word(
                            rijec = word[1].toString(),
                            vrsta = word[2].toString(),
                            definicija = word[3].toString()
                        )
                    )
                }
            }
            withContext(Dispatchers.Main) {
                onComplete()
            }
        }
    }

    fun resetDatabase(context: Context) {
        context.deleteDatabase("hrWordle.db")
    }
}
