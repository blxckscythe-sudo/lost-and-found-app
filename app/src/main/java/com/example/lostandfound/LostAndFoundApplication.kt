package com.example.lostandfound

import android.app.Application
import android.preference.PreferenceManager
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import org.osmdroid.config.Configuration
import java.io.File

/**
 * Explicitly configures Firestore's disk cache before any repository touches
 * [FirebaseFirestore.getInstance] (settings must be set before first use), and provides a
 * [Context]-holding singleton for the small local-only repositories (theme preference, network
 * status, device location) that need one but aren't tied to any Activity lifecycle. Also
 * initializes osmdroid's global [Configuration] before any [org.osmdroid.views.MapView] is
 * created, as its docs require.
 */
class LostAndFoundApplication : Application() {

    companion object {
        lateinit var instance: LostAndFoundApplication
            private set
    }

    override fun onCreate() {
        super.onCreate()
        instance = this

        FirebaseFirestore.getInstance().firestoreSettings = FirebaseFirestoreSettings.Builder()
            .setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
            .build()

        Configuration.getInstance().apply {
            load(this@LostAndFoundApplication, PreferenceManager.getDefaultSharedPreferences(this@LostAndFoundApplication))
            // OSM's tile usage policy (osm.wiki/blocked) requires a unique, identifying
            // User-Agent — a generic/default one gets rate-limited or blocked outright.
            // Deliberately NOT using packageName here: this app's applicationId is still the
            // Android Studio template default "com.example.lostandfound", and OSM's tile
            // servers hard-block any User-Agent containing "com.example" since it's the most
            // common offender for unthrottled tutorial/demo traffic (returns HTTP 403 with a
            // link to osm.wiki/Blocked). Use an app-specific string instead.
            userAgentValue = "LostAndFoundApp-Android/${BuildConfig.VERSION_NAME}"
            // Belt-and-suspenders alongside the User-Agent above: OSM's tile policy also accepts
            // a Referer identifying the requesting app, and osmdroid's downloader merges this map
            // into every tile request's headers. android-app:// is the standard scheme Android
            // itself uses to mark traffic as originating from an app rather than a website.
            additionalHttpRequestProperties["Referer"] = "android-app://$packageName"
            // Explicit app-private cache dir — avoids relying on osmdroid's auto-detected
            // "largest writable partition," which needs storage permissions on API 29+. Tiles
            // fetched into this dir are served from disk on repeat views (osmdroid's default
            // SqlTileWriter-backed cache), so the same pin/area isn't re-fetched from the OSM
            // server every time a map is shown.
            osmdroidTileCache = File(cacheDir, "osmdroid/tiles")
            // Policy also asks that clients not hammer the servers — cap concurrent tile
            // downloads well below osmdroid's more aggressive defaults, appropriate for a small
            // single-marker/pin map rather than a heavy pan-and-zoom browsing experience.
            tileDownloadThreads = 2
            tileFileSystemCacheMaxBytes = 100L * 1024 * 1024
            tileFileSystemCacheTrimBytes = 80L * 1024 * 1024
        }
    }
}
