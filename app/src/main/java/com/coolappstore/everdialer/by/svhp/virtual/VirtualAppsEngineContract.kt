package com.coolappstore.everdialer.by.svhp.virtual

import android.app.Application
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Drawable

data class CloneCandidate(
    val name: String,
    val packageName: String,
    val sourcePath: String,
    val icon: Drawable?
)

data class VirtualAppEntry(
    val name: String,
    val packageName: String,
    val userId: Int,
    val icon: Drawable?
)

interface VirtualAppsEngineContract {
    val supported: Boolean

    fun attach(application: Application)
    fun initialize(application: Application)
    fun ensureDefaultUser(): Int
    fun cloneCandidates(context: Context): List<CloneCandidate>
    fun installedApps(userId: Int): List<VirtualAppEntry>
    fun installApp(sourcePath: String, userId: Int)
    fun launchApp(packageName: String, userId: Int)
    fun vpnConsentIntent(context: Context): Intent?
    fun isVpnEnabled(context: Context): Boolean
    fun enableVpn(context: Context)
    fun disableVpn(context: Context)
}
