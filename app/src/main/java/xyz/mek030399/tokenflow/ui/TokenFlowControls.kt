package xyz.mek030399.tokenflow.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.*
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy
import xyz.mek030399.tokenflow.R
import xyz.mek030399.tokenflow.data.VisionStatus

@Composable
internal fun TokenFlowTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    textStyle: TextStyle = MaterialTheme.typography.bodyLarge,
    label: (@Composable () -> Unit)? = null,
    placeholder: (@Composable () -> Unit)? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    supportingText: (@Composable () -> Unit)? = null,
    isError: Boolean = false,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    singleLine: Boolean = false,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    minLines: Int = 1,
) {
    val interactions = remember { MutableInteractionSource() }
    val focused by interactions.collectIsFocusedAsState()
    val colors = MaterialTheme.colorScheme
    val fill by animateColorAsState(
        when {
            isError -> colors.errorContainer.copy(alpha = .45f)
            focused -> colors.surfaceContainerLowest
            else -> colors.surfaceContainer
        },
        animationSpec = tween(160), label = "fieldFill",
    )
    OutlinedTextField(
        value, onValueChange, modifier, enabled, readOnly, textStyle,
        label = label, placeholder = placeholder, leadingIcon = leadingIcon,
        trailingIcon = trailingIcon ?: if (isError) {
            { Icon(Icons.Outlined.ErrorOutline, null) }
        } else null,
        supportingText = supportingText, isError = isError,
        visualTransformation = visualTransformation,
        keyboardOptions = keyboardOptions, keyboardActions = keyboardActions,
        singleLine = singleLine, maxLines = maxLines, minLines = minLines,
        interactionSource = interactions, shape = MaterialTheme.shapes.medium,
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = fill, unfocusedContainerColor = fill,
            errorContainerColor = fill, disabledContainerColor = colors.surfaceContainerLow,
            disabledTextColor = colors.onSurfaceVariant, disabledLabelColor = colors.onSurfaceVariant,
            unfocusedBorderColor = colors.outline, focusedBorderColor = colors.primary,
            focusedLabelColor = colors.primary, focusedTrailingIconColor = colors.primary,
            focusedLeadingIconColor = colors.primary, cursorColor = colors.primary,
        ),
    )
}

@Composable
internal fun TokenFlowSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onSearch: (() -> Unit)? = null,
) {
    val focus = LocalFocusManager.current
    TokenFlowTextField(
        value, onValueChange, modifier, enabled, singleLine = true,
        placeholder = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        leadingIcon = { Icon(Icons.Outlined.Search, label) },
        trailingIcon = if (value.isNotEmpty()) {
            {
                IconButton(onClick = { onValueChange("") }, enabled = enabled) {
                    Icon(Icons.Outlined.Close, stringResource(R.string.tf_clear_search))
                }
            }
        } else null,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = {
            if (value.isNotBlank()) onSearch?.invoke()
            focus.clearFocus()
        }),
    )
}

@Composable
internal fun TokenFlowSecretField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    minLines: Int = 1,
    supportingText: String? = null,
    isError: Boolean = false,
) {
    var visible by remember { mutableStateOf(false) }
    val multiline = minLines > 1
    TokenFlowTextField(
        value, onValueChange, modifier, enabled, label = { Text(label) },
        isError = isError, singleLine = !multiline, minLines = minLines, maxLines = if (multiline) maxOf(minLines, 8) else 1,
        keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, keyboardType = KeyboardType.Password),
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        supportingText = supportingText?.let { { Text(it) } },
        trailingIcon = {
            IconButton(onClick = { visible = !visible }, enabled = enabled) {
                Icon(
                    if (visible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                    stringResource(if (visible) R.string.tf_hide_secret else R.string.tf_show_secret),
                )
            }
        },
    )
}

@Composable
private fun Modifier.pressFeedback(source: MutableInteractionSource): Modifier {
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) .97f else 1f, tween(120), label = "press")
    return graphicsLayer { scaleX = scale; scaleY = scale }
}

