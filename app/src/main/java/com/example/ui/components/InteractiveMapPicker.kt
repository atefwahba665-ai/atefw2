package com.example.ui.components

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.example.data.model.MapPickMode
import com.example.data.model.MapRouteState
import com.example.data.model.OfficeSettings
import com.example.data.remote.NominatimPlace
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.BorderLine
import com.example.ui.theme.CoralBad
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.InputBg
import com.example.ui.theme.SkyPrimary
import com.example.ui.theme.SoftSlate
import com.example.ui.theme.TextMuted
import com.example.util.DeliveryUtils
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import org.json.JSONArray

private class MapJsBridge(
    private val mainHandler: Handler,
    private val onTap: (Double, Double) -> Unit
) {
    @JavascriptInterface
    fun onMapClicked(lat: Double, lng: Double) {
        mainHandler.post { onTap(lat, lng) }
    }
}

private const val LEAFLET_HTML = """
<!doctype html>
<html>
<head>
<meta charset="utf-8" />
<meta name="viewport" content="width=device-width,initial-scale=1,maximum-scale=1,user-scalable=no" />
<link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css" />
<script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
<style>
  html, body, #map { margin: 0; padding: 0; width: 100%; height: 100%; background: #070d18; }
</style>
</head>
<body>
<div id="map"></div>
<script>
  var map, pickupMarker = null, dropoffMarker = null, routeLine = null;
  function init() {
    if (typeof L === 'undefined') return;
    map = L.map('map', { zoomControl: true }).setView([30.0444, 31.2357], 11);
    L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
      attribution: '&copy; OSM'
    }).addTo(map);
    map.on('click', function(e) {
      if (window.AndroidBridge) {
        window.AndroidBridge.onMapClicked(e.latlng.lat, e.latlng.lng);
      }
    });
  }
  window.updateMapState = function(pLat, pLng, dLat, dLng, routeJson) {
    if (!map || typeof L === 'undefined') return;
    if (pickupMarker) { map.removeLayer(pickupMarker); pickupMarker = null; }
    if (dropoffMarker) { map.removeLayer(dropoffMarker); dropoffMarker = null; }
    if (routeLine) { map.removeLayer(routeLine); routeLine = null; }

    var bounds = [];
    if (pLat !== null && pLng !== null) {
      pickupMarker = L.circleMarker([pLat, pLng], {
        radius: 9, color: '#10b981', fillColor: '#10b981', fillOpacity: 0.95
      }).addTo(map).bindPopup('نقطة الانطلاق');
      bounds.push([pLat, pLng]);
    }
    if (dLat !== null && dLng !== null) {
      dropoffMarker = L.circleMarker([dLat, dLng], {
        radius: 9, color: '#ef4444', fillColor: '#ef4444', fillOpacity: 0.95
      }).addTo(map).bindPopup('نقطة الوصول');
      bounds.push([dLat, dLng]);
    }
    if (routeJson && routeJson.length > 1) {
      routeLine = L.polyline(routeJson, { color: '#0ea5e9', weight: 5, opacity: 0.9 }).addTo(map);
      map.fitBounds(routeLine.getBounds(), { padding: [28, 28] });
    } else if (bounds.length === 2) {
      map.fitBounds(bounds, { padding: [32, 32] });
    } else if (bounds.length === 1) {
      map.setView(bounds[0], 14);
    }
  };
  init();
</script>
</body>
</html>
"""

