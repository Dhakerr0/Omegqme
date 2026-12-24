package com.example.data.remote

import com.squareup.moshi.Json
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.util.concurrent.TimeUnit

data class GamerPowerDto(
    @Json(name = "id") val id: Long = 0L,
    @Json(name = "title") val title: String = "",
    @Json(name = "worth") val worth: String? = null,
    @Json(name = "thumbnail") val thumbnail: String? = null,
    @Json(name = "image") val image: String? = null,
    @Json(name = "description") val description: String? = null,
    @Json(name = "instructions") val instructions: String? = null,
    @Json(name = "open_giveaway_url") val openGiveawayUrl: String? = null,
    @Json(name = "published_date") val publishedDate: String? = null,
    @Json(name = "type") val type: String? = null,
    @Json(name = "platforms") val platforms: String? = null,
    @Json(name = "end_date") val endDate: String? = null,
    @Json(name = "users") val users: Int? = null,
    @Json(name = "status") val status: String? = null,
    @Json(name = "gamerpower_url") val gamerpowerUrl: String? = null,
)

interface GamerPowerApi {
    @GET("giveaways")
    suspend fun getGiveaways(
        @Query("platform") platform: String? = null,
        @Query("type") type: String? = null,
        @Query("sort-by") sortBy: String = "popularity",
    ): List<GamerPowerDto>
}

data class CheapSharkDealDto(
    @Json(name = "internalName") val internalName: String? = null,
    @Json(name = "title") val title: String = "",
    @Json(name = "metacriticLink") val metacriticLink: String? = null,
    @Json(name = "dealID") val dealID: String = "",
    @Json(name = "storeID") val storeID: String = "1",
    @Json(name = "gameID") val gameID: String = "",
    @Json(name = "salePrice") val salePrice: String = "0",
    @Json(name = "normalPrice") val normalPrice: String = "0",
    @Json(name = "isOnSale") val isOnSale: String? = "1",
    @Json(name = "savings") val savings: String = "0",
    @Json(name = "metacriticScore") val metacriticScore: String? = "0",
    @Json(name = "steamRatingText") val steamRatingText: String? = null,
    @Json(name = "steamRatingPercent") val steamRatingPercent: String? = "0",
    @Json(name = "steamRatingCount") val steamRatingCount: String? = "0",
    @Json(name = "steamAppID") val steamAppID: String? = null,
    @Json(name = "releaseDate") val releaseDate: Long? = null,
    @Json(name = "dealRating") val dealRating: String? = "0",
    @Json(name = "thumb") val thumb: String? = null,
)

data class CheapSharkGameLookupDto(
    @Json(name = "info") val info: CheapSharkGameInfoDto? = null,
    @Json(name = "cheapestPriceEver") val cheapestPriceEver: CheapSharkCheapestDto? = null,
    @Json(name = "deals") val deals: List<CheapSharkOfferDto> = emptyList(),
)

data class CheapSharkGameInfoDto(
    @Json(name = "title") val title: String? = null,
    @Json(name = "steamAppID") val steamAppID: String? = null,
    @Json(name = "thumb") val thumb: String? = null,
)

data class CheapSharkCheapestDto(
    @Json(name = "price") val price: String? = null,
    @Json(name = "date") val date: Long? = null,
)

data class CheapSharkOfferDto(
    @Json(name = "storeID") val storeID: String = "1",
    @Json(name = "dealID") val dealID: String = "",
    @Json(name = "price") val price: String = "0",
    @Json(name = "retailPrice") val retailPrice: String = "0",
    @Json(name = "savings") val savings: String = "0",
)

interface CheapSharkApi {
    @GET("deals")
    suspend fun getDeals(
        @Query("storeID") storeId: String? = null,
        @Query("title") title: String? = null,
        @Query("sortBy") sortBy: String = "Deal Rating",
        @Query("pageSize") pageSize: Int = 30,
        @Query("upperPrice") upperPrice: Int? = null,
        @Query("onSale") onSale: Int? = 1,
    ): List<CheapSharkDealDto>

    @GET("games")
    suspend fun getGameDetails(
        @Query("id") gameId: String,
    ): CheapSharkGameLookupDto
}

object NetworkModule {
    private val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    private val okHttpClient: OkHttpClient by lazy {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val request = chain.request().newBuilder()
                    .header("User-Agent", "omegame/1.0 (Android; GameDealAggregator)")
                    .header("Accept", "application/json")
                    .build()
                chain.proceed(request)
            }
            .addInterceptor(logging)
            .build()
    }

    val gamerPowerApi: GamerPowerApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://www.gamerpower.com/api/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(GamerPowerApi::class.java)
    }

    val cheapSharkApi: CheapSharkApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://www.cheapshark.com/api/1.0/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(CheapSharkApi::class.java)
    }
}
