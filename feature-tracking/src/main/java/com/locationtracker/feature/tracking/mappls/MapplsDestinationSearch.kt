package com.locationtracker.feature.tracking.mappls

import com.locationtracker.feature.tracking.tripplanning.model.Destination
import com.mappls.sdk.services.api.OnResponseCallback
import com.mappls.sdk.services.api.autosuggest.MapplsAutoSuggest
import com.mappls.sdk.services.api.autosuggest.MapplsAutosuggestManager
import com.mappls.sdk.services.api.autosuggest.model.AutoSuggestAtlasResponse
import java.io.IOException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

internal data class DestinationSuggestion(val destination: Destination, val address: String?)

internal class MapplsDestinationSearch {
    suspend fun search(query: String): List<DestinationSuggestion> =
        suspendCancellableCoroutine { continuation ->
            val manager = MapplsAutosuggestManager.newInstance(MapplsAutoSuggest.builder().query(query).build())
            continuation.invokeOnCancellation { manager.cancel() }
            manager.call(object : OnResponseCallback<AutoSuggestAtlasResponse> {
                override fun onSuccess(response: AutoSuggestAtlasResponse?) {
                    val results = response?.suggestedLocations.orEmpty().mapNotNull { place ->
                        val pin = place.mapplsPin?.trim()?.takeIf(String::isNotEmpty) ?: return@mapNotNull null
                        val address = place.placeAddress?.trim()?.takeIf(String::isNotEmpty)
                        val name = place.placeName?.trim()?.takeIf(String::isNotEmpty) ?: address
                            ?: return@mapNotNull null
                        DestinationSuggestion(Destination(name, pin), address?.takeUnless { it == name })
                    }
                    continuation.resume(results.distinctBy { it.destination.mapplsPin })
                }

                override fun onError(code: Int, message: String?) {
                    if (code == 204) continuation.resume(emptyList())
                    else continuation.resumeWithException(IOException("Autosuggest failed ($code)"))
                }
            })
        }
}
