package hr.lukasaric.hrwordle.model.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import hr.lukasaric.hrwordle.model.db.dao.WordDao
import hr.lukasaric.hrwordle.model.entity.Word

@Database(entities = [Word::class], version = 1)
abstract class WordDatabase : RoomDatabase() {

    companion object {
        @Volatile private var INSTANCE: WordDatabase? = null

        fun getInstance(context: Context): WordDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    WordDatabase::class.java,
                    "hrWordle.db"
                ).build().also { INSTANCE = it }
            }
        }
    }

    abstract fun wordDao(): WordDao
}