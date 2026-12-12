package com.locationtracker.permission.core

import kotlinx.coroutines.flow.Flow

/**
 * Author : Mohammad Sajjad
 * Email  : mohammadsajjad679@gmail.com
 * Date   : 07/08/26
 */
interface PermissionHandler {

    suspend fun getStatus(
        permission: Permission,
    ): PermissionStatus

    suspend fun getStatuses(
        permissions: Set<Permission>,
    ): Map<Permission, PermissionStatus>

    fun observeStatus(
        permission: Permission,
    ): Flow<PermissionStatus>

    suspend fun request(
        permission: Permission,
    ): PermissionResult

    suspend fun request(
        permissions: Set<Permission>,
        strategy: PermissionRequestStrategy = PermissionRequestStrategy.Together,
    ): MultiplePermissionResult

    suspend fun refresh(
        permission: Permission,
    ): PermissionStatus

    suspend fun openSettings(
        permission: Permission,
    ): SettingsResult
}
