package xyz.mek030399.tokenflow.ui

import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.StartOffsetType
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.ClickableText
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.CallSplit
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.FullscreenExit
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.NoteAlt
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SelectAll
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import java.util.UUID
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import xyz.mek030399.tokenflow.R
import xyz.mek030399.tokenflow.data.CONTEXT_BOUNDARY_ROLE
import xyz.mek030399.tokenflow.data.CameraCaptureStore
import xyz.mek030399.tokenflow.data.ChatDisplayPreferences
import xyz.mek030399.tokenflow.data.ChatMessage
import xyz.mek030399.tokenflow.data.Conversation
import xyz.mek030399.tokenflow.data.DEFAULT_ASSISTANT_NICKNAME
import xyz.mek030399.tokenflow.data.KnowledgeCitation
import xyz.mek030399.tokenflow.data.KnowledgeSnippet
import xyz.mek030399.tokenflow.data.LocalAvatarImages
import xyz.mek030399.tokenflow.data.LocalAvatarKind
import xyz.mek030399.tokenflow.data.MessageAttachment
import xyz.mek030399.tokenflow.data.PendingAttachment
import xyz.mek030399.tokenflow.data.PendingAttachmentOrigin
import xyz.mek030399.tokenflow.data.ProcessEvent
import xyz.mek030399.tokenflow.data.PromptTemplate
import xyz.mek030399.tokenflow.data.SettingMode
import xyz.mek030399.tokenflow.data.SystemPrompts
import xyz.mek030399.tokenflow.data.UrlReaderBackend
import xyz.mek030399.tokenflow.data.afterLatestContextBoundary
import xyz.mek030399.tokenflow.data.assistantMetadata
import xyz.mek030399.tokenflow.data.markdownNoteFileName
import xyz.mek030399.tokenflow.ui.theme.LocalTokenFlowDarkTheme

