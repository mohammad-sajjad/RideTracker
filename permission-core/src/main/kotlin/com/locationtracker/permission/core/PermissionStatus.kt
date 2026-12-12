package com.locationtracker.permission.core

/**
 * Author : Mohammad Sajjad
 * Email  : mohammadsajjad679@gmail.com
 * Date   : 07/08/26
 */
sealed interface PermissionStatus {
    data object NotRequested : PermissionStatus

    data object Granted : PermissionStatus

    data object Denied : PermissionStatus

    data object PermanentlyDenied : PermissionStatus

    data object Restricted : PermissionStatus

    data object NotApplicable : PermissionStatus

    data object Unsupported : PermissionStatus

    data class PartiallyGranted(
        val grantedScopes: Set<PermissionScope>,
        val deniedScopes: Set<PermissionScope>,
    ) : PermissionStatus
}

@JvmInline
value class PermissionScope(
    val value: String,
)
