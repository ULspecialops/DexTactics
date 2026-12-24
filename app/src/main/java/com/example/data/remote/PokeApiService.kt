package com.example.data.remote

import android.content.Context
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import okhttp3.Cache
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import java.io.File
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class NamedApiResource(
    val name: String,
    val url: String
)

@JsonClass(generateAdapter = true)
data class PokemonListResponse(
    val count: Int,
    val results: List<NamedApiResource>
)

@JsonClass(generateAdapter = true)
data class PokemonTypeSlotDto(
    val slot: Int,
    val type: NamedApiResource
)

@JsonClass(generateAdapter = true)
data class PokemonStatSlotDto(
    @Json(name = "base_stat") val baseStat: Int,
    val effort: Int,
    val stat: NamedApiResource
)

@JsonClass(generateAdapter = true)
data class PokemonAbilitySlotDto(
    val ability: NamedApiResource,
    @Json(name = "is_hidden") val isHidden: Boolean,
    val slot: Int
)

@JsonClass(generateAdapter = true)
data class PokemonMoveVersionDto(
    @Json(name = "level_learned_at") val levelLearnedAt: Int,
    @Json(name = "move_learn_method") val moveLearnMethod: NamedApiResource,
    @Json(name = "version_group") val versionGroup: NamedApiResource? = null
)

@JsonClass(generateAdapter = true)
data class PokemonMoveSlotDto(
    val move: NamedApiResource,
    @Json(name = "version_group_details") val versionGroupDetails: List<PokemonMoveVersionDto>
)

@JsonClass(generateAdapter = true)
data class PokemonDetailDto(
    val id: Int,
    val name: String,
    val height: Int,
    val weight: Int,
    @Json(name = "base_experience") val baseExperience: Int?,
    val types: List<PokemonTypeSlotDto>,
    val stats: List<PokemonStatSlotDto>,
    val abilities: List<PokemonAbilitySlotDto>,
    val moves: List<PokemonMoveSlotDto>,
    val species: NamedApiResource? = null
)

@JsonClass(generateAdapter = true)
data class GenusDto(
    val genus: String,
    val language: NamedApiResource
)

@JsonClass(generateAdapter = true)
data class FlavorTextDto(
    @Json(name = "flavor_text") val flavorText: String,
    val language: NamedApiResource
)

@JsonClass(generateAdapter = true)
data class UrlRefDto(
    val url: String
)

@JsonClass(generateAdapter = true)
data class PokemonVarietyDto(
    @Json(name = "is_default") val isDefault: Boolean,
    val pokemon: NamedApiResource
)

