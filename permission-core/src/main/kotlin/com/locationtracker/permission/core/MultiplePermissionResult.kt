package com.locationtracker.permission.core

/**
 * Author : Mohammad Sajjad
 * Email  : mohammadsajjad679@gmail.com
 * Date   : 07/08/26
 */
data class MultiplePermissionResult(
    val results: Map<Permission, PermissionResult>
) {

    val allGranted: Boolean
        get() = results.values.all { it is PermissionResult.Granted }

    val granted: Set<Permission>
        get() = results.filterValues {
            it is PermissionResult.Granted
        }.keys

    val denied: Set<Permission>
        get() = results.filterValues {
            it is PermissionResult.Denied
        }.keys
}
