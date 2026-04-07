package ma.emsi.moviesapp_icame.ui.movies

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ma.emsi.moviesapp_icame.data.model.Movie
import ma.emsi.moviesapp_icame.data.repository.MovieRepository

class MovieViewModel(private val repository: MovieRepository) : ViewModel() {

    private val _movies = MutableLiveData<List<Movie>>()
    val movies: LiveData<List<Movie>> get() = _movies

    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> get() = _isLoading

    private var searchJob: Job? = null

    init {
        // Load default category
        fetchMoviesByCategory("popular")
    }

    fun fetchMoviesByCategory(category: String) {
        viewModelScope.launch {
            _isLoading.postValue(true)
            val result = repository.getMoviesByCategory(category)
            _movies.postValue(result)
            _isLoading.postValue(false)
        }
    }

    fun searchMovies(query: String) {
        // Debounce mechanism
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            if (query.isEmpty()) {
                fetchMoviesByCategory("popular")
            } else {
                delay(500) // 500ms debounce
                _isLoading.postValue(true)
                val result = repository.searchMovies(query)
                _movies.postValue(result)
                _isLoading.postValue(false)
            }
        }
    }
}

class MovieViewModelFactory(private val repository: MovieRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MovieViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return MovieViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
