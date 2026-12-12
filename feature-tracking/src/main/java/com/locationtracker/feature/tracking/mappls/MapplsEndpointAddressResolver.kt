package com.locationtracker.feature.tracking.mappls

import com.locationtracker.core.tracking.contract.EndpointAddressResolver
import com.mappls.sdk.services.api.OnResponseCallback
import com.mappls.sdk.services.api.PlaceResponse
import com.mappls.sdk.services.api.reversegeocode.MapplsReverseGeoCode
import com.mappls.sdk.services.api.reversegeocode.MapplsReverseGeoCodeManager
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine

/** Optional Mappls lookup for the saved start and end coordinates. */
class MapplsEndpointAddressResolver : EndpointAddressResolver {
    override suspend fun resolve(latitude: Double, longitude: Double): String? =
        suspendCancellableCoroutine { continuation ->
            val request = MapplsReverseGeoCode.builder().setLocation(latitude, longitude).build()
            val manager = MapplsReverseGeoCodeManager.newInstance(request)
            continuation.invokeOnCancellation { manager.cancel() }
            manager.call(object : OnResponseCallback<PlaceResponse> {
                override fun onSuccess(response: PlaceResponse?) {
                    val place = response?.places?.firstOrNull()
                    continuation.resume(
                        place?.formattedAddress?.trim()?.takeIf(String::isNotEmpty)
                            ?: place?.locality?.trim()?.takeIf(String::isNotEmpty),
                    )
                }

                override fun onError(code: Int, message: String?) {
                    continuation.resume(null)
                }
            })
        }
}
