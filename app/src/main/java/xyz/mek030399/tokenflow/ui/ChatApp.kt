package xyz.mek030399.tokenflow.ui

import android.Manifest
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import xyz.mek030399.tokenflow.R
import xyz.mek030399.tokenflow.data.ChatDisplayPreferences
import xyz.mek030399.tokenflow.data.Conversation
import xyz.mek030399.tokenflow.data.LocalAvatarFile
import xyz.mek030399.tokenflow.data.LocalAvatarImages
import xyz.mek030399.tokenflow.data.LocalAvatarKind
import xyz.mek030399.tokenflow.data.LocalAvatarStore
import xyz.mek030399.tokenflow.data.MimoTtsClient
import xyz.mek030399.tokenflow.data.PromptTemplate
import xyz.mek030399.tokenflow.data.ProviderProtocol
import xyz.mek030399.tokenflow.data.SettingMode
import xyz.mek030399.tokenflow.data.SystemPrompts
import xyz.mek030399.tokenflow.data.UrlReaderBackend
import xyz.mek030399.tokenflow.data.VisionStatus
import xyz.mek030399.tokenflow.ui.theme.AppTheme
import xyz.mek030399.tokenflow.ui.theme.TokenFlowTheme

private const val NOTIFICATION_AUTO_DISMISS_MILLIS = 500L

object UiTestTags {
    const val MESSAGE_INPUT = "message_input"
    const val MESSAGE_ACTION = "message_action"
    const val MESSAGE_LIST = "message_list"
    const val EMPTY_STATE = "empty_state"
    const val EMPTY_LOGO = "empty_logo"
    const val EMPTY_TITLE = "empty_title"
    const val EMPTY_DETAIL = "empty_detail"
    const val TAKE_PHOTO = "take_photo"
    const val PROCESS_DETAILS = "process_details"
    const val SETTINGS = "settings"
    const val CHAT_SYSTEM_PROMPT = "chat_system_prompt"
    const val OPEN_CONVERSATIONS = "open_conversations"
    const val DELETE_SELECTED = "delete_selected"
    const val RENAME_SELECTED = "rename_selected"
    const val USER_MESSAGE_AVATAR = "user_message_avatar"
    const val ASSISTANT_MESSAGE_AVATAR = "assistant_message_avatar"
    const val COPY_ASSISTANT_MESSAGE = "copy_assistant_message"
    const val CODE_BLOCK = "code_block"
    const val CODE_BLOCK_HEADER = "code_block_header"
    const val CODE_BLOCK_CONTENT = "code_block_content"
    const val COPY_CODE_BLOCK = "copy_code_block"
    const val SPEECH_ACTION = "speech_action"
    const val SPEECH_CONTROLS = "speech_controls"
    const val PROCESS_TOKEN_ROW = "process_token_row"
    const val TOKEN_USAGE = "token_usage"
    const val GENERATION_STATUS = "generation_status"
    const val GENERATION_STATUS_ICON_PREFIX = "generation_status_icon_"
    const val GENERATION_STATUS_ANIMATION = "generation_status_animation"
    const val KNOWLEDGE_SOURCE_PREVIEW = "knowledge_source_preview"
    const val KNOWLEDGE_PREVIEW = "knowledge_preview"
    const val KNOWLEDGE_PREVIEW_LOADING = "knowledge_preview_loading"
    const val KNOWLEDGE_PREVIEW_ERROR = "knowledge_preview_error"
    const val KNOWLEDGE_PREVIEW_TRUNCATED = "knowledge_preview_truncated"
    const val KNOWLEDGE_PREVIEW_MARKDOWN = "knowledge_preview_markdown"
    const val KNOWLEDGE_PREVIEW_PLAIN = "knowledge_preview_plain"
    const val NOTE_READER_TITLE = "note_reader_title"
    const val NOTE_IMPORT_MARKDOWN = "note_import_markdown"
    const val NOTE_EXPORT_MARKDOWN = "note_export_markdown"
    const val NOTE_REWRITE_PLACEHOLDER = "note_rewrite_placeholder"
    const val NOTES_SEARCH = "notes_search"
    const val CHAT_TOP_BAR = "chat_top_bar"
    const val CHAT_TITLE_BLOCK = "chat_title_block"
    const val CHAT_CONVERSATION_TITLE = "chat_conversation_title"
    const val CHAT_MODEL_NAME = "chat_model_name"
    const val CHAT_TOOLS = "chat_tools"
    const val CHAT_MORE_ACTIONS = "chat_more_actions"
    const val CHAT_FONT_SIZE = "chat_font_size"
    const val CHAT_LETTER_SPACING = "chat_letter_spacing"
    const val CHAT_LINE_SPACING = "chat_line_spacing"
    const val THEME_SELECTOR = "theme_selector"
    const val APP_BACKGROUND = "app_background"
    const val TOP_NOTIFICATION = "top_notification"
    const val TOP_NOTIFICATION_MESSAGE = "top_notification_message"
    const val DISMISS_NOTIFICATION = "dismiss_notification"
    const val USER_AVATAR_PICKER = "user_avatar_picker"
    const val ASSISTANT_AVATAR_PICKER = "assistant_avatar_picker"
    const val ASSISTANT_NICKNAME = "assistant_nickname"
    const val USER_NICKNAME = "user_nickname"
    const val CHAT_NICKNAME = "chat_nickname"
    const val CHAT_NICKNAME_FOLLOW_GLOBAL = "chat_nickname_follow_global"
    const val PROVIDER_NAME = "provider_name"
    const val PROVIDER_BASE_URL = "provider_base_url"
    const val PROVIDER_API_KEY = "provider_api_key"
    const val PROVIDER_SAVE = "provider_save"
    const val PROVIDER_GUIDE = "provider_guide"
    const val ADD_PROVIDER = "add_provider"
    const val INITIAL_IMPORT = "initial_import"
    const val INITIAL_IMPORT_PROGRESS = "initial_import_progress"
    const val INITIAL_IMPORT_ERROR = "initial_import_error"
    const val IMPORT_PREVIEW = "import_preview"
    const val IMPORT_PREVIEW_PROGRESS = "import_preview_progress"
    const val IMPORT_PREVIEW_ERROR = "import_preview_error"
    const val IMPORT_CONFIRM = "import_confirm"
    const val IMPORT_CANCEL = "import_cancel"
    const val EXPAND_DESTINATIONS = "expand_destinations"
    const val SIDEBAR_CONVERSATIONS = "sidebar_conversations"
    const val SIDEBAR_DESTINATIONS = "sidebar_destinations"
    const val WORKSPACE_DESTINATIONS = "workspace_destinations"
    const val WORKSPACE_SELECT_ALL = "workspace_select_all"
    const val WORKSPACE_DELETE_SELECTED = "workspace_delete_selected"
    const val ABOUT_SCREEN = "about_screen"
    const val ABOUT_MODEL_TOOL_WEB_SEARCH = "about_model_tool_web_search"
    const val ABOUT_MODEL_TOOL_READ_URL = "about_model_tool_read_url"
    const val ABOUT_MODEL_TOOL_SEARCH_KNOWLEDGE = "about_model_tool_search_knowledge"
    const val ABOUT_MODEL_TOOL_CALCULATE = "about_model_tool_calculate"
    const val ABOUT_MODEL_TOOL_CONVERT_UNITS = "about_model_tool_convert_units"
    const val ABOUT_EXA_KEY_LINK = "about_exa_key_link"
    const val ABOUT_MIMO_KEY_LINK = "about_mimo_key_link"
    const val ABOUT_THIRD_PARTY_NOTICES = "about_third_party_notices"
    const val ABOUT_USER_AGREEMENT = "about_user_agreement"
    const val THIRD_PARTY_NOTICES_SCREEN = "third_party_notices_screen"
    const val USER_AGREEMENT_SCREEN = "user_agreement_screen"

