package hr.lukasaric.hrwordle.model.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import hr.lukasaric.hrwordle.model.entity.Word

@Dao
interface WordDao {
    @Query("DELETE FROM words")
    suspend fun clear()

    @Query("SELECT * FROM words WHERE rijec = :rijec")
    suspend fun getWordByRijec(rijec: String): Word?

    @Query("SELECT * FROM words")
    suspend fun getAllWords(): List<Word>

    @Insert
    suspend fun insert(words: List<Word>)

    @Transaction
    suspend fun replaceWords(words: List<Word>) {
        clear()
        insert(words)
    }
}