package com.coolappstore.everdialer.by.svhp.virtual

import android.app.Application
import android.content.Context
import android.content.Intent

object VirtualAppsEngine : VirtualAppsEngineContract {
    override val supported = false

    override fun attach(application: Application) = Unit
    override fun initialize(application: Application) = Unit
    override fun ensureDefaultUser(): Int = unsupported()
    override fun cloneCandidates(context: Context): List<CloneCandidate> = emptyList()
    override fun installedApps(userId: Int): List<VirtualAppEntry> = emptyList()
    override fun installApp(sourcePath: String, userId: Int) {
        unsupported<Unit>()
    }

    override fun launchApp(packageName: String, userId: Int) {
        unsupported<Unit>()
    }
    override fun vpnConsentIntent(context: Context): Intent? = null
    override fun isVpnEnabled(context: Context): Boolean = false
    override fun enableVpn(context: Context) {
        unsupported<Unit>()
    }

    override fun disableVpn(context: Context) {
        unsupported<Unit>()
    }

    private fun <T> unsupported(): T =
        throw UnsupportedOperationException("Virtual apps are unavailable in the Play Store build.")
}
