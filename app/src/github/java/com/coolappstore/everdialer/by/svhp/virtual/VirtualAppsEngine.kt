package com.coolappstore.everdialer.by.svhp.virtual

import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.VpnService
import android.util.Log
import com.android.prison.base.AppCallback
import com.android.prison.base.Settings
import com.android.prison.core.PrisonCore
import com.android.prison.entity.InstallOption
import com.android.prison.manager.PPackageManager
import com.android.prison.manager.PUserManager

object VirtualAppsEngine : VirtualAppsEngineContract {
    private const val TAG = "VirtualAppsEngine"
    private const val PREFERENCES = "virtual_apps"
    private const val VPN_ENABLED = "vpn_enabled"
    @Volatile
    private var initializationFailure: Exception? = null

    override val supported = true

    override fun attach(application: Application) {
        try {
            PrisonCore.get().startUp(
                application,
                object : Settings() {
                    override fun getHostPackageName(): String = application.packageName
                    override fun isEnableDaemonService(): Boolean = false
                },
                AppCallback.EMPTY
            )
        } catch (error: Exception) {
            initializationFailure = error
            Log.e(TAG, "Virtual app engine startup failed", error)
        }
    }

    override fun initialize(application: Application) {
        if (initializationFailure != null) return
        try {
            PrisonCore.get().initializeServices()
        } catch (error: Exception) {
            initializationFailure = error
            Log.e(TAG, "Virtual app services could not be initialized", error)
            return
        }
        if (Application.getProcessName() == application.packageName &&
            isVpnEnabled(application)
        ) {
            if (VpnService.prepare(application) == null) {
                try {
                    PrisonCore.get().startVpnService()
                } catch (error: RuntimeException) {
                    application.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
                        .edit()
                        .putBoolean(VPN_ENABLED, false)
                        .apply()
                    Log.w(TAG, "Could not restore virtual-app networking", error)
                }
            } else {
                application.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
                    .edit()
                    .putBoolean(VPN_ENABLED, false)
                    .apply()
            }
        }
    }

    override fun ensureDefaultUser(): Int {
        ensureInitialized()
        val users = PUserManager.get().users
        return users.minOfOrNull { it.id } ?: PUserManager.get().createUser(0)?.id
            ?: throw IllegalStateException("The virtual app space could not be initialized.")
    }

    override fun cloneCandidates(context: Context): List<CloneCandidate> {
        ensureInitialized()
        val packageManager = context.packageManager
        return packageManager.getInstalledApplications(PackageManager.GET_META_DATA)
            .asSequence()
            .filter { info ->
                info.packageName != context.packageName &&
                    info.sourceDir.isNotBlank() &&
                    info.flags and ApplicationInfo.FLAG_SYSTEM == 0
            }
            .mapNotNull { info ->
                try {
                    CloneCandidate(
                        name = packageManager.getApplicationLabel(info).toString(),
                        packageName = info.packageName,
                        sourcePath = info.sourceDir,
                        icon = packageManager.getApplicationIcon(info)
                    )
                } catch (error: PackageManager.NameNotFoundException) {
                    Log.w(TAG, "Skipping app removed during list refresh: ${info.packageName}", error)
                    null
                }
            }
            .sortedBy { it.name.lowercase() }
            .toList()
    }

    override fun installedApps(userId: Int): List<VirtualAppEntry> {
        ensureInitialized()
        val packageManager = PrisonCore.getContext().packageManager
        return PPackageManager.get().getInstalledApplications(0, userId)
            .mapNotNull { info ->
                try {
                    VirtualAppEntry(
                        name = packageManager.getApplicationLabel(info).toString(),
                        packageName = info.packageName,
                        userId = userId,
                        icon = packageManager.getApplicationIcon(info)
                    )
                } catch (error: PackageManager.NameNotFoundException) {
                    Log.w(TAG, "Could not load virtual app ${info.packageName}", error)
                    null
                }
            }
            .sortedBy { it.name.lowercase() }
    }

    override fun installApp(sourcePath: String, userId: Int) {
        ensureInitialized()
        val result = PPackageManager.get().installPackageAsUser(
            sourcePath,
            InstallOption.installByStorage(),
            userId
        )
        if (!result.success) {
            throw IllegalStateException(result.msg ?: "The app could not be cloned.")
        }
    }

    override fun launchApp(packageName: String, userId: Int) {
        ensureInitialized()
        if (!PrisonCore.get().launchApk(packageName, userId)) {
            throw IllegalStateException("The virtual app could not be started.")
        }
    }

    override fun vpnConsentIntent(context: Context): Intent? = VpnService.prepare(context)

    override fun isVpnEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
            .getBoolean(VPN_ENABLED, false)

    override fun enableVpn(context: Context) {
        ensureInitialized()
        if (VpnService.prepare(context) != null) {
            throw IllegalStateException("Approve the Android VPN request before enabling virtual networking.")
        }
        PrisonCore.get().startVpnService()
        context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(VPN_ENABLED, true)
            .apply()
    }

    override fun disableVpn(context: Context) {
        ensureInitialized()
        PrisonCore.get().stopVpnService()
        context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(VPN_ENABLED, false)
            .apply()
    }

    private fun ensureInitialized() {
        initializationFailure?.let {
            throw IllegalStateException("Virtual app engine initialization failed.", it)
        }
    }
}
