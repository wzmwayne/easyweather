package com.easyweather.app

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

class AndroidServices(private val activity: ComponentActivity) : PlatformServices {

    override val platformName: String = "android"

    private var pendingExport: ((Boolean) -> Unit)? = null
    private var pendingContent: String = ""
    private var pendingImport: ((String?) -> Unit)? = null
    private var pendingPermission: ((Boolean) -> Unit)? = null

    private val exportLauncher = activity.registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        val callback = pendingExport
        pendingExport = null
        if (uri == null) {
            callback?.invoke(false)
            return@registerForActivityResult
        }
        val ok = runCatching {
            activity.contentResolver.openOutputStream(uri)?.use { stream ->
                stream.write(pendingContent.toByteArray(Charsets.UTF_8))
            }
        }.isSuccess
        callback?.invoke(ok)
    }

    private val importLauncher = activity.registerForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        val callback = pendingImport
        pendingImport = null
        if (uri == null) {
            callback?.invoke(null)
            return@registerForActivityResult
        }
        val text = runCatching {
            activity.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
        }.getOrNull()
        callback?.invoke(text)
    }

    private val permissionLauncher = activity.registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        val callback = pendingPermission
        pendingPermission = null
        callback?.invoke(result.values.any { it })
    }

    override suspend fun exportFile(fileName: String, content: String): Boolean {
        pendingContent = content
        return suspendCancellableCoroutine { continuation ->
            pendingExport = { ok -> if (continuation.isActive) continuation.resume(ok) }
            exportLauncher.launch(fileName)
        }
    }

    override suspend fun importFile(): String? {
        return suspendCancellableCoroutine { continuation ->
            pendingImport = { text -> if (continuation.isActive) continuation.resume(text) }
            importLauncher.launch(arrayOf("application/json", "text/plain", "text/*", "*/*"))
        }
    }

    override suspend fun locate(): GeoPoint? {
        if (!ensurePermission()) return null
        val manager = activity.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val last = runCatching { manager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER) }.getOrNull()
            ?: runCatching { manager.getLastKnownLocation(LocationManager.GPS_PROVIDER) }.getOrNull()
        if (last != null) return GeoPoint(last.latitude, last.longitude)
        return withTimeoutOrNull(8000) { requestSingle(manager) }
    }

    private suspend fun ensurePermission(): Boolean {
        if (Build.VERSION.SDK_INT < 23) return true
        val granted = activity.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (granted) return true
        return suspendCancellableCoroutine { continuation ->
            pendingPermission = { ok -> if (continuation.isActive) continuation.resume(ok) }
            permissionLauncher.launch(
                arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION),
            )
        }
    }

    private suspend fun requestSingle(manager: LocationManager): GeoPoint? {
        return suspendCancellableCoroutine { continuation ->
            val listener = object : LocationListener {
                override fun onLocationChanged(location: Location) {
                    manager.removeUpdates(this)
                    if (continuation.isActive) continuation.resume(GeoPoint(location.latitude, location.longitude))
                }

                override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}

                override fun onProviderEnabled(provider: String) {}

                override fun onProviderDisabled(provider: String) {}
            }
            val provider = if (manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                LocationManager.NETWORK_PROVIDER
            } else {
                LocationManager.GPS_PROVIDER
            }
            try {
                manager.requestLocationUpdates(provider, 0L, 0f, listener, Looper.getMainLooper())
            } catch (t: SecurityException) {
                if (continuation.isActive) continuation.resume(null)
            }
            continuation.invokeOnCancellation { manager.removeUpdates(listener) }
        }
    }
}
