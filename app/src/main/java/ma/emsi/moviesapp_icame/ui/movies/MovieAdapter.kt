package ma.emsi.moviesapp_icame.ui.movies

import android.content.Context
import android.content.Intent
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.bitmap.CenterCrop
import com.bumptech.glide.load.resource.bitmap.RoundedCorners
import ma.emsi.moviesapp_icame.data.model.Movie
import ma.emsi.moviesapp_icame.databinding.ItemMovieCardBinding
import ma.emsi.moviesapp_icame.ui.details.MovieDetailActivity

class MovieAdapter(private val context: Context) : RecyclerView.Adapter<MovieAdapter.MovieViewHolder>() {

    private var movies: List<Movie> = emptyList()

    fun submitList(newList: List<Movie>) {
        movies = newList
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MovieViewHolder {
        val binding = ItemMovieCardBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return MovieViewHolder(binding)
    }

    override fun onBindViewHolder(holder: MovieViewHolder, position: Int) {
        holder.bind(movies[position])
    }

    override fun getItemCount(): Int = movies.size

    inner class MovieViewHolder(private val binding: ItemMovieCardBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(movie: Movie) {
            binding.tvMovieTitle.text = movie.title
            binding.tvReleaseDate.text = movie.releaseDate

            val posterUrl = "https://image.tmdb.org/t/p/w500${movie.posterPath}"
            Glide.with(context)
                .load(posterUrl)
                .transform(CenterCrop(), RoundedCorners(16))
                .into(binding.ivMoviePoster)

            binding.root.setOnClickListener {
                val intent = Intent(context, MovieDetailActivity::class.java).apply {
                    putExtra("EXTRA_TITLE", movie.title)
                    putExtra("EXTRA_POSTER_PATH", movie.posterPath)
                    putExtra("EXTRA_RELEASE_DATE", movie.releaseDate)
                    putExtra("EXTRA_VOTE_AVERAGE", movie.voteAverage)
                    putExtra("EXTRA_OVERVIEW", movie.overview)
                }
                context.startActivity(intent)
            }
        }
    }
}
