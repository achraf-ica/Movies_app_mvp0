package ma.emsi.moviesapp_icame.data.repository

import android.util.Log
import ma.emsi.moviesapp_icame.data.api.MovieApiService
import ma.emsi.moviesapp_icame.data.api.RetrofitClient
import ma.emsi.moviesapp_icame.data.local.MovieDao
import ma.emsi.moviesapp_icame.data.local.MovieEntity
import ma.emsi.moviesapp_icame.data.local.toEntity
import ma.emsi.moviesapp_icame.data.local.toMovie
import ma.emsi.moviesapp_icame.data.model.Movie
import ma.emsi.moviesapp_icame.data.model.MovieResponse
import retrofit2.Response

class MovieRepository(
    private val apiService: MovieApiService,
    private val movieDao: MovieDao
) {
    /**
     * Tries fetching movies by category from network.
     * If successful, saves to Room.
     * Always returns local data if network fails or local data is present after mapping.
     */
    suspend fun getMoviesByCategory(category: String): List<Movie> {
        try {
            val response: Response<MovieResponse> = when (category) {
                "top_rated" -> apiService.getTopRatedMovies(RetrofitClient.API_KEY)
                "upcoming" -> apiService.getUpcomingMovies(RetrofitClient.API_KEY)
                "now_playing" -> apiService.getNowPlayingMovies(RetrofitClient.API_KEY)
                else -> apiService.getPopularMovies(RetrofitClient.API_KEY) // popular as default
            }

            if (response.isSuccessful && response.body() != null) {
                val movies = response.body()!!.results
                
                // Clear old data for category and insert new
                movieDao.clearMoviesByCategory(category)
                val entities = movies.map { it.toEntity(category) }
                movieDao.insertMovies(entities)
            }
        } catch (e: Exception) {
            Log.e("MovieRepository", "Error fetching movies from network: ${e.message}")
        }
        
        // Return local data as single source of truth
        return movieDao.getMoviesByCategory(category).map { it.toMovie() }
    }

    /**
     * Live search from the network. Does not usually cache search results structurally 
     * but we provide a fallback for local search just in case.
     */
    suspend fun searchMovies(query: String): List<Movie> {
        return try {
            val response = apiService.searchMovies(RetrofitClient.API_KEY, query)
            if (response.isSuccessful && response.body() != null) {
                response.body()!!.results
            } else {
                emptyList()
            }
        } catch (e: Exception) {
            Log.e("MovieRepository", "Error searching movies from network: ${e.message}")
            // Fallback to local search
            movieDao.searchMovies(query).map { it.toMovie() }
        }
    }
}
