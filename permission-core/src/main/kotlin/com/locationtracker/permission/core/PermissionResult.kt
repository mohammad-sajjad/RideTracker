package com.locationtracker.permission.core

/**
 * Author : Mohammad Sajjad
 * Email  : mohammadsajjad679@gmail.com
 * Date   : 07/08/26
 */
sealed interface PermissionResult {
    val permission: Permission

    data class Granted(
        override val permission: Permission,
    ) : PermissionResult

    data class Denied(
        override val permission: Permission,
        val canRequestAgain: Boolean,
    ) : PermissionResult

    data class PartiallyGranted(
        override val permission: Permission,
        val grantedScopes: Set<PermissionScope>,
        val deniedScopes: Set<PermissionScope>,
    ) : PermissionResult

    data class Unsupported(
        override val permission: Permission,
        val reason: String,
    ) : PermissionResult

    data class Failed(
        override val permission: Permission,
        val reason: PermissionFailureReason,
        val cause: Throwable? = null,
    ) : PermissionResult
}

enum class PermissionFailureReason {
    MissingManifestDeclaration,
    MissingActivity,
    RequestAlreadyInProgress,
    InvalidRequestOrder,
    SystemError,
}