    fun conversationItem(id: String) = "conversation_item_$id"
    fun bookmarkItem(id: String) = "bookmark_item_$id"
    fun noteItem(id: String) = "note_item_$id"
    fun knowledgeDocument(id: String) = "knowledge_document_$id"
    fun knowledgeDelete(id: String) = "knowledge_delete_$id"
    fun messageBody(id: String) = "message_body_$id"
    fun assistantMessageHeader(id: String) = "assistant_message_header_$id"
    fun assistantMessageIdentity(id: String) = "assistant_message_identity_$id"
    fun assistantMessageName(id: String) = "assistant_message_name_$id"
    fun assistantMessageModel(id: String) = "assistant_message_model_$id"
    fun assistantMessageActions(id: String) = "assistant_message_actions_$id"
    fun assistantMessageBookmark(id: String) = "assistant_message_bookmark_$id"
    fun assistantMessageFooterActions(id: String) = "assistant_message_footer_actions_$id"
    fun noteImportItem(id: String) = "note_import_item_$id"
    fun noteImportTitle(id: String) = "note_import_title_$id"
    fun sidebarDestination(screen: AppScreen) = "sidebar_destination_${screen.name}"
    fun workspaceDestination(screen: AppScreen) = "workspace_destination_${screen.name}"
    fun themeOption(theme: AppTheme) = "theme_option_${theme.storageValue}"
}

@Composable
fun TokenFlowApp(
    viewModel: AppViewModel,
    notificationAutoDismissMillis: Long = NOTIFICATION_AUTO_DISMISS_MILLIS,
) {
    val context = LocalContext.current
    val displayPreferences = remember(context.applicationContext) { ChatDisplayPreferences(context.applicationContext) }
    var appTheme by remember { mutableStateOf(displayPreferences.readTheme()) }
    val registryOwner = LocalActivityResultRegistryOwner.current ?: activityResultOwner(LocalView.current.context)
    val appContent: @Composable () -> Unit = {
        TokenFlowTheme(appTheme) {
            Surface(
                modifier = Modifier.fillMaxSize().testTag(UiTestTags.APP_BACKGROUND),
                color = MaterialTheme.colorScheme.background,
            ) {
                TokenFlowAppContent(
                    viewModel = viewModel,
                    displayPreferences = displayPreferences,
                    appTheme = appTheme,
                    notificationAutoDismissMillis = notificationAutoDismissMillis,
                    onThemeSelected = { theme ->
                        displayPreferences.writeTheme(theme)
                        appTheme = theme
                    },
                )
            }
        }
    }
    if (registryOwner != null) CompositionLocalProvider(LocalActivityResultRegistryOwner provides registryOwner) { appContent() }
    else appContent()
}

