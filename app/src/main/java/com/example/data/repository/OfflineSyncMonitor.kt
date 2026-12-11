package com.example.data.repository

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.util.Log
import com.google.android.gms.tasks.Task
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.QuerySnapshot
import com.google.firebase.firestore.Source
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

object OfflineSyncMonitor {
    private const val TAG = "OfflineSyncMonitor"

    @Volatile
    private var configuredDbIds = mutableSetOf<String>()

    fun configureFirestorePersistence(db: FirebaseFirestore, dbId: String) {
        if (configuredDbIds.contains(dbId)) return
        runCatching {
            val cacheSettings = PersistentCacheSettings.newBuilder()
                .setSizeBytes(100L * 1024L * 1024L)
                .build()
            val settings = FirebaseFirestoreSettings.Builder()
                .setLocalCacheSettings(cacheSettings)
                .build()
            db.firestoreSettings = settings
            configuredDbIds.add(dbId)
        }.onFailure { err ->
            Log.d(TAG, "Firestore persistence already configured: ${err.message}")
            configuredDbIds.add(dbId)
        }
    }

    fun isDeviceOnline(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    fun observeOnlineState(context: Context): Pair<StateFlow<Boolean>, () -> Unit> {
        val appCtx = context.applicationContext
        val cm = appCtx.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val state = MutableStateFlow(isDeviceOnline(appCtx))
        if (cm == null) {
            return state.asStateFlow() to {}
        }

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                state.value = isDeviceOnline(appCtx) || true
            }

            override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                state.value = networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            }

            override fun onLost(network: Network) {
                state.value = isDeviceOnline(appCtx)
            }
        }

        val registered = runCatching {
            val request = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            cm.registerNetworkCallback(request, callback)
        }.isSuccess

        return state.asStateFlow() to {
            if (registered) {
                runCatching { cm.unregisterNetworkCallback(callback) }
            }
        }
    }

    suspend fun getCacheFirst(
        docRef: DocumentReference,
        isOnline: Boolean,
        timeoutMs: Long = 2200L
    ): DocumentSnapshot {
        if (!isOnline) {
            return runCatching { docRef.get(Source.CACHE).await() }
                .getOrElse { docRef.get(Source.DEFAULT).await() }
        }
        return try {
            withTimeoutOrNull(timeoutMs) {
                docRef.get(Source.DEFAULT).await()
            } ?: docRef.get(Source.CACHE).await()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            docRef.get(Source.CACHE).await()
        }
    }

    suspend fun queryCacheFirst(
        query: Query,
        isOnline: Boolean,
        timeoutMs: Long = 2200L
    ): QuerySnapshot {
        if (!isOnline) {
            return runCatching { query.get(Source.CACHE).await() }
                .getOrElse { query.get(Source.DEFAULT).await() }
        }
        return try {
            withTimeoutOrNull(timeoutMs) {
                query.get(Source.DEFAULT).await()
            } ?: query.get(Source.CACHE).await()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            query.get(Source.CACHE).await()
        }
    }

    /**
     * Firestore writes (set/update/delete/batch.commit) persist immediately in local SQLite cache
     * and trigger local snapshot listeners right away, then sync automatically to Firebase once online.
     * Calling raw `.await()` hangs while offline until server acknowledgement arrives.
     * This helper awaits briefly when online so real permission/validation errors surface immediately,
     * while returning cleanly when offline or on slow connections so the UI stays 100% responsive.
     */
    suspend fun awaitWriteOrQueueOffline(
        task: Task<Void>,
        isOnline: Boolean,
        onlineWaitMs: Long = 2400L
    ) {
        task.addOnFailureListener { err ->
            Log.w(TAG, "Deferred Firestore write error: ${err.message}")
        }
        if (!isOnline) return
        try {
            withTimeoutOrNull(onlineWaitMs) {
                task.await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            if (e.code == FirebaseFirestoreException.Code.UNAVAILABLE ||
                e.code == FirebaseFirestoreException.Code.DEADLINE_EXCEEDED
            ) {
                Log.w(TAG, "Write queued offline after transient error: ${e.message}")
            } else {
                throw e
            }
        }
    }
}
