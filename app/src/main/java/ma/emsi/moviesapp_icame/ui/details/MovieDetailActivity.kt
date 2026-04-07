package ma.emsi.moviesapp_icame.ui.details

import android.Manifest
import android.content.pm.PackageManager
import android.location.Location
import android.os.Bundle
import android.text.TextUtils
import android.util.Log
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.ListView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.bumptech.glide.Glide
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions
import com.google.android.gms.tasks.Task
import com.google.android.gms.common.api.ApiException
import com.google.android.libraries.places.api.Places
import com.google.android.libraries.places.api.model.CircularBounds
import com.google.android.libraries.places.api.model.Place
import com.google.android.libraries.places.api.net.PlacesClient
import com.google.android.libraries.places.api.net.SearchNearbyRequest
import ma.emsi.moviesapp_icame.R
import ma.emsi.moviesapp_icame.databinding.ActivityMovieDetailBinding

/**
 * Movie Detail Activity with a Current Place Picker
 * following the Google Maps Platform codelab approach:
 * https://developers.google.com/codelabs/maps-platform/location-places-android
 *
 * Adapted from Java to Kotlin and integrated into the movie details screen.
 */
class MovieDetailActivity : AppCompatActivity(), OnMapReadyCallback {

    companion object {
        private const val TAG = "MovieDetailActivity"
        private const val DEFAULT_ZOOM = 15
        private const val PERMISSIONS_REQUEST_ACCESS_FINE_LOCATION = 1
        private const val M_MAX_ENTRIES = 5
    }

    private lateinit var binding: ActivityMovieDetailBinding

    // Map & Places variables (following the codelab)
    private var map: GoogleMap? = null
    private lateinit var placesClient: PlacesClient
    private lateinit var fusedLocationProviderClient: FusedLocationProviderClient
    private var lastKnownLocation: Location? = null
    private val defaultLocation = LatLng(-33.8523341, 151.2106085)
    private var locationPermissionGranted = false

    // Arrays for storing place data (codelab approach)
    private var likelyPlaceNames = arrayOf<String>()
    private var likelyPlaceAddresses = arrayOf<String>()
    private var likelyPlaceAttributions = arrayOf<String?>()
    private var likelyPlaceLatLngs = arrayOf<LatLng?>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMovieDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // --- Movie Detail Data ---
        val title = intent.getStringExtra("EXTRA_TITLE") ?: "Unknown Title"
        val posterPath = intent.getStringExtra("EXTRA_POSTER_PATH")
        val releaseDate = intent.getStringExtra("EXTRA_RELEASE_DATE") ?: "Unknown Date"
        val voteAverage = intent.getDoubleExtra("EXTRA_VOTE_AVERAGE", 0.0)
        val overview = intent.getStringExtra("EXTRA_OVERVIEW") ?: "No overview available."

        binding.tvDetailTitle.text = title
        binding.tvDetailReleaseDate.text = "Release Date: $releaseDate"
        binding.tvDetailRating.text = "Rating: $voteAverage/10"
        binding.tvDetailOverview.text = overview

        val posterUrl = "https://image.tmdb.org/t/p/w500$posterPath"
        Glide.with(this).load(posterUrl).into(binding.ivDetailPoster)

        binding.btnReturn.setOnClickListener { finish() }

        // --- Map & Places Setup (following the codelab) ---

        // Obtain the SupportMapFragment and get notified when the map is ready
        val mapFragment = supportFragmentManager
            .findFragmentById(R.id.map) as SupportMapFragment
        mapFragment.getMapAsync(this)

