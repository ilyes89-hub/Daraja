package com.example.ui.components

import android.annotation.SuppressLint
import android.view.MotionEvent
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.example.api.BusLine
import com.example.api.BusStartTime
import com.example.transport.StudentGpsLocation
import org.json.JSONArray
import org.json.JSONObject

/**
 * Interactive Leaflet.js + OpenStreetMap WebView with zero external Gradle dependencies
 * and no Google Maps API key required.
 *
 * Security hardening:
 * - No `addJavascriptInterface` exposed to page JS.
 * - `allowFileAccess = false`, `allowContentAccess = false`, `MIXED_CONTENT_NEVER_ALLOW`.
 * - External navigations are blocked inside `WebViewClient`.
 * - All dynamic line/popup payloads are passed strictly via `JSONObject` / `JSONArray` escaping.
 */
@SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
@Composable
fun BusMapView(
    userLocation: StudentGpsLocation?,
    lines: List<BusLine>,
    busStartsByLine: Map<String, List<BusStartTime>>,
    selectedLineId: String?,
    nowMinutes: Int,
    isArabic: Boolean,
    minutesUnit: String,
    userMarkerLabel: String,
    modifier: Modifier = Modifier
) {
    var pageReady by remember { mutableStateOf(false) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    val payloadJson = remember(userLocation, lines, busStartsByLine, selectedLineId, nowMinutes, isArabic, userMarkerLabel) {
        buildMapPayloadJson(
            userLocation = userLocation,
            lines = lines,
            busStartsByLine = busStartsByLine,
            selectedLineId = selectedLineId,
            nowMinutes = nowMinutes,
            isArabic = isArabic,
            minutesUnit = minutesUnit,
            userMarkerLabel = userMarkerLabel
        )
    }

    LaunchedEffect(pageReady, payloadJson) {
        if (pageReady) {
            webViewRef?.evaluateJavascript("window.darajaUpdateMap && window.darajaUpdateMap($payloadJson);", null)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.stopLoading()
            webViewRef?.destroy()
            webViewRef = null
        }
    }

    AndroidView(
        factory = { context ->
            WebView(context).apply {
                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    allowFileAccess = false
                    allowContentAccess = false
                    mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    cacheMode = WebSettings.LOAD_DEFAULT
                    useWideViewPort = true
                    loadWithOverviewMode = true
                }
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
                    override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                        return true // Keep navigation strictly locked inside the map widget
                    }

                    override fun onPageFinished(view: WebView?, url: String?) {
                        super.onPageFinished(view, url)
                        pageReady = true
                        view?.evaluateJavascript("window.darajaUpdateMap && window.darajaUpdateMap($payloadJson);", null)
                    }
                }
                loadDataWithBaseURL(
                    "https://tile.openstreetmap.org/",
                    LEAFLET_MAP_HTML,
                    "text/html",
                    "UTF-8",
                    null
                )
                webViewRef = this
            }
        },
        modifier = modifier.fillMaxSize()
    )
}