@Composable
private fun TokenFlowAppContent(
    viewModel: AppViewModel,
    displayPreferences: ChatDisplayPreferences,
    appTheme: AppTheme,
    notificationAutoDismissMillis: Long,
    onThemeSelected: (AppTheme) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    val notificationPreferences = remember(context.applicationContext) {
        context.getSharedPreferences("tokenflow_notifications", android.content.Context.MODE_PRIVATE)
    }
    LaunchedEffect(state.generations.values.any { it.active }) {
        if (viewModel.backgroundGenerationEnabled && state.generations.values.any { it.active } && Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED &&
            !notificationPreferences.getBoolean("permission_asked", false)) {
            notificationPreferences.edit().putBoolean("permission_asked", true).apply()
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    val scope = rememberCoroutineScope()
    val avatarStore = remember(context.applicationContext) { LocalAvatarStore(context.applicationContext) }
    var globalAvatars by remember { mutableStateOf(avatarStore.read()) }
    var scopedAvatars by remember { mutableStateOf(LocalAvatarImages()) }
    var chatFontScale by remember { mutableFloatStateOf(displayPreferences.readFontScale()) }
    var chatLetterSpacing by remember { mutableFloatStateOf(displayPreferences.readLetterSpacing()) }
    var chatLineSpacing by remember { mutableFloatStateOf(displayPreferences.readLineSpacing()) }
    val effectiveAvatars = LocalAvatarImages(
        user = if (state.config.userAvatarMode == SettingMode.INHERIT) globalAvatars.user else scopedAvatars.user,
        assistant = if (state.config.assistantAvatarMode == SettingMode.INHERIT) globalAvatars.assistant else scopedAvatars.assistant,
    )
    val userAvatarImage = rememberLocalAvatarImage(effectiveAvatars.user)
    val assistantAvatarImage = rememberLocalAvatarImage(effectiveAvatars.assistant)
    var showExportPassword by rememberSaveable { mutableStateOf(false) }
    var pendingImport by remember { mutableStateOf<String?>(null) }
    var importFileBusy by remember { mutableStateOf(false) }
    val avatarError = stringResource(R.string.avatar_save_failed)
    val fileError = stringResource(R.string.file_operation_failed)
    val exportContent = state.transfer.exportContent

    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) viewModel.onAppResumed()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val createConfig = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        val content = exportContent
        if (uri == null || content == null) {
            viewModel.consumeExport()
        } else scope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(content) }
                        ?: error("Unable to open output file")
                }
            }.onFailure { snackbar.showSnackbar(fileError) }
            viewModel.consumeExport()
        }
    }
    val openConfig = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        importFileBusy = true
        scope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                        ?: error("Unable to open configuration")
                }
            }.onSuccess { pendingImport = it }
                .onFailure { snackbar.showSnackbar(fileError) }
            importFileBusy = false
        }
    }
    val selectImportFile = {
        viewModel.prepareImport()
        openConfig.launch(arrayOf("application/json", "application/octet-stream", "text/plain"))
    }

    LaunchedEffect(exportContent) {
        if (exportContent != null) createConfig.launch("tokenflow-${System.currentTimeMillis()}.tfcfg")
    }
    LaunchedEffect(state.activeConversationId) {
        scopedAvatars = withContext(Dispatchers.IO) {
            state.activeConversationId?.let { id ->
                val draft = avatarStore.readDraft()
                if (draft.user != null || draft.assistant != null) avatarStore.promoteDraft(id)
                else avatarStore.readConversation(id)
            } ?: avatarStore.readDraft()
        }
    }
    val notice = state.notice?.resolve()
    LaunchedEffect(notice) {
        notice?.let { snackbar.showSnackbar(it); viewModel.clearNotice() }
    }
    val currentSnackbarData = snackbar.currentSnackbarData
    LaunchedEffect(currentSnackbarData, notificationAutoDismissMillis) {
        currentSnackbarData ?: return@LaunchedEffect
        delay(notificationAutoDismissMillis.coerceAtLeast(0L))
        currentSnackbarData.dismiss()
    }
    val notificationTopBarHeight = when {
        state.phase == AppPhase.LOADING -> 0.dp
        state.screen == AppScreen.CHAT -> compactChatTopBarHeight()
        else -> 64.dp
    }
    val dispatchNotification: (String) -> Unit = remember(snackbar, scope) {
        { message ->
            scope.launch {
                snackbar.currentSnackbarData
                    ?.takeIf { it.visuals.message == message }
                    ?.dismiss()
                snackbar.showSnackbar(message)
            }
        }
    }

    Box(Modifier.fillMaxSize()) {
        CompositionLocalProvider(LocalNotificationDispatcher provides dispatchNotification) {
            val arrival = remember(state.screen) { Animatable(0f) }
            LaunchedEffect(arrival) { arrival.animateTo(1f, tween(240)) }
            Box(Modifier.fillMaxSize().graphicsLayer {
                alpha = arrival.value
                translationY = (1f - arrival.value) * 10.dp.toPx()
            }) {
                if (state.phase == AppPhase.LOADING) {
                    LoadingScreen()
                } else if (state.screen == AppScreen.KNOWLEDGE && state.knowledgePreview !is KnowledgePreviewState.Closed) {
                    KnowledgeDocumentPreviewScreen(
                        state = state.knowledgePreview,
                        onBack = viewModel::closeKnowledgePreview,
                        onRetry = viewModel::retryKnowledgePreview,
                    )
                } else {
                    when (state.screen) {
                        AppScreen.CHAT -> ChatWorkspace(
                            state = state,
                            viewModel = viewModel,
                            avatars = effectiveAvatars,
                            userAvatarImage = userAvatarImage,
                            assistantAvatarImage = assistantAvatarImage,
                            chatFontScale = chatFontScale,
                            onFontScale = { value -> displayPreferences.writeFontScale(value); chatFontScale = value },
                            chatLetterSpacing = chatLetterSpacing,
                            onLetterSpacing = { value ->
                                displayPreferences.writeLetterSpacing(value)
                                chatLetterSpacing = value
                            },
                            chatLineSpacing = chatLineSpacing,
                            onLineSpacing = { value ->
                                displayPreferences.writeLineSpacing(value)
                                chatLineSpacing = value
                            },
                            onAvatarSelected = { kind, uri ->
                                scope.launch {
                                    runCatching {
                                        withContext(Dispatchers.IO) {
                                            state.activeConversationId?.let { avatarStore.saveConversation(it, kind, uri) }
                                                ?: avatarStore.saveDraft(kind, uri)
                                        }
                                    }.onSuccess { scopedAvatars = it }
                                        .onFailure { snackbar.showSnackbar(avatarError) }
                                }
                            },
                            onAvatarRemoved = { kind ->
                                scope.launch {
                                    scopedAvatars = withContext(Dispatchers.IO) {
                                        state.activeConversationId?.let { avatarStore.removeConversation(it, kind) }
                                            ?: avatarStore.removeDraft(kind)
                                    }
                                }
                            },
                            onDiscardDraft = {
                                withContext(Dispatchers.IO) { avatarStore.clearDraft() }
                                scopedAvatars = LocalAvatarImages()
                            },
                        )
                        AppScreen.GLOBAL_SETTINGS -> AdaptiveConfigurationShell(state, viewModel) { GlobalSettingsScreen(
                            state = state,
                            viewModel = viewModel,
                            appTheme = appTheme,
                            onThemeSelected = onThemeSelected,
                            avatars = globalAvatars,
                            onAvatarSelected = { kind, uri ->
                                scope.launch {
                                    runCatching { withContext(Dispatchers.IO) { avatarStore.save(kind, uri) } }
                                        .onSuccess { globalAvatars = it }
                                        .onFailure { snackbar.showSnackbar(avatarError) }
                                }
                            },
                            onAvatarRemoved = { kind ->
                                scope.launch { globalAvatars = withContext(Dispatchers.IO) { avatarStore.remove(kind) } }
                            },
                        ) }
                        AppScreen.PROVIDERS -> AdaptiveConfigurationShell(state, viewModel) {
                            ProvidersScreen(
                                state = state,
                                viewModel = viewModel,
                                importFileBusy = importFileBusy,
                                onImport = selectImportFile,
                            )
                        }
                        AppScreen.EXA -> AdaptiveConfigurationShell(state, viewModel) { ExaScreen(state, viewModel) }
                        AppScreen.TRANSFER -> AdaptiveConfigurationShell(state, viewModel) { TransferScreen(
                            state = state,
                            importFileBusy = importFileBusy,
                            onBack = { viewModel.openScreen(AppScreen.CHAT) },
                            onExport = { showExportPassword = true },
                            onImport = selectImportFile,
                        ) }
                        AppScreen.MESSAGE_SEARCH, AppScreen.BOOKMARKS, AppScreen.NOTES, AppScreen.AGENTS, AppScreen.KNOWLEDGE, AppScreen.INFINITE_CLOUD, AppScreen.ABOUT ->
                            WorkspaceScreen(state, viewModel)
                    }
                }
            }
        }
        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                )
                .padding(top = notificationTopBarHeight + 8.dp, start = 12.dp, end = 12.dp),
            snackbar = { OutlinedTopNotification(it) },
        )
    }

    ConversationFeatureDialogs(state, viewModel)

    if (showExportPassword) PasswordDialog(
        title = stringResource(R.string.export_configuration),
        onDismiss = { showExportPassword = false },
        onConfirm = { password -> showExportPassword = false; viewModel.exportConfiguration(password.toCharArray()) },
    )
    pendingImport?.let { raw ->
        PasswordDialog(
            title = stringResource(R.string.import_configuration),
            onDismiss = { pendingImport = null },
            onConfirm = { password -> pendingImport = null; viewModel.previewImport(raw, password.toCharArray()) },
        )
    }
    state.transfer.importPreview?.let { preview ->
        val importBusy = state.transfer.busy
        AlertDialog(
            modifier = Modifier.testTag(UiTestTags.IMPORT_PREVIEW),
            onDismissRequest = { if (!importBusy) viewModel.cancelImportPreview() },
            title = { Text(stringResource(R.string.import_preview)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.import_summary, preview.newProviders, preview.updatedProviders, preview.newModels, preview.updatedModels))
                    if (preview.resetsProviderHeaders > 0) Text(stringResource(R.string.provider_header_import_resets, preview.resetsProviderHeaders))
                    Text(stringResource(R.string.import_agents_summary, preview.newAgents, preview.updatedAgents))
                    if (preview.replacesExaKey) Text(stringResource(R.string.import_replaces_exa))
                    if (preview.replacesMimoKey) Text(stringResource(R.string.import_replaces_mimo))
                    if (preview.replacesInfoFlowKey) Text(stringResource(R.string.import_replaces_infoflow))
                    if (preview.conflicts.isNotEmpty()) {
                        Text(stringResource(R.string.import_conflicts, preview.conflicts.size), fontWeight = FontWeight.SemiBold)
                        preview.conflicts.take(5).forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                    }
                    state.transfer.error?.let {
                        Text(
                            text = it.resolve(),
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.testTag(UiTestTags.IMPORT_PREVIEW_ERROR),
                        )
                    }
                    if (importBusy) {
                        CircularProgressIndicator(
                            Modifier.align(Alignment.CenterHorizontally).testTag(UiTestTags.IMPORT_PREVIEW_PROGRESS),
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.applyImport(openChatWhenReady = state.phase == AppPhase.SETUP) },
                    enabled = !importBusy,
                    modifier = Modifier.testTag(UiTestTags.IMPORT_CONFIRM),
                ) { Text(stringResource(R.string.import_action)) }
            },
            dismissButton = {
                if (!importBusy) {
                    TextButton(
                        onClick = viewModel::cancelImportPreview,
                        modifier = Modifier.testTag(UiTestTags.IMPORT_CANCEL),
                    ) { Text(stringResource(R.string.cancel)) }
                }
            },
        )
    }
}

