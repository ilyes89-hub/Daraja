package com.example.ui.components

import android.annotation.SuppressLint
import android.view.MotionEvent
import android.view.ViewGroup
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.api.BusLine
import com.example.api.BusStartTime
import com.example.api.LiveBusPosition
import com.example.i18n.AppLanguage
import com.example.transport.StudentGpsLocation
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalDarajaPalette
import org.json.JSONArray
import org.json.JSONObject

/**
 * Shared high-contrast vibrant route palette used identically by Leaflet polylines
 * and the Compose route color legend strip so every line has a distinct, recognizable color.
 */
val ROUTE_COLORS_HEX = listOf(
    "#059669", // Emerald
    "#2563EB", // Royal Blue
    "#DC2626", // Crimson
    "#7C3AED", // Violet
    "#EA580C", // Vibrant Orange
    "#0891B2", // Cyan-Teal
    "#DB2777", // Magenta
    "#65A30D", // Lime
    "#4F46E5", // Indigo
    "#CA8A04"  // Amber Gold
)

fun routeColorForIndex(index: Int): Color {
    val hex = ROUTE_COLORS_HEX[index.mod(ROUTE_COLORS_HEX.size)]
    return Color(android.graphics.Color.parseColor(hex))
}

/**
 * Interactive Leaflet.js map WebView with zero external Gradle dependencies
 * and no Google Maps API key required.
 *
 * Security hardening:
 * - No `addJavascriptInterface` exposed to page JS.
 * - `allowFileAccess = false`, `allowContentAccess = false`.
 * - `mixedContentMode = MIXED_CONTENT_COMPATIBILITY_MODE` for tile provider resilience.
 * - External link navigations are blocked inside `WebViewClient`.
 * - All dynamic line/popup/bus payloads are passed strictly via `JSONObject` / `JSONArray` escaping.
 */
@SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
@Composable
fun BusMapView(
    userLocation: StudentGpsLocation?,
    lines: List<BusLine>,
    busStartsByLine: Map<String, List<BusStartTime>>,
    selectedLineId: String?,
    liveBuses: List<LiveBusPosition> = emptyList(),
    isSatellite: Boolean = true,
    recenterTrigger: Int = 0,
    focusLineTrigger: Int = 0,
    nowMinutes: Int,
    isArabic: Boolean,
    minutesUnit: String,
    userMarkerLabel: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalDarajaPalette.current
    val language = LocalAppLanguage.current

    var pageReady by remember { mutableStateOf(false) }
    var hasLoadError by remember { mutableStateOf(false) }
    var reloadKey by remember { mutableIntStateOf(0) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    val originLabel = when (language) {
        AppLanguage.ARABIC -> "من"
        AppLanguage.FRENCH -> "Départ"
        AppLanguage.ENGLISH -> "From"
    }
    val destLabel = when (language) {
        AppLanguage.ARABIC -> "إلى"
        AppLanguage.FRENCH -> "Arrivée"
        AppLanguage.ENGLISH -> "To"
    }
    val liveBusLabel = when (language) {
        AppLanguage.ARABIC -> "حافلة نشطة"
        AppLanguage.FRENCH -> "Bus actif"
        AppLanguage.ENGLISH -> "Active bus"
    }

    val payloadJson = remember(
        userLocation,
        lines,
        busStartsByLine,
        selectedLineId,
        liveBuses,
        nowMinutes,
        isArabic,
        userMarkerLabel,
        originLabel,
        destLabel,
        liveBusLabel
    ) {
        buildMapPayloadJson(
            userLocation = userLocation,
            lines = lines,
            busStartsByLine = busStartsByLine,
            selectedLineId = selectedLineId,
            liveBuses = liveBuses,
            nowMinutes = nowMinutes,
            isArabic = isArabic,
            minutesUnit = minutesUnit,
            userMarkerLabel = userMarkerLabel,
            originLabel = originLabel,
            destLabel = destLabel,
            liveBusLabel = liveBusLabel
        )
    }

    LaunchedEffect(pageReady, payloadJson) {
        if (pageReady) {
            webViewRef?.evaluateJavascript("window.darajaUpdateMap && window.darajaUpdateMap($payloadJson);", null)
        }
    }

    LaunchedEffect(pageReady, isSatellite) {
        if (pageReady) {
            val mode = if (isSatellite) "satellite" else "street"
            webViewRef?.evaluateJavascript("window.darajaSetMapStyle && window.darajaSetMapStyle('$mode');", null)
        }
    }

    LaunchedEffect(pageReady, recenterTrigger) {
        if (pageReady && recenterTrigger > 0) {
            webViewRef?.evaluateJavascript("window.darajaRecenterUser && window.darajaRecenterUser();", null)
        }
    }

    LaunchedEffect(pageReady, focusLineTrigger, selectedLineId) {
        if (pageReady && focusLineTrigger > 0 && !selectedLineId.isNullOrBlank()) {
            val quotedId = JSONObject.quote(selectedLineId)
            webViewRef?.evaluateJavascript("window.darajaFocusLine && window.darajaFocusLine($quotedId);", null)
        }
    }

    DisposableEffect(reloadKey) {
        onDispose {
            webViewRef?.stopLoading()
            webViewRef?.destroy()
            webViewRef = null
            pageReady = false
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        androidx.compose.runtime.key(reloadKey) {
            AndroidView(
                factory = { context ->
                    WebView(context).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        settings.apply {
                            javaScriptEnabled = true
                            domStorageEnabled = true
                            allowFileAccess = false
                            allowContentAccess = false
                            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                            cacheMode = WebSettings.LOAD_DEFAULT
                            useWideViewPort = true
                            loadWithOverviewMode = true
                        }
                        setBackgroundColor(android.graphics.Color.TRANSPARENT)
                        setOnTouchListener { view, event ->
                            when (event.actionMasked) {
                                MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE ->
                                    view.parent?.requestDisallowInterceptTouchEvent(true)
                                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL ->
                                    view.parent?.requestDisallowInterceptTouchEvent(false)
                            }
                            false
                        }
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(
                                view: WebView?,
                                request: WebResourceRequest?
                            ): Boolean = true

                            override fun onPageFinished(view: WebView?, url: String?) {
                                super.onPageFinished(view, url)
                                pageReady = true
                                val mode = if (isSatellite) "satellite" else "street"
                                view?.evaluateJavascript(
                                    "window.darajaSetMapStyle && window.darajaSetMapStyle('$mode');" +
                                        "window.darajaUpdateMap && window.darajaUpdateMap($payloadJson);" +
                                        "window.darajaResize && window.darajaResize();",
                                    null
                                )
                            }

                            override fun onReceivedError(
                                view: WebView?,
                                request: WebResourceRequest?,
                                error: WebResourceError?
                            ) {
                                super.onReceivedError(view, request, error)
                                val url = request?.url?.toString().orEmpty()
                                if (request?.isForMainFrame == true || url.contains("leaflet.js", ignoreCase = true)) {
                                    hasLoadError = true
                                }
                            }

                            override fun onReceivedHttpError(
                                view: WebView?,
                                request: WebResourceRequest?,
                                errorResponse: WebResourceResponse?
                            ) {
                                super.onReceivedHttpError(view, request, errorResponse)
                                val url = request?.url?.toString().orEmpty()
                                if (request?.isForMainFrame == true || url.contains("leaflet.js", ignoreCase = true)) {
                                    hasLoadError = true
                                }
                            }
                        }
                        loadDataWithBaseURL(
                            "file:///android_asset/",
                            LEAFLET_MAP_HTML,
                            "text/html",
                            "UTF-8",
                            null
                        )
                        webViewRef = this
                    }
                },
                update = { view ->
                    view.layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    if (pageReady) {
                        view.post {
                            view.evaluateJavascript("window.darajaResize && window.darajaResize();", null)
                        }
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        if (hasLoadError) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(palette.surface.copy(alpha = 0.94f))
                    .padding(16.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = palette.surface2,
                    border = BorderStroke(1.dp, palette.border)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(18.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Map,
                            contentDescription = null,
                            tint = palette.green,
                            modifier = Modifier.size(30.dp)
                        )
                        Text(
                            text = when (language) {
                                AppLanguage.ARABIC -> "تعذر تحميل الخريطة حالياً. تحقق من الاتصال ثم أعد المحاولة."
                                AppLanguage.FRENCH -> "Impossible de charger la carte. Vérifiez votre connexion."
                                AppLanguage.ENGLISH -> "Unable to load map right now. Check your connection and retry."
                            },
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = palette.ink,
                            textAlign = TextAlign.Center
                        )
                        Button(
                            onClick = {
                                hasLoadError = false
                                pageReady = false
                                reloadKey += 1
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.green,
                                contentColor = Color.White
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = when (language) {
                                    AppLanguage.ARABIC -> " إعادة المحاولة"
                                    AppLanguage.FRENCH -> " Réessayer"
                                    AppLanguage.ENGLISH -> " Retry"
                                },
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun buildMapPayloadJson(
    userLocation: StudentGpsLocation?,
    lines: List<BusLine>,
    busStartsByLine: Map<String, List<BusStartTime>>,
    selectedLineId: String?,
    liveBuses: List<LiveBusPosition>,
    nowMinutes: Int,
    isArabic: Boolean,
    minutesUnit: String,
    userMarkerLabel: String,
    originLabel: String,
    destLabel: String,
    liveBusLabel: String
): String {
    val root = JSONObject()
    root.put("originLabel", originLabel)
    root.put("destLabel", destLabel)
    root.put("liveBusLabel", liveBusLabel)

    if (userLocation != null) {
        root.put(
            "user",
            JSONObject().apply {
                put("lat", userLocation.latitude)
                put("lng", userLocation.longitude)
                put("label", userMarkerLabel)
            }
        )
    }
    if (!selectedLineId.isNullOrBlank()) {
        root.put("selectedId", selectedLineId)
    }

    val lineColorById = mutableMapOf<String, String>()
    val lineCodeById = mutableMapOf<String, String>()

    val linesArr = JSONArray()
    lines.forEachIndexed { index, line ->
        val routeColor = ROUTE_COLORS_HEX[index.mod(ROUTE_COLORS_HEX.size)]
        val lineCode = line.code?.takeIf { it.isNotBlank() } ?: "L${line.id}"
        lineColorById[line.id] = routeColor
        lineCodeById[line.id] = lineCode

        val points = JSONArray()
        if (line.originLat != null && line.originLng != null) {
            points.put(
                JSONObject().apply {
                    put("lat", line.originLat)
                    put("lng", line.originLng)
                    put("name", line.startStation ?: line.name)
                    put("kind", "origin")
                }
            )
        }
        line.stopCoords.forEach { sc ->
            if (sc.lat != null && sc.lng != null) {
                points.put(
                    JSONObject().apply {
                        put("lat", sc.lat)
                        put("lng", sc.lng)
                        put("name", sc.name)
                        put("kind", "stop")
                    }
                )
            }
        }
        if (line.destLat != null && line.destLng != null) {
            points.put(
                JSONObject().apply {
                    put("lat", line.destLat)
                    put("lng", line.destLng)
                    put("name", line.endStation ?: line.name)
                    put("kind", "dest")
                }
            )
        }
        if (points.length() == 0) return@forEachIndexed

        val starts = busStartsByLine[line.id].orEmpty()
        val next = starts.mapNotNull { s ->
            val m = parseMinutes(s.time) ?: return@mapNotNull null
            val diff = m - nowMinutes
            if (diff >= 0) s.time to diff else null
        }.minByOrNull { it.second }

        val nextLabel = if (next != null) {
            "${next.first} (${next.second} $minutesUnit)"
        } else {
            starts.firstOrNull()?.time ?: "—"
        }

        val displayName = if (isArabic) {
            line.nameAr ?: line.nameFr ?: line.name
        } else {
            line.nameFr ?: line.nameAr ?: line.name
        }

        linesArr.put(
            JSONObject().apply {
                put("id", line.id)
                put("code", lineCode)
                put("name", displayName)
                put("color", routeColor)
                put("startStation", line.startStation ?: "")
                put("endStation", line.endStation ?: "")
                put("nextBus", nextLabel)
                put("points", points)
            }
        )
    }
    root.put("lines", linesArr)

    val busesArr = JSONArray()
    liveBuses.forEach { bus ->
        busesArr.put(
            JSONObject().apply {
                put("id", bus.busId)
                put("lineId", bus.lineId)
                put("code", lineCodeById[bus.lineId] ?: "BUS")
                put("color", lineColorById[bus.lineId] ?: "#10B981")
                put("lat", bus.lat)
                put("lng", bus.lng)
                put("label", bus.label ?: liveBusLabel)
                put("updatedAt", bus.updatedAt ?: "")
            }
        )
    }
    root.put("buses", busesArr)

    return root.toString()
}

private fun parseMinutes(raw: String): Int? {
    val match = Regex("(\\d{1,2}):(\\d{2})").find(raw) ?: return null
    val h = match.groupValues[1].toIntOrNull() ?: return null
    val m = match.groupValues[2].toIntOrNull() ?: return null
    if (h !in 0..23 || m !in 0..59) return null
    return h * 60 + m
}

private const val LEAFLET_MAP_HTML = """
<!DOCTYPE html>
<html dir="auto">
<head>
  <meta charset="utf-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no" />
  <link rel="stylesheet" href="leaflet/leaflet.css" />
  <script src="leaflet/leaflet.js"></script>
  <style>
    html, body, #map { margin: 0; padding: 0; width: 100%; height: 100%; background: #e8f0ec; font-family: system-ui, -apple-system, sans-serif; }
    .leaflet-control-zoom { border: none !important; box-shadow: 0 4px 14px rgba(10, 22, 17, 0.16) !important; border-radius: 12px !important; overflow: hidden; }
    .leaflet-control-zoom a { width: 32px !important; height: 32px !important; line-height: 32px !important; color: #0d5c3d !important; background: rgba(255,255,255,0.92) !important; font-weight: 700; }
    .leaflet-control-attribution { font-size: 9px !important; background: rgba(255,255,255,0.72) !important; border-radius: 6px 0 0 0; }
    .user-wrap { display: flex; flex-direction: column; align-items: center; transform: translate(-50%, -50%); pointer-events: auto; }
    .user-pulse {
      width: 16px; height: 16px; border-radius: 50%;
      background: #2563EB; border: 3px solid #ffffff;
      box-shadow: 0 0 0 0 rgba(37, 99, 235, 0.72);
      animation: bluePulse 1.8s infinite;
    }
    .user-label {
      margin-top: 3px; background: #2563EB; color: #ffffff;
      font-size: 10px; font-weight: 700; padding: 2px 7px; border-radius: 999px;
      white-space: nowrap; box-shadow: 0 2px 8px rgba(37, 99, 235, 0.35);
      border: 1px solid rgba(255,255,255,0.9);
    }
    @keyframes bluePulse {
      0% { box-shadow: 0 0 0 0 rgba(37, 99, 235, 0.65); }
      70% { box-shadow: 0 0 0 15px rgba(37, 99, 235, 0); }
      100% { box-shadow: 0 0 0 0 rgba(37, 99, 235, 0); }
    }
    .bus-live-pin {
      width: 28px; height: 28px; border-radius: 50%;
      background: #059669; border: 2.5px solid #ffffff; color: #fff;
      display: flex; align-items: center; justify-content: center;
      font-size: 14px; font-weight: 800;
      box-shadow: 0 0 0 0 rgba(16, 185, 129, 0.72), 0 4px 12px rgba(0,0,0,0.28);
      animation: busPulse 1.6s infinite;
    }
    @keyframes busPulse {
      0% { box-shadow: 0 0 0 0 rgba(16, 185, 129, 0.65), 0 4px 12px rgba(0,0,0,0.28); }
      70% { box-shadow: 0 0 0 14px rgba(16, 185, 129, 0), 0 4px 12px rgba(0,0,0,0.28); }
      100% { box-shadow: 0 0 0 0 rgba(16, 185, 129, 0), 0 4px 12px rgba(0,0,0,0.28); }
    }
    .popup-box { font-size: 12px; line-height: 1.45; color: #0f172a; min-width: 150px; }
    .popup-code { display:inline-block; color:#fff; padding:2px 7px; border-radius:7px; font-weight:800; font-size:11px; margin-bottom:4px; }
    .popup-route { font-size: 11px; color: #475569; margin: 2px 0; }
    .offline-msg { color:#0d5c3d; display:flex; align-items:center; justify-content:center; height:100%; font-size:13px; font-weight:600; text-align:center; padding:16px; }
  </style>
</head>
<body>
  <div id="map"></div>
  <script>
    function escHtml(s) {
      return String(s || '').replace(/&/g,'&amp;').replace(/</g,'&lt;').replace(/>/g,'&gt;').replace(/"/g,'&quot;').replace(/'/g,'&#39;');
    }

    var map = null;
    var streetLayer = null;
    var osmFallbackLayer = null;
    var satelliteLayer = null;
    var currentStyle = 'satellite';
    var overlayGroup = null;
    var busGroup = null;
    var userMarker = null;
    var lastUserLatLng = null;
    var lineBoundsById = {};
    var lineMarkersById = {};
    var hasAutoCentered = false;
    var lastSelectedId = null;

    function initMap() {
      if (typeof L === 'undefined') {
        document.getElementById('map').innerHTML = '<div class="offline-msg">Leaflet map unavailable offline.</div>';
        return false;
      }
      if (map) return true;
      if (L.Icon && L.Icon.Default) {
        L.Icon.Default.imagePath = 'leaflet/images/';
      }
      map = L.map('map', { zoomControl: true, preferCanvas: true }).setView([36.7538, 3.0588], 11);

      streetLayer = L.tileLayer('https://{s}.basemaps.cartocdn.com/rastertiles/voyager/{z}/{x}/{y}{r}.png', {
        subdomains: 'abcd',
        maxZoom: 19,
        attribution: '&copy; OpenStreetMap &copy; CARTO'
      });

      osmFallbackLayer = L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', {
        maxZoom: 19,
        attribution: '&copy; OpenStreetMap'
      });

      var cartoErrorCount = 0;
      streetLayer.on('tileerror', function() {
        cartoErrorCount++;
        if (cartoErrorCount >= 4 && currentStyle === 'street' && !map.hasLayer(osmFallbackLayer)) {
          map.removeLayer(streetLayer);
          osmFallbackLayer.addTo(map);
        }
      });

      satelliteLayer = L.tileLayer('https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/{z}/{y}/{x}', {
        maxZoom: 18,
        attribution: '&copy; Esri'
      });

      satelliteLayer.addTo(map);
      overlayGroup = L.layerGroup().addTo(map);
      busGroup = L.layerGroup().addTo(map);
      return true;
    }

    window.darajaSetMapStyle = function(style) {
      if (!initMap()) return;
      currentStyle = style === 'satellite' ? 'satellite' : 'street';
      if (currentStyle === 'satellite') {
        if (map.hasLayer(streetLayer)) map.removeLayer(streetLayer);
        if (map.hasLayer(osmFallbackLayer)) map.removeLayer(osmFallbackLayer);
        if (!map.hasLayer(satelliteLayer)) satelliteLayer.addTo(map);
      } else {
        if (map.hasLayer(satelliteLayer)) map.removeLayer(satelliteLayer);
        if (!map.hasLayer(streetLayer) && !map.hasLayer(osmFallbackLayer)) streetLayer.addTo(map);
      }
    };

    window.darajaResize = function() {
      if (map) {
        setTimeout(function() { map.invalidateSize(); }, 80);
      }
    };

    window.darajaRecenterUser = function() {
      if (!initMap()) return;
      if (lastUserLatLng) {
        map.flyTo(lastUserLatLng, 15, { duration: 0.7 });
        if (userMarker) userMarker.openPopup();
      }
    };

    window.darajaFocusLine = function(lineId) {
      if (!initMap() || !lineId) return;
      var bounds = lineBoundsById[lineId];
      if (!bounds || bounds.length === 0) return;
      if (bounds.length === 1) {
        map.flyTo(bounds[0], 14, { duration: 0.65 });
      } else {
        map.flyToBounds(bounds, { padding: [38, 38], maxZoom: 15, duration: 0.65 });
      }
      var marker = lineMarkersById[lineId];
      if (marker) marker.openPopup();
    };

    window.darajaUpdateMap = function(data) {
      if (!initMap() || !data) return;
      overlayGroup.clearLayers();
      busGroup.clearLayers();
      lineBoundsById = {};
      lineMarkersById = {};

      var boundsPoints = [];
      var selectedBounds = [];
      var originLabel = data.originLabel || 'From';
      var destLabel = data.destLabel || 'To';
      var casingColor = currentStyle === 'satellite' ? '#0A1611' : '#FFFFFF';

      if (data.user) {
        var uLatLng = [data.user.lat, data.user.lng];
        lastUserLatLng = uLatLng;
        boundsPoints.push(uLatLng);
        var pulseIcon = L.divIcon({
          className: '',
          html: '<div class="user-wrap"><div class="user-pulse"></div><div class="user-label">' + escHtml(data.user.label) + '</div></div>',
          iconSize: [0, 0],
          iconAnchor: [0, 0]
        });
        if (userMarker) map.removeLayer(userMarker);
        userMarker = L.marker(uLatLng, { icon: pulseIcon, zIndexOffset: 1000 })
          .bindPopup('<div class="popup-box"><b>&#128205; ' + escHtml(data.user.label) + '</b></div>')
          .addTo(map);
      }

      var lines = data.lines || [];
      for (var i = 0; i < lines.length; i++) {
        var line = lines[i];
        var pts = line.points || [];
        if (pts.length === 0) continue;

        var isSel = Boolean(data.selectedId && data.selectedId === line.id);
        var color = line.color || '#059669';
        var latlngs = [];
        for (var j = 0; j < pts.length; j++) {
          var ll = [pts[j].lat, pts[j].lng];
          latlngs.push(ll);
          boundsPoints.push(ll);
          if (isSel) selectedBounds.push(ll);
        }
        lineBoundsById[line.id] = latlngs;

        var routeSummary = '';
        if (line.startStation && line.endStation) {
          routeSummary = '<div class="popup-route">' + escHtml(line.startStation) + ' &rarr; ' + escHtml(line.endStation) + '</div>';
        }
        var popupHtml = '<div class="popup-box">' +
          '<span class="popup-code" style="background:' + escHtml(color) + ';">' + escHtml(line.code) + '</span><br/>' +
          '<b>' + escHtml(line.name) + '</b>' + routeSummary +
          '&#128339; ' + escHtml(line.nextBus) +
          '</div>';

        if (latlngs.length >= 2) {
          // Subtle contrasting casing keeps overlapping routes distinct
          L.polyline(latlngs, {
            color: casingColor,
            weight: isSel ? 9 : 6,
            opacity: isSel ? 0.92 : 0.72,
            smoothFactor: 1.5,
            lineCap: 'round',
            lineJoin: 'round'
          }).addTo(overlayGroup);

          var poly = L.polyline(latlngs, {
            color: color,
            weight: isSel ? 5.5 : 3.5,
            opacity: isSel ? 1.0 : 0.85,
            smoothFactor: 1.5,
            lineCap: 'round',
            lineJoin: 'round'
          }).bindPopup(popupHtml);
          poly.addTo(overlayGroup);
        }

        // Intermediate stop dots
        if (pts.length > 2) {
          for (var k = 1; k < pts.length - 1; k++) {
            L.circleMarker([pts[k].lat, pts[k].lng], {
              radius: isSel ? 4.5 : 3.2,
              fillColor: '#FFFFFF',
              color: color,
              weight: 2,
              opacity: 1,
              fillOpacity: 1
            }).bindPopup('<div class="popup-box"><b>' + escHtml(pts[k].name || '') + '</b></div>')
              .addTo(overlayGroup);
          }
        }

        // Origin marker (hollow white ring with route color border)
        var originMarker = L.circleMarker(latlngs[0], {
          radius: isSel ? 8.5 : 6.5,
          fillColor: '#FFFFFF',
          color: color,
          weight: 3.2,
          opacity: 1,
          fillOpacity: 1
        }).bindPopup(
          '<div class="popup-box"><span class="popup-code" style="background:' + escHtml(color) + ';">' + escHtml(originLabel) + '</span><br/>' +
          '<b>' + escHtml(pts[0].name || line.startStation || line.name) + '</b><br/>' +
          '&#128339; ' + escHtml(line.nextBus) + '</div>'
        );
        originMarker.addTo(overlayGroup);
        lineMarkersById[line.id] = originMarker;

        // Destination marker (filled route color dot with white border)
        if (latlngs.length >= 2) {
          var lastIdx = latlngs.length - 1;
          var destMarker = L.circleMarker(latlngs[lastIdx], {
            radius: isSel ? 8.5 : 6.5,
            fillColor: color,
            color: '#FFFFFF',
            weight: 2.5,
            opacity: 1,
            fillOpacity: 1
          }).bindPopup(
            '<div class="popup-box"><span class="popup-code" style="background:' + escHtml(color) + ';">' + escHtml(destLabel) + '</span><br/>' +
            '<b>' + escHtml(pts[lastIdx].name || line.endStation || line.name) + '</b></div>'
          );
          destMarker.addTo(overlayGroup);
        }

        if (isSel && lastSelectedId !== data.selectedId) {
          originMarker.openPopup();
        }
      }

      // Live real bus markers (only when server returns valid coordinates)
      var buses = data.buses || [];
      for (var b = 0; b < buses.length; b++) {
        var bus = buses[b];
        var busIcon = L.divIcon({
          className: '',
          html: '<div class="bus-live-pin" style="background:' + escHtml(bus.color || '#059669') + ';">&#128652;</div>',
          iconSize: [28, 28],
          iconAnchor: [14, 14]
        });
        var busPopup = '<div class="popup-box">' +
          '<span class="popup-code" style="background:' + escHtml(bus.color || '#059669') + ';">' + escHtml(bus.code || 'BUS') + '</span><br/>' +
          '<b>' + escHtml(bus.label || data.liveBusLabel || 'Bus') + '</b>' +
          (bus.updatedAt ? '<div class="popup-route">' + escHtml(bus.updatedAt) + '</div>' : '') +
          '</div>';
        L.marker([bus.lat, bus.lng], { icon: busIcon, zIndexOffset: 800 })
          .bindPopup(busPopup)
          .addTo(busGroup);
        boundsPoints.push([bus.lat, bus.lng]);
      }

      if (selectedBounds.length > 0 && lastSelectedId !== data.selectedId) {
        lastSelectedId = data.selectedId;
        if (selectedBounds.length === 1) {
          map.flyTo(selectedBounds[0], 14, { duration: 0.65 });
        } else {
          map.flyToBounds(selectedBounds, { padding: [38, 38], maxZoom: 15, duration: 0.65 });
        }
      } else if (!hasAutoCentered && boundsPoints.length > 0) {
        hasAutoCentered = true;
        if (boundsPoints.length === 1) {
          map.setView(boundsPoints[0], 13);
        } else {
          map.fitBounds(boundsPoints, { padding: [32, 32], maxZoom: 14 });
        }
      }
    };

    initMap();
  </script>
</body>
</html>
"""
