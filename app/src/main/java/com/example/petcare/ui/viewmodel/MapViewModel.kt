package com.example.petcare.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.petcare.data.model.PetPlaceModel
import com.example.petcare.data.repository.PetRepository
import com.example.petcare.data.repository.PlacesRepository
import com.example.petcare.data.repository.RouteInfo
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MapUiState(
    val places: List<PetPlaceModel> = emptyList(),
    val isLoading: Boolean = false,
    val selectedRadiusMeters: Int = 5000,
    val locationLabel: String = "Đang định vị...",
    val activeLat: Double = 10.7769,
    val activeLon: Double = 106.7009,
    val activeRoute: RouteInfo? = null,
    val routeTargetPlaceId: String? = null,
    val isRouteLoading: Boolean = false,
    val errorMessage: String? = null,
)

class MapViewModel(
    private val repository: PetRepository = PetRepository,
    private val placesRepository: PlacesRepository = PlacesRepository(),
) : ViewModel() {

    private var searchJob: Job? = null
    private var routeJob: Job? = null
    private val fetchedPlaces = MutableStateFlow<List<PetPlaceModel>>(emptyList())
    private val savedPlaceIds = MutableStateFlow<Set<String>>(emptySet())
    private val isLoading = MutableStateFlow(false)
    private val selectedRadiusMeters = MutableStateFlow(5000)
    private val locationLabel = MutableStateFlow("Đang định vị...")
    private val activeCoords = MutableStateFlow(10.7769 to 106.7009)
    private val errorMessage = MutableStateFlow<String?>(null)
    private val activeRoute = MutableStateFlow<RouteInfo?>(null)
    private val routeTargetPlaceId = MutableStateFlow<String?>(null)
    private val isRouteLoading = MutableStateFlow(false)

    private data class QueryMeta(
        val loading: Boolean,
        val radius: Int,
        val label: String,
        val coords: Pair<Double, Double>,
        val error: String?,
    )

    private data class RouteMeta(
        val route: RouteInfo?,
        val targetPlaceId: String?,
        val loading: Boolean,
    )

    private val queryMeta = combine(
        isLoading,
        selectedRadiusMeters,
        locationLabel,
        activeCoords,
        errorMessage,
    ) { loading, radius, label, coords, error ->
        QueryMeta(loading, radius, label, coords, error)
    }

    private val routeMeta = combine(
        activeRoute,
        routeTargetPlaceId,
        isRouteLoading,
    ) { route, targetId, loading ->
        RouteMeta(route, targetId, loading)
    }

    val uiState: StateFlow<MapUiState> = combine(
        fetchedPlaces,
        savedPlaceIds,
        queryMeta,
        routeMeta,
    ) { places, savedIds, meta, rMeta ->
        val merged = places.map { place ->
            val isSaved = place.id in savedIds
            if (isSaved == place.isSaved) place else place.copy(isSaved = isSaved)
        }
        MapUiState(
            places = merged,
            isLoading = meta.loading,
            selectedRadiusMeters = meta.radius,
            locationLabel = meta.label,
            activeLat = meta.coords.first,
            activeLon = meta.coords.second,
            activeRoute = rMeta.route,
            routeTargetPlaceId = rMeta.targetPlaceId,
            isRouteLoading = rMeta.loading,
            errorMessage = meta.error,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MapUiState(),
    )

    private fun launchSearch(block: suspend () -> Unit) {
        searchJob?.cancel()
        clearRoute()
        val job = viewModelScope.launch(start = CoroutineStart.LAZY) {
            val currentJob = currentCoroutineContext()[Job]
            isLoading.value = true
            try {
                block()
            } finally {
                if (searchJob == currentJob) {
                    isLoading.value = false
                }
            }
        }
        searchJob = job
        job.start()
    }

    fun loadNearbyFromCoordinates(
        lat: Double,
        lon: Double,
        label: String = "Vị trí hiện tại",
        radiusMeters: Int = selectedRadiusMeters.value,
        silentOnFailure: Boolean = false,
    ) {
        activeCoords.value = lat to lon
        selectedRadiusMeters.value = radiusMeters
        locationLabel.value = label
        errorMessage.value = null
        launchSearch {
            val result = placesRepository.searchNearbyPetFacilities(
                lat = lat,
                lon = lon,
                radiusMeters = radiusMeters,
            )
            result.onSuccess { places ->
                fetchedPlaces.value = places
                if (places.isEmpty() && !silentOnFailure) {
                    errorMessage.value = "Không tìm thấy cơ sở thú y trong bán kính ${radiusMeters / 1000} km."
                }
            }.onFailure { err ->
                fetchedPlaces.value = emptyList()
                if (!silentOnFailure) {
                    errorMessage.value = err.message ?: "Không tải được dữ liệu bản đồ."
                }
            }
        }
    }

    fun searchByAreaName(areaName: String) {
        val clean = areaName.trim()
        if (clean.isBlank()) {
            errorMessage.value = "Vui lòng nhập tên quận, thành phố hoặc khu vực."
            return
        }
        errorMessage.value = null
        launchSearch {
            val geoResult = placesRepository.geocodeArea(clean)
            geoResult.onSuccess { (lat, lon) ->
                activeCoords.value = lat to lon
                locationLabel.value = clean
                val nearby = placesRepository.searchNearbyPetFacilities(
                    lat = lat,
                    lon = lon,
                    radiusMeters = selectedRadiusMeters.value,
                )
                nearby.onSuccess { places ->
                    fetchedPlaces.value = places
                    if (places.isEmpty()) {
                        errorMessage.value = "Không tìm thấy cơ sở thú y quanh \"$clean\"."
                    }
                }.onFailure { err ->
                    fetchedPlaces.value = emptyList()
                    errorMessage.value = err.message ?: "Không tải được dữ liệu cơ sở thú y."
                }
            }.onFailure { err ->
                errorMessage.value = err.message ?: "Không định vị được khu vực \"$clean\"."
            }
        }
    }

    fun requestRouteTo(place: PetPlaceModel) {
        routeJob?.cancel()
        val (fromLat, fromLon) = activeCoords.value
        routeTargetPlaceId.value = place.id
        errorMessage.value = null
        val job = viewModelScope.launch(start = CoroutineStart.LAZY) {
            val currentJob = currentCoroutineContext()[Job]
            isRouteLoading.value = true
            try {
                placesRepository.fetchRoute(fromLat, fromLon, place.lat, place.lng)
                    .onSuccess { info ->
                        activeRoute.value = info
                    }
                    .onFailure { err ->
                        activeRoute.value = null
                        errorMessage.value = err.message ?: "Không thể tải tuyến đường."
                    }
            } finally {
                if (routeJob == currentJob) {
                    isRouteLoading.value = false
                }
            }
        }
        routeJob = job
        job.start()
    }

    fun clearRoute() {
        routeJob?.cancel()
        activeRoute.value = null
        routeTargetPlaceId.value = null
        isRouteLoading.value = false
    }

    fun retryLastSearch() {
        val (lat, lon) = activeCoords.value
        loadNearbyFromCoordinates(
            lat = lat,
            lon = lon,
            label = locationLabel.value.takeIf { it != "Đang định vị..." } ?: "TP. HCM (mặc định)",
            radiusMeters = selectedRadiusMeters.value,
        )
    }

    fun changeRadius(radiusMeters: Int) {
        if (selectedRadiusMeters.value == radiusMeters && fetchedPlaces.value.isNotEmpty()) return
        if (locationLabel.value == "Đang định vị...") {
            selectedRadiusMeters.value = radiusMeters
            return
        }
        val (lat, lon) = activeCoords.value
        loadNearbyFromCoordinates(
            lat = lat,
            lon = lon,
            label = locationLabel.value,
            radiusMeters = radiusMeters,
        )
    }

    fun syncSavedPlaceIds(ids: Set<String>) {
        savedPlaceIds.value = ids
    }

    fun toggleSavePlace(placeId: String) {
        val current = savedPlaceIds.value
        savedPlaceIds.value = if (placeId in current) current - placeId else current + placeId
        repository.toggleSavePlace(placeId)
    }

    fun reportLocationError(message: String) {
        errorMessage.value = message
    }

    fun clearError() {
        errorMessage.value = null
    }
}
