package hr.lukasaric.hrwordle.model.network

import hr.lukasaric.hrwordle.model.entity.WordleResponse
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Query

interface RetrofitService {
    @GET("/words")
    suspend fun getWords(): List<List<Any>>

    @GET("/word-of-the-day")
    suspend fun getWordOfTheDay(@Query("check_word") checkWord: String, @Header("Id-token") idToken: String): WordleResponse

    @GET("/random-word")
    suspend fun getRandomWord(@Query("check_word") checkWord: String, @Header("Id-token") idToken: String): WordleResponse

    @GET("/word-of-the-day-hint")
    suspend fun getWordOfTheDayHint(@Header("Id-token") idToken: String): String

    @GET("/random-word-hint")
    suspend fun getRandomWordHint( @Header("Id-token") idToken: String): String

}