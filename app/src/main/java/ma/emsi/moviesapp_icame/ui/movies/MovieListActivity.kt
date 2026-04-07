package ma.emsi.moviesapp_icame.ui.movies

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import ma.emsi.moviesapp_icame.data.api.RetrofitClient
import ma.emsi.moviesapp_icame.data.local.MovieDatabase
import ma.emsi.moviesapp_icame.data.repository.MovieRepository
import ma.emsi.moviesapp_icame.databinding.ActivityMovieListBinding

class MovieListActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMovieListBinding
    private lateinit var viewModel: MovieViewModel
    private lateinit var adapter: MovieAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMovieListBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Setup Repository and ViewModel
        val dao = MovieDatabase.getDatabase(this).movieDao()
        val repository = MovieRepository(RetrofitClient.instance, dao)
        val factory = MovieViewModelFactory(repository)
        viewModel = ViewModelProvider(this, factory)[MovieViewModel::class.java]

        setupRecyclerView()
        setupObservers()
        setupSearch()
        setupCategoryFilter()
    }

    private fun setupRecyclerView() {
        adapter = MovieAdapter(this)
        binding.recyclerView.layoutManager = LinearLayoutManager(this)
        binding.recyclerView.adapter = adapter
    }

    private fun setupObservers() {
        viewModel.movies.observe(this) { movies ->
            adapter.submitList(movies)
        }

        viewModel.isLoading.observe(this) { isLoading ->
            binding.progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
        }
    }

    private fun setupSearch() {
        binding.etSearch.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                viewModel.searchMovies(s.toString())
            }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })
    }

    private fun setupCategoryFilter() {
        val categories = arrayOf("Popular", "Top Rated", "Upcoming", "Now Playing")
        val apiCategories = arrayOf("popular", "top_rated", "upcoming", "now_playing")
        
        val spinnerAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, categories)
        binding.spinnerCategory.adapter = spinnerAdapter
        
        binding.spinnerCategory.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                // Ignore initial selection to prevent overriding search results immediately
                // Wait, it will load popular by default. Let's just fetch:
                viewModel.fetchMoviesByCategory(apiCategories[position])
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
    }
}