        // Initialize the Places client
        val apiKey = packageManager
            .getApplicationInfo(packageName, android.content.pm.PackageManager.GET_META_DATA)
            .metaData
            .getString("com.google.android.geo.API_KEY") ?: ""
        if (!Places.isInitialized()) {
            Places.initialize(applicationContext, apiKey)
        }
        placesClient = Places.createClient(this)
        fusedLocationProviderClient = LocationServices.getFusedLocationProviderClient(this)
    }

    // --- OnMapReadyCallback (codelab step 10) ---
    override fun onMapReady(googleMap: GoogleMap) {
        map = googleMap

        // Enable zoom controls
        map?.uiSettings?.isZoomControlsEnabled = true

        // Prompt the user for permission
        getLocationPermission()
    }

    // --- Request location permission (codelab step 10) ---
    private fun getLocationPermission() {
        locationPermissionGranted = false
        if (ContextCompat.checkSelfPermission(
                this.applicationContext,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            locationPermissionGranted = true
            // Permission already granted, get the device location
            getDeviceLocation()
        } else {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION),
                PERMISSIONS_REQUEST_ACCESS_FINE_LOCATION
            )
        }
    }

    // --- Handle permission result (codelab step 10) ---
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        locationPermissionGranted = false
        when (requestCode) {
            PERMISSIONS_REQUEST_ACCESS_FINE_LOCATION -> {
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    locationPermissionGranted = true
                    getDeviceLocation()
                }
            }
        }
    }

    // --- Get device location & then fetch nearby places (codelab step 11) ---
    private fun getDeviceLocation() {
        try {
            if (locationPermissionGranted) {
                val locationResult = fusedLocationProviderClient.lastLocation
                locationResult.addOnCompleteListener(this) { task ->
                    if (task.isSuccessful && task.result != null) {
                        lastKnownLocation = task.result
                        Log.d(TAG, "Latitude: ${lastKnownLocation!!.latitude}")
                        Log.d(TAG, "Longitude: ${lastKnownLocation!!.longitude}")
                        map?.moveCamera(
                            CameraUpdateFactory.newLatLngZoom(
                                LatLng(lastKnownLocation!!.latitude, lastKnownLocation!!.longitude),
                                DEFAULT_ZOOM.toFloat()
                            )
                        )
                    } else {
                        Log.d(TAG, "Current location is null. Using defaults.")
                        Log.e(TAG, "Exception: ${task.exception}")
                        map?.moveCamera(
                            CameraUpdateFactory.newLatLngZoom(defaultLocation, DEFAULT_ZOOM.toFloat())
                        )
                    }
                    // After getting location, fetch nearby cinemas
                    getNearbyCinemas()
                }
            }
        } catch (e: SecurityException) {
            Log.e(TAG, "Exception: ${e.message}")
        }
    }

    // --- SearchNearby API call to find Cinemas ---
    private fun getNearbyCinemas() {
        if (lastKnownLocation == null) {
             //android.widget.Toast.makeText(this, "Location not ready.", android.widget.Toast.LENGTH_SHORT).show()
            return
        }

        // Define the fields to return
        val placeFields = listOf(Place.Field.NAME, Place.Field.ADDRESS, Place.Field.LAT_LNG)
        val center = LatLng(lastKnownLocation!!.latitude, lastKnownLocation!!.longitude)
        
        // Build the request for nearby movie theaters within 15km
        val request = SearchNearbyRequest.builder(
            CircularBounds.newInstance(center, 15000.0), // 15km radius
            placeFields
        )
            .setIncludedTypes(listOf("movie_theater"))
            .setMaxResultCount(M_MAX_ENTRIES)
            .build()

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            return
        }

        placesClient.searchNearby(request).addOnCompleteListener(this) { task ->
            if (task.isSuccessful) {
                val response = task.result
                val count = response.places.size

                likelyPlaceNames = Array(count) { "" }
                likelyPlaceAddresses = Array(count) { "" }
                likelyPlaceAttributions = arrayOfNulls(count)
                likelyPlaceLatLngs = arrayOfNulls(count)

                for ((i, currPlace) in response.places.withIndex()) {
                    likelyPlaceNames[i] = currPlace.name ?: ""
                    likelyPlaceAddresses[i] = currPlace.address ?: ""
                    likelyPlaceAttributions[i] = currPlace.attributions?.let { TextUtils.join(" ", it) }
                    likelyPlaceLatLngs[i] = currPlace.latLng

                    val currLatLng = likelyPlaceLatLngs[i]?.toString() ?: ""
                    Log.i(TAG, "Cinema ${currPlace.name} at $currLatLng")
                }

                // Populate the ListView
                fillPlacesList()

                if (count == 0) {
                    android.widget.Toast.makeText(this@MovieDetailActivity, "No cinemas found nearby.", android.widget.Toast.LENGTH_LONG).show()
                }
            } else {
                val exception = task.exception
                Log.e(TAG, "Places API Exception: ${exception?.message}")
                
                val errorMessage = if (exception is com.google.android.gms.common.api.ApiException) {
                    "Google Places API Error: ${exception.statusCode} - ${exception.message}. Check your API Key & Billing."
                } else {
                    "Error loading places: ${exception?.message}"
                }
                
                android.widget.Toast.makeText(this@MovieDetailActivity, errorMessage, android.widget.Toast.LENGTH_LONG).show()
            }
        }
    }

    // --- Fill the ListView with place names (codelab step 12) ---
    private fun fillPlacesList() {
        val placesAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_list_item_1,
            likelyPlaceNames
        )
        val lstPlaces = findViewById<ListView>(R.id.listPlaces)
        lstPlaces.adapter = placesAdapter
        lstPlaces.onItemClickListener = listClickedHandler
    }

    // --- Handle clicks on a place in the list (codelab step 12) ---
    private val listClickedHandler = AdapterView.OnItemClickListener { _, _, position, _ ->
        val markerLatLng = likelyPlaceLatLngs[position] ?: return@OnItemClickListener
        var markerSnippet = likelyPlaceAddresses[position]
        likelyPlaceAttributions[position]?.let {
            markerSnippet = "$markerSnippet\n$it"
        }

        // Add a marker for the selected place
        map?.addMarker(
            MarkerOptions()
                .title(likelyPlaceNames[position])
                .position(markerLatLng)
                .snippet(markerSnippet)
        )

        // Move the camera to the marker
        map?.moveCamera(CameraUpdateFactory.newLatLng(markerLatLng))
    }
}