@JsonClass(generateAdapter = true)
data class PokemonSpeciesDto(
    val id: Int,
    val genera: List<GenusDto>,
    @Json(name = "flavor_text_entries") val flavorTextEntries: List<FlavorTextDto>,
    @Json(name = "evolution_chain") val evolutionChain: UrlRefDto? = null,
    val varieties: List<PokemonVarietyDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class EvolutionDetailDto(
    @Json(name = "min_level") val minLevel: Int?,
    @Json(name = "min_happiness") val minHappiness: Int?,
    @Json(name = "min_affection") val minAffection: Int?,
    @Json(name = "min_beauty") val minBeauty: Int?,
    val item: NamedApiResource?,
    @Json(name = "held_item") val heldItem: NamedApiResource?,
    @Json(name = "known_move") val knownMove: NamedApiResource?,
    @Json(name = "time_of_day") val timeOfDay: String?,
    val trigger: NamedApiResource?
)

@JsonClass(generateAdapter = true)
data class ChainLinkDto(
    val species: NamedApiResource,
    @Json(name = "evolution_details") val evolutionDetails: List<EvolutionDetailDto>,
    @Json(name = "evolves_to") val evolvesTo: List<ChainLinkDto>
)

@JsonClass(generateAdapter = true)
data class EvolutionChainDto(
    val id: Int,
    val chain: ChainLinkDto
)

@JsonClass(generateAdapter = true)
data class MoveEffectEntryDto(
    val effect: String,
    @Json(name = "short_effect") val shortEffect: String,
    val language: NamedApiResource
)

@JsonClass(generateAdapter = true)
data class MoveMetaDto(
    val ailment: NamedApiResource? = null,
    @Json(name = "ailment_chance") val ailmentChance: Int? = 0,
    @Json(name = "flinch_chance") val flinchChance: Int? = 0,
    @Json(name = "stat_chance") val statChance: Int? = 0,
    @Json(name = "min_hits") val minHits: Int? = null,
    @Json(name = "max_hits") val maxHits: Int? = null,
    val drain: Int? = 0,
    val healing: Int? = 0,
    @Json(name = "crit_rate") val critRate: Int? = 0,
    val category: NamedApiResource? = null
)

@JsonClass(generateAdapter = true)
data class MoveStatChangeDto(
    val change: Int = 0,
    val stat: NamedApiResource
)

@JsonClass(generateAdapter = true)
data class MoveDetailDto(
    val id: Int,
    val name: String,
    val accuracy: Int?,
    val power: Int?,
    val pp: Int?,
    val priority: Int,
    val type: NamedApiResource,
    @Json(name = "damage_class") val damageClass: NamedApiResource,
    @Json(name = "effect_entries") val effectEntries: List<MoveEffectEntryDto>,
    @Json(name = "effect_chance") val effectChance: Int?,
    val target: NamedApiResource? = null,
    val meta: MoveMetaDto? = null,
    @Json(name = "stat_changes") val statChanges: List<MoveStatChangeDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class AbilityEffectEntryDto(
    val effect: String,
    @Json(name = "short_effect") val shortEffect: String,
    val language: NamedApiResource
)

@JsonClass(generateAdapter = true)
data class AbilityDetailDto(
    val id: Int,
    val name: String,
    val generation: NamedApiResource?,
    @Json(name = "effect_entries") val effectEntries: List<AbilityEffectEntryDto>,
    @Json(name = "flavor_text_entries") val flavorTextEntries: List<FlavorTextDto>
)

interface PokeApiService {
    @GET("pokemon")
    suspend fun getPokemonIndex(
        @Query("limit") limit: Int = 1025,
        @Query("offset") offset: Int = 0
    ): PokemonListResponse

    @GET("pokemon/{id}")
    suspend fun getPokemonDetail(@Path("id") id: Int): PokemonDetailDto

    @GET("pokemon-species/{id}")
    suspend fun getPokemonSpecies(@Path("id") id: Int): PokemonSpeciesDto

    @GET("evolution-chain/{id}")
    suspend fun getEvolutionChain(@Path("id") id: Int): EvolutionChainDto

    @GET("move/{name}")
    suspend fun getMoveDetail(@Path("name") name: String): MoveDetailDto

    @GET("move")
    suspend fun getMoveIndex(
        @Query("limit") limit: Int = 950,
        @Query("offset") offset: Int = 0
    ): PokemonListResponse

    @GET("ability")
    suspend fun getAbilityIndex(
        @Query("limit") limit: Int = 400,
        @Query("offset") offset: Int = 0
    ): PokemonListResponse

    @GET("ability/{name}")
    suspend fun getAbilityDetail(@Path("name") name: String): AbilityDetailDto

    companion object {
        private const val BASE_URL = "https://pokeapi.co/api/v2/"
        private const val CACHE_SIZE_BYTES = 20L * 1024L * 1024L // 20 MB HTTP disk cache

        fun create(context: Context? = null): PokeApiService {
            val retryInterceptor = Interceptor { chain ->
                val request = chain.request()
                var attempt = 0
                val maxRetries = 2
                var response = chain.proceed(request)
                while ((response.code == 429 || response.code in 500..599) && attempt < maxRetries) {
                    val retryAfterSec = response.header("Retry-After")?.toLongOrNull()
                    val delayMs = (retryAfterSec?.times(1000L) ?: (350L shl attempt)).coerceIn(250L, 4000L)
                    response.close()
                    attempt++
                    try {
                        Thread.sleep(delayMs)
                    } catch (_: InterruptedException) {
                        Thread.currentThread().interrupt()
                        throw java.io.InterruptedIOException("PokeAPI retry interrupted")
                    }
                    response = chain.proceed(request)
                }
                response
            }

            val builder = OkHttpClient.Builder()
                .connectTimeout(12, TimeUnit.SECONDS)
                .readTimeout(18, TimeUnit.SECONDS)
                .writeTimeout(12, TimeUnit.SECONDS)
                .callTimeout(45, TimeUnit.SECONDS)
                .retryOnConnectionFailure(true)
                .addInterceptor(retryInterceptor)

            if (context != null) {
                val cacheDir = File(context.applicationContext.cacheDir, "pokeapi_http_cache")
                builder.cache(Cache(cacheDir, CACHE_SIZE_BYTES))
                // Encourage 7-day local reuse for static PokéAPI v2 resources
                val cacheControlInterceptor = Interceptor { chain ->
                    val response = chain.proceed(chain.request())
                    if (response.isSuccessful && response.header("Cache-Control").isNullOrBlank()) {
                        response.newBuilder()
                            .header("Cache-Control", "public, max-age=604800")
                            .build()
                    } else {
                        response
                    }
                }
                builder.addNetworkInterceptor(cacheControlInterceptor)
            }

            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(builder.build())
                .addConverterFactory(MoshiConverterFactory.create())
                .build()
                .create(PokeApiService::class.java)
        }
    }
}