@SuppressLint("MissingPermission", "SetJavaScriptEnabled")
@Composable
fun InteractiveMapPicker(
    mapState: MapRouteState,
    settings: OfficeSettings,
    searchSuggestions: Pair<MapPickMode, List<NominatimPlace>>?,
    showCommissionSplit: Boolean,
    onModeChange: (MapPickMode) -> Unit,
    onFromTextChange: (String) -> Unit,
    onToTextChange: (String) -> Unit,
    onSearchPlace: (MapPickMode) -> Unit,
    onSelectSuggestion: (MapPickMode, NominatimPlace) -> Unit,
    onDismissSuggestions: () -> Unit,
    onMapTap: (Double, Double) -> Unit,
    onGpsCoords: (Double, Double) -> Unit,
    onManualDistanceChange: (Double) -> Unit,
    onPermissionDeniedMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var distText by remember(mapState.distanceKm) {
        mutableStateOf(
            if (mapState.distanceKm > 0.0) mapState.distanceKm.toString() else "0"
        )
    }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var mapPageLoaded by remember { mutableStateOf(false) }

    val fusedLocationClient = remember(context) {
        LocationServices.getFusedLocationProviderClient(context)
    }

    fun fetchCurrentLocation() {
        val cts = CancellationTokenSource()
        fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.token)
            .addOnSuccessListener { location ->
                if (location != null) {
                    onGpsCoords(location.latitude, location.longitude)
                } else {
                    fusedLocationClient.lastLocation.addOnSuccessListener { last ->
                        if (last != null) onGpsCoords(last.latitude, last.longitude)
                        else onPermissionDeniedMessage("تعذر تحديد الموقع الحالي، تأكد من تفعيل GPS.")
                    }
                }
            }
            .addOnFailureListener {
                onPermissionDeniedMessage("تعذر تحديد الموقع الحالي GPS.")
            }
    }

    val locationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            fetchCurrentLocation()
        } else {
            onPermissionDeniedMessage("يرجى السماح بصلاحية الموقع لتحديد موقعك الحالي.")
        }
    }

    LaunchedEffect(mapState.pickup, mapState.dropoff, mapState.routeGeometryCoords, mapPageLoaded) {
        val wv = webViewRef ?: return@LaunchedEffect
        if (!mapPageLoaded) return@LaunchedEffect
        val pLat = mapState.pickup?.lat?.toString() ?: "null"
        val pLng = mapState.pickup?.lng?.toString() ?: "null"
        val dLat = mapState.dropoff?.lat?.toString() ?: "null"
        val dLng = mapState.dropoff?.lng?.toString() ?: "null"
        val routeArr = JSONArray().apply {
            mapState.routeGeometryCoords.forEach { (lat, lng) ->
                put(JSONArray().apply { put(lat); put(lng) })
            }
        }
        val js = "if (window.updateMapState) window.updateMapState($pLat, $pLng, $dLat, $dLng, $routeArr);"
        wv.evaluateJavascript(js, null)
    }

    val fare = remember(mapState.distanceKm, settings) {
        DeliveryUtils.calculateFare(mapState.distanceKm, settings)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val isPickup = mapState.mode == MapPickMode.PICKUP
            OutlinedButton(
                onClick = { onModeChange(MapPickMode.PICKUP) },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = if (isPickup) EmeraldOk.copy(alpha = 0.18f) else SoftSlate,
                    contentColor = if (isPickup) EmeraldOk else MaterialTheme.colorScheme.onSurface
                ),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
            ) {
                Text("🟢 الانطلاق (من)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = { onModeChange(MapPickMode.DROPOFF) },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = if (!isPickup) CoralBad.copy(alpha = 0.18f) else SoftSlate,
                    contentColor = if (!isPickup) CoralBad else MaterialTheme.colorScheme.onSurface
                ),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
            ) {
                Text("🔴 الوصول (إلى)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = {
                    val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                    val hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                    if (hasFine || hasCoarse) {
                        fetchCurrentLocation()
                    } else {
                        locationLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    }
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.outlinedButtonColors(containerColor = SoftSlate),
                modifier = Modifier.heightIn(min = 48.dp).testTag("gps_location_button")
            ) {
                Icon(Icons.Default.MyLocation, contentDescription = "موقعي الحالي", tint = SkyPrimary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("GPS", style = MaterialTheme.typography.labelMedium)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OfficeTextField(
                value = mapState.fromText,
                onValueChange = onFromTextChange,
                label = "🟢 من (نقطة الانطلاق)",
                placeholder = "ابحث باسم المنطقة أو اضغط الخريطة",
                imeAction = ImeAction.Search,
                onImeAction = { onSearchPlace(MapPickMode.PICKUP) },
                modifier = Modifier.weight(1f),
                testTag = "map_from_input",
                trailingIcon = {
                    IconButton(onClick = { onSearchPlace(MapPickMode.PICKUP) }) {
                        Icon(Icons.Default.Search, contentDescription = "بحث نقطة الانطلاق", tint = EmeraldOk)
                    }
                }
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OfficeTextField(
                value = mapState.toText,
                onValueChange = onToTextChange,
                label = "🔴 إلى (نقطة الوصول)",
                placeholder = "ابحث باسم الوجهة أو اضغط الخريطة",
                imeAction = ImeAction.Search,
                onImeAction = { onSearchPlace(MapPickMode.DROPOFF) },
                modifier = Modifier.weight(1f),
                testTag = "map_to_input",
                trailingIcon = {
                    IconButton(onClick = { onSearchPlace(MapPickMode.DROPOFF) }) {
                        Icon(Icons.Default.Search, contentDescription = "بحث نقطة الوصول", tint = CoralBad)
                    }
                }
            )
        }

        if (searchSuggestions != null && searchSuggestions.second.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = InputBg,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, SkyPrimary, RoundedCornerShape(12.dp))
            ) {
                Column(modifier = Modifier.padding(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("نتائج البحث:", style = MaterialTheme.typography.labelMedium, color = SkyPrimary)
                        Button(
                            onClick = onDismissSuggestions,
                            colors = ButtonDefaults.textButtonColors(),
                            modifier = Modifier.heightIn(min = 36.dp)
                        ) { Text("إغلاق") }
                    }
                    searchSuggestions.second.forEach { place ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectSuggestion(searchSuggestions.first, place) }
                                .padding(vertical = 8.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.LocationOn, contentDescription = null, tint = SkyPrimary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = place.displayName,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 2
                            )
                        }
                        HorizontalDivider(color = BorderLine.copy(alpha = 0.4f))
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(250.dp)
                .clip(RoundedCornerShape(14.dp))
                .border(1.dp, BorderLine, RoundedCornerShape(14.dp))
                .background(InputBg)
        ) {
            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        this.settings.javaScriptEnabled = true
                        this.settings.domStorageEnabled = true
                        this.settings.cacheMode = WebSettings.LOAD_DEFAULT
                        webChromeClient = WebChromeClient()
                        webViewClient = object : WebViewClient() {
                            override fun onPageFinished(view: WebView?, url: String?) {
                                mapPageLoaded = true
                            }
                        }
                        addJavascriptInterface(
                            MapJsBridge(Handler(Looper.getMainLooper()), onMapTap),
                            "AndroidBridge"
                        )
                        loadDataWithBaseURL("https://unpkg.com/", LEAFLET_HTML, "text/html", "UTF-8", null)
                        webViewRef = this
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
            if (mapState.isLoading) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = DeepCardAlpha(),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = SkyPrimary)
                        Spacer(Modifier.width(6.dp))
                        Text("جاري التحديث...", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        Text(
            text = mapState.statusMessage,
            style = MaterialTheme.typography.bodySmall,
            color = if (mapState.distanceKm > 0) EmeraldOk else TextMuted
        )

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = InputBg,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, BorderLine, RoundedCornerShape(14.dp))
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OfficeTextField(
                        value = distText,
                        onValueChange = { raw ->
                            distText = raw
                            val parsed = raw.toDoubleOrNull()
                            if (parsed != null && parsed >= 0.0) {
                                onManualDistanceChange(parsed)
                            }
                        },
                        label = "المسافة الدقيقة (كم)",
                        keyboardType = KeyboardType.Decimal,
                        modifier = Modifier.weight(1f),
                        testTag = "map_distance_input"
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("زمن الرحلة", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        Text(
                            text = if (mapState.durationMin > 0) "${mapState.durationMin} دقيقة" else "-- دقيقة",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "السعر العادل (${DeliveryUtils.formatMoney(settings.baseFare)}ج + ${DeliveryUtils.formatMoney(settings.perKmFare)}ج/كم)",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                        Text(
                            text = "${DeliveryUtils.formatMoney(fare.total)} ج.م",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldOk
                        )
                    }
                }

                if (showCommissionSplit) {
                    Text(
                        text = "سائق (50%): ${DeliveryUtils.formatMoney(fare.driverShare)} | موظف (25%): ${DeliveryUtils.formatMoney(fare.employeeShare)} | مالك (25%): ${DeliveryUtils.formatMoney(fare.ownerShare)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = AmberWarn
                    )
                }
            }
        }
    }
}

@Composable
private fun DeepCardAlpha() = com.example.ui.theme.DeepCard.copy(alpha = 0.92f)
