package com.example.petcare.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.petcare.data.model.PetPlaceModel
import com.example.petcare.data.repository.RouteInfo
import com.example.petcare.ui.components.NearbySkeleton
import com.example.petcare.ui.components.PetCareAdaptiveTabScaffold
import com.example.petcare.ui.components.PetCareTab
import com.example.petcare.ui.components.SmoothSkeletonWrapper
import com.example.petcare.ui.theme.PetCareTheme
import com.example.petcare.ui.theme.accentText
import com.example.petcare.ui.viewmodel.MapViewModel
import com.example.petcare.ui.viewmodel.SettingsViewModel
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun MapScreen(
    modifier: Modifier = Modifier,
    viewModel: MapViewModel = viewModel(),
    settingsViewModel: SettingsViewModel = viewModel(),
    onTabSelected: (PetCareTab) -> Unit = {},
) {
    var isMapView by remember { mutableStateOf(true) }
    var searchQuery by remember { mutableStateOf("") }
    var areaSearchInput by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Tất cả") }
    var selectedPlaceId by remember { mutableStateOf<String?>(null) }
    var showLocationDialog by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val settings by settingsViewModel.settings.collectAsState()
    val savedPlaceIds by settingsViewModel.savedPlaceIds.collectAsState()
    val latestDefaultRadius by rememberUpdatedState(settings.defaultSearchRadiusMeters)
    val places = uiState.places
    val currentLocationText = uiState.locationLabel
    val fusedClient = remember(context) { LocationServices.getFusedLocationProviderClient(context) }

    LaunchedEffect(savedPlaceIds) {
        viewModel.syncSavedPlaceIds(savedPlaceIds)
    }

    val toggleSavePlace: (String) -> Unit = { placeId ->
        viewModel.toggleSavePlace(placeId)
        settingsViewModel.toggleSavedPlace(placeId)
    }

    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION,
            ) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                ) == PackageManager.PERMISSION_GRANTED,
        )
    }

    fun fallbackSystemLocation(): Location? {
        val fineGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        if (!fineGranted && !coarseGranted) return null
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val candidates = listOfNotNull(
            if (fineGranted) runCatching { lm.getLastKnownLocation(LocationManager.GPS_PROVIDER) }.getOrNull() else null,
            runCatching { lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER) }.getOrNull(),
        )
        return candidates.maxByOrNull { it.time }
    }

    fun fetchCurrentGpsAndReload(explicitRadius: Int? = null) {
        val fineGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        if (!fineGranted && !coarseGranted) return

        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        if (lm != null && !LocationManagerCompat.isLocationEnabled(lm)) {
            if (places.isEmpty()) {
                viewModel.loadNearbyFromCoordinates(
                    lat = 10.7769,
                    lon = 106.7009,
                    label = "TP. HCM (GPS đang tắt)",
                    radiusMeters = explicitRadius ?: latestDefaultRadius,
                )
            } else {
                viewModel.reportLocationError("Vui lòng bật Vị trí (GPS) trên điện thoại hoặc tìm theo tên khu vực.")
            }
            return
        }

        val tokenSource = CancellationTokenSource()
        val priority = if (fineGranted) Priority.PRIORITY_HIGH_ACCURACY else Priority.PRIORITY_BALANCED_POWER_ACCURACY
        val resolveRadius = { explicitRadius ?: latestDefaultRadius }

        fun fallbackToDefaultArea(errorHint: String) {
            if (places.isEmpty()) {
                viewModel.loadNearbyFromCoordinates(
                    lat = 10.7769,
                    lon = 106.7009,
                    label = "TP. HCM (mặc định)",
                    radiusMeters = resolveRadius(),
                )
            } else {
                viewModel.reportLocationError(errorHint)
            }
        }

        fun tryFallbackOrReport() {
            fusedClient.lastLocation
                .addOnSuccessListener { last ->
                    val resolved = last ?: fallbackSystemLocation()
                    if (resolved != null) {
                        viewModel.loadNearbyFromCoordinates(
                            lat = resolved.latitude,
                            lon = resolved.longitude,
                            label = "Vị trí gần nhất (GPS)",
                            radiusMeters = resolveRadius(),
                        )
                    } else {
                        fallbackToDefaultArea("Không thể lấy tọa độ GPS. Hãy kiểm tra tín hiệu GPS hoặc tìm theo tên khu vực.")
                    }
                }
                .addOnFailureListener {
                    val resolved = fallbackSystemLocation()
                    if (resolved != null) {
                        viewModel.loadNearbyFromCoordinates(
                            lat = resolved.latitude,
                            lon = resolved.longitude,
                            label = "Vị trí gần nhất (GPS)",
                            radiusMeters = resolveRadius(),
                        )
                    } else {
                        fallbackToDefaultArea("Không thể lấy tọa độ GPS. Hãy tìm theo tên khu vực.")
                    }
                }
        }

        runCatching {
            fusedClient.getCurrentLocation(priority, tokenSource.token)
                .addOnSuccessListener { location ->
                    if (location != null) {
                        viewModel.loadNearbyFromCoordinates(
                            lat = location.latitude,
                            lon = location.longitude,
                            label = "Vị trí hiện tại (GPS)",
                            radiusMeters = resolveRadius(),
                        )
                    } else {
                        tryFallbackOrReport()
                    }
                }
                .addOnFailureListener {
                    tryFallbackOrReport()
                }
        }.onFailure {
            tryFallbackOrReport()
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        hasLocationPermission = granted
        if (granted) {
            fetchCurrentGpsAndReload()
        } else {
            viewModel.loadNearbyFromCoordinates(
                lat = 10.7769,
                lon = 106.7009,
                label = "TP. HCM (mặc định)",
                radiusMeters = latestDefaultRadius,
            )
        }
    }

    LaunchedEffect(Unit) {
        if (hasLocationPermission) {
            fetchCurrentGpsAndReload()
        } else {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                ),
            )
        }
    }

    LaunchedEffect(settings.defaultSearchRadiusMeters) {
        if (uiState.selectedRadiusMeters != settings.defaultSearchRadiusMeters) {
            viewModel.changeRadius(settings.defaultSearchRadiusMeters)
        }
    }

    val filteredPlaces = remember(searchQuery, selectedCategory, places) {
        places.filter { place ->
            val matchesCategory = when (selectedCategory) {
                "Tất cả" -> true
                "Đã lưu" -> place.isSaved
                else -> place.category.equals(selectedCategory, ignoreCase = true)
            }
            val matchesSearch = searchQuery.isBlank() ||
                place.name.contains(searchQuery, ignoreCase = true) ||
                place.subtitle.contains(searchQuery, ignoreCase = true) ||
                place.address.contains(searchQuery, ignoreCase = true)
            matchesCategory && matchesSearch
        }
    }

    PetCareAdaptiveTabScaffold(
        currentTab = PetCareTab.MAP,
        onTabSelected = onTabSelected,
        modifier = modifier,
    ) { innerPadding ->
        SmoothSkeletonWrapper(
            isLoading = uiState.isLoading && places.isEmpty(),
            skeleton = {
                NearbySkeleton(
                    modifier = Modifier
                        .padding(innerPadding)
                        .statusBarsPadding(),
                )
            },
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(MaterialTheme.colorScheme.background),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding(),
                ) {
                    // Main Top Header Bar
                    if (!isMapView) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Bản đồ",
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "${filteredPlaces.size} cơ sở gần $currentLocationText (${uiState.selectedRadiusMeters / 1000} km)",
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surface)
                                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                                        .clickable {
                                            if (hasLocationPermission) {
                                                fetchCurrentGpsAndReload(uiState.selectedRadiusMeters)
                                            } else {
                                                permissionLauncher.launch(
                                                    arrayOf(
                                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                                        Manifest.permission.ACCESS_COARSE_LOCATION,
                                                    ),
                                                )
                                            }
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.MyLocation,
                                        contentDescription = "Vị trí GPS",
                                        tint = MaterialTheme.colorScheme.accentText,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surface)
                                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                                        .clickable { isMapView = !isMapView },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.LocationOn,
                                        contentDescription = "Xem bản đồ",
                                        tint = MaterialTheme.colorScheme.accentText,
                                        modifier = Modifier.size(24.dp),
                                    )
                                }
                            }
                        }
                    }

                    uiState.errorMessage?.let { err ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 4.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.errorContainer)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = err,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                fontSize = 12.sp,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = "Thử lại",
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.clickable { viewModel.retryLastSearch() },
                            )
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Đóng",
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier
                                    .size(18.dp)
                                    .clickable { viewModel.clearError() },
                            )
                        }
                    }

            // Body Content depending on mode
            if (!isMapView) {
                // ================= MODE 1: LIST VIEW =================
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                ) {
                    // Search Bar
                    PaddingBox {
                        MapSearchBar(
                            query = searchQuery,
                            onQueryChange = { searchQuery = it },
                            onSearchSubmit = {
                                viewModel.searchByAreaName(searchQuery)
                                searchQuery = ""
                            },
                            hasActiveFilter = selectedCategory != "Tất cả",
                            onFilterClick = { showLocationDialog = true },
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Category Filter Badges (Thú y, Spa, Cửa hàng)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.SpaceAround,
                    ) {
                        CategoryCircleButton(
                            title = "Thú y",
                            icon = Icons.Default.MedicalServices,
                            bgColor = MaterialTheme.colorScheme.secondaryContainer,
                            isSelected = selectedCategory == "Thú y",
                            onClick = { selectedCategory = if (selectedCategory == "Thú y") "Tất cả" else "Thú y" },
                        )

                        CategoryCircleButton(
                            title = "Spa",
                            icon = Icons.Default.ContentCut,
                            bgColor = MaterialTheme.colorScheme.tertiaryContainer,
                            isSelected = selectedCategory == "Spa",
                            onClick = { selectedCategory = if (selectedCategory == "Spa") "Tất cả" else "Spa" },
                        )

                        CategoryCircleButton(
                            title = "Cửa hàng",
                            icon = Icons.Default.ShoppingBag,
                            bgColor = MaterialTheme.colorScheme.surfaceVariant,
                            isSelected = selectedCategory == "Cửa hàng",
                            onClick = { selectedCategory = if (selectedCategory == "Cửa hàng") "Tất cả" else "Cửa hàng" },
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    val featuredPlace = filteredPlaces.find { it.isFeatured } ?: filteredPlaces.firstOrNull()
                    if (featuredPlace != null) {
                        PaddingBox {
                            Text(
                                text = "Gợi ý cho bạn",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        PaddingBox {
                            FeaturedPlaceCard(
                                place = featuredPlace,
                                onClick = {
                                    selectedPlaceId = featuredPlace.id
                                    isMapView = true
                                },
                            )
                        }

                        Spacer(modifier = Modifier.height(24.dp))
                    }

                    // Section 2: Gần bạn
                    PaddingBox {
                        Text(
                            text = "Gần bạn",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    if (filteredPlaces.isEmpty()) {
                        PaddingBox {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                    .padding(horizontal = 16.dp, vertical = 20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = if (places.isEmpty()) {
                                        "Chưa tải được cơ sở thú y quanh khu vực này."
                                    } else {
                                        "Chưa có cơ sở phù hợp với bộ lọc hiện tại."
                                    },
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    OutlinedButton(onClick = { showLocationDialog = true }) {
                                        Text("Đổi khu vực", fontSize = 12.sp)
                                    }
                                    if (places.isEmpty()) {
                                        Button(onClick = { viewModel.retryLastSearch() }) {
                                            Text("Thử lại", fontSize = 12.sp)
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            items(filteredPlaces, key = { it.id }) { place ->
                                NearbyPlaceCard(
                                    place = place,
                                    onSaveToggle = { toggleSavePlace(place.id) },
                                    onClick = {
                                        selectedPlaceId = place.id
                                        isMapView = true
                                    },
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // Location Info Banner Bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.secondaryContainer)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocationOn,
                                    contentDescription = "Vị trí",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Đang hiển thị dịch vụ quanh $currentLocationText",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Medium,
                                )
                            }

                            Text(
                                text = "Đổi",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier
                                    .clickable { showLocationDialog = true }
                                    .padding(start = 8.dp),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(30.dp))
                }
            } else {
                // ================= MODE 2: INTERACTIVE OPENSTREETMAP VIEW =================
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize(),
                ) {
                    val activeRouteForCard = if (uiState.routeTargetPlaceId == selectedPlaceId) uiState.activeRoute else null
                    OsmMapView(
                        places = filteredPlaces,
                        selectedPlaceId = selectedPlaceId,
                        activeLat = uiState.activeLat,
                        activeLon = uiState.activeLon,
                        activeRoute = uiState.activeRoute,
                        hasLocationPermission = hasLocationPermission,
                        onSelectMarker = { placeId ->
                            selectedPlaceId = placeId
                            if (uiState.routeTargetPlaceId != placeId) {
                                viewModel.clearRoute()
                            }
                        },
                    )

                    // Floating Search bar and action controls on top of map
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        // Quick Action Buttons Row (GPS, Switch to list)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            // Location summary chip
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.94f))
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
                                    .clickable { showLocationDialog = true }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocationOn,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.accentText,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "${filteredPlaces.size} cơ sở gần $currentLocationText (${uiState.selectedRadiusMeters / 1000} km)",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.94f))
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                                    .clickable {
                                        if (hasLocationPermission) {
                                            fetchCurrentGpsAndReload(uiState.selectedRadiusMeters)
                                        } else {
                                            permissionLauncher.launch(
                                                arrayOf(
                                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                                    Manifest.permission.ACCESS_COARSE_LOCATION,
                                                ),
                                            )
                                        }
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MyLocation,
                                    contentDescription = "Vị trí GPS",
                                    tint = MaterialTheme.colorScheme.accentText,
                                    modifier = Modifier.size(20.dp),
                                )
                            }

                            Spacer(modifier = Modifier.width(6.dp))

                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.94f))
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                                    .clickable { isMapView = false },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.FormatListBulleted,
                                    contentDescription = "Xem danh sách",
                                    tint = MaterialTheme.colorScheme.accentText,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }

                        MapSearchBar(
                            query = searchQuery,
                            onQueryChange = { searchQuery = it },
                            onSearchSubmit = {
                                viewModel.searchByAreaName(searchQuery)
                                searchQuery = ""
                            },
                            hasActiveFilter = selectedCategory != "Tất cả",
                            onFilterClick = { showLocationDialog = true },
                        )

                        if (uiState.isLoading) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.94f))
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    strokeWidth = 2.dp,
                                )
                                Text(
                                    text = "Đang tải cơ sở thú y thật...",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }

                    val selectedPlace = filteredPlaces.find { it.id == selectedPlaceId }
                    selectedPlace?.let { place ->
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                        ) {
                            SingleMapClinicPreviewCard(
                                place = place,
                                activeRoute = activeRouteForCard,
                                isRouteLoading = uiState.isRouteLoading && uiState.routeTargetPlaceId == place.id,
                                onClose = {
                                    selectedPlaceId = null
                                    viewModel.clearRoute()
                                },
                                onDirectionsClick = {
                                    viewModel.requestRouteTo(place)
                                },
                                onClearRoute = {
                                    viewModel.clearRoute()
                                },
                                onOpenExternalMaps = {
                                    runCatching {
                                        val gmmIntentUri = Uri.parse("geo:${place.lat},${place.lng}?q=${Uri.encode("${place.name} ${place.address}")}")
                                        val mapIntent = Intent(Intent.ACTION_VIEW, gmmIntentUri).apply {
                                            setPackage("com.google.android.apps.maps")
                                        }
                                        if (mapIntent.resolveActivity(context.packageManager) != null) {
                                            context.startActivity(mapIntent)
                                        } else {
                                            val webIntent = Intent(
                                                Intent.ACTION_VIEW,
                                                Uri.parse("https://www.openstreetmap.org/directions?to=${place.lat},${place.lng}"),
                                            )
                                            context.startActivity(webIntent)
                                        }
                                    }
                                },
                                onCallClick = if (place.phone.isNotBlank()) {
                                    {
                                        runCatching {
                                            val callIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${place.phone}"))
                                            context.startActivity(callIntent)
                                        }
                                    }
                                } else null,
                                onShareClick = {
                                    runCatching {
                                        val phoneSuffix = place.phone.takeIf { it.isNotBlank() }?.let { " (SĐT: $it)" }.orEmpty()
                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, "Gợi ý cơ sở thú cưng: ${place.name} - ${place.address}$phoneSuffix")
                                        }
                                        context.startActivity(Intent.createChooser(shareIntent, "Chia sẻ cơ sở thú cưng"))
                                    }
                                },
                                onSaveToggle = {
                                    toggleSavePlace(place.id)
                                },
                            )
                        }
                    }
                }
            }

                } // close Column inside Box
            }

            // Location Change & Search Dialog
            if (showLocationDialog) {
                AlertDialog(
                    onDismissRequest = { showLocationDialog = false },
                    title = { Text("Chọn hoặc tìm khu vực", fontWeight = FontWeight.Bold) },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                OutlinedTextField(
                                    value = areaSearchInput,
                                    onValueChange = { areaSearchInput = it },
                                    modifier = Modifier.weight(1f),
                                    placeholder = { Text("Nhập quận, thành phố...") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                    keyboardActions = KeyboardActions(
                                        onSearch = {
                                            if (areaSearchInput.isNotBlank()) {
                                                viewModel.searchByAreaName(areaSearchInput)
                                                showLocationDialog = false
                                            }
                                        },
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                )
                                Button(
                                    onClick = {
                                        if (areaSearchInput.isNotBlank()) {
                                            viewModel.searchByAreaName(areaSearchInput)
                                            showLocationDialog = false
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Text("Tìm", fontWeight = FontWeight.Bold)
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                listOf(3000 to "3 km", 5000 to "5 km", 10000 to "10 km").forEach { (r, label) ->
                                    FilterChip(
                                        selected = uiState.selectedRadiusMeters == r,
                                        onClick = { viewModel.changeRadius(r) },
                                        label = { Text(label, fontSize = 12.sp) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        ),
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                listOf("Tất cả", "Thú y", "Spa", "Cửa hàng", "Đã lưu").forEach { cat ->
                                    FilterChip(
                                        selected = selectedCategory == cat,
                                        onClick = { selectedCategory = cat },
                                        label = { Text(cat, fontSize = 12.sp) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        ),
                                    )
                                }
                            }

                            listOf("Quận 1, TP.HCM", "Quận 3, TP.HCM", "Hà Nội", "Đà Nẵng", "Thủ Đức, TP.HCM").forEach { loc ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (currentLocationText == loc) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface)
                                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                                        .clickable {
                                            viewModel.searchByAreaName(loc)
                                            showLocationDialog = false
                                        }
                                        .padding(12.dp),
                                ) {
                                    Text(
                                        text = loc,
                                        fontSize = 14.sp,
                                        fontWeight = if (currentLocationText == loc) FontWeight.Bold else FontWeight.Normal,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    },
                    confirmButton = {},
                    dismissButton = {
                        OutlinedButton(onClick = { showLocationDialog = false }) {
                            Text("Đóng")
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun OsmMapView(
    places: List<PetPlaceModel>,
    selectedPlaceId: String?,
    activeLat: Double,
    activeLon: Double,
    activeRoute: RouteInfo?,
    hasLocationPermission: Boolean,
    onSelectMarker: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (LocalInspectionMode.current) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            Text("OpenStreetMap Preview", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val routeColor = MaterialTheme.colorScheme.primary.toArgb()

    remember(context) {
        Configuration.getInstance().apply {
            userAgentValue = "PetCareApp-Android/1.0"
            osmdroidBasePath = File(context.cacheDir, "osmdroid")
            osmdroidTileCache = File(context.cacheDir, "osmdroid/tiles")
        }
        true
    }

    val mapView = remember(context) {
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            minZoomLevel = 4.0
            maxZoomLevel = 20.0
            controller.setZoom(14.5)
            controller.setCenter(GeoPoint(activeLat, activeLon))
        }
    }

    val myLocationOverlay = remember(mapView, context) {
        MyLocationNewOverlay(GpsMyLocationProvider(context), mapView)
    }

    fun safeEnableMyLocation() {
        try {
            myLocationOverlay.enableMyLocation()
        } catch (_: RuntimeException) {
            // GpsMyLocationProvider may throw if provider is not ready or null
        }
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    mapView.onResume()
                    if (hasLocationPermission) safeEnableMyLocation()
                }
                Lifecycle.Event.ON_PAUSE -> {
                    myLocationOverlay.disableMyLocation()
                    mapView.onPause()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            myLocationOverlay.disableMyLocation()
            mapView.onDetach()
        }
    }

    LaunchedEffect(mapView, places, selectedPlaceId, activeRoute, hasLocationPermission) {
        mapView.overlays.clear()

        if (hasLocationPermission) {
            if (!myLocationOverlay.isMyLocationEnabled) {
                safeEnableMyLocation()
            }
            mapView.overlays.add(myLocationOverlay)
        } else {
            myLocationOverlay.disableMyLocation()
        }

        if (activeRoute != null && activeRoute.points.size >= 2) {
            val polyline = Polyline(mapView).apply {
                setPoints(activeRoute.points.map { (lat, lon) -> GeoPoint(lat, lon) })
                outlinePaint.color = routeColor
                outlinePaint.strokeWidth = 10f
            }
            mapView.overlays.add(polyline)
        }

        places.forEach { place ->
            val marker = Marker(mapView).apply {
                position = GeoPoint(place.lat, place.lng)
                title = place.name
                snippet = "${place.category} • ${place.address}"
                alpha = if (selectedPlaceId == null || selectedPlaceId == place.id) 1.0f else 0.72f
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                setOnMarkerClickListener { _, _ ->
                    onSelectMarker(place.id)
                    true
                }
            }
            mapView.overlays.add(marker)
        }

        mapView.invalidate()
    }

    val selectedPlace = places.find { it.id == selectedPlaceId }
    LaunchedEffect(activeLat, activeLon, selectedPlaceId, activeRoute) {
        mapView.post {
            if (activeRoute != null && activeRoute.points.size >= 2 && mapView.width > 0 && mapView.height > 0) {
                val box = BoundingBox.fromGeoPoints(activeRoute.points.map { (lat, lon) -> GeoPoint(lat, lon) })
                mapView.zoomToBoundingBox(box, true, 120)
            } else if (selectedPlace != null) {
                mapView.controller.animateTo(GeoPoint(selectedPlace.lat, selectedPlace.lng), 15.5, 450L)
            } else {
                mapView.controller.animateTo(GeoPoint(activeLat, activeLon), 14.5, 450L)
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        AndroidView(
            factory = { mapView },
            modifier = Modifier.fillMaxSize(),
        )

        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.94f))
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                    .clickable { mapView.controller.zoomIn() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Phóng to",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp),
                )
            }
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.94f))
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                    .clickable { mapView.controller.zoomOut() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.Remove,
                    contentDescription = "Thu nhỏ",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

private fun formatRouteDistance(meters: Double): String = if (meters < 1000.0) {
    "${meters.roundToInt().coerceAtLeast(10)} m"
} else {
    String.format(Locale.US, "%.1f km", meters / 1000.0)
}

private fun formatRouteDuration(seconds: Double): String {
    val minutes = (seconds / 60.0).roundToInt().coerceAtLeast(1)
    return if (minutes < 60) "$minutes phút" else "${minutes / 60}g ${minutes % 60}p"
}

@Composable
private fun SingleMapClinicPreviewCard(
    place: PetPlaceModel,
    activeRoute: RouteInfo?,
    isRouteLoading: Boolean,
    onClose: () -> Unit,
    onDirectionsClick: () -> Unit,
    onClearRoute: () -> Unit,
    onOpenExternalMaps: () -> Unit,
    onCallClick: (() -> Unit)?,
    onShareClick: () -> Unit,
    onSaveToggle: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(20.dp))
            .padding(16.dp),
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.secondaryContainer)
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    ) {
                        Text(
                            text = place.category,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                    Text(
                        text = place.distance,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                IconButton(
                    onClick = onClose,
                    modifier = Modifier.size(28.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Đóng",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = place.name,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = place.address,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            if (!place.openingHours.isNullOrBlank() || place.phone.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = listOfNotNull(
                        place.openingHours?.takeIf { it.isNotBlank() },
                        place.phone.takeIf { it.isNotBlank() },
                    ).joinToString(" • "),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.accentText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (activeRoute != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Tuyến đường: ${formatRouteDistance(activeRoute.distanceMeters)} • ~${formatRouteDuration(activeRoute.durationSeconds)}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "Xóa",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.clickable { onClearRoute() },
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Action Pill Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MapActionButton(
                    title = if (isRouteLoading) "Đang tìm..." else "Chỉ đường",
                    icon = Icons.Default.Navigation,
                    onClick = onDirectionsClick,
                    modifier = Modifier.weight(1.25f),
                )

                MapActionButton(
                    title = "Mở Maps",
                    icon = Icons.AutoMirrored.Filled.OpenInNew,
                    onClick = onOpenExternalMaps,
                    modifier = Modifier.weight(1.05f),
                )

                if (onCallClick != null) {
                    MapActionButton(
                        title = "Gọi",
                        icon = Icons.Default.Call,
                        onClick = onCallClick,
                        modifier = Modifier.weight(0.85f),
                    )
                }

                MapActionButton(
                    title = "Chia sẻ",
                    icon = Icons.Default.Share,
                    onClick = onShareClick,
                    modifier = Modifier.weight(0.95f),
                )

                MapActionButton(
                    title = "Lưu",
                    icon = if (place.isSaved) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    iconTint = if (place.isSaved) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onPrimaryContainer,
                    onClick = onSaveToggle,
                    modifier = Modifier.weight(0.85f),
                )
            }
        }
    }
}

@Composable
private fun PaddingBox(content: @Composable () -> Unit) {
    Box(modifier = Modifier.padding(horizontal = 20.dp)) {
        content()
    }
}

@Composable
private fun MapSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearchSubmit: () -> Unit = {},
    hasActiveFilter: Boolean = false,
    onFilterClick: () -> Unit = {},
) {
    val focusManager = LocalFocusManager.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(26.dp))
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = "Tìm kiếm",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .size(22.dp)
                    .clickable {
                        if (query.isNotBlank()) {
                            focusManager.clearFocus()
                            onSearchSubmit()
                        }
                    },
            )
            Spacer(modifier = Modifier.width(10.dp))
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier.weight(1f),
                singleLine = true,
                textStyle = TextStyle(
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.accentText),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = {
                        focusManager.clearFocus()
                        if (query.isNotBlank()) onSearchSubmit()
                    },
                ),
                decorationBox = { inner ->
                    if (query.isEmpty()) {
                        Text(
                            text = "Tìm phòng khám, khu vực (Enter để tìm)...",
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    inner()
                },
            )

            if (query.isNotEmpty()) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Xóa từ khóa",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .size(18.dp)
                        .clickable { onQueryChange("") },
                )
            }

            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(
                        if (hasActiveFilter) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.secondaryContainer,
                    )
                    .clickable { onFilterClick() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.FilterList,
                    contentDescription = "Bộ lọc",
                    tint = if (hasActiveFilter) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun CategoryCircleButton(
    title: String,
    icon: ImageVector,
    bgColor: Color,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable { onClick() },
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(if (isSelected) MaterialTheme.colorScheme.primary else bgColor)
                .border(if (isSelected) 2.dp else 0.dp, MaterialTheme.colorScheme.primary, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(28.dp),
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = title,
            fontSize = 13.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

private fun categoryIcon(category: String): ImageVector = when (category) {
    "Thú y" -> Icons.Default.MedicalServices
    "Cửa hàng" -> Icons.Default.ShoppingBag
    else -> Icons.Default.ContentCut
}

@Composable
private fun FeaturedPlaceCard(
    place: PetPlaceModel,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.primary)
            .clickable { onClick() }
            .padding(18.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.18f))
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = "Gần bạn nhất • ${place.category}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                }

                Icon(
                    imageVector = categoryIcon(place.category),
                    contentDescription = place.category,
                    tint = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f),
                    modifier = Modifier.size(26.dp),
                )
            }

            Column {
                Text(
                    text = place.name,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = place.address,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = place.statusText.ifBlank { place.distance },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            }
        }
    }
}

@Composable
private fun NearbyPlaceCard(
    place: PetPlaceModel,
    onSaveToggle: () -> Unit,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .width(230.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
            .clickable { onClick() },
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(78.dp)
                    .background(MaterialTheme.colorScheme.secondaryContainer),
            ) {
                Icon(
                    imageVector = categoryIcon(place.category),
                    contentDescription = place.category,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 16.dp)
                        .size(34.dp),
                )

                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface)
                        .clickable { onSaveToggle() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (place.isSaved) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Yêu thích",
                        tint = if (place.isSaved) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Column(modifier = Modifier.padding(14.dp)) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.secondaryContainer)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = place.category,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = place.name,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = place.address,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (place.rating.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = "Rating",
                                tint = MaterialTheme.colorScheme.accentText,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = place.rating,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    } else {
                        Text(
                            text = place.openingHours ?: "OpenStreetMap",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }

                    Text(
                        text = place.distance,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun MapActionButton(
    title: String,
    icon: ImageVector,
    iconTint: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .height(38.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.primaryContainer)
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = iconTint,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = title,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun MapScreenPreview() {
    PetCareTheme {
        MapScreen()
    }
}