@Composable
internal fun ChatWorkspace(
    state: AppUiState,
    viewModel: AppViewModel,
    avatars: LocalAvatarImages,
    userAvatarImage: ImageBitmap?,
    assistantAvatarImage: ImageBitmap?,
    chatFontScale: Float,
    onFontScale: (Float) -> Unit,
    chatLetterSpacing: Float,
    onLetterSpacing: (Float) -> Unit,
    chatLineSpacing: Float,
    onLineSpacing: (Float) -> Unit,
    onAvatarSelected: (LocalAvatarKind, Uri) -> Unit,
    onAvatarRemoved: (LocalAvatarKind) -> Unit,
    onDiscardDraft: suspend () -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth >= 600.dp
        val inspector = maxWidth >= 1000.dp
        val drawer = rememberDrawerState(DrawerValue.Closed)
        val scope = rememberCoroutineScope()
        val sidebar: @Composable () -> Unit = {
            ConversationSidebar(
                state = state,
                viewModel = viewModel,
                onNewConversation = {
                    scope.launch { onDiscardDraft(); viewModel.newConversation(); drawer.close() }
                },
                onConversation = { id ->
                    scope.launch { onDiscardDraft(); viewModel.openConversation(id); drawer.close() }
                },
            )
        }
        val chat: @Composable () -> Unit = {
            ChatPane(
                state,
                viewModel,
                showMenu = !wide,
                onMenu = { scope.launch { drawer.open() } },
                avatars = avatars,
                userAvatarImage = userAvatarImage,
                assistantAvatarImage = assistantAvatarImage,
                chatFontScale = chatFontScale,
                onFontScale = onFontScale,
                chatLetterSpacing = chatLetterSpacing,
                onLetterSpacing = onLetterSpacing,
                chatLineSpacing = chatLineSpacing,
                onLineSpacing = onLineSpacing,
                onAvatarSelected = onAvatarSelected,
                onAvatarRemoved = onAvatarRemoved,
            )
        }
        if (wide) Row(Modifier.fillMaxSize()) {
            Box(Modifier.width(if (inspector) 280.dp else 264.dp).fillMaxHeight()) { sidebar() }
            Box(Modifier.width(1.dp).fillMaxHeight().background(MaterialTheme.colorScheme.outlineVariant))
            Box(Modifier.weight(1f).fillMaxHeight()) { chat() }
            if (inspector) {
                Box(Modifier.width(1.dp).fillMaxHeight().background(MaterialTheme.colorScheme.outlineVariant))
                JadeInspector(state, viewModel, Modifier.width(340.dp).fillMaxHeight())
            }
        } else ModalNavigationDrawer(
            drawerState = drawer,
            drawerContent = { ModalDrawerSheet(Modifier.width(304.dp), drawerContainerColor = MaterialTheme.colorScheme.surface) { sidebar() } },
        ) { chat() }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ConversationSidebar(
    state: AppUiState,
    viewModel: AppViewModel,
    onNewConversation: () -> Unit,
    onConversation: (String) -> Unit,
) {
    var selected by remember { mutableStateOf(setOf<String>()) }
    var destinationsExpanded by rememberSaveable { mutableStateOf(false) }
    var renameId by remember { mutableStateOf<String?>(null) }
    var deleteIds by remember { mutableStateOf<Set<String>?>(null) }
    val conversationsListState = rememberLazyListState()
    val destinationsListState = rememberLazyListState()
    val fallback = stringResource(R.string.new_chat)
    val (filtered, archived) = remember(state.conversations, state.conversationSearch, fallback) {
        state.conversations.filter {
            state.conversationSearch.isBlank() || displayTitle(it, fallback).contains(state.conversationSearch.trim(), true)
        }.partition { it.archivedAt == null }
    }
    Column(Modifier.fillMaxSize().statusBarsPadding().imePadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            AppLogo(34.dp)
            Text(stringResource(R.string.app_name), Modifier.padding(start = 10.dp).weight(1f), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            FilledTonalIconButton(onClick = onNewConversation) { Icon(Icons.Outlined.Add, stringResource(R.string.new_chat), Modifier.size(22.dp)) }
        }
        if (!destinationsExpanded) TokenFlowSearchField(
            value = state.conversationSearch,
            onValueChange = viewModel::setConversationSearch,
            label = stringResource(R.string.search_conversations),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
                .testTag("conversation_search"),
        )
        if (selected.isNotEmpty()) Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.selected_conversations, selected.size), Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
            if (selected.size == 1) IconButton(onClick = { renameId = selected.first() }, modifier = Modifier.testTag(UiTestTags.RENAME_SELECTED)) {
                Icon(Icons.Outlined.Edit, stringResource(R.string.rename))
            }
            IconButton(onClick = { selected = filtered.map(Conversation::id).toSet() }, enabled = filtered.isNotEmpty()) { Icon(Icons.Outlined.SelectAll, stringResource(R.string.select_all)) }
            IconButton(onClick = { deleteIds = selected }, modifier = Modifier.testTag(UiTestTags.DELETE_SELECTED)) { Icon(Icons.Outlined.DeleteOutline, stringResource(R.string.delete)) }
            IconButton(onClick = { selected = emptySet() }) { Icon(Icons.Outlined.Close, stringResource(R.string.clear_selection)) }
        }
        if (!destinationsExpanded) {
            LazyColumn(
                state = conversationsListState,
                modifier = Modifier.weight(1f).testTag(UiTestTags.SIDEBAR_CONVERSATIONS),
                contentPadding = PaddingValues(top = 8.dp, bottom = 12.dp),
            ) {
                if (filtered.isEmpty() && archived.isEmpty()) item {
                    Text(
                        stringResource(if (state.conversationSearch.isBlank()) R.string.chat_empty_sidebar else R.string.chat_search_empty),
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                items(filtered, key = Conversation::id) { conversation ->
                    val isSelected = conversation.id in selected
                    val isActive = state.activeConversationId == conversation.id
                    val highlighted = if (selected.isNotEmpty()) isSelected else isActive
                    val generating = state.generations[conversation.id]?.active == true
                    val itemColor by animateColorAsState(
                        targetValue = when {
                            isSelected -> MaterialTheme.colorScheme.secondaryContainer
                            isActive -> MaterialTheme.colorScheme.primaryContainer
                            else -> MaterialTheme.colorScheme.surface
                        },
                        animationSpec = tween(160), label = "conversationSelection",
                    )
                    Surface(
                        color = itemColor,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 3.dp).fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .semantics { this.selected = highlighted }
                            .combinedClickable(
                                onClick = {
                                    if (selected.isNotEmpty()) selected = if (isSelected) selected - conversation.id else selected + conversation.id
                                    else onConversation(conversation.id)
                                },
                                onLongClick = { selected = if (isSelected) selected - conversation.id else selected + conversation.id },
                            ).testTag(UiTestTags.conversationItem(conversation.id)),
                    ) {
                        Row(Modifier.heightIn(min = 52.dp).padding(horizontal = 12.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    displayTitle(conversation, stringResource(R.string.new_chat)),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (isActive || isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = when {
                                        isSelected -> MaterialTheme.colorScheme.onSecondaryContainer
                                        isActive -> MaterialTheme.colorScheme.onPrimaryContainer
                                        else -> MaterialTheme.colorScheme.onSurface
                                    },
                                )
                                val effectiveModelId = if (conversation.modelMode == SettingMode.INHERIT) {
                                    state.globalSettings.defaultModelId
                                } else conversation.model
                                state.models.firstOrNull { it.id == effectiveModelId }?.let {
                                    Text(
                                        it.displayName,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Normal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            if (isSelected) Icon(Icons.Outlined.Check, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSecondaryContainer)
                            else if (generating) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                            else if (conversation.pinnedAt != null) Icon(Icons.Outlined.PushPin, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
                if (archived.isNotEmpty()) {
                    item {
                        Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(stringResource(R.string.archived), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            HorizontalDivider(Modifier.weight(1f).padding(start = 12.dp), color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }
                    items(archived, key = { "archived-${it.id}" }) { conversation ->
                        val isActive = state.activeConversationId == conversation.id
                        Surface(
                            color = if (isActive) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp).fillMaxWidth()
                                .clickable { onConversation(conversation.id) },
                        ) {
                            Row(Modifier.padding(start = 12.dp, end = 2.dp, top = 2.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(displayTitle(conversation, stringResource(R.string.new_chat)), Modifier.weight(1f),
                                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp),
                                    fontWeight = FontWeight.Normal,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                                IconButton(onClick = { viewModel.archiveConversation(conversation.id, false) }) {
                                    Icon(Icons.Outlined.Refresh, stringResource(R.string.restore), Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
        HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
        val rotation by animateFloatAsState(if (destinationsExpanded) 180f else 0f, tween(180), label = "destinations")
        TextButton(
            onClick = { destinationsExpanded = !destinationsExpanded },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp).testTag(UiTestTags.EXPAND_DESTINATIONS),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Text(stringResource(R.string.workspace_and_settings), Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
            Icon(
                Icons.Outlined.ExpandMore,
                stringResource(if (destinationsExpanded) R.string.collapse else R.string.expand),
                Modifier.size(20.dp).graphicsLayer { rotationZ = rotation },
            )
        }
        if (destinationsExpanded) {
            LazyColumn(
                state = destinationsListState,
                modifier = Modifier.weight(1f).fillMaxWidth().testTag(UiTestTags.SIDEBAR_DESTINATIONS),
                contentPadding = PaddingValues(vertical = 4.dp),
            ) {
                item(key = AppScreen.MESSAGE_SEARCH) { SidebarDestination(AppScreen.MESSAGE_SEARCH, Icons.Outlined.Search, stringResource(R.string.search_messages)) { viewModel.openScreen(AppScreen.MESSAGE_SEARCH) } }
                item(key = AppScreen.BOOKMARKS) { SidebarDestination(AppScreen.BOOKMARKS, Icons.Outlined.Bookmarks, stringResource(R.string.bookmarks)) { viewModel.openScreen(AppScreen.BOOKMARKS) } }
                item(key = AppScreen.NOTES) { SidebarDestination(AppScreen.NOTES, Icons.Outlined.NoteAlt, stringResource(R.string.notes)) { viewModel.openScreen(AppScreen.NOTES) } }
                item(key = AppScreen.AGENTS) { SidebarDestination(AppScreen.AGENTS, Icons.Outlined.SmartToy, stringResource(R.string.agents)) { viewModel.openScreen(AppScreen.AGENTS) } }
                item(key = AppScreen.KNOWLEDGE) { SidebarDestination(AppScreen.KNOWLEDGE, Icons.Outlined.FolderOpen, stringResource(R.string.knowledge)) { viewModel.openScreen(AppScreen.KNOWLEDGE) } }
                item(key = AppScreen.INFINITE_CLOUD) { SidebarDestination(AppScreen.INFINITE_CLOUD, Icons.Outlined.Cloud, stringResource(R.string.infinite_cloud)) { viewModel.openScreen(AppScreen.INFINITE_CLOUD) } }
                item(key = AppScreen.GLOBAL_SETTINGS) { SidebarDestination(AppScreen.GLOBAL_SETTINGS, Icons.Outlined.Settings, stringResource(R.string.global_settings)) { viewModel.openScreen(AppScreen.GLOBAL_SETTINGS) } }
                item(key = AppScreen.PROVIDERS) { SidebarDestination(AppScreen.PROVIDERS, Icons.Outlined.Hub, stringResource(R.string.providers_models)) { viewModel.openScreen(AppScreen.PROVIDERS) } }
                item(key = AppScreen.EXA) { SidebarDestination(AppScreen.EXA, Icons.Outlined.Search, stringResource(R.string.exa_search)) { viewModel.openScreen(AppScreen.EXA) } }
                item(key = AppScreen.TRANSFER) { SidebarDestination(AppScreen.TRANSFER, Icons.Outlined.FileUpload, stringResource(R.string.import_export)) { viewModel.openScreen(AppScreen.TRANSFER) } }
                item(key = AppScreen.ABOUT) { SidebarDestination(AppScreen.ABOUT, Icons.Outlined.Info, stringResource(R.string.about)) { viewModel.openScreen(AppScreen.ABOUT) } }
            }
        }
        Spacer(Modifier.navigationBarsPadding())
    }
    renameId?.let { id ->
        val current = state.conversations.firstOrNull { it.id == id }?.title.orEmpty()
        TextInputDialog(stringResource(R.string.rename_conversation), current, { renameId = null }) { title ->
            viewModel.renameConversation(id, title); renameId = null; selected = emptySet()
        }
    }
    deleteIds?.let { ids ->
        AlertDialog(
            onDismissRequest = { deleteIds = null },
            title = { Text(stringResource(if (ids.size == 1) R.string.confirm_delete else R.string.confirm_batch_delete)) },
            text = { Text(pluralStringResource(R.plurals.batch_delete_detail, ids.size, ids.size)) },
            confirmButton = { Button(onClick = { viewModel.deleteConversations(ids); deleteIds = null; selected = emptySet() }) { Text(stringResource(R.string.delete)) } },
            dismissButton = { TextButton(onClick = { deleteIds = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

@Composable
private fun SidebarDestination(screen: AppScreen, icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp).testTag(UiTestTags.sidebarDestination(screen)),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Icon(icon, null); Spacer(Modifier.width(12.dp)); Text(label, Modifier.weight(1f))
    }
}

@Composable
private fun JadeInspector(state: AppUiState, viewModel: AppViewModel, modifier: Modifier = Modifier) {
    Column(modifier.statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.settings), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        HorizontalDivider()
        val modelId = if (state.config.modelMode == SettingMode.INHERIT) state.globalSettings.defaultModelId else state.config.model
        var modelPicker by remember(state.activeConversationId) { mutableStateOf(false) }
        TokenFlowSelectField(
            label = stringResource(R.string.model),
            value = state.models.firstOrNull { it.id == modelId }?.displayName ?: stringResource(R.string.select_model),
            enabled = state.canChangeModel,
        ) { modelPicker = true }
        if (modelPicker) ChatModelPicker(state, state.config, { modelPicker = false }) { id ->
            modelPicker = false
            viewModel.selectChatModel(state.activeConversationId, id)
        }
        Text(stringResource(R.string.tools), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        TokenFlowSwitchRow(stringResource(R.string.search_web), state.enableSearch, enabled = state.exaConfigured && !state.chatSettingsPending) {
            viewModel.setTools(it, state.enableRead, state.showProcess, state.enableKnowledge)
        }
        TokenFlowSwitchRow(stringResource(R.string.read_web), state.enableRead, enabled = !state.chatSettingsPending) {
            viewModel.setTools(state.enableSearch, it, state.showProcess, state.enableKnowledge)
        }
        TokenFlowSwitchRow(stringResource(R.string.enable_knowledge), state.enableKnowledge, enabled = !state.chatSettingsPending && state.knowledgeDocuments.any { it.status == "ready" }) {
            viewModel.setTools(state.enableSearch, state.enableRead, state.showProcess, it)
        }
        HorizontalDivider()
        OutlinedButton(onClick = { viewModel.openScreen(AppScreen.GLOBAL_SETTINGS) }, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Outlined.Settings, null)
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.global_settings))
        }
        OutlinedButton(onClick = { viewModel.openScreen(AppScreen.KNOWLEDGE) }, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Outlined.FolderOpen, null)
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.knowledge))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChatPane(
    state: AppUiState,
    viewModel: AppViewModel,
    showMenu: Boolean,
    onMenu: () -> Unit,
    avatars: LocalAvatarImages,
    userAvatarImage: ImageBitmap?,
    assistantAvatarImage: ImageBitmap?,
    chatFontScale: Float,
    onFontScale: (Float) -> Unit,
    chatLetterSpacing: Float,
    onLetterSpacing: (Float) -> Unit,
    chatLineSpacing: Float,
    onLineSpacing: (Float) -> Unit,
    onAvatarSelected: (LocalAvatarKind, Uri) -> Unit,
    onAvatarRemoved: (LocalAvatarKind) -> Unit,
) {
    var settings by rememberSaveable(state.activeConversationId) { mutableStateOf(false) }
    var tools by rememberSaveable(state.activeConversationId) { mutableStateOf(false) }
    var menu by remember(state.activeConversationId) { mutableStateOf(false) }
    var modelPicker by remember(state.activeConversationId) { mutableStateOf(false) }
    var branchMessage by remember(state.activeConversationId) { mutableStateOf<ChatMessage?>(null) }
    var confirmClearContext by remember(state.activeConversationId) { mutableStateOf(false) }
    var playbackState by remember { mutableStateOf(SpeechPlaybackState()) }
    val chatInstanceId = remember(state.activeConversationId) { UUID.randomUUID().toString() }
    val context = LocalContext.current
    val speechPlayer = remember(context, viewModel) {
        SpeechPlaybackController(
            context = context,
            onStateChanged = { playbackState = it },
            onError = viewModel::reportSpeechPlaybackError,
        )
    }
    DisposableEffect(speechPlayer) { onDispose { speechPlayer.release() } }
    LaunchedEffect(viewModel, speechPlayer, state.activeConversationId, chatInstanceId) {
        viewModel.speechAutoPlay.collect { request ->
            if (shouldAutoPlaySpeech(request, state.activeConversationId, chatInstanceId)) {
                speechPlayer.play(request.messageId, request.filePath)
            }
        }
    }
    val activeConversation = state.activeConversation
    val effectiveModelId = if (state.config.modelMode == SettingMode.INHERIT) state.globalSettings.defaultModelId else state.config.model
    val newChatLabel = stringResource(R.string.new_chat)
    val conversationTitle = activeConversation?.let { displayTitle(it, newChatLabel) } ?: newChatLabel
    val effectiveModel = state.models.firstOrNull { it.id == effectiveModelId }
    val assistantNickname = state.globalSettings.assistantNickname.trim().ifBlank { DEFAULT_ASSISTANT_NICKNAME }
    val effectiveUserAvatar = if (state.config.userAvatarMode == SettingMode.INHERIT) state.globalSettings.userAvatar else state.config.userAvatar
    val effectiveAssistantAvatar = if (state.config.assistantAvatarMode == SettingMode.INHERIT) state.globalSettings.assistantAvatar else state.config.assistantAvatar
    val compactTopBarHeight = compactChatTopBarHeight()
    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            modifier = Modifier.testTag(UiTestTags.CHAT_TOP_BAR),
            expandedHeight = compactTopBarHeight,
            title = {
                val pickerLabel = stringResource(R.string.select_model)
                Box(Modifier.height(compactTopBarHeight).fillMaxWidth().padding(end = if (showMenu) 4.dp else 16.dp), contentAlignment = Alignment.CenterStart) {
                    Column(Modifier.testTag(UiTestTags.CHAT_TITLE_BLOCK)) {
                        Text(
                            text = conversationTitle,
                            modifier = Modifier.testTag(UiTestTags.CHAT_CONVERSATION_TITLE),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 16.sp, lineHeight = 20.sp, letterSpacing = 0.sp,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val tint = if (state.canChangeModel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = effectiveModel?.displayName ?: pickerLabel,
                                modifier = Modifier.weight(1f, fill = false).testTag(UiTestTags.CHAT_MODEL_NAME),
                                style = MaterialTheme.typography.labelSmall.copy(lineHeight = 14.sp),
                                color = tint,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (state.chatSettingsPending) CircularProgressIndicator(Modifier.size(12.dp), strokeWidth = 1.5.dp)
                            else if (state.canChangeModel) Icon(Icons.Outlined.ExpandMore, null, Modifier.size(14.dp), tint = tint)
                        }
                    }
                    Box(Modifier.matchParentSize().clip(RoundedCornerShape(14.dp))
                        .clickable(enabled = state.canChangeModel, role = Role.Button) { modelPicker = true }
                        .semantics { contentDescription = pickerLabel }
                        .testTag("chat_model_picker"))
                }
            },
            navigationIcon = {
                if (showMenu) IconButton(onClick = onMenu, modifier = Modifier.size(48.dp).testTag(UiTestTags.OPEN_CONVERSATIONS)) {
                    Icon(Icons.Outlined.Menu, stringResource(R.string.open_conversations))
                }
            },
            actions = {
                IconButton(onClick = { tools = true }, enabled = !state.settingsPending, modifier = Modifier.size(48.dp).testTag(UiTestTags.CHAT_TOOLS)) {
                    Icon(Icons.Outlined.Tune, stringResource(R.string.tools))
                }
                IconButton(onClick = { settings = true }, enabled = !state.settingsPending, modifier = Modifier.size(48.dp).testTag(UiTestTags.SETTINGS)) {
                    Icon(Icons.Outlined.Settings, stringResource(R.string.settings))
                }
                if (state.activeConversationId != null) Box {
                    IconButton(onClick = { menu = true }, modifier = Modifier.size(48.dp).testTag(UiTestTags.CHAT_MORE_ACTIONS)) {
                        Icon(Icons.Outlined.MoreVert, stringResource(R.string.more_actions))
                    }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(text = { Text(stringResource(R.string.knowledge_scope_chat)) },
                            onClick = { menu = false; viewModel.openKnowledgeScope() }, enabled = state.activeGeneration?.active != true)
                        DropdownMenuItem(text = { Text(stringResource(R.string.context_management)) },
                            onClick = { menu = false; viewModel.openContextManager() },
                            enabled = state.activeGeneration?.active != true)
                        DropdownMenuItem(text = { Text(stringResource(R.string.generate_title)) }, onClick = { menu = false; viewModel.generateTitle() }, leadingIcon = { Icon(Icons.Outlined.AutoAwesome, null) })
                        DropdownMenuItem(text = { Text(stringResource(R.string.regenerate)) }, enabled = state.canChangeModel, onClick = { menu = false; viewModel.regenerateLatest() }, leadingIcon = { Icon(Icons.Outlined.Refresh, null) })
                        DropdownMenuItem(
                            text = { Text(stringResource(if (activeConversation?.pinnedAt == null) R.string.pin else R.string.unpin)) },
                            onClick = { menu = false; activeConversation?.let { viewModel.pinConversation(it.id, it.pinnedAt == null) } },
                            leadingIcon = { Icon(Icons.Outlined.PushPin, null) },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.archive)) },
                            onClick = { menu = false; activeConversation?.let { viewModel.archiveConversation(it.id, true); viewModel.newConversation() } },
                            leadingIcon = { Icon(Icons.Outlined.Archive, null) },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.clear_context)) },
                            onClick = { menu = false; confirmClearContext = true },
                            enabled = activeConversation != null && state.activeGeneration?.active != true,
                            leadingIcon = { Icon(Icons.Outlined.DeleteSweep, null) },
                        )
                    }
                }
            },
        )
        if (activeConversation != null && state.models.none { it.id == effectiveModelId }) {
            Surface(color = MaterialTheme.colorScheme.errorContainer) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.conversation_model_missing), Modifier.weight(1f), color = MaterialTheme.colorScheme.onErrorContainer)
                    TextButton(onClick = { viewModel.openScreen(AppScreen.PROVIDERS) }) { Text(stringResource(R.string.configure_model)) }
                }
            }
        }
        if (state.activeMessages.isEmpty()) {
            BoxWithConstraints(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (maxHeight < 152.dp) {
                    if (maxHeight >= 48.dp) AppLogo(32.dp)
                } else Column(
                    modifier = Modifier
                        .widthIn(max = 320.dp)
                        .fillMaxWidth()
                        .testTag(UiTestTags.EMPTY_STATE),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(Modifier.size(56.dp).testTag(UiTestTags.EMPTY_LOGO)) {
                        AppLogo(56.dp)
                    }
                    Spacer(Modifier.height(18.dp))
                    Text(
                        text = stringResource(R.string.empty_title),
                        modifier = Modifier.testTag(UiTestTags.EMPTY_TITLE),
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Medium,
                        style = MaterialTheme.typography.headlineSmall,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.empty_detail),
                        modifier = Modifier.testTag(UiTestTags.EMPTY_DETAIL),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        } else MessageList(
            messages = state.activeMessages,
            generation = state.activeGeneration,
            assistantNickname = assistantNickname,
            modelRemoteId = effectiveModel?.remoteId,
            userAvatar = effectiveUserAvatar,
            assistantAvatar = effectiveAssistantAvatar,
            userImage = userAvatarImage,
            assistantImage = assistantAvatarImage,
            fontScale = chatFontScale,
            letterSpacing = chatLetterSpacing,
            lineSpacing = chatLineSpacing,
            processExpandedByDefault = state.showProcess,
            onRegenerate = viewModel::regenerateLatest,
            bookmarkedIds = state.bookmarks.map { it.messageId }.toSet(),
            notedMessageIds = state.notes.mapNotNull { it.sourceMessageId }.toSet(),
            scrollToMessageId = state.scrollToMessageId,
            highlightMessageId = state.highlightMessageId,
            onHighlightConsumed = viewModel::clearSearchHighlight,
            onScrollConsumed = viewModel::consumeScrollTarget,
            onBookmark = viewModel::toggleBookmark,
            onSaveNote = viewModel::saveMessageAsNote,
            attachments = state.activeConversationId?.let { state.attachments[it] }.orEmpty(),
            tts = state.tts,
            playbackState = playbackState,
            onBranch = { message -> branchMessage = message },
            onSpeak = { messageId ->
                if (!state.globalSettings.mimoTtsConfigured) viewModel.openScreen(AppScreen.GLOBAL_SETTINGS)
                else state.activeConversationId?.let { conversationId ->
                    viewModel.synthesizeSpeech(
                        messageId = messageId,
                        autoPlayTarget = SpeechAutoPlayTarget(conversationId, chatInstanceId),
                    )
                }
            },
            onPlay = { messageId, path ->
                speechPlayer.playOrToggle(messageId, path)
            },
            onKnowledgeCitation = viewModel::openKnowledgeCitation,
            modifier = Modifier.weight(1f),
        )
        Composer(
            state = state,
            onTextChanged = viewModel::setComposerText,
            onAttachments = viewModel::addAttachments,
            onRemoveAttachment = viewModel::removeAttachment,
            onCameraFailure = viewModel::reportCameraCaptureFailure,
            onDraftRecoveryConsumed = viewModel::consumeComposerDraftRecovery,
            onSend = viewModel::send,
            onStop = viewModel::stopGeneration,
        )
    }
    if (modelPicker) ChatModelPicker(state, state.config, { modelPicker = false }) { id ->
        modelPicker = false
        viewModel.selectChatModel(state.activeConversationId, id)
    }
    if (tools) ToolsDialog(state, { tools = false }, onCloudConfiguration = {
        tools = false
        viewModel.openScreen(AppScreen.INFINITE_CLOUD)
    }) { search, read, knowledge, process, cloud, serverId ->
        viewModel.saveToolSettings(search, read, knowledge, process, cloud, serverId)
        tools = false
    }
    if (settings) SettingsDialog(
        state = state,
        initial = state.config,
        avatars = avatars,
        chatFontScale = chatFontScale,
        onFontScale = onFontScale,
        chatLetterSpacing = chatLetterSpacing,
        onLetterSpacing = onLetterSpacing,
        chatLineSpacing = chatLineSpacing,
        onLineSpacing = onLineSpacing,
        onAvatarSelected = onAvatarSelected,
        onAvatarRemoved = onAvatarRemoved,
        onDismiss = { settings = false },
        onSave = { viewModel.saveSettings(it); settings = false },
    )
    if (confirmClearContext) AlertDialog(
        onDismissRequest = { confirmClearContext = false },
        title = { Text(stringResource(R.string.clear_context)) },
        text = { Text(stringResource(R.string.clear_context_detail)) },
        confirmButton = {
            Button(onClick = {
                confirmClearContext = false
                viewModel.clearContext()
            }) { Text(stringResource(R.string.confirm)) }
        },
        dismissButton = { TextButton(onClick = { confirmClearContext = false }) { Text(stringResource(R.string.cancel)) } },
    )
    state.knowledgeSourcePreview?.let { snippet ->
        KnowledgeSourcePreviewDialog(snippet, viewModel::closeKnowledgeSourcePreview)
    }
    branchMessage?.let { message ->
        val branchSuffix = stringResource(R.string.branch)
        val newChatLabel = stringResource(R.string.new_chat)
        val sourceTitle = state.activeConversation?.title?.takeIf(String::isNotBlank) ?: newChatLabel
        val defaultBranchTitle = "$sourceTitle - $branchSuffix"
        var title by rememberSaveable(message.id) {
            mutableStateOf(defaultBranchTitle)
        }
        AlertDialog(
            onDismissRequest = { branchMessage = null },
            title = { Text(stringResource(R.string.create_branch)) },
            text = { TokenFlowTextField(title, { title = it }, label = { Text(stringResource(R.string.conversation_title)) }, singleLine = true) },
            confirmButton = { Button(onClick = { viewModel.createBranch(message.id, title); branchMessage = null }, enabled = title.isNotBlank()) { Text(stringResource(R.string.create)) } },
            dismissButton = { TextButton(onClick = { branchMessage = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

@Composable
private fun MessageList(
    messages: List<ChatMessage>,
    generation: GenerationState?,
    assistantNickname: String,
    modelRemoteId: String?,
    userAvatar: String,
    assistantAvatar: String,
    userImage: ImageBitmap?,
    assistantImage: ImageBitmap?,
    fontScale: Float,
    letterSpacing: Float,
    lineSpacing: Float,
    processExpandedByDefault: Boolean,
    onRegenerate: () -> Unit,
    bookmarkedIds: Set<String>,
    notedMessageIds: Set<String>,
    scrollToMessageId: String?,
    highlightMessageId: String?,
    onHighlightConsumed: () -> Unit,
    onScrollConsumed: () -> Unit,
    onBookmark: (String) -> Unit,
    onSaveNote: (ChatMessage) -> Unit,
    attachments: List<MessageAttachment>,
    tts: Map<String, TtsUiState>,
    playbackState: SpeechPlaybackState,
    onBranch: (ChatMessage) -> Unit,
    onSpeak: (String) -> Unit,
    onPlay: (String, String) -> Unit,
    onKnowledgeCitation: (Long) -> Unit,
    modifier: Modifier,
) {
    val listState = rememberLazyListState()
    val latestAssistantId = messages.afterLatestContextBoundary().lastOrNull { it.role == "assistant" }?.id
    val generationActive = generation?.active == true
    val generationActivity = currentGenerationActivity(generation?.events.orEmpty(), generationActive)
    val atBottom by remember { derivedStateOf {
        val info = listState.layoutInfo
        info.totalItemsCount == 0 || info.visibleItemsInfo.lastOrNull()?.let { item ->
            item.index == info.totalItemsCount - 1 && item.offset + item.size <= info.viewportEndOffset + 8
        } == true
    } }
    var followStreaming by rememberSaveable { mutableStateOf(true) }
    var searchPositionPinned by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(listState.interactionSource) {
        listState.interactionSource.interactions.collect { interaction ->
            if (interaction is DragInteraction.Start) searchPositionPinned = false
        }
    }
    LaunchedEffect(listState) {
        snapshotFlow { listState.isScrollInProgress to atBottom }
            .collect { (scrolling, bottom) ->
                if (scrolling && !bottom) followStreaming = false
                if (bottom && !searchPositionPinned) followStreaming = true
            }
    }
    LaunchedEffect(
        messages.size,
        messages.lastOrNull()?.content?.length,
        generationActive,
        generationActivity,
        followStreaming,
    ) {
        if (messages.isNotEmpty() && followStreaming) listState.scrollToItem(messages.lastIndex, Int.MAX_VALUE)
    }
    LaunchedEffect(highlightMessageId) {
        if (highlightMessageId != null) { kotlinx.coroutines.delay(2500); onHighlightConsumed() }
    }
    LaunchedEffect(scrollToMessageId, messages.size) {
        val index = messages.indexOfFirst { it.id == scrollToMessageId }
        if (index >= 0) {
            searchPositionPinned = highlightMessageId != null
            followStreaming = false
            listState.animateScrollToItem(index)
            onScrollConsumed()
        }
    }
    Box(modifier) {
        LazyColumn(
            Modifier.fillMaxSize().testTag(UiTestTags.MESSAGE_LIST),
            state = listState,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            items(messages, key = ChatMessage::id) { message ->
                if (message.role == CONTEXT_BOUNDARY_ROLE) {
                    ContextBoundary()
                } else {
                    val isLastAssistant = message.id == latestAssistantId
                    MessageItem(
                        message = message,
                        highlighted = message.id == highlightMessageId,
                        generation = if (isLastAssistant) generation else null,
                        assistantNickname = assistantNickname,
                        modelRemoteId = modelRemoteId,
                        avatar = if (message.role == "user") userAvatar else assistantAvatar,
                        avatarImage = if (message.role == "user") userImage else assistantImage,
                        fontScale = fontScale,
                        letterSpacing = letterSpacing,
                        lineSpacing = lineSpacing,
                        processExpandedByDefault = processExpandedByDefault,
                        isLatestAssistant = isLastAssistant,
                        onRegenerate = onRegenerate,
                        bookmarked = message.id in bookmarkedIds,
                        savedAsNote = message.id in notedMessageIds,
                        onBookmark = { onBookmark(message.id) },
                        onSaveNote = { onSaveNote(message) },
                        attachments = attachments.filter { it.messageId == message.id },
                        tts = tts[message.id],
                        playback = playbackState.takeIf { it.messageId == message.id } ?: SpeechPlaybackState(),
                        onBranch = { onBranch(message) },
                        onSpeak = { onSpeak(message.id) },
                        onPlay = { path -> onPlay(message.id, path) },
                        onKnowledgeCitation = onKnowledgeCitation,
                    )
                }
            }
        }
        AnimatedVisibility(
            visible = !followStreaming && messages.isNotEmpty(),
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
            enter = fadeIn(tween(160)), exit = fadeOut(tween(160)),
        ) {
            FloatingActionButton(
                onClick = { searchPositionPinned = false; followStreaming = true },
                modifier = Modifier.size(48.dp),
            ) { Icon(Icons.Outlined.KeyboardArrowDown, stringResource(R.string.back_to_bottom)) }
        }
    }
}

@Composable
private fun ContextBoundary() {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        HorizontalDivider(Modifier.weight(1f))
        Text(
            stringResource(R.string.context_cleared),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        HorizontalDivider(Modifier.weight(1f))
    }
}

@Composable
private fun MessageItem(
    message: ChatMessage,
    highlighted: Boolean = false,
    generation: GenerationState?,
    assistantNickname: String,
    modelRemoteId: String?,
    avatar: String,
    avatarImage: ImageBitmap?,
    fontScale: Float,
    letterSpacing: Float,
    lineSpacing: Float,
    processExpandedByDefault: Boolean,
    isLatestAssistant: Boolean,
    onRegenerate: () -> Unit,
    bookmarked: Boolean,
    savedAsNote: Boolean,
    onBookmark: () -> Unit,
    onSaveNote: () -> Unit,
    attachments: List<MessageAttachment>,
    tts: TtsUiState?,
    playback: SpeechPlaybackState,
    onBranch: () -> Unit,
    onSpeak: () -> Unit,
    onPlay: (String) -> Unit,
    onKnowledgeCitation: (Long) -> Unit,
) {
    val isUser = message.role == "user"
    val clipboard = LocalClipboardManager.current
    val metadata = remember(message.metadata) {
        message.assistantMetadata(xyz.mek030399.tokenflow.data.DirectApiTransport.defaultJson)
    }
    val assistantIdentity = metadata.assistantIdentity
    val displayedAssistantNickname = (assistantIdentity?.nickname ?: assistantNickname)
        .trim()
        .ifBlank { DEFAULT_ASSISTANT_NICKNAME }
    val displayedModelRemoteId = (if (assistantIdentity == null) modelRemoteId else assistantIdentity.remoteModelId)
        ?.trim()
        ?.takeIf(String::isNotEmpty)
    val events = generation?.events?.takeIf { it.isNotEmpty() } ?: metadata.events
    val sourceEvents = events.filter { it.type == "tool_completed" && it.name in setOf("web_search", "read_url") }
    val webLinkTitles = remember(sourceEvents) { sourceLinkTitles(sourceEvents) }
    val knowledgeCitations = allowedAssistantKnowledgeCitations(
        persisted = metadata.knowledgeCitations,
        liveEvents = generation?.events.orEmpty(),
    )
    val usage = generation?.usage?.takeIf { it.totalTokens > 0 } ?: metadata.usage.toUsage()
    val generationActive = generation?.active == true
    val generationActivity = currentGenerationActivity(generation?.events.orEmpty(), generationActive)
    val streaming = !isUser && (message.status == "generating" || generationActive)
    val compactFooterHeight = with(LocalDensity.current) {
        maxOf(48.dp, MaterialTheme.typography.labelLarge.lineHeight.toDp())
    }
    var expanded by rememberSaveable(message.id) { mutableStateOf(processExpandedByDefault) }
    val messageColor by animateColorAsState(
        when {
            highlighted -> MaterialTheme.colorScheme.secondaryContainer
            isUser -> MaterialTheme.colorScheme.primaryContainer
            else -> MaterialTheme.colorScheme.surface
        },
        tween(160), label = "messageHighlight",
    )
    val messageBody: @Composable (Modifier) -> Unit = { modifier ->
        Surface(
            color = messageColor,
            shape = if (isUser) RoundedCornerShape(20.dp, 6.dp, 20.dp, 20.dp) else RoundedCornerShape(20.dp),
            modifier = modifier.testTag(UiTestTags.messageBody(message.id)),
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(if (isUser) 8.dp else 4.dp),
            ) {
                if (!isUser) {
                    BoxWithConstraints(
                        Modifier.fillMaxWidth().padding(bottom = 4.dp)
                            .testTag(UiTestTags.assistantMessageHeader(message.id)),
                    ) {
                        val stackActions = maxWidth < 242.dp + with(LocalDensity.current) { 64.sp.toDp() }
                        val identity: @Composable (Modifier) -> Unit = { modifier ->
                            Row(modifier.heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                                Avatar(
                                    avatar,
                                    avatarImage,
                                    Modifier.testTag(UiTestTags.ASSISTANT_MESSAGE_AVATAR),
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(
                                    modifier = Modifier.weight(1f)
                                        .padding(end = 4.dp)
                                        .testTag(UiTestTags.assistantMessageIdentity(message.id)),
                                ) {
                                    Text(
                                        text = displayedAssistantNickname,
                                        modifier = Modifier.testTag(UiTestTags.assistantMessageName(message.id)),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (displayedModelRemoteId != null) {
                                        Text(
                                            text = displayedModelRemoteId,
                                            modifier = Modifier.testTag(UiTestTags.assistantMessageModel(message.id)),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                        val actions: @Composable () -> Unit = {
                            Row(
                                modifier = Modifier.testTag(UiTestTags.assistantMessageActions(message.id)),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                IconButton(
                                    onClick = { clipboard.setText(AnnotatedString(message.content)) },
                                    modifier = Modifier.size(48.dp)
                                        .testTag(UiTestTags.COPY_ASSISTANT_MESSAGE),
                                ) {
                                    Icon(
                                        Icons.Outlined.ContentCopy,
                                        stringResource(R.string.copy),
                                        Modifier.size(19.dp),
                                    )
                                }
                                IconButton(
                                    onClick = onBookmark,
                                    modifier = Modifier.size(48.dp)
                                        .testTag(UiTestTags.assistantMessageBookmark(message.id)),
                                ) {
                                    Icon(
                                        Icons.Outlined.Bookmarks,
                                        stringResource(if (bookmarked) R.string.remove_bookmark else R.string.bookmark),
                                        Modifier.size(19.dp),
                                        tint = if (bookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                IconButton(onClick = onBranch, enabled = message.status == "completed", modifier = Modifier.size(48.dp)) {
                                    Icon(Icons.Outlined.CallSplit, stringResource(R.string.create_branch), Modifier.size(19.dp))
                                }
                                IconButton(onClick = onSaveNote, enabled = !savedAsNote, modifier = Modifier.size(48.dp)) {
                                    Icon(
                                        Icons.Outlined.NoteAlt,
                                        stringResource(if (savedAsNote) R.string.already_saved_as_note else R.string.save_as_note),
                                        Modifier.size(19.dp),
                                        tint = if (savedAsNote) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                        if (stackActions && !streaming) {
                            Column(horizontalAlignment = Alignment.End) {
                                identity(Modifier.fillMaxWidth())
                                actions()
                            }
                        } else {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                identity(Modifier.weight(1f))
                                if (!streaming) actions()
                            }
                        }
                    }
                }
                val density = LocalDensity.current
                CompositionLocalProvider(
                    LocalDensity provides Density(density.density, density.fontScale * fontScale),
                    LocalChatLetterSpacing provides letterSpacing.em,
                    LocalChatLineSpacing provides lineSpacing,
                ) {
                    if (isUser) {
                        val baseStyle = LocalTextStyle.current
                        SelectionContainer {
                            Text(
                                message.content,
                                style = baseStyle.copy(
                                    lineHeight = scaledChatLineHeight(
                                        baseStyle.fontSize,
                                        baseStyle.lineHeight,
                                        lineSpacing,
                                    ),
                                ),
                                letterSpacing = letterSpacing.em,
                            )
                        }
                    }
                    else if (message.content.isBlank()) {
                        if (streaming) GenerationStatus(
                            activity = generationActivity,
                            letterSpacing = letterSpacing,
                            animated = generationActive,
                        )
                    } else {
                        MarkdownContent(
                            markdown = message.content,
                            knowledgeCitations = knowledgeCitations,
                            onKnowledgeCitationClick = onKnowledgeCitation,
                            webLinkTitles = webLinkTitles,
                        )
                        if (generationActive && generationActivity != GenerationActivity.CALLING_MODEL) {
                            GenerationStatus(
                                activity = generationActivity,
                                letterSpacing = letterSpacing,
                                animated = true,
                            )
                        }
                    }
                }
                if (attachments.isNotEmpty()) AttachmentPreview(attachments)
                if (!isUser) {
                    cloudMessageStatus(metadata.cloudEnabled, events, generationActive)?.let { status ->
                        Text(
                            stringResource(status.label),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (status == CloudMessageStatus.FAILED || status == CloudMessageStatus.UNAVAILABLE)
                                MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.testTag("cloud_message_status_${message.id}"),
                        )
                    }
                }
                val speechReady = tts?.filePath != null
                if (!isUser && !streaming) {
                    Row(
                        modifier = Modifier.fillMaxWidth()
                            .height(compactFooterHeight)
                            .testTag(UiTestTags.PROCESS_TOKEN_ROW),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(
                            onClick = { expanded = !expanded },
                            modifier = Modifier.height(compactFooterHeight)
                                .widthIn(max = 96.dp)
                                .defaultMinSize(minWidth = 0.dp)
                                .testTag(UiTestTags.PROCESS_DETAILS),
                            contentPadding = PaddingValues(0.dp),
                        ) {
                            Icon(if (expanded) Icons.Outlined.Close else Icons.Outlined.Tune, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.process),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (usage.totalTokens > 0) {
                            val totalTokens = formatTokenCount(usage.totalTokens)
                            val inputTokens = formatTokenCount(usage.inputTokens)
                            val outputTokens = formatTokenCount(usage.outputTokens)
                            val cacheHitPercentage = usage.cacheHitPercentage
                            val cacheSummary = cacheHitPercentage?.let { percentage ->
                                stringResource(R.string.cache_hit_rate, percentage)
                            }
                            val tokenCount = formatTokenUsage(usage, cacheSummary)
                            val tokenDescription = if (cacheHitPercentage == null) {
                                stringResource(
                                    R.string.tokens_used_accessibility,
                                    totalTokens,
                                    inputTokens,
                                    outputTokens,
                                )
                            } else {
                                stringResource(
                                    R.string.tokens_used_with_cache_accessibility,
                                    totalTokens,
                                    inputTokens,
                                    outputTokens,
                                    cacheHitPercentage,
                                )
                            }
                            Text(
                                tokenCount,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.End,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                                    .padding(horizontal = 4.dp)
                                    .semantics { contentDescription = tokenDescription }
                                    .testTag(UiTestTags.TOKEN_USAGE),
                            )
                        } else {
                            Spacer(Modifier.weight(1f))
                        }
                        Row(
                            modifier = Modifier.testTag(UiTestTags.assistantMessageFooterActions(message.id)),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (!speechReady) IconButton(
                                onClick = onSpeak,
                                enabled = tts?.loading != true && message.status == "completed",
                                modifier = Modifier.size(48.dp).testTag(UiTestTags.SPEECH_ACTION),
                            ) {
                                if (tts?.loading == true) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                                else Icon(Icons.Outlined.VolumeUp, stringResource(R.string.generate_speech), Modifier.size(19.dp))
                            }
                            if (isLatestAssistant && message.status != "generating") IconButton(onClick = onRegenerate, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.Outlined.Refresh, stringResource(R.string.regenerate), Modifier.size(19.dp))
                            }
                        }
                    }
                    AnimatedVisibility(
                        visible = expanded,
                        enter = expandVertically(tween(200)) + fadeIn(tween(160)),
                        exit = shrinkVertically(tween(200)) + fadeOut(tween(160)),
                    ) { ProcessDetails(events, message.status, onKnowledgeCitation) }
                }
                if (!isUser && !streaming && speechReady) SpeechPlaybackBar(
                    loading = tts.loading,
                    playback = playback,
                    onPlay = { onPlay(tts.filePath) },
                )
                if (!isUser) tts?.error?.let { error ->
                    Text(error.resolve(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                }
                if (message.status == "failed" || message.status == "interrupted") {
                    Text(stringResource(if (message.status == "interrupted") R.string.response_interrupted else R.string.assistant_failed), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelMedium)
                    if (metadata.cloudEnabled && metadata.error.isNotBlank()) {
                        Text(cloudExecutionFailureText(metadata.error)?.resolve() ?: metadata.error.take(2_000),
                            color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
    if (isUser) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.Top,
        ) {
            messageBody(Modifier.widthIn(max = 760.dp).weight(1f, fill = false))
            Spacer(Modifier.width(10.dp))
            Avatar(avatar, avatarImage, Modifier.testTag(UiTestTags.USER_MESSAGE_AVATAR))
        }
    } else {
        messageBody(Modifier.widthIn(max = 760.dp).fillMaxWidth())
    }
}

internal enum class GenerationActivity {
    CALLING_MODEL,
    SEARCHING_WEB,
    READING_URL,
    SEARCHING_LOCAL_KNOWLEDGE,
    CALCULATING,
    CONVERTING_UNITS,
    CALLING_TOOL,
}

internal fun currentGenerationActivity(
    events: List<ProcessEvent>,
    generationActive: Boolean,
): GenerationActivity {
    if (!generationActive) return GenerationActivity.CALLING_MODEL

    val activeCalls = linkedMapOf<String, ProcessEvent>()
    events.forEach { event ->
        when (event.type) {
            "tool_started" -> {
                activeCalls.remove(event.id)
                activeCalls[event.id] = event
            }
            "tool_completed", "tool_failed" -> activeCalls.remove(event.id)
        }
    }
    return when (activeCalls.values.lastOrNull()?.name) {
        null -> GenerationActivity.CALLING_MODEL
        "web_search" -> GenerationActivity.SEARCHING_WEB
        "read_url" -> GenerationActivity.READING_URL
        "search_knowledge" -> GenerationActivity.SEARCHING_LOCAL_KNOWLEDGE
        "calculate" -> GenerationActivity.CALCULATING
        "convert_units" -> GenerationActivity.CONVERTING_UNITS
        else -> GenerationActivity.CALLING_TOOL
    }
}

@Composable
internal fun GenerationStatus(
    activity: GenerationActivity,
    letterSpacing: Float,
    animated: Boolean,
) {
    val label = when (activity) {
        GenerationActivity.CALLING_MODEL -> stringResource(R.string.calling_model)
        GenerationActivity.SEARCHING_WEB -> stringResource(R.string.searching_web)
        GenerationActivity.READING_URL -> stringResource(R.string.reading_url)
        GenerationActivity.SEARCHING_LOCAL_KNOWLEDGE -> stringResource(R.string.searching_local_knowledge)
        GenerationActivity.CALCULATING -> stringResource(R.string.calculating)
        GenerationActivity.CONVERTING_UNITS -> stringResource(R.string.converting_units)
        GenerationActivity.CALLING_TOOL -> stringResource(R.string.calling_tool)
    }
    val icon = when (activity) {
        GenerationActivity.CALLING_MODEL -> Icons.Outlined.SmartToy
        GenerationActivity.SEARCHING_WEB -> Icons.Outlined.Public
        GenerationActivity.READING_URL -> Icons.Outlined.Link
        GenerationActivity.SEARCHING_LOCAL_KNOWLEDGE -> Icons.Outlined.FolderOpen
        GenerationActivity.CALCULATING -> Icons.Outlined.Calculate
        GenerationActivity.CONVERTING_UNITS -> Icons.Outlined.Straighten
        GenerationActivity.CALLING_TOOL -> Icons.Outlined.Build
    }
    val contentColor = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier = Modifier
            .testTag(UiTestTags.GENERATION_STATUS)
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier
                .size(16.dp)
                .testTag(UiTestTags.GENERATION_STATUS_ICON_PREFIX + activity.name.lowercase()),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = contentColor,
            letterSpacing = letterSpacing.em,
            modifier = Modifier.weight(1f, fill = false),
        )
        if (animated) GenerationWaitingDots(contentColor)
    }
}

@Composable
private fun GenerationWaitingDots(color: Color) {
    val transition = rememberInfiniteTransition(label = "generation_status_dots")
    Row(
        modifier = Modifier
            .size(width = 18.dp, height = 12.dp)
            .testTag(UiTestTags.GENERATION_STATUS_ANIMATION),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(3) { index ->
            val pulse by transition.animateFloat(
                initialValue = 0.35f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 600, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse,
                    initialStartOffset = StartOffset(
                        offsetMillis = index * 160,
                        offsetType = StartOffsetType.FastForward,
                    ),
                ),
                label = "generation_status_dot_$index",
            )
            Box(
                Modifier
                    .size(4.dp)
                    .graphicsLayer {
                        alpha = pulse
                        scaleX = 0.8f + pulse * 0.2f
                        scaleY = 0.8f + pulse * 0.2f
                    }
                    .background(color, CircleShape),
            )
        }
    }
}

internal fun allowedAssistantKnowledgeCitations(
    persisted: List<KnowledgeCitation>,
    liveEvents: List<ProcessEvent>,
): List<KnowledgeCitation> = buildList {
    addAll(persisted)
    liveEvents.asSequence()
        .filter { event -> event.type == "tool_completed" || event.type == "tool_failed" }
        .flatMap { event -> event.knowledgeCitations.asSequence() }
        .forEach(::add)
}.distinctBy { citation -> citation.chunkId }

@Composable
private fun SpeechPlaybackBar(
    loading: Boolean,
    playback: SpeechPlaybackState,
    onPlay: () -> Unit,
) {
    val playing = playback.phase == SpeechPlaybackPhase.PLAYING
    val preparing = playback.phase == SpeechPlaybackPhase.PREPARING
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag(UiTestTags.SPEECH_CONTROLS),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onPlay,
                enabled = !loading && !preparing,
                modifier = Modifier.size(48.dp),
            ) {
                if (preparing) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                else Icon(
                    if (playing) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                    stringResource(if (playing) R.string.pause_speech else R.string.play_speech),
                    Modifier.size(18.dp),
                )
            }
            Text(
                when {
                    loading -> stringResource(R.string.generating_speech)
                    preparing -> stringResource(R.string.preparing_speech)
                    playing -> stringResource(R.string.playing_speech)
                    else -> stringResource(R.string.speech_ready)
                },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            if (playback.durationMs > 0) Text(
                formatAudioDuration(playback.durationMs),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(end = 8.dp),
            )
        }
    }
}

internal fun formatTokenCount(tokens: Long): String {
    val safe = tokens.coerceAtLeast(0)
    if (safe < 1_000) return safe.toString()
    val tenths = safe / 100 + if (safe % 100 >= 50) 1 else 0
    return if (tenths % 10L == 0L) "${tenths / 10}K" else "${tenths / 10}.${tenths % 10}K"
}

internal fun formatTokenUsage(
    usage: xyz.mek030399.tokenflow.data.Usage,
    cacheSummary: String? = null,
): String {
    val tokenSummary =
        "${formatTokenCount(usage.totalTokens)}↑${formatTokenCount(usage.inputTokens)}↓${formatTokenCount(usage.outputTokens)}"
    return cacheSummary?.let { "$tokenSummary · $it" } ?: tokenSummary
}

private fun formatAudioDuration(durationMs: Long): String {
    val totalSeconds = (durationMs.coerceAtLeast(0) + 500) / 1_000
    return "${totalSeconds / 60}:${(totalSeconds % 60).toString().padStart(2, '0')}"
}

@Composable
private fun Avatar(value: String, image: ImageBitmap?, modifier: Modifier = Modifier, size: Dp = 36.dp) {
    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer, modifier = modifier.size(size).aspectRatio(1f).clip(CircleShape)) {
        if (image != null) Image(image, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        else Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text(value.take(2), style = MaterialTheme.typography.labelMedium) }
    }
}

@Composable
internal fun AppLogo(size: Dp) {
    val logoResource = if (LocalTokenFlowDarkTheme.current) {
        R.drawable.tokenflow_logo
    } else {
        R.drawable.tokenflow_logo_on_light
    }
    Image(painterResource(logoResource), null, Modifier.size(size), contentScale = ContentScale.Fit)
}

@Composable
private fun ProcessDetails(
    events: List<ProcessEvent>,
    messageStatus: String,
    onKnowledgeCitation: (Long) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (events.isEmpty()) {
            Text(
                stringResource(if (messageStatus == "generating") R.string.calling_model else R.string.no_process_details),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        events.forEach { event ->
            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        when (event.type) {
                            "context_compression" -> stringResource(R.string.compressing_context)
                            "context_compressed" -> stringResource(R.string.context_compressed)
                            "thinking" -> stringResource(R.string.thinking)
                            "tool_started" -> if (event.name == "read_url") stringResource(R.string.read_url_validating) else "${event.name} · ${stringResource(R.string.tool_started)}"
                            "tool_completed" -> if (event.name == "read_url") stringResource(R.string.read_url_success) else "${event.name} · ${stringResource(R.string.tool_completed)}"
                            "tool_failed" -> if (event.name == "read_url") stringResource(R.string.read_url_failed) else "${event.name} · ${stringResource(R.string.tool_failed)}"
                            "infoflow_fallback" -> stringResource(R.string.infoflow_fallback)
                            "infoflow_rendered" -> stringResource(R.string.infoflow_rendered)
                            "infoflow_success" -> stringResource(R.string.infoflow_success)
                            "knowledge_retrieval" -> when (event.messageKey) {
                                "knowledge_retrieval_hits" -> stringResource(R.string.knowledge_retrieval_hits, event.knowledgeCitations.size)
                                "knowledge_retrieval_empty" -> stringResource(R.string.knowledge_retrieval_empty)
                                "knowledge_retrieval_failed" -> stringResource(R.string.knowledge_retrieval_failed)
                                "knowledge_manual_loaded" -> stringResource(R.string.knowledge_manual_loaded, event.knowledgeCitations.size)
                                "knowledge_reused" -> stringResource(R.string.knowledge_reused, event.knowledgeCitations.size)
                                else -> event.message
                            }
                            else -> if (event.messageKey == "retrying") stringResource(R.string.retrying, event.attempt, event.maxAttempts) else event.message
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    event.usage?.let { Text(stringResource(R.string.context_summary_usage, it.inputTokens, it.outputTokens), style = MaterialTheme.typography.bodySmall) }
                    if (event.knowledgeCitations.isNotEmpty()) {
                        MarkdownContent(
                            markdown = event.knowledgeCitations.joinToString("  \n") { it.marker },
                            knowledgeCitations = event.knowledgeCitations,
                            onKnowledgeCitationClick = onKnowledgeCitation,
                        )
                    } else {
                        val body = event.content.ifBlank { event.result.ifBlank { event.arguments } }
                        if (body.isNotBlank()) SelectionContainer { LinkedPlainText(body) }
                    }
                }
            }
        }
    }
}

@Composable
private fun KnowledgeSourcePreviewDialog(snippet: KnowledgeSnippet, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag(UiTestTags.KNOWLEDGE_SOURCE_PREVIEW),
        icon = { Icon(Icons.Outlined.FolderOpen, null) },
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(stringResource(R.string.knowledge_source_preview), style = MaterialTheme.typography.labelLarge)
                Text(snippet.documentName, style = MaterialTheme.typography.titleMedium)
            }
        },
        text = {
            Column(
                Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    stringResource(R.string.knowledge_source_chunk, snippet.position + 1),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                SelectionContainer { Text(snippet.text, style = MaterialTheme.typography.bodyMedium) }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) } },
    )
}

private val plainHttpUrl = Regex("""https?://[^\s\"'<>]+""", RegexOption.IGNORE_CASE)

internal fun trimTrailingUrlPunctuation(value: String): String {
    var end = value.length
    while (end > 0) {
        when (val trailing = value[end - 1]) {
            '.', ',', ';', ':' -> end--
            ')', ']', '}' -> {
                val opening = when (trailing) {
                    ')' -> '('
                    ']' -> '['
                    else -> '{'
                }
                val candidate = value.substring(0, end)
                if (candidate.count { it == trailing } > candidate.count { it == opening }) end-- else break
            }
            else -> break
        }
    }
    return value.substring(0, end)
}

internal fun annotatePlainUrls(value: String, linkColor: Color = Color.Unspecified): AnnotatedString = buildAnnotatedString {
    var cursor = 0
    plainHttpUrl.findAll(value).forEach { match ->
        val url = trimTrailingUrlPunctuation(match.value)
        if (url.isEmpty() || !isSafeHttpUrl(url)) return@forEach
        append(value.substring(cursor, match.range.first))
        pushStringAnnotation("URL", url)
        pushStyle(SpanStyle(
            color = linkColor,
            textDecoration = TextDecoration.Underline,
        ))
        append(url)
        pop()
        pop()
        append(match.value.substring(url.length))
        cursor = match.range.last + 1
    }
    append(value.substring(cursor))
}

@Composable
internal fun LinkedPlainText(value: String) {
    val linkColor = MaterialTheme.colorScheme.primary
    val text = remember(value, linkColor) { annotatePlainUrls(value, linkColor) }
    val uriHandler = LocalUriHandler.current
    @Suppress("DEPRECATION")
    ClickableText(
        text = text,
        style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurface),
        onClick = { offset ->
            text.getStringAnnotations("URL", offset, offset).firstOrNull()?.item?.let { url ->
                runCatching { uriHandler.openUri(url) }
            }
        },
    )
}

internal enum class CloudMessageStatus(val label: Int) {
    NOT_CALLED(R.string.cloud_execution_not_called),
    RUNNING(R.string.cloud_execution_running),
    CALLED(R.string.cloud_execution_called),
    FAILED(R.string.cloud_execution_failed),
    UNAVAILABLE(R.string.cloud_execution_unavailable),
    INTERRUPTED(R.string.cloud_execution_interrupted),
}

internal fun cloudMessageStatus(cloudEnabled: Boolean, events: List<ProcessEvent>, generating: Boolean): CloudMessageStatus? {
    val dispatched = events.filter { it.cloudDispatched && it.type in setOf("tool_completed", "tool_failed") }
    val startedCalls = events.filter { it.cloudTool && it.type == "tool_started" }
    val availability = events.lastOrNull { it.type == "cloud_availability" }
    if (!cloudEnabled && availability == null && dispatched.isEmpty() && startedCalls.isEmpty()) return null
    val pending = startedCalls.any { started ->
        events.none { it.id == started.id && it.type in setOf("tool_completed", "tool_failed") }
    }
    return when {
        generating && pending -> CloudMessageStatus.RUNNING
        pending -> CloudMessageStatus.INTERRUPTED
        dispatched.any { it.type == "tool_failed" || (it.type == "tool_completed" && it.ok == false) } -> CloudMessageStatus.FAILED
        dispatched.any { it.type == "tool_completed" && it.ok != false } -> CloudMessageStatus.CALLED
        availability?.ok == false -> CloudMessageStatus.UNAVAILABLE
        else -> CloudMessageStatus.NOT_CALLED
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun Composer(
    state: AppUiState,
    onTextChanged: (String) -> Unit,
    onAttachments: (List<PendingAttachment>) -> Unit,
    onRemoveAttachment: (String) -> Unit,
    onCameraFailure: () -> Unit,
    onDraftRecoveryConsumed: (String) -> Unit,
    onSend: (String) -> Boolean,
    onStop: () -> Unit,
) {
    val value = state.composerText
    var attachmentMenu by remember(state.activeConversationId) { mutableStateOf(false) }
    var notePicker by remember(state.activeConversationId) { mutableStateOf(false) }
    var cameraCapturePath by rememberSaveable { mutableStateOf<String?>(null) }
    var cameraProcessing by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val cameraStore = remember(context.applicationContext) { CameraCaptureStore(context.applicationContext) }
    val draftRecovery = state.composerDraftRecovery
    if (draftRecovery != null && draftRecovery.conversationId == state.activeConversationId) {
        LaunchedEffect(draftRecovery.requestId, value) {
            if (value.isEmpty()) {
                onTextChanged(draftRecovery.content)
            }
            if (value == draftRecovery.content) onDraftRecoveryConsumed(draftRecovery.requestId)
        }
    }
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(5)) { uris ->
        onAttachments(uris.mapNotNull { pendingAttachment(context, it) })
    }
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        onAttachments(uris.mapNotNull { pendingAttachment(context, it) })
    }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { captured ->
        val path = cameraCapturePath
        cameraCapturePath = null
        if (!captured || path == null) {
            cameraStore.cancelCapture(path)
        } else {
            cameraProcessing = true
            scope.launch {
                runCatching { cameraStore.finishCapture(path) }
                    .onSuccess { attachment ->
                        if (state.pendingAttachments.size < 5) onAttachments(listOf(attachment))
                        else cameraStore.cancelCapture(attachment.appOwnedDraftPath)
                    }
                    .onFailure { onCameraFailure() }
                cameraProcessing = false
            }
        }
    }
    key(state.activeConversationId) {
        ComposerPanel(
            value = value,
            onTextChanged = onTextChanged,
            attachments = state.pendingAttachments,
            onRemoveAttachment = onRemoveAttachment,
            onAddAttachment = { attachmentMenu = true },
            generating = state.activeGeneration?.active == true,
            processing = cameraProcessing,
            canSend = !state.settingsPending,
            onSend = onSend,
            onStop = onStop,
        )
    }
    if (attachmentMenu) ModalBottomSheet(
        onDismissRequest = { attachmentMenu = false },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(stringResource(R.string.add_attachment), style = MaterialTheme.typography.titleLarge)
            AttachmentAction(Icons.Outlined.PhotoCamera, stringResource(R.string.take_photo), Modifier.testTag(UiTestTags.TAKE_PHOTO)) {
                attachmentMenu = false
                var path: String? = null
                runCatching {
                    val target = cameraStore.createCapture()
                    path = target.path
                    cameraCapturePath = target.path
                    camera.launch(target.uri)
                }.onFailure {
                    cameraStore.cancelCapture(path)
                    cameraCapturePath = null
                    onCameraFailure()
                }
            }
            AttachmentAction(Icons.Outlined.AddAPhoto, stringResource(R.string.choose_images)) {
                attachmentMenu = false
                imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }
            AttachmentAction(Icons.Outlined.AttachFile, stringResource(R.string.choose_files)) {
                attachmentMenu = false
                filePicker.launch(arrayOf("text/*", "application/json", "application/xml", "application/pdf", "application/msword", "application/vnd.openxmlformats-officedocument.wordprocessingml.document", "application/vnd.ms-excel", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
            }
            AttachmentAction(Icons.Outlined.NoteAlt, stringResource(R.string.import_note)) {
                attachmentMenu = false
                notePicker = true
            }
            TextButton(onClick = { attachmentMenu = false }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.cancel))
            }
        }
    }
    if (notePicker) AlertDialog(
        onDismissRequest = { notePicker = false },
        title = { Text(stringResource(R.string.choose_note)) },
        text = {
            if (state.notes.isEmpty()) {
                Text(stringResource(R.string.no_notes_to_import))
            } else {
                LazyColumn(Modifier.fillMaxWidth().heightIn(max = 420.dp)) {
                    items(state.notes, key = { it.id }) { note ->
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 52.dp).clickable {
                                notePicker = false
                                val snapshot = note.body
                                onAttachments(listOf(PendingAttachment(
                                    uri = "note://${note.id}",
                                    displayName = noteAttachmentName(note.title),
                                    mimeType = "text/markdown",
                                    sizeBytes = snapshot.toByteArray(Charsets.UTF_8).size.toLong(),
                                    origin = PendingAttachmentOrigin.NOTE,
                                    inlineText = snapshot,
                                )))
                            }.padding(vertical = 12.dp)
                                .testTag(UiTestTags.noteImportItem(note.id)),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Outlined.NoteAlt, null)
                            Text(
                                text = note.title,
                                modifier = Modifier.padding(start = 12.dp)
                                    .weight(1f)
                                    .testTag(UiTestTags.noteImportTitle(note.id)),
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = { notePicker = false }) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun AttachmentAction(icon: ImageVector, label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(
            Modifier.heightIn(min = 56.dp).padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
private fun ComposerPanel(
    value: String,
    onTextChanged: (String) -> Unit,
    attachments: List<PendingAttachment>,
    onRemoveAttachment: (String) -> Unit,
    onAddAttachment: () -> Unit,
    generating: Boolean,
    processing: Boolean,
    canSend: Boolean,
    onSend: (String) -> Boolean,
    onStop: () -> Unit,
) {
    val focus = LocalFocusManager.current
    val interactions = remember { MutableInteractionSource() }
    val focused by interactions.collectIsFocusedAsState()
    var expanded by rememberSaveable { mutableStateOf(false) }
    var multiline by remember { mutableStateOf(false) }
    // The view model owns draft text. Keep selection and IME composition local to this editor instance.
    var input by remember { mutableStateOf(TextFieldValue(value, TextRange(value.length))) }
    val editorValue = if (input.text == value) input else TextFieldValue(value, TextRange(value.length))
    SideEffect { if (input.text != value) input = editorValue }
    BackHandler(enabled = expanded) { expanded = false }

    val colors = MaterialTheme.colorScheme
    val border by animateColorAsState(if (focused) colors.primary else colors.outline, tween(160), label = "composerBorder")
    val borderWidth by animateDpAsState(if (focused) 2.dp else 1.dp, tween(160), label = "composerStroke")
    val fill by animateColorAsState(
        if (focused) colors.surfaceContainerLowest else colors.surfaceContainer, tween(160), label = "composerFill",
    )
    val actionColor by animateColorAsState(if (generating) colors.error else colors.primary, tween(180), label = "sendColor")
    val actionDescription = stringResource(if (generating) R.string.stop else R.string.send)
    val hint = stringResource(R.string.message_hint)
    val showExpand = expanded || (multiline && value.isNotEmpty())
    BoxWithConstraints(
        Modifier.fillMaxWidth().background(colors.background)
            .navigationBarsPadding().imePadding().padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        val available = maxHeight - 16.dp - if (attachments.isEmpty()) 0.dp else 56.dp
        val expandedHeight = (available - 56.dp).coerceAtLeast(48.dp)
        val compactLimit = (available * .65f).coerceAtLeast(48.dp)
        Surface(
            modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = fill,
            border = BorderStroke(borderWidth, border),
        ) {
            Column(
                Modifier.fillMaxWidth().padding(8.dp)
                    .animateContentSize(animationSpec = tween(200), alignment = Alignment.BottomCenter),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (attachments.isNotEmpty()) Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    attachments.forEach { attachment ->
                        Surface(shape = MaterialTheme.shapes.medium, color = colors.surfaceContainerHigh) {
                            Row(Modifier.padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.AttachFile, null, Modifier.size(18.dp), tint = colors.primary)
                                Text(
                                    attachment.displayName,
                                    Modifier.padding(start = 6.dp).widthIn(max = 160.dp),
                                    maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelLarge,
                                )
                                IconButton(onClick = { onRemoveAttachment(attachment.uri) }, modifier = Modifier.size(48.dp)) {
                                    Icon(Icons.Outlined.Close, stringResource(R.string.remove), Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
                Box(Modifier.fillMaxWidth()) {
                    // Never swap text fields on expansion. The focused node, input connection and selection survive.
                    val stackActions = showExpand && !expanded && available >= 96.dp
                    val editorBounds = if (expanded) {
                        Modifier.padding(start = 10.dp, end = 10.dp, top = 4.dp, bottom = 52.dp).height(expandedHeight)
                    } else {
                        Modifier.align(Alignment.CenterStart)
                            .padding(start = 52.dp, end = if (showExpand && !stackActions) 100.dp else 52.dp)
                            .heightIn(min = 48.dp, max = compactLimit)
                    }
                    BasicTextField(
                        value = editorValue,
                        onValueChange = { next ->
                            input = next
                            if (next.text != value) onTextChanged(next.text)
                        },
                        interactionSource = interactions,
                        enabled = !generating,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.onSurface),
                        cursorBrush = SolidColor(colors.primary),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Default),
                        minLines = 1,
                        maxLines = if (expanded) Int.MAX_VALUE else 6,
                        onTextLayout = { if (!expanded) multiline = it.lineCount > 1 },
                        modifier = editorBounds.fillMaxWidth().testTag(UiTestTags.MESSAGE_INPUT)
                            .semantics { if (value.isEmpty()) contentDescription = hint },
                        decorationBox = { inner ->
                            Box(
                                Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).padding(vertical = 4.dp),
                                contentAlignment = if (expanded) Alignment.TopStart else Alignment.CenterStart,
                            ) {
                                if (value.isEmpty()) Text(
                                    hint, modifier = Modifier.clearAndSetSemantics {},
                                    color = colors.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodyLarge,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                                )
                                inner()
                            }
                        },
                    )
                    IconButton(
                        onClick = onAddAttachment,
                        enabled = !generating && !processing && attachments.size < 5,
                        modifier = Modifier.align(Alignment.BottomStart).size(48.dp),
                    ) {
                        if (processing) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                        else Icon(Icons.Outlined.AttachFile, stringResource(R.string.add_attachment))
                    }
                    Box(
                        Modifier.align(Alignment.BottomEnd).size(
                            width = if (showExpand && !stackActions) 96.dp else 48.dp,
                            height = if (stackActions) 96.dp else 48.dp,
                        ),
                    ) {
                        if (showExpand) IconButton(
                            onClick = { expanded = !expanded },
                            modifier = Modifier.align(Alignment.TopStart).size(48.dp).testTag("composer_expand"),
                        ) {
                            Icon(
                                if (expanded) Icons.Outlined.FullscreenExit else Icons.Outlined.Fullscreen,
                                stringResource(if (expanded) R.string.chat_collapse_editor else R.string.chat_expand_editor),
                            )
                        }
                        FilledIconButton(
                            onClick = {
                                if (generating) onStop()
                                else if (onSend(value)) {
                                    expanded = false
                                    focus.clearFocus()
                                }
                            },
                            enabled = generating || (!processing && canSend && (value.isNotBlank() || attachments.isNotEmpty())),
                            modifier = Modifier.align(Alignment.BottomEnd).size(48.dp).testTag(UiTestTags.MESSAGE_ACTION)
                                .semantics { contentDescription = actionDescription },
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = actionColor, contentColor = if (generating) colors.onError else colors.onPrimary,
                            ),
                        ) {
                            Crossfade(generating, animationSpec = tween(180), label = "sendAction") { stopping ->
                                Icon(if (stopping) Icons.Outlined.Stop else Icons.AutoMirrored.Outlined.Send, null, Modifier.size(22.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

internal fun noteAttachmentName(title: String): String {
    return markdownNoteFileName(title)
}

@Composable
private fun AttachmentPreview(attachments: List<MessageAttachment>) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        attachments.forEach { attachment ->
            if (attachment.kind == xyz.mek030399.tokenflow.data.AttachmentKind.IMAGE) {
                val bitmap by produceState<ImageBitmap?>(null, attachment.storedPath) {
                    value = withContext(Dispatchers.IO) { BitmapFactory.decodeFile(attachment.storedPath)?.asImageBitmap() }
                }
                bitmap?.let { image ->
                    Image(
                        image,
                        attachment.fileName,
                        Modifier.fillMaxWidth().heightIn(max = 240.dp).clip(RoundedCornerShape(14.dp)),
                        contentScale = ContentScale.Fit,
                    )
                }
            } else Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.AttachFile, null, Modifier.size(18.dp))
                    Column(Modifier.padding(start = 8.dp).weight(1f)) {
                        Text(attachment.fileName, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelMedium)
                        Text("${attachment.mimeType} · ${formatBytes(attachment.sizeBytes)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

private fun pendingAttachment(context: android.content.Context, uri: Uri): PendingAttachment? = runCatching {
    // SAF and the system photo picker can retain read access for persisted composer drafts.
    runCatching { context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }
    var name = uri.lastPathSegment?.substringAfterLast('/').orEmpty().ifBlank { "attachment" }
    var size = -1L
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) {
            cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME).takeIf { it >= 0 }?.let { name = cursor.getString(it) ?: name }
            cursor.getColumnIndex(OpenableColumns.SIZE).takeIf { it >= 0 }?.let { if (!cursor.isNull(it)) size = cursor.getLong(it) }
        }
    }
    PendingAttachment(uri.toString(), name, context.contentResolver.getType(uri).orEmpty().ifBlank { "application/octet-stream" }, size)
}.getOrNull()

private fun formatBytes(value: Long): String = when {
    value < 0 -> "—"
    value < 1024 -> "$value B"
    value < 1024 * 1024 -> "${value / 1024} KiB"
    else -> "%.1f MiB".format(value / (1024.0 * 1024.0))
}

@Composable
private fun ToolsDialog(
    state: AppUiState,
    onDismiss: () -> Unit,
    onCloudConfiguration: () -> Unit,
    onSave: (Boolean, Boolean, Boolean, Boolean, Boolean, String?) -> Unit,
) {
    val readyCloudServers = state.cloudServers.filter { it.keyConfigured && it.hostKeyFingerprint != null }
    var search by remember { mutableStateOf(state.enableSearch) }
    var read by remember { mutableStateOf(state.enableRead) }
    var knowledge by remember { mutableStateOf(state.enableKnowledge) }
    var process by remember { mutableStateOf(state.showProcess) }
    var cloud by remember { mutableStateOf(state.config.enableInfiniteCloud && readyCloudServers.isNotEmpty()) }
    var cloudServerId by remember {
        mutableStateOf(
            state.config.cloudServerId?.takeIf { configured -> readyCloudServers.any { it.id == configured } }
                ?: readyCloudServers.firstOrNull()?.id,
        )
    }
    TokenFlowEditor(
        title = stringResource(R.string.tools),
        onDismiss = onDismiss,
        actions = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
            Button(
                onClick = { onSave(search, read, knowledge, process, cloud, cloudServerId) },
                enabled = !state.settingsPending && (!cloud || readyCloudServers.any { it.id == cloudServerId }),
            ) { Text(stringResource(R.string.save)) }
        },
    ) {
        TokenFlowSection(stringResource(R.string.chat_tools_sources)) {
            TokenFlowSwitchRow(
                stringResource(R.string.search_web), search, enabled = state.exaConfigured,
                description = if (!state.exaConfigured) stringResource(R.string.exa_required) else null,
            ) { search = it }
            TokenFlowSwitchRow(stringResource(R.string.read_web), read) { read = it }
            val knowledgeReady = state.knowledgeDocuments.any { it.status == "ready" }
            TokenFlowSwitchRow(
                stringResource(R.string.enable_knowledge), knowledge, enabled = knowledgeReady,
                description = if (!knowledgeReady) stringResource(R.string.chat_knowledge_required) else null,
            ) { knowledge = it }
            TokenFlowSwitchRow(stringResource(R.string.expand_process_default), process) { process = it }
        }
        TokenFlowSection(stringResource(R.string.infinite_cloud)) {
            TokenFlowSwitchRow(stringResource(R.string.chat_enable_cloud), cloud, enabled = readyCloudServers.isNotEmpty()) { enabled ->
                cloud = enabled
                if (enabled && cloudServerId == null) cloudServerId = readyCloudServers.firstOrNull()?.id
            }
            AnimatedVisibility(
                visible = cloud,
                enter = expandVertically(tween(200)) + fadeIn(tween(160)),
                exit = shrinkVertically(tween(200)) + fadeOut(tween(160)),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CloudServerField(readyCloudServers, cloudServerId) { cloudServerId = it }
                    Text(
                        stringResource(
                            if (state.config.maxToolCalls <= 0) R.string.cloud_execution_budget_zero
                            else R.string.cloud_execution_auto,
                        ),
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (readyCloudServers.isEmpty()) {
                TextButton(onClick = onCloudConfiguration) { Text(stringResource(R.string.cloud_execution_server_unavailable)) }
            }
            if (state.toolSettingsPending) {
                Text(stringResource(R.string.cloud_execution_settings_saving), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun ChatModelPicker(
    state: AppUiState,
    config: ConversationConfig,
    onDismiss: () -> Unit,
    onSelect: (String?) -> Unit,
) {
    val default = state.models.firstOrNull { it.id == state.globalSettings.defaultModelId }
    val follow = PickerOption(
        id = "", label = stringResource(R.string.follow_global),
        detail = default?.displayName ?: stringResource(R.string.error_model_unavailable),
        enabled = default != null,
    )
    TokenFlowPicker(
        title = stringResource(R.string.select_model),
        options = listOf(follow) + modelPickerOptions(state),
        selectedId = if (config.modelMode == SettingMode.INHERIT) follow.id else config.model,
        onDismiss = onDismiss,
    ) { id -> onSelect(id.takeIf(String::isNotEmpty)) }
}

@Composable
private fun SettingsDialog(
    state: AppUiState,
    initial: ConversationConfig,
    avatars: LocalAvatarImages,
    chatFontScale: Float,
    onFontScale: (Float) -> Unit,
    chatLetterSpacing: Float,
    onLetterSpacing: (Float) -> Unit,
    chatLineSpacing: Float,
    onLineSpacing: (Float) -> Unit,
    onAvatarSelected: (LocalAvatarKind, Uri) -> Unit,
    onAvatarRemoved: (LocalAvatarKind) -> Unit,
    onDismiss: () -> Unit,
    onSave: (ConversationConfig) -> Unit,
) {
    var draft by remember(initial) { mutableStateOf(initial) }
    var modelMenu by remember { mutableStateOf(false) }
    var templateMenu by remember { mutableStateOf(false) }
    var pendingTemplate by remember { mutableStateOf<PromptTemplate?>(null) }
    val effectiveModelId = if (draft.modelMode == SettingMode.INHERIT) state.globalSettings.defaultModelId else draft.model
    val effectivePrompt = if (draft.systemPromptMode == SettingMode.INHERIT) state.globalSettings.systemPrompt else draft.systemPrompt
    val selectedModel = state.models.firstOrNull { it.id == effectiveModelId }
    val chinese = Locale.current.language == "zh"
    val activeTemplate = SystemPrompts.templates.firstOrNull { it.content == effectivePrompt }
    fun templateTitle(template: PromptTemplate) = if (chinese) template.titleZh else template.titleEn
    TokenFlowEditor(
        title = stringResource(R.string.settings),
        onDismiss = onDismiss,
        actions = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
            Button(onClick = { onSave(draft) }, enabled = state.canChangeModel) { Text(stringResource(R.string.save)) }
        },
    ) {
        if (!state.canChangeModel) Text(stringResource(R.string.wait_for_response), color = MaterialTheme.colorScheme.onSurfaceVariant)
        TokenFlowSection(stringResource(R.string.chat_response_settings)) {
            val modelLabel = selectedModel?.displayName ?: stringResource(R.string.select_model)
            TokenFlowSelectField(
                label = stringResource(R.string.model),
                value = if (draft.modelMode == SettingMode.INHERIT) stringResource(R.string.chat_using_default, modelLabel) else modelLabel,
                enabled = state.canChangeModel,
            ) { modelMenu = true }
            Text(stringResource(R.string.thinking_effort), style = MaterialTheme.typography.labelLarge)
            val efforts = listOf("off", "low", "medium", "high")
            TokenFlowSegmentedControl(
                options = efforts.map { thinkingEffortLabel(it) },
                selectedIndex = efforts.indexOf(draft.thinkingEffort),
            ) { draft = draft.copy(thinkingEffort = efforts[it]) }
            Text("${stringResource(R.string.max_tool_calls)}: ${draft.maxToolCalls}")
            Slider(value = draft.maxToolCalls.toFloat(), onValueChange = { draft = draft.copy(maxToolCalls = it.roundToInt()) }, valueRange = 0f..20f, steps = 19)
        }
        TokenFlowSection(stringResource(R.string.system_prompt)) {
            TokenFlowSwitchRow(stringResource(R.string.follow_global), draft.systemPromptMode == SettingMode.INHERIT) { inherit ->
                draft = if (inherit) draft.copy(systemPromptMode = SettingMode.INHERIT)
                else draft.copy(systemPromptMode = SettingMode.OVERRIDE, systemPrompt = state.globalSettings.systemPrompt)
            }
            TokenFlowSelectField(
                label = stringResource(R.string.prompt_template),
                value = activeTemplate?.let(::templateTitle) ?: stringResource(R.string.choose_template),
            ) { templateMenu = true }
            SystemPromptEditorEntry(
                value = effectivePrompt,
                onValueChange = { draft = draft.copy(systemPrompt = it, systemPromptMode = SettingMode.OVERRIDE) },
                editable = draft.systemPromptMode == SettingMode.OVERRIDE,
                modifier = Modifier.testTag(UiTestTags.CHAT_SYSTEM_PROMPT),
            )
        }
        TokenFlowSection(stringResource(R.string.chat_participants)) {
            TokenFlowTextField(value = draft.nickname, onValueChange = { draft = draft.copy(nickname = it) }, label = { Text(stringResource(R.string.nickname)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Text(stringResource(R.string.user_avatar), style = MaterialTheme.typography.labelLarge)
            TokenFlowSwitchRow(stringResource(R.string.follow_global), draft.userAvatarMode == SettingMode.INHERIT) { inherit ->
                draft = draft.copy(userAvatarMode = if (inherit) SettingMode.INHERIT else SettingMode.OVERRIDE)
                if (inherit) onAvatarRemoved(LocalAvatarKind.USER)
            }
            LocalAvatarSetting(
                LocalAvatarKind.USER,
                stringResource(R.string.user_avatar),
                avatars.user,
                { kind, uri -> draft = draft.copy(userAvatarMode = SettingMode.OVERRIDE); onAvatarSelected(kind, uri) },
                { kind -> draft = draft.copy(userAvatarMode = SettingMode.INHERIT); onAvatarRemoved(kind) },
                UiTestTags.USER_AVATAR_PICKER,
            )
            Text(stringResource(R.string.assistant_avatar), style = MaterialTheme.typography.labelLarge)
            TokenFlowSwitchRow(stringResource(R.string.follow_global), draft.assistantAvatarMode == SettingMode.INHERIT) { inherit ->
                draft = draft.copy(assistantAvatarMode = if (inherit) SettingMode.INHERIT else SettingMode.OVERRIDE)
                if (inherit) onAvatarRemoved(LocalAvatarKind.ASSISTANT)
            }
            LocalAvatarSetting(
                LocalAvatarKind.ASSISTANT,
                stringResource(R.string.assistant_avatar),
                avatars.assistant,
                { kind, uri -> draft = draft.copy(assistantAvatarMode = SettingMode.OVERRIDE); onAvatarSelected(kind, uri) },
                { kind -> draft = draft.copy(assistantAvatarMode = SettingMode.INHERIT); onAvatarRemoved(kind) },
                UiTestTags.ASSISTANT_AVATAR_PICKER,
            )
        }
        TokenFlowSection(stringResource(R.string.url_reader)) {
            val inherit = draft.urlReaderMode == SettingMode.INHERIT
            val reader = if (inherit) state.globalSettings.urlReaderBackend else draft.urlReaderBackend
            TokenFlowSwitchRow(stringResource(R.string.follow_global), inherit) { follow ->
                draft = if (follow) draft.copy(urlReaderMode = SettingMode.INHERIT)
                else draft.copy(urlReaderMode = SettingMode.OVERRIDE, urlReaderBackend = state.globalSettings.urlReaderBackend)
            }
            TokenFlowSegmentedControl(
                listOf(stringResource(R.string.url_reader_builtin), "InfoFlow"),
                selectedIndex = if (reader == UrlReaderBackend.BUILT_IN) 0 else 1,
                enabled = !inherit,
            ) { index ->
                draft = draft.copy(urlReaderBackend = if (index == 0) UrlReaderBackend.BUILT_IN else UrlReaderBackend.INFOFLOW)
            }
        }
        TokenFlowSection(stringResource(R.string.chat_typography)) {
            Text(stringResource(R.string.chat_typography_live), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("${stringResource(R.string.chat_font_size)}: ${(chatFontScale * 100).roundToInt()}%")
            Slider(
                value = chatFontScale,
                onValueChange = onFontScale,
                valueRange = ChatDisplayPreferences.MIN_FONT_SCALE..ChatDisplayPreferences.MAX_FONT_SCALE,
                steps = 5,
                modifier = Modifier.testTag(UiTestTags.CHAT_FONT_SIZE),
            )
            Text("${stringResource(R.string.chat_letter_spacing)}: ${(chatLetterSpacing * 100).roundToInt()}%")
            Slider(
                value = chatLetterSpacing,
                onValueChange = onLetterSpacing,
                valueRange = ChatDisplayPreferences.MIN_LETTER_SPACING..ChatDisplayPreferences.MAX_LETTER_SPACING,
                steps = 7,
                modifier = Modifier.testTag(UiTestTags.CHAT_LETTER_SPACING),
            )
            Text("${stringResource(R.string.chat_line_spacing)}: ${(chatLineSpacing * 100).roundToInt()}%")
            Slider(
                value = chatLineSpacing,
                onValueChange = onLineSpacing,
                valueRange = ChatDisplayPreferences.MIN_LINE_SPACING..ChatDisplayPreferences.MAX_LINE_SPACING,
                steps = 7,
                modifier = Modifier.testTag(UiTestTags.CHAT_LINE_SPACING),
            )
        }
    }
    if (modelMenu) ChatModelPicker(state, draft, { modelMenu = false }) { id ->
        modelMenu = false
        draft = if (id == null) draft.copy(modelMode = SettingMode.INHERIT)
        else draft.copy(modelMode = SettingMode.OVERRIDE, model = id)
    }
    if (templateMenu) TokenFlowPicker(
        title = stringResource(R.string.choose_template),
        options = SystemPrompts.templates.map { PickerOption(it.id, templateTitle(it)) },
        selectedId = activeTemplate?.id,
        onDismiss = { templateMenu = false },
    ) { id ->
        templateMenu = false
        val template = SystemPrompts.templates.first { it.id == id }
        if (effectivePrompt.isNotBlank() && effectivePrompt != template.content) pendingTemplate = template
        else draft = draft.copy(systemPrompt = template.content, systemPromptMode = SettingMode.OVERRIDE)
    }
    pendingTemplate?.let { template ->
        AlertDialog(
            onDismissRequest = { pendingTemplate = null },
            title = { Text(stringResource(R.string.replace_prompt_title)) },
            text = { Text(stringResource(R.string.replace_prompt_detail)) },
            confirmButton = { Button(onClick = { draft = draft.copy(systemPrompt = template.content, systemPromptMode = SettingMode.OVERRIDE); pendingTemplate = null }) { Text(stringResource(R.string.replace)) } },
            dismissButton = { TextButton(onClick = { pendingTemplate = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}
