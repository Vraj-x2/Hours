package vraj_x2.android.hours.geofence

import android.Manifest
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingRequest
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.Task
import kotlinx.coroutines.suspendCancellableCoroutine
import vraj_x2.android.hours.data.preferences.UserSettings
import vraj_x2.android.hours.data.preferences.Workplace
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** Registers a circular geofence around the workplace that fires when the user leaves it. */
object WorkGeofence {
    private const val REQUEST_ID = "workplace"
    private const val RADIUS_METERS = 150f

    fun hasForegroundPermission(context: Context): Boolean =
        granted(context, Manifest.permission.ACCESS_FINE_LOCATION)

    fun hasBackgroundPermission(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.Q ||
            granted(context, Manifest.permission.ACCESS_BACKGROUND_LOCATION)

    /** Brings the registered geofence in line with [settings]; returns false if it couldn't be registered. */
    suspend fun sync(context: Context, settings: UserSettings): Boolean {
        val workplace = settings.workplace
        if (!settings.leaveAlertEnabled || workplace == null) {
            client(context).removeGeofences(pendingIntent(context))
            return true
        }
        if (!hasForegroundPermission(context) || !hasBackgroundPermission(context)) return false
        return runCatching { register(context, workplace) }.isSuccess
    }

    @SuppressLint("MissingPermission") // checked in sync
    private suspend fun register(context: Context, workplace: Workplace) {
        val geofence = Geofence.Builder()
            .setRequestId(REQUEST_ID)
            .setCircularRegion(workplace.latitude, workplace.longitude, RADIUS_METERS)
            .setExpirationDuration(Geofence.NEVER_EXPIRE)
            .setTransitionTypes(Geofence.GEOFENCE_TRANSITION_EXIT)
            .build()
        val request = GeofencingRequest.Builder()
            .setInitialTrigger(0) // don't fire just because we're already outside
            .addGeofence(geofence)
            .build()
        client(context).addGeofences(request, pendingIntent(context)).await()
    }

    @SuppressLint("MissingPermission") // callers check hasForegroundPermission
    suspend fun currentLocation(context: Context): Workplace? {
        if (!hasForegroundPermission(context)) return null
        val location = LocationServices.getFusedLocationProviderClient(context)
            .getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
            .await()
            ?: return null
        return Workplace(location.latitude, location.longitude)
    }

    private fun client(context: Context) = LocationServices.getGeofencingClient(context)

    // Geofencing fills the intent with event extras, so it must be mutable.
    private fun pendingIntent(context: Context): PendingIntent = PendingIntent.getBroadcast(
        context,
        0,
        Intent(context, GeofenceReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
    )

    private fun granted(context: Context, permission: String) =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
}

private suspend fun <T> Task<T>.await(): T? = suspendCancellableCoroutine { cont ->
    addOnSuccessListener { cont.resume(it) }
    addOnFailureListener { cont.resumeWithException(it) }
    addOnCanceledListener { cont.cancel() }
}
