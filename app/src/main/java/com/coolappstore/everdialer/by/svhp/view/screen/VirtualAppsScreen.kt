package com.coolappstore.everdialer.by.svhp.view.screen

import android.app.Activity
import android.graphics.drawable.Drawable
import android.widget.ImageView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.coolappstore.everdialer.by.svhp.R
import com.coolappstore.everdialer.by.svhp.virtual.CloneCandidate
import com.coolappstore.everdialer.by.svhp.virtual.VirtualAppEntry
import com.coolappstore.everdialer.by.svhp.virtual.VirtualAppsEngine
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Destination<RootGraph>(style = com.coolappstore.everdialer.by.svhp.view.theme.SettingsTransitionStyle::class)
@Composable
fun VirtualAppsScreen(navigator: DestinationsNavigator) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var userId by remember { mutableIntStateOf(0) }
    var cloneCandidates by remember { mutableStateOf(emptyList<CloneCandidate>()) }
    var virtualApps by remember { mutableStateOf(emptyList<VirtualAppEntry>()) }
    var isLoading by remember { mutableStateOf(true) }
    var isBusy by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var showAppPicker by remember { mutableStateOf(false) }
    var vpnEnabled by remember { mutableStateOf(VirtualAppsEngine.isVpnEnabled(context)) }

    suspend fun refreshApps() {
        if (!VirtualAppsEngine.supported) {
            isLoading = false
            return
        }
        isLoading = true
        errorMessage = null
        try {
            val space = withContext(Dispatchers.IO) {
                val id = VirtualAppsEngine.ensureDefaultUser()
                id to Pair(
                    VirtualAppsEngine.installedApps(id),
                    VirtualAppsEngine.cloneCandidates(context)
                )
            }
            userId = space.first
            virtualApps = space.second.first
            cloneCandidates = space.second.second
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            errorMessage = error.message ?: "The virtual app space could not be loaded."
        } finally {
            isLoading = false
        }
    }

    val vpnConsentLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            try {
                VirtualAppsEngine.enableVpn(context)
                vpnEnabled = true
                errorMessage = null
            } catch (error: Exception) {
                errorMessage = error.message ?: "Virtual app networking could not be enabled."
            }
        } else {
            vpnEnabled = false
            errorMessage = "Android VPN permission was not approved."
        }
    }

    LaunchedEffect(VirtualAppsEngine.supported) {
        refreshApps()
    }

    fun requestVpn(enabled: Boolean) {
        errorMessage = null
        if (!enabled) {
            try {
                VirtualAppsEngine.disableVpn(context)
                vpnEnabled = false
            } catch (error: Exception) {
                errorMessage = error.message ?: "Virtual app networking could not be stopped."
            }
            return
        }

        val consentIntent = VirtualAppsEngine.vpnConsentIntent(context)
        if (consentIntent == null) {
            try {
                VirtualAppsEngine.enableVpn(context)
                vpnEnabled = true
            } catch (error: Exception) {
                errorMessage = error.message ?: "Virtual app networking could not be enabled."
            }
        } else {
            vpnConsentLauncher.launch(consentIntent)
        }
    }

    fun cloneApp(candidate: CloneCandidate) {
        scope.launch {
            isBusy = true
            errorMessage = null
            statusMessage = null
            try {
                withContext(Dispatchers.IO) {
                    VirtualAppsEngine.installApp(candidate.sourcePath, userId)
                }
                statusMessage = "${candidate.name} added to virtual apps."
                showAppPicker = false
                refreshApps()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                errorMessage = error.message ?: "The app could not be cloned."
            } finally {
                isBusy = false
            }
        }
    }

    fun launchApp(app: VirtualAppEntry) {
        scope.launch {
            isBusy = true
            errorMessage = null
            try {
                withContext(Dispatchers.IO) {
                    VirtualAppsEngine.launchApp(app.packageName, app.userId)
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                errorMessage = error.message ?: "The virtual app could not be opened."
            } finally {
                isBusy = false
            }
        }
    }

    val availableCandidates = remember(cloneCandidates, virtualApps) {
        val installedPackages = virtualApps.mapTo(mutableSetOf()) { it.packageName }
        cloneCandidates.filterNot { it.packageName in installedPackages }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(R.string.virtual_apps_title),
                        fontWeight = FontWeight.SemiBold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { navigator.navigateUp() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showAppPicker = true },
                        enabled = VirtualAppsEngine.supported && !isBusy
                    ) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = stringResource(R.string.virtual_apps_add)
                        )
                    }
                }
            )
        }
    ) { padding ->
        if (!VirtualAppsEngine.supported) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                    )
                ) {
                    Text(
                        stringResource(R.string.virtual_apps_unavailable),
                        modifier = Modifier.padding(24.dp),
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    start = 16.dp,
                    top = 12.dp,
                    end = 16.dp,
                    bottom = 28.dp
                )
            ) {
                item {
                    Card(
                        shape = RoundedCornerShape(28.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                            ) {
                                Icon(
                                    Icons.Default.Layers,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .padding(12.dp)
                                        .size(32.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    stringResource(R.string.virtual_apps_title),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    stringResource(R.string.virtual_apps_subtitle),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            IconButton(
                                onClick = { showAppPicker = true },
                                enabled = !isBusy
                            ) {
                                Icon(
                                    Icons.Default.Add,
                                    contentDescription = stringResource(R.string.virtual_apps_add)
                                )
                            }
                        }
                    }
                }

                item {
                    Card {
                        ListItem(
                            headlineContent = {
                                Text(stringResource(R.string.virtual_apps_network_title))
                            },
                            supportingContent = {
                                Text(stringResource(R.string.virtual_apps_network_detail))
                            },
                            leadingContent = {
                                Icon(Icons.Default.Apps, contentDescription = null)
                            },
                            trailingContent = {
                                Switch(
                                    checked = vpnEnabled,
                                    onCheckedChange = ::requestVpn
                                )
                            }
                        )
                    }
                }

                errorMessage?.let { message ->
                    item {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer
                            )
                        ) {
                            Text(
                                message,
                                modifier = Modifier.padding(16.dp),
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }

                statusMessage?.let { message ->
                    item {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer
                            )
                        ) {
                            Text(
                                message,
                                modifier = Modifier.padding(16.dp),
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                }

                when {
                    isLoading -> item {
                        Text(
                            stringResource(R.string.virtual_apps_loading),
                            modifier = Modifier.padding(vertical = 20.dp),
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                    virtualApps.isEmpty() -> item {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Default.Apps,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(36.dp)
                                )
                                Text(
                                    stringResource(R.string.virtual_apps_empty),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    stringResource(R.string.virtual_apps_empty_detail),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Button(
                                    onClick = { showAppPicker = true },
                                    enabled = availableCandidates.isNotEmpty() && !isBusy
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null)
                                    Text(
                                        stringResource(R.string.virtual_apps_add),
                                        modifier = Modifier.padding(start = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                    else -> {
                        item {
                            Text(
                                "Your virtual apps",
                                modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        items(virtualApps, key = { "${it.userId}:${it.packageName}" }) { app ->
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                )
                            ) {
                                ListItem(
                                    headlineContent = { Text(app.name) },
                                    supportingContent = { Text(app.packageName) },
                                    leadingContent = { AppIcon(app.icon) },
                                    trailingContent = {
                                        Button(
                                            onClick = { launchApp(app) },
                                            enabled = !isBusy
                                        ) {
                                            Text(stringResource(R.string.virtual_apps_launch))
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAppPicker && VirtualAppsEngine.supported) {
        ModalBottomSheet(onDismissRequest = { showAppPicker = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp)
            ) {
                Text(
                    stringResource(R.string.virtual_apps_picker_title),
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )
                if (availableCandidates.isEmpty()) {
                    Text(
                        stringResource(R.string.virtual_apps_no_candidates),
                        modifier = Modifier.padding(20.dp),
                        style = MaterialTheme.typography.bodyLarge
                    )
                } else {
                    LazyColumn {
                        items(availableCandidates, key = { it.packageName }) { candidate ->
                            ListItem(
                                headlineContent = { Text(candidate.name) },
                                supportingContent = { Text(candidate.packageName) },
                                leadingContent = { AppIcon(candidate.icon) },
                                trailingContent = {
                                    Button(
                                        onClick = { cloneApp(candidate) },
                                        enabled = !isBusy
                                    ) {
                                        Text(stringResource(R.string.virtual_apps_clone))
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppIcon(drawable: Drawable?) {
    if (drawable == null) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.secondaryContainer
        ) {
            Icon(
                Icons.Default.Apps,
                contentDescription = null,
                modifier = Modifier.padding(8.dp).size(28.dp)
            )
        }
        return
    }
    AndroidView(
        factory = { context ->
            ImageView(context).apply {
                scaleType = ImageView.ScaleType.FIT_CENTER
                setImageDrawable(drawable)
            }
        },
        update = { it.setImageDrawable(drawable) },
        modifier = Modifier.size(44.dp)
    )
}
