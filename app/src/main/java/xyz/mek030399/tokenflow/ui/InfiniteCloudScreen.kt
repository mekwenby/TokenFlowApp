package xyz.mek030399.tokenflow.ui

import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.InsertDriveFile
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SelectAll
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.io.IOException
import java.net.URI
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import xyz.mek030399.tokenflow.R
import xyz.mek030399.tokenflow.data.CloudArtifactDelivery
import xyz.mek030399.tokenflow.data.CloudArtifactDeliveryStatus
import xyz.mek030399.tokenflow.data.CloudMcpServer
import xyz.mek030399.tokenflow.data.CloudMcpTransport
import xyz.mek030399.tokenflow.data.CloudServerDraft
import xyz.mek030399.tokenflow.data.CloudServerProfile
import xyz.mek030399.tokenflow.data.CloudTask
import xyz.mek030399.tokenflow.data.CloudTaskStatus

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun InfiniteCloudScreen(state: AppUiState, viewModel: AppViewModel, showBack: Boolean) {
    var editingServer by remember { mutableStateOf<CloudServerProfile?>(null) }
    var editingMcp by remember { mutableStateOf<CloudMcpServer?>(null) }
    var deleteServer by remember { mutableStateOf<CloudServerProfile?>(null) }
    var expandedServerId by remember { mutableStateOf<String?>(null) }
    var taskSelectionMode by remember { mutableStateOf(false) }
    var selectedTaskIds by remember { mutableStateOf(emptySet<String>()) }
    var confirmDeleteTasks by remember { mutableStateOf(false) }
    val visibleDeletableTaskIds = state.cloudTasks
        .filter { state.cloud.taskServerFilterId == null || it.cloudServerId == state.cloud.taskServerFilterId }
        .filter(CloudTask::canDeleteLocally)
        .map(CloudTask::id)
        .toSet()
    LaunchedEffect(visibleDeletableTaskIds, state.cloud.section) {
        selectedTaskIds = selectedTaskIds.intersect(visibleDeletableTaskIds)
        if (state.cloud.section != CloudSection.TASKS) taskSelectionMode = false
    }
    BackHandler(enabled = taskSelectionMode) {
        taskSelectionMode = false
        selectedTaskIds = emptySet()
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (taskSelectionMode && state.cloud.section == CloudSection.TASKS) {
                            stringResource(R.string.selected_items, selectedTaskIds.size)
                        } else stringResource(R.string.infinite_cloud),
                        maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold,
                    )
                },
                navigationIcon = {
                    if (taskSelectionMode && state.cloud.section == CloudSection.TASKS) {
                        IconButton(onClick = { taskSelectionMode = false; selectedTaskIds = emptySet() }) {
                            Icon(Icons.Outlined.Close, stringResource(R.string.clear_selection))
                        }
                    } else if (showBack) IconButton(onClick = { viewModel.openScreen(AppScreen.CHAT) }) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(R.string.back))
                    }
                },
                actions = {
                    when (state.cloud.section) {
                        CloudSection.SERVERS -> IconButton(onClick = { editingServer = CloudServerProfile() }) { Icon(Icons.Outlined.Add, stringResource(R.string.cloud_add_server)) }
                        CloudSection.MCP -> IconButton(
                            enabled = state.cloud.selectedServerId != null,
                            onClick = {
                                state.cloud.selectedServerId?.let { editingMcp = CloudMcpServer(cloudServerId = it) }
                            },
                        ) { Icon(Icons.Outlined.Add, stringResource(R.string.cloud_add_mcp)) }
                        CloudSection.FILES -> IconButton(onClick = { viewModel.loadCloudFiles() }, enabled = state.cloud.selectedServerId != null && !state.cloud.busy) { Icon(Icons.Outlined.Refresh, stringResource(R.string.cloud_refresh)) }
                        CloudSection.TASKS -> if (taskSelectionMode) {
                            IconButton(onClick = {
                                selectedTaskIds = if (visibleDeletableTaskIds.isNotEmpty() && visibleDeletableTaskIds.all { it in selectedTaskIds }) {
                                    selectedTaskIds - visibleDeletableTaskIds
                                } else selectedTaskIds + visibleDeletableTaskIds
                            }) {
                                Icon(Icons.Outlined.SelectAll, stringResource(R.string.select_all))
                            }
                            IconButton(onClick = { confirmDeleteTasks = true }, enabled = selectedTaskIds.isNotEmpty()) {
                                Icon(Icons.Outlined.DeleteOutline, stringResource(R.string.delete))
                            }
                        } else if (visibleDeletableTaskIds.isNotEmpty()) {
                            IconButton(onClick = { taskSelectionMode = true }) {
                                Icon(Icons.Outlined.Checklist, stringResource(R.string.cloud_select_tasks))
                            }
                        }
                    }
                },
            )
        },
    ) { padding ->
        Box(
            Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).imePadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(Modifier.widthIn(max = 820.dp).fillMaxSize()) {
                TokenFlowSegmentedControl(
                    CloudSection.entries.map { it.displayName() },
                    selectedIndex = state.cloud.section.ordinal,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                ) { index ->
                    val section = CloudSection.entries[index]
                    if (section != CloudSection.TASKS) {
                        taskSelectionMode = false
                        selectedTaskIds = emptySet()
                    }
                    viewModel.selectCloudSection(section)
                }
                if (state.cloud.busy || state.cloud.testingMcpServerId != null) {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                }
                when (state.cloud.section) {
                    CloudSection.SERVERS -> ServerList(
                        state = state,
                        viewModel = viewModel,
                        expandedServerId = expandedServerId,
                        onExpandedChange = { expandedServerId = if (expandedServerId == it) null else it },
                        edit = { editingServer = it },
                        delete = { deleteServer = it },
                    )
                    CloudSection.TASKS -> TaskList(
                        state = state,
                        viewModel = viewModel,
                        selectionMode = taskSelectionMode,
                        selectedTaskIds = selectedTaskIds,
                        onToggleSelection = { id ->
                            selectedTaskIds = if (id in selectedTaskIds) selectedTaskIds - id else selectedTaskIds + id
                        },
                        onStartSelection = { id ->
                            taskSelectionMode = true
                            selectedTaskIds += id
                        },
                    )
                    CloudSection.FILES -> FileBrowser(state, viewModel)
                    CloudSection.MCP -> McpList(state, viewModel, { editingMcp = it })
                }
            }
        }
    }

    editingServer?.let { profile ->
        ServerEditor(profile, onDismiss = { editingServer = null }) { draft ->
            viewModel.saveCloudServer(draft)
            editingServer = null
        }
    }
    editingMcp?.let { mcp ->
        McpEditor(mcp, onDismiss = { editingMcp = null }) { value, env, headers ->
            viewModel.saveCloudMcpServer(value, env, headers)
            editingMcp = null
        }
    }
    deleteServer?.let { server ->
        AlertDialog(
            onDismissRequest = { deleteServer = null },
            title = { Text(stringResource(R.string.cloud_delete_server_title, server.name)) },
            text = { Text(stringResource(R.string.cloud_delete_server_message)) },
            confirmButton = { Button(onClick = { viewModel.deleteCloudServer(server.id); deleteServer = null }) { Text(stringResource(R.string.delete)) } },
            dismissButton = { TextButton(onClick = { deleteServer = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
    if (confirmDeleteTasks) {
        AlertDialog(
            onDismissRequest = { confirmDeleteTasks = false },
            title = { Text(stringResource(R.string.cloud_delete_tasks_title)) },
            text = {
                Text(pluralStringResource(
                    R.plurals.cloud_delete_tasks_detail,
                    selectedTaskIds.size,
                    selectedTaskIds.size,
                ))
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.deleteCloudTasks(selectedTaskIds)
                    selectedTaskIds = emptySet()
                    taskSelectionMode = false
                    confirmDeleteTasks = false
                }) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = { TextButton(onClick = { confirmDeleteTasks = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
    state.cloud.pendingProbe?.let { probe ->
        AlertDialog(
            onDismissRequest = viewModel::dismissCloudHostTrust,
            icon = { Icon(Icons.Outlined.Key, null) },
            title = { Text(stringResource(R.string.cloud_trust_host_title)) },
            text = { Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.cloud_trust_host_message))
                Text(probe.fingerprint, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.SemiBold)
                Text(probe.hostKeyAlgorithm)
            } },
            confirmButton = {
                Button(onClick = viewModel::trustPendingCloudHost, enabled = state.cloud.probingServerId == null) {
                    Text(stringResource(R.string.cloud_trust))
                }
            },
            dismissButton = { TextButton(onClick = viewModel::dismissCloudHostTrust) { Text(stringResource(R.string.cancel)) } },
        )
    }
    state.cloud.pendingHostKeyReplacement?.let { replacement ->
        AlertDialog(
            onDismissRequest = viewModel::dismissCloudHostKeyReplacement,
            icon = { Icon(Icons.Outlined.Key, null) },
            title = { Text(stringResource(R.string.cloud_replace_host_key_title)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.cloud_replace_host_key_message))
                    Text(stringResource(R.string.cloud_old_fingerprint), style = MaterialTheme.typography.labelMedium)
                    SelectionContainer {
                        Text(replacement.oldFingerprint, fontFamily = FontFamily.Monospace)
                    }
                    Text(stringResource(R.string.cloud_new_fingerprint), style = MaterialTheme.typography.labelMedium)
                    SelectionContainer {
                        Text(replacement.probe.fingerprint, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.SemiBold)
                    }
                    Text(replacement.probe.hostKeyAlgorithm)
                }
            },
            confirmButton = {
                Button(onClick = viewModel::replacePendingCloudHostKey, enabled = state.cloud.probingServerId == null) {
                    Text(stringResource(R.string.cloud_replace_host_key))
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissCloudHostKeyReplacement) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
    state.cloud.taskLogId?.let {
        AlertDialog(
            onDismissRequest = viewModel::closeCloudTaskLog,
            title = { Text(stringResource(R.string.cloud_task_output)) },
            text = { Text(state.cloud.taskLog.ifBlank { stringResource(R.string.cloud_no_output) }, fontFamily = FontFamily.Monospace, modifier = Modifier.verticalScroll(rememberScrollState())) },
            confirmButton = { TextButton(onClick = viewModel::closeCloudTaskLog) { Text(stringResource(R.string.close)) } },
        )
    }
    state.cloud.mcpTestName?.let { name ->
        AlertDialog(
            onDismissRequest = viewModel::closeCloudMcpTest,
            title = { Text(stringResource(R.string.cloud_mcp_tools_title, name)) },
            text = {
                SelectionContainer(Modifier.verticalScroll(rememberScrollState())) {
                    Text(state.cloud.mcpTestTools.joinToString("\n").ifBlank { stringResource(R.string.cloud_mcp_no_tools) })
                }
            },
            confirmButton = { TextButton(onClick = viewModel::closeCloudMcpTest) { Text(stringResource(R.string.close)) } },
        )
    }
}

@Composable
internal fun CloudServerField(
    servers: List<CloudServerProfile>,
    serverId: String?,
    includeAll: Boolean = false,
    onSelect: (String?) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    val title = stringResource(R.string.workspace_server)
    val all = stringResource(R.string.cloud_all_servers)
    val selected = servers.firstOrNull { it.id == serverId }
    val value = selected?.name ?: if (includeAll) all else stringResource(R.string.workspace_choose_server)
    TokenFlowSelectField(title, value, enabled = servers.isNotEmpty()) { open = true }
    if (open) {
        val options = buildList {
            if (includeAll) add(PickerOption("", all))
            servers.forEach { server ->
                add(PickerOption(server.id, server.name, "${server.username}@${server.host}:${server.port}"))
            }
        }
        TokenFlowPicker(title, options, selected?.id ?: "".takeIf { includeAll }, onDismiss = { open = false }) {
            open = false
            onSelect(it.takeIf(String::isNotEmpty))
        }
    }
}

@Composable
private fun ServerSelector(state: AppUiState, viewModel: AppViewModel) {
    if (state.cloudServers.isEmpty()) return
    if (state.cloud.section == CloudSection.TASKS) {
        CloudServerField(state.cloudServers, state.cloud.taskServerFilterId, includeAll = true, onSelect = viewModel::selectCloudTaskServerFilter)
    } else {
        CloudServerField(state.cloudServers, state.cloud.selectedServerId) { id -> id?.let(viewModel::selectCloudServer) }
    }
}

@Composable
private fun ServerList(
    state: AppUiState,
    viewModel: AppViewModel,
    expandedServerId: String?,
    onExpandedChange: (String) -> Unit,
    edit: (CloudServerProfile) -> Unit,
    delete: (CloudServerProfile) -> Unit,
) {
    if (state.cloudServers.isEmpty()) {
        EmptyWorkspace(Icons.Outlined.Cloud, stringResource(R.string.cloud_empty_servers), Modifier.fillMaxSize().verticalScroll(rememberScrollState()))
        return
    }
    LazyColumn(
        Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp, 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(state.cloudServers, key = { it.id }) { server ->
            ServerCard(
                server = server,
                diagnostic = state.cloud.serverDiagnostics[server.id],
                expanded = expandedServerId == server.id,
                probing = state.cloud.probingServerId == server.id,
                probeEnabled = state.cloud.probingServerId == null && server.id !in state.cloud.mutatingServerIds,
                actionsEnabled = state.cloud.probingServerId == null && server.id !in state.cloud.mutatingServerIds,
                toggle = { onExpandedChange(server.id) },
                probe = { viewModel.probeCloudServer(server.id) },
                replaceHostKey = { viewModel.probeCloudHostReplacement(server.id) },
                edit = { edit(server) },
                delete = { delete(server) },
            )
        }
    }
}

@Composable
private fun ServerCard(
    server: CloudServerProfile,
    diagnostic: CloudServerDiagnostic?,
    expanded: Boolean,
    probing: Boolean,
    probeEnabled: Boolean,
    actionsEnabled: Boolean,
    toggle: () -> Unit,
    probe: () -> Unit,
    replaceHostKey: () -> Unit,
    edit: () -> Unit,
    delete: () -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    val status = when {
        !server.keyConfigured -> R.string.cloud_server_needs_key
        server.hostKeyFingerprint == null -> R.string.cloud_server_needs_verification
        else -> R.string.cloud_server_ready
    }
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = MaterialTheme.shapes.large) {
        Column(Modifier.fillMaxWidth().animateContentSize(tween(220))) {
            Row(
                Modifier.fillMaxWidth().clickable(onClick = toggle).padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(Icons.Outlined.Cloud, null, tint = MaterialTheme.colorScheme.primary)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(server.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${server.username}@${server.host}:${server.port}", style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(stringResource(status), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
                Icon(
                    if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    stringResource(R.string.cloud_server_details), modifier = Modifier.padding(12.dp),
                )
            }
            if (expanded) {
                HorizontalDivider()
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ServerDetail(stringResource(R.string.cloud_start_directory), server.startDirectory)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        Box(Modifier.weight(1f)) { ServerDetail(stringResource(R.string.cloud_concurrency), server.maxConcurrentTasks.toString()) }
                        Box(Modifier.weight(1f)) { ServerDetail(stringResource(R.string.cloud_timeout_minutes), server.defaultTimeoutMinutes.toString()) }
                    }
                    Text(stringResource(R.string.cloud_host_fingerprint), style = MaterialTheme.typography.labelMedium)
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        SelectionContainer(Modifier.weight(1f)) {
                            Text(
                                server.hostKeyFingerprint ?: stringResource(R.string.cloud_host_untrusted),
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                            )
                        }
                        server.hostKeyFingerprint?.let { fingerprint ->
                            IconButton(onClick = { clipboard.setText(AnnotatedString(fingerprint)) }) {
                                Icon(Icons.Outlined.ContentCopy, stringResource(R.string.cloud_copy_fingerprint))
                            }
                        }
                    }
                    when {
                        probing -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                            Text(stringResource(R.string.cloud_testing_connection), style = MaterialTheme.typography.bodySmall)
                        }
                        diagnostic?.probe != null -> {
                            Text(stringResource(R.string.cloud_connection_succeeded), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                            Text(
                                stringResource(
                                    R.string.cloud_runtime_diagnostic,
                                    diagnostic.probe.helperVersion?.toString() ?: "-",
                                    diagnostic.probe.pythonVersion ?: "-",
                                    stringResource(if (diagnostic.probe.nodeAvailable == true) R.string.cloud_node_available else R.string.cloud_node_unavailable),
                                ),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        diagnostic?.error != null -> Text(diagnostic.error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(onClick = probe, enabled = probeEnabled, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Outlined.Refresh, null, Modifier.size(18.dp))
                            Text(stringResource(R.string.cloud_test_connection), Modifier.padding(start = 8.dp))
                        }
                        IconButton(onClick = edit, enabled = actionsEnabled) {
                            Icon(Icons.Outlined.Edit, stringResource(R.string.edit))
                        }
                        IconButton(onClick = delete, enabled = actionsEnabled) {
                            Icon(Icons.Outlined.DeleteOutline, stringResource(R.string.delete))
                        }
                    }
                    if (server.hostKeyFingerprint != null) {
                        TextButton(onClick = replaceHostKey, enabled = probeEnabled, modifier = Modifier.align(Alignment.End)) {
                            Icon(Icons.Outlined.Key, null, Modifier.size(18.dp))
                            Text(stringResource(R.string.cloud_replace_host_key), Modifier.padding(start = 8.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ServerDetail(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium)
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun ServerEditor(profile: CloudServerProfile, onDismiss: () -> Unit, save: (CloudServerDraft) -> Unit) {
    var value by remember(profile.id) { mutableStateOf(profile) }
    var key by remember(profile.id) { mutableStateOf("") }
    var passphrase by remember(profile.id) { mutableStateOf("") }
    var port by remember(profile.id) { mutableStateOf(profile.port.toString()) }
    var concurrency by remember(profile.id) { mutableStateOf(profile.maxConcurrentTasks.toString()) }
    var timeout by remember(profile.id) { mutableStateOf(profile.defaultTimeoutMinutes.toString()) }
    val valid = value.name.isNotBlank() && value.host.isNotBlank() && value.host.none(Char::isWhitespace) &&
        value.username.isNotBlank() && value.username.none(Char::isWhitespace) && (profile.keyConfigured || key.isNotBlank()) &&
        port.toIntOrNull() in PORT_RANGE && concurrency.toIntOrNull() in CONCURRENCY_RANGE && timeout.toIntOrNull() in TIMEOUT_RANGE
    val next = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Next)
    TokenFlowEditor(
        title = stringResource(if (profile.name.isBlank()) R.string.cloud_new_server else R.string.cloud_edit_server),
        onDismiss = onDismiss, secure = true,
        actions = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
            Button(enabled = valid, onClick = {
                save(CloudServerDraft(value.copy(
                    port = port.toInt(), maxConcurrentTasks = concurrency.toInt(), defaultTimeoutMinutes = timeout.toInt(),
                ), key, passphrase))
                key = ""
                passphrase = ""
            }) { Text(stringResource(R.string.save)) }
        },
    ) {
        TokenFlowTextField(value.name, { value = value.copy(name = it) }, label = { Text(stringResource(R.string.cloud_name)) },
            singleLine = true, keyboardOptions = next, modifier = Modifier.fillMaxWidth())
        TokenFlowTextField(value.host, { value = value.copy(host = it) }, label = { Text(stringResource(R.string.cloud_host)) },
            isError = value.host.any(Char::isWhitespace), singleLine = true, keyboardOptions = next.copy(keyboardType = KeyboardType.Uri),
            modifier = Modifier.fillMaxWidth())
        TokenFlowTextField(value.username, { value = value.copy(username = it) }, label = { Text(stringResource(R.string.cloud_username)) },
            isError = value.username.any(Char::isWhitespace), singleLine = true, keyboardOptions = next, modifier = Modifier.fillMaxWidth())
        CloudNumberField(port, stringResource(R.string.cloud_port), PORT_RANGE, "cloud_port") { port = it }
        TokenFlowTextField(value.startDirectory, { value = value.copy(startDirectory = it) },
            label = { Text(stringResource(R.string.cloud_start_directory)) }, singleLine = true, keyboardOptions = next,
            modifier = Modifier.fillMaxWidth())
        TokenFlowSection(stringResource(R.string.cloud_tasks_tab)) {
            CloudNumberField(concurrency, stringResource(R.string.cloud_concurrency), CONCURRENCY_RANGE, "cloud_concurrency") { concurrency = it }
            CloudNumberField(timeout, stringResource(R.string.cloud_timeout_minutes), TIMEOUT_RANGE, "cloud_timeout") { timeout = it }
        }
        TokenFlowSecretField(
            key, { key = it }, stringResource(if (profile.keyConfigured) R.string.cloud_replace_private_key else R.string.cloud_private_key),
            modifier = Modifier.fillMaxWidth().testTag("cloud_private_key"), minLines = 4,
            supportingText = stringResource(R.string.cloud_key_policy),
        )
        TokenFlowSecretField(passphrase, { passphrase = it }, stringResource(R.string.cloud_private_key_passphrase),
            modifier = Modifier.fillMaxWidth().testTag("cloud_passphrase"))
    }
}

private val PORT_RANGE = 1..65535
private val CONCURRENCY_RANGE = 1..4
private val TIMEOUT_RANGE = 1..1440

@Composable
private fun CloudNumberField(value: String, label: String, range: IntRange, tag: String, onChange: (String) -> Unit) {
    TokenFlowTextField(
        value, { if (it.all(Char::isDigit)) onChange(it) },
        label = { Text(label) }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
        supportingText = { Text(stringResource(R.string.workspace_number_range, range.first, range.last)) },
        isError = value.toIntOrNull() !in range,
        modifier = Modifier.fillMaxWidth().testTag(tag),
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TaskList(
    state: AppUiState,
    viewModel: AppViewModel,
    selectionMode: Boolean,
    selectedTaskIds: Set<String>,
    onToggleSelection: (String) -> Unit,
    onStartSelection: (String) -> Unit,
) {
    val tasks = state.cloudTasks.filter { state.cloud.taskServerFilterId == null || it.cloudServerId == state.cloud.taskServerFilterId }
    val knownTaskIds = state.cloudTasks.mapTo(mutableSetOf(), CloudTask::id)
    val failures = state.cloudArtifactDeliveries.filter { it.status == CloudArtifactDeliveryStatus.FAILED }
    val unboundFailedDeliveries = failures.filter { delivery ->
        (delivery.taskId == null || delivery.taskId !in knownTaskIds) &&
            (state.cloud.taskServerFilterId == null || delivery.cloudServerId == state.cloud.taskServerFilterId)
    }
    val failuresByTask = failures.groupBy { it.taskId }
    LazyColumn(
        Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp, 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item { ServerSelector(state, viewModel) }
        if (tasks.isEmpty()) item { EmptyWorkspace(Icons.Outlined.Terminal, stringResource(R.string.cloud_no_tasks)) }
        if (unboundFailedDeliveries.isNotEmpty()) {
            item { Text(stringResource(R.string.cloud_other_failed_artifacts), style = MaterialTheme.typography.titleSmall) }
            items(unboundFailedDeliveries, key = { "delivery-${it.id}" }) { delivery ->
                ArtifactDeliveryFailureRow(delivery, state, viewModel)
            }
        }
        items(tasks, key = { it.id }) { task ->
            val deletable = task.canDeleteLocally()
            val selected = task.id in selectedTaskIds
            val row = Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).testTag("cloud_task_${task.id}")
            ListItem(
                modifier = if (selectionMode) {
                    row.toggleable(selected, enabled = deletable, role = Role.Checkbox) { onToggleSelection(task.id) }
                } else {
                    row.combinedClickable(
                        onClick = { viewModel.loadCloudTaskLog(task.id) },
                        onLongClick = if (deletable) ({ onStartSelection(task.id) }) else null,
                    )
                },
                headlineContent = {
                    Text(task.summary.ifBlank { task.kind }, maxLines = 2, overflow = TextOverflow.Ellipsis)
                },
                supportingContent = {
                    Text(
                        "${task.serverName} · ${task.status.displayName()}${task.exitCode?.let { " · ${stringResource(R.string.cloud_task_exit, it)}" }.orEmpty()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (task.status == CloudTaskStatus.FAILED) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                leadingContent = {
                    if (selectionMode) Checkbox(checked = selected, onCheckedChange = null, enabled = deletable)
                    else Icon(Icons.Outlined.Terminal, stringResource(R.string.cloud_task_output), tint = MaterialTheme.colorScheme.primary)
                },
                trailingContent = {
                    if (!selectionMode) Row {
                        IconButton(onClick = { viewModel.refreshCloudTask(task.id) }) { Icon(Icons.Outlined.Refresh, stringResource(R.string.cloud_refresh)) }
                        if (!deletable) {
                            IconButton(onClick = { viewModel.cancelCloudTask(task.id) }) { Icon(Icons.Outlined.Cancel, stringResource(R.string.cancel)) }
                        }
                    }
                },
                colors = ListItemDefaults.colors(
                    containerColor = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                ),
            )
            failuresByTask[task.id].orEmpty().forEach { delivery ->
                ArtifactDeliveryFailureRow(
                    delivery,
                    state,
                    viewModel,
                    Modifier.padding(start = 12.dp, end = 4.dp, bottom = 6.dp),
                )
            }
        }
    }
}

@Composable
private fun ArtifactDeliveryFailureRow(
    delivery: CloudArtifactDelivery,
    state: AppUiState,
    viewModel: AppViewModel,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(delivery.displayName, style = MaterialTheme.typography.labelMedium)
            Text(
                delivery.error,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        TextButton(
            onClick = { viewModel.retryCloudArtifactDelivery(delivery.id) },
            enabled = delivery.id !in state.cloud.retryingArtifactDeliveryIds,
        ) {
            if (delivery.id in state.cloud.retryingArtifactDeliveryIds) {
                CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
            } else {
                Icon(Icons.Outlined.Refresh, null, Modifier.size(16.dp))
            }
            Text(stringResource(R.string.retry), Modifier.padding(start = 6.dp))
        }
    }
}

private fun CloudTask.canDeleteLocally(): Boolean =
    status != CloudTaskStatus.UNKNOWN && status != CloudTaskStatus.QUEUED && status != CloudTaskStatus.RUNNING

@Composable
private fun FileBrowser(state: AppUiState, viewModel: AppViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pathInput by remember(state.cloud.selectedServerId, state.cloud.currentPath) { mutableStateOf(state.cloud.currentPath) }
    var newFolder by remember { mutableStateOf<String?>(null) }
    var deleteTarget by remember { mutableStateOf<CloudPathTarget?>(null) }
    var pendingDownloadTarget by remember { mutableStateOf<CloudPathTarget?>(null) }
    var pendingUploadTarget by remember { mutableStateOf<CloudDirectoryTarget?>(null) }
    LaunchedEffect(state.cloud.selectedServerId) {
        newFolder = null
        deleteTarget = null
        pendingDownloadTarget = null
        pendingUploadTarget = null
    }
    val upload = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val target = pendingUploadTarget
        pendingUploadTarget = null
        if (uri == null || target == null) return@rememberLauncherForActivityResult
        scope.launch {
            var pendingInput: java.io.InputStream? = null
            try {
                val pair = withContext(Dispatchers.IO) {
                    val name = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
                        if (it.moveToFirst()) it.getString(0) else null
                    } ?: "upload"
                    val input = context.contentResolver.openInputStream(uri)
                        ?: throw IOException("Unable to open the selected file")
                    name to input
                }
                pendingInput = pair.second
                viewModel.uploadCloudFile(
                    fileName = pair.first,
                    input = pair.second,
                    expectedServerId = target.serverId,
                    expectedDirectory = target.directory,
                )
                pendingInput = null
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                viewModel.reportCloudFileError(error)
            } finally {
                pendingInput?.let { input -> runCatching { input.close() } }
            }
        }
    }
    val download = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        val target = pendingDownloadTarget
        pendingDownloadTarget = null
        if (uri != null && target != null) {
            scope.launch {
                var pendingOutput: java.io.OutputStream? = null
                try {
                    pendingOutput = withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)
                            ?: throw IOException("Unable to open the selected destination")
                    }
                    viewModel.downloadCloudFile(
                        target.path,
                        requireNotNull(pendingOutput),
                        expectedServerId = target.serverId,
                    )
                    pendingOutput = null
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Throwable) {
                    viewModel.reportCloudFileError(error)
                } finally {
                    pendingOutput?.let { output -> runCatching { output.close() } }
                }
            }
        }
    }
    val focus = LocalFocusManager.current
    val canOpen = state.cloud.selectedServerId != null && !state.cloud.busy && pathInput.isNotBlank()
    val openPath = {
        if (canOpen) {
            focus.clearFocus()
            viewModel.loadCloudFiles(pathInput)
        }
    }
    LazyColumn(
        Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp, 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item { ServerSelector(state, viewModel) }
        if (state.cloud.selectedServerId == null) {
            item { EmptyWorkspace(Icons.Outlined.Cloud, stringResource(R.string.cloud_empty_servers)) }
            return@LazyColumn
        }
        item {
            TokenFlowTextField(
                pathInput, { pathInput = it }, modifier = Modifier.fillMaxWidth(), singleLine = true,
                label = { Text(stringResource(R.string.cloud_remote_path)) },
                keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { openPath() }),
                trailingIcon = {
                    IconButton(onClick = openPath, enabled = canOpen) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowForward, stringResource(R.string.cloud_open_path))
                    }
                },
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = {
                    val serverId = state.cloud.selectedServerId ?: return@IconButton
                    pendingUploadTarget = CloudDirectoryTarget(serverId, state.cloud.currentPath)
                    upload.launch(arrayOf("*/*"))
                }) { Icon(Icons.Outlined.Upload, stringResource(R.string.cloud_upload)) }
                IconButton(onClick = { newFolder = "" }) { Icon(Icons.Outlined.CreateNewFolder, stringResource(R.string.cloud_new_folder)) }
            }
        }
        items(state.cloud.files, key = { it.path }) { file ->
            ListItem(
                headlineContent = { Text(file.name, maxLines = 2, overflow = TextOverflow.Ellipsis) },
                supportingContent = { Text(if (file.directory) stringResource(R.string.cloud_directory) else stringResource(R.string.cloud_file_bytes, file.size)) },
                leadingContent = { Icon(if (file.directory) Icons.Outlined.Folder else Icons.Outlined.InsertDriveFile, null) },
                modifier = Modifier.clip(MaterialTheme.shapes.medium).clickable { if (file.directory) viewModel.loadCloudFiles(file.path) else viewModel.readCloudText(file.path) },
                trailingContent = { Row {
                    if (!file.directory) IconButton(onClick = {
                        val serverId = state.cloud.selectedServerId ?: return@IconButton
                        pendingDownloadTarget = CloudPathTarget(serverId, file.path)
                        download.launch(file.name)
                    }) { Icon(Icons.Outlined.Download, stringResource(R.string.cloud_download)) }
                    IconButton(onClick = {
                        state.cloud.selectedServerId?.let { deleteTarget = CloudPathTarget(it, file.path) }
                    }) { Icon(Icons.Outlined.DeleteOutline, stringResource(R.string.delete)) }
                } },
            )
        }
    }
    state.cloud.textPath?.let { textPath ->
        TokenFlowEditor(
            title = textPath.substringAfterLast('/'), onDismiss = viewModel::closeCloudText,
            actions = {
                TextButton(onClick = viewModel::closeCloudText) { Text(stringResource(R.string.close)) }
                Button(onClick = viewModel::saveCloudText, enabled = !state.cloud.savingText) {
                    if (state.cloud.savingText) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                    else Text(stringResource(R.string.save))
                }
            },
        ) {
            TokenFlowTextField(
                state.cloud.textContent, viewModel::updateCloudText, minLines = 12, maxLines = 32,
                textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                keyboardOptions = KeyboardOptions(autoCorrectEnabled = false),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
    newFolder?.let { value ->
        AlertDialog(
            onDismissRequest = { newFolder = null },
            title = { Text(stringResource(R.string.cloud_new_directory)) },
            text = { TokenFlowTextField(value, { newFolder = it }, label = { Text(stringResource(R.string.cloud_name)) }, singleLine = true) },
            confirmButton = { Button(enabled = value.isNotBlank(), onClick = {
                state.cloud.selectedServerId?.let { serverId ->
                    viewModel.cloudFileOperation(
                        "mkdir",
                        mapOf("path" to state.cloud.currentPath.trimEnd('/') + "/" + value.replace('/', '_')),
                        expectedServerId = serverId,
                    )
                }
                newFolder = null
            }) { Text(stringResource(R.string.create)) } },
            dismissButton = { TextButton(onClick = { newFolder = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text(stringResource(R.string.cloud_permanent_delete)) }, text = { Text(target.path) },
            confirmButton = { Button(onClick = {
                viewModel.cloudFileOperation("delete", mapOf("path" to target.path), expectedServerId = target.serverId)
                deleteTarget = null
            }) { Text(stringResource(R.string.delete)) } },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

private data class CloudPathTarget(val serverId: String, val path: String)
private data class CloudDirectoryTarget(val serverId: String, val directory: String)

@Composable
private fun McpList(state: AppUiState, viewModel: AppViewModel, edit: (CloudMcpServer) -> Unit) {
    val servers = state.cloudMcpServers.filter { it.cloudServerId == state.cloud.selectedServerId }
    LazyColumn(
        Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp, 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item { ServerSelector(state, viewModel) }
        if (state.cloud.selectedServerId == null) {
            item { EmptyWorkspace(Icons.Outlined.Cloud, stringResource(R.string.cloud_empty_servers)) }
            return@LazyColumn
        }
        item { Text(stringResource(R.string.cloud_mcp_notice), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        items(servers, key = { it.id }) { mcp ->
            val mutating = mcp.id in state.cloud.mutatingMcpServerIds
            Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                Column(Modifier.fillMaxWidth().padding(12.dp)) {
                    Text(mcp.name, style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (mcp.transport == CloudMcpTransport.STDIO) mcp.command else mcp.url,
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2, overflow = TextOverflow.Ellipsis,
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                        if (state.cloud.testingMcpServerId == mcp.id) {
                            CircularProgressIndicator(Modifier.size(24.dp).padding(3.dp), strokeWidth = 2.dp)
                        } else {
                            IconButton(onClick = { viewModel.testCloudMcpServer(mcp) }, enabled = !mutating) {
                                Icon(Icons.Outlined.Refresh, stringResource(R.string.cloud_mcp_test))
                            }
                        }
                        IconButton(onClick = { edit(mcp) }, enabled = !mutating && state.cloud.testingMcpServerId != mcp.id) {
                            Icon(Icons.Outlined.Edit, stringResource(R.string.edit))
                        }
                        IconButton(onClick = { viewModel.deleteCloudMcpServer(mcp.id) }, enabled = !mutating) {
                            Icon(Icons.Outlined.DeleteOutline, stringResource(R.string.delete))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun McpEditor(
    initial: CloudMcpServer,
    onDismiss: () -> Unit,
    save: (CloudMcpServer, Map<String, String>, Map<String, String>) -> Unit,
) {
    var value by remember(initial.id) { mutableStateOf(initial) }
    var arguments by remember(initial.id) { mutableStateOf(initial.arguments.joinToString("\n")) }
    var environment by remember(initial.id) { mutableStateOf("") }
    var headers by remember(initial.id) { mutableStateOf("") }
    val stdio = value.transport == CloudMcpTransport.STDIO
    val validUrl = remember(value.url) {
        val uri = runCatching { URI(value.url) }.getOrNull()
        uri?.scheme in setOf("http", "https") && !uri?.host.isNullOrBlank() && uri?.userInfo == null
    }
    val canSave = value.name.isNotBlank() && (if (stdio) value.command.isNotBlank() else validUrl)
    val next = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Next)
    TokenFlowEditor(
        title = stringResource(R.string.cloud_mcp_server), onDismiss = onDismiss, secure = true,
        actions = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
            Button(enabled = canSave, onClick = {
                val env = parseSecretLines(environment)
                val headerMap = parseSecretLines(headers)
                save(value.copy(
                    arguments = arguments.lines().filter(String::isNotBlank),
                    environmentNames = (value.environmentNames + env.keys).distinct(),
                    headerNames = (value.headerNames + headerMap.keys).distinct(),
                ), env, headerMap)
            }) { Text(stringResource(R.string.save)) }
        },
    ) {
        TokenFlowTextField(value.name, { value = value.copy(name = it) }, label = { Text(stringResource(R.string.cloud_name)) },
            singleLine = true, keyboardOptions = next, modifier = Modifier.fillMaxWidth())
        TokenFlowSegmentedControl(listOf("STDIO", "Streamable HTTP"), value.transport.ordinal) {
            value = value.copy(transport = CloudMcpTransport.entries[it])
        }
        if (stdio) {
            TokenFlowTextField(value.command, { value = value.copy(command = it) }, label = { Text(stringResource(R.string.cloud_executable)) },
                singleLine = true, keyboardOptions = next, modifier = Modifier.fillMaxWidth())
            TokenFlowTextField(arguments, { arguments = it }, label = { Text(stringResource(R.string.cloud_arguments_lines)) },
                minLines = 3, maxLines = 8, keyboardOptions = KeyboardOptions(autoCorrectEnabled = false), modifier = Modifier.fillMaxWidth())
            TokenFlowTextField(value.workingDirectory, { value = value.copy(workingDirectory = it) },
                label = { Text(stringResource(R.string.cloud_working_directory)) }, singleLine = true,
                keyboardOptions = next, modifier = Modifier.fillMaxWidth())
            TokenFlowSecretField(environment, { environment = it }, stringResource(R.string.cloud_secret_environment),
                minLines = 3, modifier = Modifier.fillMaxWidth())
        } else {
            TokenFlowTextField(value.url, { value = value.copy(url = it) }, label = { Text(stringResource(R.string.cloud_streamable_http_url)) },
                isError = value.url.isNotEmpty() && !validUrl,
                supportingText = { Text(stringResource(R.string.workspace_mcp_url_hint)) },
                keyboardOptions = next.copy(keyboardType = KeyboardType.Uri), singleLine = true, modifier = Modifier.fillMaxWidth())
            TokenFlowSecretField(headers, { headers = it }, stringResource(R.string.cloud_secret_headers),
                minLines = 3, modifier = Modifier.fillMaxWidth())
        }
        Text(stringResource(R.string.cloud_secrets_notice), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun parseSecretLines(value: String): Map<String, String> = value.lines().mapNotNull { line ->
    val name = line.substringBefore('=', "").trim()
    val secret = line.substringAfter('=', "")
    if (name.isBlank()) null else name to secret
}.toMap()

@Composable
private fun CloudSection.displayName() = stringResource(when (this) {
    CloudSection.SERVERS -> R.string.cloud_servers_tab
    CloudSection.TASKS -> R.string.cloud_tasks_tab
    CloudSection.FILES -> R.string.cloud_files_tab
    CloudSection.MCP -> R.string.cloud_mcp_tab
})

@Composable
private fun CloudTaskStatus.displayName() = stringResource(when (this) {
    CloudTaskStatus.QUEUED -> R.string.cloud_task_queued
    CloudTaskStatus.RUNNING -> R.string.cloud_task_running
    CloudTaskStatus.SUCCEEDED -> R.string.cloud_task_succeeded
    CloudTaskStatus.FAILED -> R.string.cloud_task_failed
    CloudTaskStatus.CANCELLED -> R.string.cloud_task_cancelled
    CloudTaskStatus.TIMED_OUT -> R.string.cloud_task_timed_out
    CloudTaskStatus.UNKNOWN -> R.string.cloud_task_unknown
})
