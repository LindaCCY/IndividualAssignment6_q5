package com.example.individualassignment6_q5

import android.Manifest
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.individualassignment6_q5.ui.theme.IndividualAssignment6_q5Theme
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.*
import kotlinx.coroutines.tasks.await
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import java.util.Locale

/**
 * Main Activity for Location and Google Maps App
 * Handles location permissions, displays user location on map,
 * shows address information, and allows custom marker placement
 */
class MainActivity : ComponentActivity() {
    // Location permission launcher
    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        // Update permission state when user responds to permission request
        permissionGranted = isGranted
    }

    // Track permission state
    private var permissionGranted by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Check if location permission is already granted
        permissionGranted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        // Request permission if not granted
        if (!permissionGranted) {
            requestPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
        }

        setContent {
            IndividualAssignment6_q5Theme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    // Show map if permission granted, otherwise show permission request
                    if (permissionGranted) {
                        LocationMapScreen()
                    } else {
                        PermissionRequestScreen {
                            requestPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Screen shown when location permission is needed
 * Displays explanation and button to request permission
 */
@Composable
fun PermissionRequestScreen(onRequestPermission: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Icon and explanation
        Text(
            text = "pin",
            style = MaterialTheme.typography.displayLarge
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Location Permission Required",
            style = MaterialTheme.typography.headlineMedium
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "This app needs access to your location to display your position on the map and show nearby information.",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        Spacer(modifier = Modifier.height(24.dp))

        // Request permission button
        Button(onClick = onRequestPermission) {
            Text("Grant Location Permission")
        }
    }
}

/**
 * Main map screen that displays Google Maps with user location,
 * address information, and custom markers
 */
@Composable
fun LocationMapScreen() {
    val context = LocalContext.current

    // User's current location
    var userLocation by remember { mutableStateOf<LatLng?>(null) }
    // Address string for user's location
    var userAddress by remember { mutableStateOf("Fetching address...") }
    // List of custom markers placed by user
    var customMarkers by remember { mutableStateOf<List<LatLng>>(emptyList()) }
    // Loading state
    var isLoading by remember { mutableStateOf(true) }
    // Camera position state for the map
    val cameraPositionState = rememberCameraPositionState()

    // LaunchedEffect runs once when composable is first displayed
    LaunchedEffect(Unit) {
        try {
            // Get the fused location provider client
            val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)

            // Request last known location (requires permission already granted)
            val location = fusedLocationClient.lastLocation.await()

            if (location != null) {
                // Create LatLng from location
                val latLng = LatLng(location.latitude, location.longitude)
                userLocation = latLng

                // Move camera to user's location
                cameraPositionState.position = CameraPosition.fromLatLngZoom(latLng, 15f)

                // Get address for this location
                userAddress = getAddressFromLocation(context, latLng)
            } else {
                // Default to a known location if no location available (e.g., emulator)
                val defaultLocation = LatLng(42.3505, -71.1054) // Boston University
                userLocation = defaultLocation
                cameraPositionState.position = CameraPosition.fromLatLngZoom(defaultLocation, 15f)
                userAddress = "Location not available. Showing default location."
            }
        } catch (e: SecurityException) {
            userAddress = "Location permission denied"
        } catch (e: Exception) {
            userAddress = "Error getting location: ${e.message}"
        } finally {
            isLoading = false
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraPositionState,
            properties = MapProperties(
                isMyLocationEnabled = true  // Show blue dot for user location
            ),
            uiSettings = MapUiSettings(
                zoomControlsEnabled = true,
                myLocationButtonEnabled = true
            ),
            onMapClick = { latLng ->
                // When user taps map, add a new custom marker at that location
                customMarkers = customMarkers + latLng
            }
        ) {
            // Red marker showing user's current location
            userLocation?.let { location ->
                Marker(
                    state = MarkerState(position = location),
                    title = "Your Location",
                    snippet = userAddress,
                    icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED)
                )
            }

            // Blue markers placed by user tapping on map
            customMarkers.forEachIndexed { index, position ->
                Marker(
                    state = MarkerState(position = position),
                    title = "Custom Marker ${index + 1}",
                    snippet = "Lat: ${"%.4f".format(position.latitude)}, Lng: ${"%.4f".format(position.longitude)}",
                    icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_BLUE)
                )
            }
        }

        // Card at top showing user's address
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .align(Alignment.TopCenter),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                // Title
                Text(
                    text = " Your Location",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(4.dp))

                // Address or loading indicator
                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp))
                } else {
                    Text(
                        text = userAddress,
                        style = MaterialTheme.typography.bodyMedium
                    )

                    // Show coordinates
                    userLocation?.let {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Lat: ${"%.4f".format(it.latitude)}, Lng: ${"%.4f".format(it.longitude)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Card at bottom with instructions
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .align(Alignment.BottomCenter),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Text(
                    text = " Map Instructions",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "• Red marker = Your location\n• Tap anywhere to add blue markers\n• Tap markers to see details\n• Custom markers: ${customMarkers.size}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )

                // Clear markers button
                if (customMarkers.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = { customMarkers = emptyList() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Clear All Custom Markers")
                    }
                }
            }
        }
    }
}

/**
 * Converts a LatLng coordinate to a human-readable address
 * Uses Geocoder to perform reverse geocoding
 *
 * @param context Android context
 * @param latLng Location coordinates
 * @return Address string or error message
 */
fun getAddressFromLocation(context: android.content.Context, latLng: LatLng): String {
    return try {
        // Create Geocoder for reverse geocoding (coordinates -> address)
        val geocoder = Geocoder(context, Locale.getDefault())

        // Get list of addresses for this location (may return multiple)
        val addresses: List<Address>? = geocoder.getFromLocation(
            latLng.latitude,
            latLng.longitude,
            1  // We only need 1 result
        )

        // If we got results, format the first address
        if (!addresses.isNullOrEmpty()) {
            val address = addresses[0]

            // Build formatted address string
            buildString {
                // Add street address if available
                address.getAddressLine(0)?.let { append(it) }

                // Add city if available
                address.locality?.let {
                    if (isNotEmpty()) append("\n")
                    append(it)
                }

                // Add state/region if available
                address.adminArea?.let {
                    if (address.locality != null) append(", ")
                    append(it)
                }

                // Add postal code if available
                address.postalCode?.let {
                    append(" ")
                    append(it)
                }

                // Add country if available
                address.countryName?.let {
                    if (isNotEmpty()) append("\n")
                    append(it)
                }
            }
        } else {
            "Address not found"
        }
    } catch (e: Exception) {
        "Unable to get address: ${e.message}"
    }
}