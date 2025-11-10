package hr.lukasaric.hrwordle.model.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import hr.lukasaric.hrwordle.model.entity.Word

@Dao
interface WordDao {
    @Query("SELECT * FROM words")
    suspend fun getAll(): List<Word>

    @Query("SELECT * FROM words WHERE rijec = :rijec")
    suspend fun getWordByRijec(rijec: String): Word?

    @Insert
    suspend fun insert(word: Word)
}