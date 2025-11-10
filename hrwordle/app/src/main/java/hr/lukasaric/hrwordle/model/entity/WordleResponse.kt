package hr.lukasaric.hrwordle.model.entity

import com.google.gson.annotations.SerializedName

data class WordleResponse(
    @SerializedName("word_correctness")
    val wordCorrectness: List<Int>,
    val word: Word?
)