@Composable
internal fun TokenFlowSelectField(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val interactions = remember { MutableInteractionSource() }
    val colors = MaterialTheme.colorScheme
    val tint by animateColorAsState(colors.surfaceContainer, tween(240), label = "selector")
    Surface(
        onClick = onClick, enabled = enabled, interactionSource = interactions,
        modifier = modifier.fillMaxWidth().pressFeedback(interactions),
        color = tint, shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, if (enabled) colors.outline else colors.outlineVariant),
    ) {
        Row(
            Modifier.heightIn(min = 64.dp).padding(start = 16.dp, top = 9.dp, end = 12.dp, bottom = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                Text(value, style = MaterialTheme.typography.bodyLarge, color = if (enabled) colors.onSurface else colors.onSurfaceVariant,
                    maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Icon(if (enabled) Icons.Outlined.ExpandMore else Icons.Outlined.Lock, null,
                Modifier.size(22.dp), tint = if (enabled) colors.primary else colors.onSurfaceVariant)
        }
    }
}

@Composable
internal fun TokenFlowSwitchRow(
    label: String,
    checked: Boolean,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    description: String? = null,
    onChecked: (Boolean) -> Unit,
) {
    Row(
        modifier.fillMaxWidth().heightIn(min = 56.dp)
            .toggleable(checked, enabled = enabled, role = Role.Switch, onValueChange = onChecked)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(label, color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant)
            description?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        Switch(checked, onCheckedChange = null, enabled = enabled)
    }
}

@Composable
internal fun TokenFlowSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onSelect: (Int) -> Unit,
) {
    if (options.isEmpty()) return
    val colors = MaterialTheme.colorScheme
    val textMeasurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
    val widestLabel = remember(textMeasurer, labelStyle, options) {
        options.maxOf { textMeasurer.measure(it, labelStyle, maxLines = 1).size.width }
    }
    BoxWithConstraints(
        modifier.fillMaxWidth().selectableGroup()
            .background(colors.surfaceContainer, MaterialTheme.shapes.medium).padding(4.dp),
    ) {
        val cellWidth = with(LocalDensity.current) { widestLabel.toDp() } + 36.dp
        val count = ((maxWidth + 4.dp) / (cellWidth + 4.dp)).toInt().coerceIn(1, options.size)
        FlowRow(
            maxItemsInEachRow = if (count == 3 && options.size == 4) 2 else count,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            options.forEachIndexed { index, label ->
                val selected = index == selectedIndex
                val fill by animateColorAsState(if (selected) colors.primaryContainer else Color.Transparent, tween(160), label = "segment")
                val interactions = remember { MutableInteractionSource() }
                Surface(
                    modifier = Modifier.weight(1f).pressFeedback(interactions).selectable(
                        selected, interactionSource = interactions, indication = ripple(),
                        enabled = enabled, role = Role.RadioButton, onClick = { onSelect(index) },
                    ),
                    color = fill, shape = MaterialTheme.shapes.small,
                    border = if (selected) BorderStroke(1.dp, colors.primary) else null,
                ) {
                    Row(
                        Modifier.heightIn(min = 48.dp).padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AnimatedVisibility(
                            selected,
                            enter = fadeIn(tween(160)),
                            exit = fadeOut(tween(100)),
                        ) { Icon(Icons.Outlined.Check, null, Modifier.padding(end = 3.dp).size(16.dp), tint = colors.primary) }
                        Text(label, style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            color = when { !enabled -> colors.onSurfaceVariant; selected -> colors.onPrimaryContainer; else -> colors.onSurface })
                    }
                }
            }
        }
    }
}

internal data class PickerOption(
    val id: String,
    val label: String,
    val detail: String? = null,
    val enabled: Boolean = true,
)

@Composable
internal fun modelPickerOptions(state: AppUiState): List<PickerOption> {
    val vision = stringResource(R.string.vision_supported)
    return remember(state.providers, state.models, vision) {
        val providers = state.providers.associate { it.id to it.name }
        state.models.map { model ->
            val details = listOfNotNull(
                providers[model.providerId], model.remoteId.takeIf { it != model.displayName },
                vision.takeIf { model.visionStatus == VisionStatus.SUPPORTED },
            )
            PickerOption(model.id, model.displayName, details.joinToString(" · ").ifBlank { null })
        }
    }
}

@Composable
internal fun TokenFlowPicker(
    title: String,
    options: List<PickerOption>,
    selectedId: String?,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit,
) {
    PickerPanel(title, options, setOfNotNull(selectedId), onDismiss, onSelect)
}

