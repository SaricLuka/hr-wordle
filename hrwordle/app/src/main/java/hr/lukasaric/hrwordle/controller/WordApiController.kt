package hr.lukasaric.hrwordle.controller

import android.content.Context
import hr.lukasaric.hrwordle.model.entity.WordleResponse
import hr.lukasaric.hrwordle.model.network.RetrofitInstance
import hr.lukasaric.hrwordle.utility.SecurePrefs

class WordApiController(private val context: Context) {
    private val securePrefs = SecurePrefs(context)

    suspend fun getWordOfTheDay(checkWord: String): WordleResponse {
        return RetrofitInstance.api.getWordOfTheDay(checkWord, securePrefs.getIdToken() ?: "")
    }

    suspend fun getRandomWord(checkWord: String): WordleResponse {
        return RetrofitInstance.api.getRandomWord(checkWord,securePrefs.getIdToken() ?: "")
    }

    suspend fun getWordOfTheDayHint(): String {
        return RetrofitInstance.api.getWordOfTheDayHint(securePrefs.getIdToken() ?: "")
    }

    suspend fun getRandomWordHint(): String {
        return RetrofitInstance.api.getRandomWordHint(securePrefs.getIdToken() ?: "")
    }
}