private fun buildMapPayloadJson(
    userLocation: StudentGpsLocation?,
    lines: List<BusLine>,
    busStartsByLine: Map<String, List<BusStartTime>>,
    selectedLineId: String?,
    nowMinutes: Int,
    isArabic: Boolean,
    minutesUnit: String,
    userMarkerLabel: String
): String {
    val root = JSONObject()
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

    val linesArr = JSONArray()
    lines.forEach { line ->
        val points = JSONArray()
        if (line.originLat != null && line.originLng != null) {
            points.put(
                JSONObject().apply {
                    put("lat", line.originLat)
                    put("lng", line.originLng)
                    put("name", line.startStation ?: line.name)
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
                }
            )
        }
        if (points.length() == 0) return@forEach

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
                put("code", line.code?.takeIf { it.isNotBlank() } ?: "L${line.id}")
                put("name", displayName)
                put("nextBus", nextLabel)
                put("points", points)
            }
        )
    }
    root.put("lines", linesArr)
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
  <link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css" />
  <script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
  <style>
    html, body, #map { margin: 0; padding: 0; width: 100%; height: 100%; background: #0f172a; font-family: sans-serif; }
    .pulse-marker {
      width: 16px; height: 16px; border-radius: 50%;
      background: #22d3ee; border: 3px solid #ffffff;
      box-shadow: 0 0 0 rgba(34, 211, 238, 0.7);
      animation: pulse 1.8s infinite;
    }
    @keyframes pulse {
      0% { box-shadow: 0 0 0 0 rgba(34, 211, 238, 0.7); }
      70% { box-shadow: 0 0 0 14px rgba(34, 211, 238, 0); }
      100% { box-shadow: 0 0 0 0 rgba(34, 211, 238, 0); }
    }
    .popup-box { font-size: 12px; line-height: 1.4; color: #0f172a; }
    .popup-code { display:inline-block; background:#7c3aed; color:#fff; padding:2px 6px; border-radius:6px; font-weight:bold; font-size:11px; margin-bottom:4px; }
    .offline-msg { color:#cbd5e1; display:flex; align-items:center; justify-content:center; height:100%; font-size:13px; text-align:center; padding:16px; }
  </style>
</head>
<body>
  <div id="map"></div>
  <script>
    function escHtml(s) {
      return String(s || '').replace(/&/g,'&amp;').replace(/</g,'&lt;').replace(/>/g,'&gt;').replace(/"/g,'&quot;').replace(/'/g,'&#39;');
    }

    var map = null;
    var overlayGroup = null;
    var userMarker = null;
    var hasAutoCentered = false;
    var lastSelectedId = null;

    function initMap() {
      if (typeof L === 'undefined') {
        document.getElementById('map').innerHTML = '<div class="offline-msg">OpenStreetMap / Leaflet unavailable offline.</div>';
        return false;
      }
      if (map) return true;
      map = L.map('map', { zoomControl: true }).setView([36.7538, 3.0588], 11);
      L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', {
        maxZoom: 18,
        attribution: '&copy; OpenStreetMap'
      }).addTo(map);
      overlayGroup = L.layerGroup().addTo(map);
      return true;
    }

    window.darajaUpdateMap = function(data) {
      if (!initMap() || !data) return;
      overlayGroup.clearLayers();
      var boundsPoints = [];
      var selectedBounds = [];

      if (data.user) {
        var uLatLng = [data.user.lat, data.user.lng];
        boundsPoints.push(uLatLng);
        var pulseIcon = L.divIcon({
          className: '',
          html: '<div class="pulse-marker"></div>',
          iconSize: [22, 22],
          iconAnchor: [11, 11]
        });
        if (userMarker) map.removeLayer(userMarker);
        userMarker = L.marker(uLatLng, { icon: pulseIcon })
          .bindPopup('<div class="popup-box"><b>' + escHtml(data.user.label) + '</b></div>')
          .addTo(map);
      }

      var palette = ['#7c3aed', '#06b6d4', '#10b981', '#f59e0b', '#ec4899', '#3b82f6'];
      var lines = data.lines || [];
      for (var i = 0; i < lines.length; i++) {
        var line = lines[i];
        var pts = line.points || [];
        if (pts.length === 0) continue;
        var isSel = data.selectedId && data.selectedId === line.id;
        var color = isSel ? '#22d3ee' : palette[i % palette.length];
        var latlngs = [];
        for (var j = 0; j < pts.length; j++) {
          var ll = [pts[j].lat, pts[j].lng];
          latlngs.push(ll);
          boundsPoints.push(ll);
          if (isSel) selectedBounds.push(ll);
        }
        var popupHtml = '<div class="popup-box">' +
          '<span class="popup-code">' + escHtml(line.code) + '</span><br/>' +
          '<b>' + escHtml(line.name) + '</b><br/>' +
          '&#128339; ' + escHtml(line.nextBus) +
          '</div>';

        if (latlngs.length >= 2) {
          var poly = L.polyline(latlngs, {
            color: color,
            weight: isSel ? 6 : 3,
            opacity: isSel ? 0.95 : 0.7
          }).bindPopup(popupHtml);
          poly.addTo(overlayGroup);
        }

        var marker = L.circleMarker(latlngs[0], {
          radius: isSel ? 9 : 6,
          fillColor: color,
          color: '#ffffff',
          weight: 2,
          opacity: 1,
          fillOpacity: 0.95
        }).bindPopup(popupHtml);
        marker.addTo(overlayGroup);

        if (isSel) {
          marker.openPopup();
        }
      }

      if (selectedBounds.length > 0 && lastSelectedId !== data.selectedId) {
        lastSelectedId = data.selectedId;
        if (selectedBounds.length === 1) {
          map.setView(selectedBounds[0], 14);
        } else {
          map.fitBounds(selectedBounds, { padding: [36, 36] });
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
