package hr.lukasaric.hrwordle.model.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "words")
data class Word(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val rijec: String,
    val vrsta: String,
    val definicija: String
)