@Composable
private fun OutlinedTopNotification(data: SnackbarData) {
    val accent = MaterialTheme.colorScheme.primary
    Surface(
        modifier = Modifier
            .widthIn(min = 196.dp, max = 640.dp)
            .width(IntrinsicSize.Max)
            .testTag(UiTestTags.TOP_NOTIFICATION)
            .semantics { liveRegion = LiveRegionMode.Polite },
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.5.dp, accent),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Box(modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
            Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = null,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 16.dp)
                    .size(22.dp),
                tint = accent,
            )
            Text(
                text = data.visuals.message,
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .padding(horizontal = 56.dp, vertical = 12.dp)
                    .testTag(UiTestTags.TOP_NOTIFICATION_MESSAGE),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            IconButton(
                onClick = data::dismiss,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 4.dp)
                    .testTag(UiTestTags.DISMISS_NOTIFICATION),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = stringResource(R.string.close),
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun rememberLocalAvatarImage(file: LocalAvatarFile?): ImageBitmap? {
    val image by produceState<ImageBitmap?>(null, file?.path, file?.lastModified) {
        value = file?.let { withContext(Dispatchers.IO) { BitmapFactory.decodeFile(it.path)?.asImageBitmap() } }
    }
    return image
}

@Composable
private fun LoadingScreen() = Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
    CircularProgressIndicator()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExaScreen(state: AppUiState, viewModel: AppViewModel) {
    var key by remember { mutableStateOf("") }
    var query by rememberSaveable { mutableStateOf("") }
    Scaffold(
        topBar = { TopAppBar(
            title = { Text(stringResource(R.string.exa_search)) },
            navigationIcon = { IconButton(onClick = { viewModel.openScreen(AppScreen.CHAT) }) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(R.string.back))
            } },
        ) },
        contentWindowInsets = WindowInsets.safeDrawing,
    ) { padding ->
        TokenFlowScreen(Modifier.padding(padding).consumeWindowInsets(padding)) {
            TokenFlowSection(stringResource(R.string.tf_connection)) {
                Text(stringResource(if (state.exaConfigured) R.string.exa_configured else R.string.exa_not_configured),
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                TokenFlowSecretField(key, { key = it }, stringResource(R.string.exa_api_key), Modifier.fillMaxWidth())
                TokenFlowPrimaryButton(stringResource(R.string.save), { viewModel.saveExaKey(key); key = "" }, enabled = key.isNotBlank())
                if (state.exaConfigured) TextButton(onClick = { viewModel.saveExaKey("") }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.remove_exa_key), color = MaterialTheme.colorScheme.error)
                }
            }
            if (state.exaConfigured) TokenFlowSection(stringResource(R.string.test_search)) {
                TokenFlowSearchField(query, { query = it }, stringResource(R.string.search_web), Modifier.fillMaxWidth()) {
                    viewModel.testExa(query)
                }
                OutlinedButton(onClick = { viewModel.testExa(query) }, enabled = query.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.test_search))
                }
                if (state.exaTestResult.isNotBlank()) SelectionContainer {
                    Text(state.exaTestResult, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

private enum class SettingsChoice { MODEL, FALLBACK, TEMPLATE, VOICE }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GlobalSettingsScreen(
    state: AppUiState,
    viewModel: AppViewModel,
    appTheme: AppTheme,
    onThemeSelected: (AppTheme) -> Unit,
    avatars: LocalAvatarImages,
    onAvatarSelected: (LocalAvatarKind, Uri) -> Unit,
    onAvatarRemoved: (LocalAvatarKind) -> Unit,
) {
    var draft by remember(state.globalSettings) { mutableStateOf(state.globalSettings) }
    var mimoKey by remember { mutableStateOf("") }
    var urlTest by rememberSaveable { mutableStateOf("https://example.com") }
    var choice by remember { mutableStateOf<SettingsChoice?>(null) }
    var pendingTemplate by remember { mutableStateOf<PromptTemplate?>(null) }
    val selectedModel = state.models.firstOrNull { it.id == draft.defaultModelId }
    val selectedFallback = state.models.firstOrNull { it.id == draft.visionFallbackModelId }
    val templates = SystemPrompts.templates
    val chinese = Locale.current.language == "zh"
    val currentTemplate = templates.firstOrNull { it.content == draft.systemPrompt }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.global_settings)) },
                navigationIcon = {
                    IconButton(onClick = { viewModel.openScreen(AppScreen.CHAT) }) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(R.string.back))
                    }
                },
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing,
    ) { padding ->
        TokenFlowScreen(
            Modifier.padding(padding).consumeWindowInsets(padding),
            footer = {
                TokenFlowPrimaryButton(stringResource(R.string.save), {
                    viewModel.saveGlobalSettings(draft, mimoKey.takeIf(String::isNotBlank))
                    mimoKey = ""
                }, enabled = draft.defaultModelId != null)
            },
        ) {
            Text(stringResource(R.string.interface_theme), style = MaterialTheme.typography.titleMedium)
            ThemeSelector(selected = appTheme, onSelected = onThemeSelected)
            TokenFlowSection(stringResource(R.string.tf_settings_model)) {
                TokenFlowSelectField(stringResource(R.string.default_model),
                    selectedModel?.displayName ?: stringResource(R.string.select_model)) { choice = SettingsChoice.MODEL }
                TokenFlowSelectField(stringResource(R.string.vision_fallback_model),
                    selectedFallback?.displayName ?: stringResource(R.string.not_configured)) { choice = SettingsChoice.FALLBACK }
                TokenFlowSelectField(
                    stringResource(R.string.prompt_template),
                    currentTemplate?.let { if (chinese) it.titleZh else it.titleEn } ?: stringResource(R.string.choose_template),
                ) { choice = SettingsChoice.TEMPLATE }
                SystemPromptEditorEntry(draft.systemPrompt, { draft = draft.copy(systemPrompt = it) },
                    Modifier.testTag("global_system_prompt"), title = stringResource(R.string.global_system_prompt))
            }
            TokenFlowSection(stringResource(R.string.tf_identity)) {
                TokenFlowTextField(
                    draft.userNickname, { draft = draft.copy(userNickname = it) },
                    Modifier.fillMaxWidth().testTag(UiTestTags.USER_NICKNAME),
                    label = { Text(stringResource(R.string.nickname)) }, singleLine = true,
                    supportingText = { Text(stringResource(R.string.global_user_nickname_hint)) },
                )
                TokenFlowTextField(
                    draft.assistantNickname, { draft = draft.copy(assistantNickname = it) },
                    Modifier.fillMaxWidth().testTag(UiTestTags.ASSISTANT_NICKNAME),
                    label = { Text(stringResource(R.string.assistant_nickname)) }, singleLine = true,
                )
                LocalAvatarSetting(LocalAvatarKind.USER, stringResource(R.string.global_user_avatar), avatars.user, onAvatarSelected, onAvatarRemoved, UiTestTags.USER_AVATAR_PICKER)
                LocalAvatarSetting(LocalAvatarKind.ASSISTANT, stringResource(R.string.global_assistant_avatar), avatars.assistant, onAvatarSelected, onAvatarRemoved, UiTestTags.ASSISTANT_AVATAR_PICKER)
            }
            TokenFlowSection(stringResource(R.string.url_reader)) {
                val backends = listOf(UrlReaderBackend.BUILT_IN, UrlReaderBackend.INFOFLOW)
                TokenFlowSegmentedControl(
                    listOf(stringResource(R.string.url_reader_builtin), "InfoFlow"), backends.indexOf(draft.urlReaderBackend),
                ) { draft = draft.copy(urlReaderBackend = backends[it]) }
                TokenFlowTextField(
                    urlTest, { urlTest = it }, label = { Text(stringResource(R.string.url_test)) },
                    singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedButton(onClick = { viewModel.testUrl(urlTest) }, enabled = urlTest.isNotBlank() && !state.urlTestBusy,
                    modifier = Modifier.fillMaxWidth()) {
                    if (state.urlTestBusy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    else Icon(Icons.Outlined.Link, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.test_url_reader))
                }
                state.urlTestResult?.let { result ->
                    Surface(shape = MaterialTheme.shapes.medium, color = if (result.success) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer) {
                        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("${result.source} · ${result.elapsedMs} ms", fontWeight = FontWeight.SemiBold)
                            LinkedPlainText(result.finalUrl)
                            Text(result.detail, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            TokenFlowSection(stringResource(R.string.mimo_tts)) {
                TokenFlowSecretField(mimoKey, { mimoKey = it }, stringResource(R.string.mimo_api_key), Modifier.fillMaxWidth(),
                    supportingText = stringResource(if (state.globalSettings.mimoTtsConfigured) R.string.mimo_configured else R.string.mimo_not_configured))
                TokenFlowSelectField(stringResource(R.string.tf_voice), draft.mimoTtsVoice) { choice = SettingsChoice.VOICE }
                SpeechCacheSetting(viewModel)
                if (state.globalSettings.mimoTtsConfigured) TextButton(
                    onClick = { viewModel.saveGlobalSettings(draft, ""); mimoKey = "" }, modifier = Modifier.fillMaxWidth(),
                ) { Text(stringResource(R.string.remove_mimo_key), color = MaterialTheme.colorScheme.error) }
            }
        }
    }
    val close = { choice = null }
    when (choice) {
        SettingsChoice.MODEL -> TokenFlowPicker(
            stringResource(R.string.default_model), modelPickerOptions(state), draft.defaultModelId, close,
        ) { draft = draft.copy(defaultModelId = it); close() }
        SettingsChoice.FALLBACK -> {
            val eligible = state.models.filter { it.visionStatus == VisionStatus.SUPPORTED }.map { it.id }.toSet()
            TokenFlowPicker(
                stringResource(R.string.vision_fallback_model),
                listOf(PickerOption("", stringResource(R.string.not_configured))) + modelPickerOptions(state).filter { it.id in eligible },
                draft.visionFallbackModelId.orEmpty(), close,
            ) { draft = draft.copy(visionFallbackModelId = it.ifEmpty { null }); close() }
        }
        SettingsChoice.TEMPLATE -> TokenFlowPicker(
            stringResource(R.string.prompt_template), templates.map { PickerOption(it.id, if (chinese) it.titleZh else it.titleEn) },
            currentTemplate?.id, close,
        ) { id ->
            val template = templates.first { it.id == id }
            close()
            if (draft.systemPrompt.isNotBlank() && draft.systemPrompt != template.content) pendingTemplate = template
            else draft = draft.copy(systemPrompt = template.content)
        }
        SettingsChoice.VOICE -> TokenFlowPicker(
            stringResource(R.string.tf_voice), MimoTtsClient.VOICES.map { PickerOption(it, it) }, draft.mimoTtsVoice, close,
        ) { draft = draft.copy(mimoTtsVoice = it); close() }
        null -> Unit
    }
    pendingTemplate?.let { template ->
        AlertDialog(
            onDismissRequest = { pendingTemplate = null },
            title = { Text(stringResource(R.string.replace_prompt_title)) },
            text = { Text(stringResource(R.string.replace_prompt_detail)) },
            confirmButton = { Button(onClick = { draft = draft.copy(systemPrompt = template.content); pendingTemplate = null }) { Text(stringResource(R.string.replace)) } },
            dismissButton = { TextButton(onClick = { pendingTemplate = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

@Composable
private fun SpeechCacheSetting(viewModel: AppViewModel) {
    val context = LocalContext.current
    var size by remember { mutableStateOf<Long?>(null) }
    var confirm by remember { mutableStateOf(false) }
    var clearing by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(viewModel, clearing) {
        try {
            size = if (clearing) viewModel.clearSpeechCache() else viewModel.speechCacheBytes()
            if (clearing) feedback = if (size == 0L) R.string.speech_cache_cleared else R.string.speech_cache_partial
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            feedback = R.string.speech_cache_error
        } finally {
            clearing = false
        }
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.speech_cache_title), style = MaterialTheme.typography.bodyMedium)
            size?.let {
                Text(
                    stringResource(R.string.speech_cache_limit, android.text.format.Formatter.formatShortFileSize(context, it)),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        TextButton(onClick = { confirm = true }, enabled = !clearing && (size ?: 0) > 0,
            modifier = Modifier.testTag("speech_clear_cache")) {
            Text(stringResource(R.string.speech_cache_clear))
        }
    }
    feedback?.let {
        Text(stringResource(it), style = MaterialTheme.typography.bodySmall,
            color = if (it == R.string.speech_cache_error) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
    }
    if (confirm) AlertDialog(
        onDismissRequest = { confirm = false },
        title = { Text(stringResource(R.string.speech_cache_confirm)) },
        text = { Text(stringResource(R.string.speech_cache_explain)) },
        confirmButton = {
            Button(onClick = { confirm = false; clearing = true }, modifier = Modifier.testTag("speech_confirm_clear")) {
                Text(stringResource(R.string.confirm))
            }
        },
        dismissButton = { TextButton(onClick = { confirm = false }) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun ThemeSelector(selected: AppTheme, onSelected: (AppTheme) -> Unit) {
    val systemDark = isSystemInDarkTheme()
    BoxWithConstraints(Modifier.fillMaxWidth().selectableGroup().testTag(UiTestTags.THEME_SELECTOR)) {
        val columns = if (maxWidth < 320.dp || LocalDensity.current.fontScale >= 1.5f) 2 else 3
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            AppTheme.entries.chunked(columns).forEach { themes ->
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    themes.forEach { theme ->
                        val active = theme == selected
                        val preview = theme.colorScheme(systemDark)
                        val colors = MaterialTheme.colorScheme
                        val border by animateColorAsState(if (active) colors.primary else colors.outlineVariant, tween(160), label = "themeBorder")
                        val background by animateColorAsState(if (active) colors.primaryContainer else colors.surface, tween(240), label = "themeCard")
                        Surface(
                            modifier = Modifier.weight(1f).fillMaxHeight().selectable(active, role = Role.RadioButton,
                                onClick = { onSelected(theme) }).testTag(UiTestTags.themeOption(theme)),
                            shape = MaterialTheme.shapes.medium, color = background,
                            contentColor = if (active) colors.onPrimaryContainer else colors.onSurface,
                            border = BorderStroke(if (active) 2.dp else 1.dp, border),
                        ) {
                            Column(Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Canvas(Modifier.height(46.dp).fillMaxWidth()) {
                                    val w = size.width
                                    val h = size.height
                                    fun shape(x: Float, y: Float, width: Float, height: Float, color: Color, radius: Float = 3f) {
                                        drawRoundRect(color, Offset(x * w, y * h), Size(width * w, height * h), CornerRadius(radius.dp.toPx()))
                                    }
                                    shape(0f, 0f, 1f, 1f, preview.background, 7f)
                                    shape(.49f, .11f, .44f, .18f, preview.primary)
                                    drawCircle(preview.primary, 3.dp.toPx(), Offset(.115f * w, .44f * h))
                                    shape(.20f, .37f, .51f, .07f, preview.onSurface)
                                    shape(.20f, .50f, .34f, .055f, preview.onSurfaceVariant)
                                    shape(.065f, .69f, .87f, .23f, preview.surfaceContainerHigh, 5f)
                                    drawCircle(preview.primary, 4.dp.toPx(), Offset(.845f * w, .805f * h))
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                                    if (active) Icon(Icons.Outlined.Check, null, Modifier.padding(end = 2.dp).size(14.dp))
                                    Text(stringResource(themeLabel(theme)), style = MaterialTheme.typography.labelMedium,
                                        maxLines = 2, textAlign = TextAlign.Center, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun themeLabel(theme: AppTheme): Int = when (theme) {
    AppTheme.DAWN_WHITE -> R.string.theme_dawn_white
    AppTheme.JADE_MIST -> R.string.theme_jade_mist
    AppTheme.PEACH_BLOOM -> R.string.theme_peach_bloom
    AppTheme.VIOLET_DUSK -> R.string.theme_violet_dusk
    AppTheme.OCEAN_BLUE -> R.string.theme_ocean_blue
    AppTheme.AMOLED_BLACK -> R.string.theme_amoled_black
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TransferScreen(
    state: AppUiState,
    importFileBusy: Boolean,
    onBack: () -> Unit,
    onExport: () -> Unit,
    onImport: () -> Unit,
) {
    val transferBusy = importFileBusy || state.transfer.busy
    Scaffold(
        topBar = { TopAppBar(
            title = { Text(stringResource(R.string.import_export)) },
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(R.string.back)) } },
        ) },
        contentWindowInsets = WindowInsets.safeDrawing,
    ) { padding ->
        TokenFlowScreen(Modifier.padding(padding).consumeWindowInsets(padding)) {
            TokenFlowSection(stringResource(R.string.tf_secure_archive)) {
                Text(stringResource(R.string.transfer_detail), style = MaterialTheme.typography.bodyMedium)
            }
            Button(onClick = onExport, enabled = !transferBusy, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Outlined.FileDownload, null); Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.export_configuration))
            }
            OutlinedButton(onClick = onImport, enabled = !transferBusy, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Outlined.FileUpload, null); Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.import_configuration))
            }
            state.transfer.error?.let { Text(it.resolve(), color = MaterialTheme.colorScheme.error) }
            if (transferBusy) CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally))
        }
    }
}

@Composable
internal fun compactChatTopBarHeight(): Dp = with(LocalDensity.current) {
    maxOf(48.dp, 20.sp.toDp() + 14.sp.toDp() + 2.dp)
}

@Composable
internal fun LocalAvatarSetting(
    kind: LocalAvatarKind,
    label: String,
    file: LocalAvatarFile?,
    onSelected: (LocalAvatarKind, Uri) -> Unit,
    onRemoved: (LocalAvatarKind) -> Unit,
    testTag: String,
) {
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> uri?.let { onSelected(kind, it) } }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Outlined.AddAPhoto, null)
        Text(label, Modifier.padding(horizontal = 10.dp).weight(1f))
        TextButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, modifier = Modifier.testTag(testTag)) {
            Text(stringResource(if (file == null) R.string.select_image else R.string.change_image))
        }
        if (file != null) IconButton(onClick = { onRemoved(kind) }) { Icon(Icons.Outlined.DeleteOutline, stringResource(R.string.remove_image)) }
    }
}

@Composable
private fun PasswordDialog(title: String, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var password by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        properties = DialogProperties(securePolicy = SecureFlagPolicy.SecureOn),
        text = { TokenFlowSecretField(password, { password = it }, stringResource(R.string.archive_password),
            supportingText = stringResource(R.string.archive_password_hint)) },
        confirmButton = { Button(onClick = { onConfirm(password) }, enabled = password.length >= 10) { Text(stringResource(R.string.confirm)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
internal fun TextInputDialog(title: String, initial: String, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var value by rememberSaveable { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { TokenFlowTextField(value, { value = it }, singleLine = true, modifier = Modifier.fillMaxWidth()) },
        confirmButton = { Button(onClick = { onConfirm(value) }, enabled = value.isNotBlank()) { Text(stringResource(R.string.save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
internal fun UiText.resolve(): String = when (this) {
    is UiText.Dynamic -> value
    is UiText.Resource -> stringResource(id, *args.toTypedArray())
}

@Composable
internal fun thinkingEffortLabel(value: String): String = when (value) {
    "off" -> stringResource(R.string.thinking_off)
    "low" -> stringResource(R.string.thinking_low)
    "high" -> stringResource(R.string.thinking_high)
    else -> stringResource(R.string.thinking_medium)
}

@Composable
internal fun protocolLabel(protocol: ProviderProtocol): String = when (protocol) {
    ProviderProtocol.OPENAI_CHAT_COMPLETIONS -> stringResource(R.string.protocol_openai_chat)
    ProviderProtocol.OPENAI_RESPONSES -> stringResource(R.string.protocol_openai_responses)
    ProviderProtocol.ANTHROPIC_MESSAGES -> stringResource(R.string.protocol_anthropic)
}

internal fun protocolShortLabel(protocol: ProviderProtocol): String = when (protocol) {
    ProviderProtocol.OPENAI_CHAT_COMPLETIONS -> "Chat"
    ProviderProtocol.OPENAI_RESPONSES -> "Responses"
    ProviderProtocol.ANTHROPIC_MESSAGES -> "Anthropic"
}

@Composable
internal fun visionStatusLabel(status: VisionStatus): String = stringResource(when (status) {
    VisionStatus.UNKNOWN -> R.string.vision_unknown
    VisionStatus.SUPPORTED -> R.string.vision_supported
    VisionStatus.UNSUPPORTED -> R.string.vision_unsupported
})

internal fun displayTitle(conversation: Conversation, fallback: String): String = conversation.title.ifBlank { fallback }

private fun activityResultOwner(context: android.content.Context): ActivityResultRegistryOwner? {
    var candidate = context
    while (true) {
        if (candidate is ActivityResultRegistryOwner) return candidate
        if (candidate !is ContextWrapper || candidate.baseContext === candidate) return null
        candidate = candidate.baseContext
    }
}