@Composable
internal fun TokenFlowMultiPicker(
    title: String,
    options: List<PickerOption>,
    selectedIds: Set<String>,
    onDismiss: () -> Unit,
    onConfirm: (Set<String>) -> Unit,
) {
    var draft by rememberSaveable(
        stateSaver = listSaver<Set<String>, String>(save = { it.toList() }, restore = { it.toSet() }),
    ) { mutableStateOf(selectedIds) }
    PickerPanel(
        title, options, draft, onDismiss,
        onSelect = { draft = if (it in draft) draft - it else draft + it },
        onConfirm = { onConfirm(draft) },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PickerPanel(
    title: String,
    options: List<PickerOption>,
    selected: Set<String>,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit,
    onConfirm: (() -> Unit)? = null,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val filtered = remember(query, options) {
        val term = query.trim()
        if (term.isEmpty()) options else options.filter {
            it.label.contains(term, true) || it.detail?.contains(term, true) == true
        }
    }
    val first = remember(options) { options.indexOfFirst { it.id in selected }.coerceAtLeast(0) }
    val list = rememberLazyListState(first)
    LaunchedEffect(query, first) { list.scrollToItem(if (query.isBlank()) first else 0) }
    val colors = MaterialTheme.colorScheme
    val searchLabel = stringResource(R.string.tf_find_option)
    val panel: @Composable () -> Unit = {
        Column(
            Modifier.fillMaxWidth().heightIn(max = 640.dp).imePadding().padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                IconButton(onClick = onDismiss) { Icon(Icons.Outlined.Close, stringResource(R.string.close)) }
            }
            if (options.size > 5 || onConfirm != null) {
                TokenFlowSearchField(query, { query = it }, searchLabel,
                    Modifier.fillMaxWidth().testTag("picker_search"))
            }
            if (filtered.isEmpty()) Text(
                stringResource(R.string.tf_no_matches), Modifier.padding(vertical = 20.dp),
                color = colors.onSurfaceVariant,
            )
            LazyColumn(
                Modifier.weight(1f, fill = false).fillMaxWidth().then(if (onConfirm == null) Modifier.selectableGroup() else Modifier),
                state = list, verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                items(filtered, key = { it.id }) { option ->
                    val active = option.id in selected
                    val fill by animateColorAsState(if (active) colors.primaryContainer else Color.Transparent, tween(160), label = "choice")
                    val interaction = if (onConfirm == null) {
                        Modifier.selectable(active, enabled = option.enabled, role = Role.RadioButton) { onSelect(option.id) }
                    } else {
                        Modifier.toggleable(active, enabled = option.enabled, role = Role.Checkbox) { onSelect(option.id) }
                    }
                    Surface(shape = MaterialTheme.shapes.medium, color = fill) {
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 54.dp).then(interaction).padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            val contentColor = when {
                                !option.enabled -> colors.onSurfaceVariant
                                active -> colors.onPrimaryContainer
                                else -> colors.onSurface
                            }
                            if (onConfirm != null) Checkbox(active, onCheckedChange = null, enabled = option.enabled)
                            Column(Modifier.weight(1f)) {
                                Text(option.label, color = contentColor, fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal)
                                option.detail?.let { Text(it, style = MaterialTheme.typography.bodySmall,
                                    color = if (active) colors.onPrimaryContainer else colors.onSurfaceVariant) }
                            }
                            if (active && onConfirm == null) Icon(Icons.Outlined.Check, null, tint = colors.primary)
                        }
                    }
                }
            }
            if (onConfirm != null) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.selected_items, selected.size), Modifier.weight(1f))
                    TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
                    Button(onClick = onConfirm, modifier = Modifier.testTag("picker_confirm")) { Text(stringResource(R.string.confirm)) }
                }
            }
        }
    }
    val containerWidth = LocalWindowInfo.current.containerSize.width
    if (containerWidth < with(LocalDensity.current) { 600.dp.roundToPx() }) {
        ModalBottomSheet(
            onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = colors.surfaceContainerLowest,
        ) { panel() }
    } else {
        Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Surface(
                Modifier.padding(24.dp).widthIn(max = 520.dp), shape = MaterialTheme.shapes.large,
                color = colors.surfaceContainerLowest,
            ) { panel() }
        }
    }
}

@Composable
internal fun TokenFlowSection(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val background by animateColorAsState(colors.surfaceContainerLowest, tween(240), label = "section")
    Surface(
        modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large,
        color = background, contentColor = colors.onSurface,
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = .5f)),
    ) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = colors.primary)
            content()
        }
    }
}

@Composable
internal fun TokenFlowEditor(
    title: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    secure: Boolean = false,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false, decorFitsSystemWindows = false,
            securePolicy = if (secure) SecureFlagPolicy.SecureOn else SecureFlagPolicy.Inherit,
        ),
    ) {
        BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.Center) {
            val compact = maxWidth < 600.dp
            val bounds = if (compact) Modifier.fillMaxSize()
                else Modifier.padding(20.dp).widthIn(max = 680.dp).heightIn(max = 800.dp).fillMaxWidth()
            Surface(
                bounds.then(modifier),
                shape = if (compact) androidx.compose.ui.graphics.RectangleShape else MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.background,
            ) {
                Column {
                    Row(Modifier.fillMaxWidth().padding(start = 18.dp, end = 8.dp, top = 4.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        IconButton(onClick = onDismiss) { Icon(Icons.Outlined.Close, stringResource(R.string.close)) }
                    }
                    Column(
                        Modifier.weight(1f, fill = compact).fillMaxWidth().verticalScroll(rememberScrollState())
                            .padding(horizontal = if (compact) 16.dp else 24.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp), content = content,
                    )
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically, content = actions,
                    )
                }
            }
        }
    }
}

@Composable
internal fun TokenFlowScreen(
    modifier: Modifier = Modifier,
    footer: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    BoxWithConstraints(modifier.fillMaxSize().imePadding(), contentAlignment = Alignment.TopCenter) {
        val margin = if (maxWidth >= 600.dp) 24.dp else 16.dp
        Column(Modifier.widthIn(max = 760.dp).fillMaxSize()) {
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                    .padding(horizontal = margin, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp), content = content,
            )
            footer?.let {
                Box(Modifier.fillMaxWidth().padding(horizontal = margin, vertical = 8.dp)) { it() }
            }
        }
    }
}

@Composable
internal fun TokenFlowPrimaryButton(
    label: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true,
) {
    val source = remember { MutableInteractionSource() }
    Button(
        onClick, modifier.fillMaxWidth().heightIn(min = 50.dp).pressFeedback(source),
        enabled = enabled, shape = MaterialTheme.shapes.medium, interactionSource = source,
    ) { Text(label, style = MaterialTheme.typography.titleSmall) }
}
