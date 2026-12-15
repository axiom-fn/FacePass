package io.github.axiom_fn.facepass.app

import android.Manifest
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Bundle
import android.util.LruCache
import android.view.HapticFeedbackConstants
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import io.github.axiom_fn.facepass.R
import io.github.axiom_fn.facepass.judgment.Assent
import io.github.axiom_fn.facepass.judgment.FluidSpan
import io.github.axiom_fn.facepass.judgment.KeyTrial
import io.github.axiom_fn.facepass.judgment.Warrant
import io.github.axiom_fn.facepass.judgment.Whitelist
import io.github.libxposed.service.XposedService
import java.util.concurrent.Executors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.DropdownImpl
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.InputField
import top.yukonga.miuix.kmp.basic.ListPopupColumn
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.PopupPositionProvider
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Slider
import top.yukonga.miuix.kmp.basic.SliderDefaults
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.extra.SuperArrow
import top.yukonga.miuix.kmp.extra.SuperBottomSheet
import top.yukonga.miuix.kmp.extra.SuperListPopup
import top.yukonga.miuix.kmp.extra.SuperSwitch
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController
import top.yukonga.miuix.kmp.theme.miuixUnevenShape
import top.yukonga.miuix.kmp.utils.overScrollVertical

/**
 * The settings screen, drawn in Miuix: the module's state; the Fluid Cloud length (FluidSpan), previewed
 * while it is dragged, the unlock required before face (Warrant), and the key trial (KeyTrial); the chosen apps,
 * each with whether face continues by itself and whether it is waived from the warrant; and every other app,
 * to be chosen. What FacePass is, and who made it, is behind the mark at the top;
 * beside it, the language the screen speaks, kept as the app's own language by the system.
 */
class SettingsActivity : ComponentActivity() {

    private class AppEntry(
        val packageName: String,
        val label: String,
        val isSystem: Boolean,
        val info: ApplicationInfo,
    )

    private val worker = Executors.newSingleThreadExecutor()
    private val icons = LruCache<String, ImageBitmap>(ICON_CACHE)

    private val preview = FluidPreview(this) {
        requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        notice = getString(R.string.fluid_need_permission)
    }

    private var prefs by mutableStateOf<SharedPreferences?>(null)

    /** Installed apps, sorted by name; null while they are read. */
    private var apps by mutableStateOf<List<AppEntry>?>(null)
    private var selected by mutableStateOf<Set<String>>(emptySet())

    /** Chosen apps that keep the Continue step (Assent); every other chosen app continues by itself. */
    private var awaiting by mutableStateOf<Set<String>>(emptySet())
    private var span by mutableIntStateOf(FluidSpan.MIN)
    private var keyTrial by mutableStateOf(false)
    private var warrant by mutableStateOf(Warrant.Level.OFF)

    /** Chosen apps that keep face however the screen was unlocked. */
    private var waived by mutableStateOf<Set<String>>(emptySet())

    /**
     * Whether the choice of apps is kept from change, so that a list scrolled by does not take a stray touch
     * for one. Only which apps are chosen is kept; an app's own options are not. The activity's own preference,
     * not the module's.
     */
    private var locked by mutableStateOf(false)

    /** A word in place of the state's detail, until the whitelist next changes. */
    private var notice by mutableStateOf<String?>(null)

    private val serviceListener: (XposedService?) -> Unit = { runOnUiThread { onServiceChanged(it) } }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            val controller = remember { ThemeController(ColorSchemeMode.System) }
            MiuixTheme(controller = controller) { Screen() }
        }
        locked = getPreferences(MODE_PRIVATE).getBoolean(KEY_LOCKED, false)
        FacePassApp.addServiceListener(serviceListener)
        onServiceChanged(FacePassApp.service)
        loadApps()
    }

    override fun onDestroy() {
        preview.close()
        FacePassApp.removeServiceListener(serviceListener)
        worker.shutdownNow()
        super.onDestroy()
    }

    @Composable
    private fun Screen() {
        val scroll = MiuixScrollBehavior()
        var query by rememberSaveable { mutableStateOf("") }
        var showSystem by rememberSaveable { mutableStateOf(false) }
        var opened by remember { mutableStateOf<AppEntry?>(null) }
        var about by remember { mutableStateOf(false) }
        val connected = prefs != null
        val all = apps
        val chosen = remember(all, selected) { all.orEmpty().filter { it.packageName in selected } }
        val found = remember(all, query, showSystem, selected) { found(all.orEmpty(), query.trim(), showSystem) }

        Scaffold(
            topBar = {
                TopAppBar(
                    title = stringResource(R.string.app_name),
                    scrollBehavior = scroll,
                    actions = {
                        IconButton(onClick = ::toggleLock) {
                            Icon(
                                imageVector = if (locked) Marks.Locked else Marks.Unlocked,
                                contentDescription = stringResource(
                                    if (locked) R.string.apps_unlock else R.string.apps_lock,
                                ),
                                tint = MiuixTheme.colorScheme.onSurface,
                            )
                        }
                        LanguageChoice()
                        IconButton(onClick = { about = true }, modifier = Modifier.padding(end = 12.dp)) {
                            Icon(
                                imageVector = Marks.Info,
                                contentDescription = stringResource(R.string.about),
                                tint = MiuixTheme.colorScheme.onSurface,
                            )
                        }
                    },
                )
            },
        ) { padding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .overScrollVertical()
                    .nestedScroll(scroll.nestedScrollConnection),
                contentPadding = PaddingValues(
                    top = padding.calculateTopPadding(),
                    bottom = padding.calculateBottomPadding() + 16.dp,
                ),
                overscrollEffect = null,
            ) {
                item(key = "state") { State(connected) }

                item(key = "settings") {
                    SmallTitle(text = stringResource(R.string.section_settings))
                    Card(modifier = Modifier.padding(horizontal = 12.dp)) {
                        BasicComponent(
                            title = stringResource(R.string.fluid_span),
                            endActions = {
                                // Read from the shortest, as 0, whatever step it is kept as.
                                Text(
                                    text = "${span - FluidSpan.MIN}",
                                    color = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                )
                            },
                            insideMargin = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp),
                        )
                        Slider(
                            value = span.toFloat(),
                            onValueChange = ::onSpanDragged,
                            onValueChangeFinished = preview::rested,
                            valueRange = FluidSpan.MIN.toFloat()..FluidSpan.MAX.toFloat(),
                            steps = FluidSpan.MAX - FluidSpan.MIN - 1,
                            enabled = connected,
                            hapticEffect = SliderDefaults.SliderHapticEffect.None,
                            modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 12.dp),
                        )
                        WarrantChoice(connected)
                        SuperSwitch(
                            title = stringResource(R.string.key_trial),
                            summary = stringResource(R.string.key_trial_summary),
                            checked = keyTrial,
                            onCheckedChange = { chooseKeyTrial(it) },
                            enabled = connected,
                        )
                        SuperSwitch(
                            title = stringResource(R.string.show_system),
                            checked = showSystem,
                            onCheckedChange = { showSystem = it },
                        )
                    }
                }

                if (chosen.isNotEmpty()) {
                    item(key = "chosen-title") {
                        SmallTitle(text = stringResource(R.string.section_chosen, chosen.size))
                    }
                    group(chosen, prefix = "chosen") { app ->
                        BasicComponent(
                            title = app.label,
                            summary = summaryOf(app),
                            startAction = { AppIcon(app) },
                            endActions = {
                                Checkbox(
                                    checked = true,
                                    onCheckedChange = { toggle(app) },
                                    enabled = connected && !locked,
                                )
                            },
                            onClick = { opened = app },
                            enabled = connected,
                        )
                    }
                }

                item(key = "search") {
                    InputField(
                        query = query,
                        onQueryChange = { query = it },
                        onSearch = { },
                        expanded = false,
                        onExpandedChange = { },
                        label = stringResource(R.string.search_hint),
                        modifier = Modifier.fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .padding(top = 20.dp, bottom = 4.dp),
                    )
                }

                item(key = "others-title") { SmallTitle(text = stringResource(R.string.section_apps)) }
                when {
                    all == null -> item(key = "loading") { Line(stringResource(R.string.loading)) }
                    found.isEmpty() -> item(key = "none") { Line(stringResource(R.string.no_match)) }
                    else -> group(found, prefix = "found") { app ->
                        val isChosen = app.packageName in selected
                        BasicComponent(
                            title = app.label,
                            summary = if (isChosen) summaryOf(app) else app.packageName,
                            startAction = { AppIcon(app) },
                            endActions = {
                                Checkbox(
                                    checked = isChosen,
                                    onCheckedChange = { toggle(app) },
                                    enabled = connected && !locked,
                                )
                            },
                            onClick = { if (isChosen) opened = app else toggle(app) },
                            enabled = connected && (isChosen || !locked),
                        )
                    }
                }
            }

            // Inside the Scaffold: Miuix draws sheets only where a Scaffold hosts them.
            opened?.let { app -> Options(app, onDismiss = { opened = null }) }
            if (about) About(onDismiss = { about = false })
        }
    }

    /** The module's state, the one coloured card. */
    @Composable
    private fun State(connected: Boolean) {
        val colors = MiuixTheme.colorScheme
        val content = if (connected) colors.onPrimary else colors.onErrorContainer
        Card(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(top = 12.dp),
            colors = CardDefaults.defaultColors(
                color = if (connected) colors.primary else colors.errorContainer,
                contentColor = content,
            ),
            insideMargin = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
        ) {
            Text(
                text = stringResource(if (connected) R.string.state_on else R.string.state_off),
                color = content,
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = notice ?: if (connected) {
                    stringResource(R.string.state_on_detail, selected.size)
                } else {
                    stringResource(R.string.state_off_detail)
                },
                color = content.copy(alpha = 0.8f),
                fontSize = 14.sp,
            )
        }
    }

    /** Rows drawn as one card: rounded at the group's ends only. */
    private fun LazyListScope.group(entries: List<AppEntry>, prefix: String, row: @Composable (AppEntry) -> Unit) {
        itemsIndexed(entries, key = { _, app -> "$prefix:${app.packageName}" }) { index, app ->
            val top = if (index == 0) CardDefaults.CornerRadius else 0.dp
            val bottom = if (index == entries.lastIndex) CardDefaults.CornerRadius else 0.dp
            Box(
                modifier = Modifier
                    .padding(horizontal = 12.dp)
                    .clip(miuixUnevenShape(topStart = top, topEnd = top, bottomEnd = bottom, bottomStart = bottom))
                    .background(MiuixTheme.colorScheme.surfaceContainer),
            ) { row(app) }
        }
    }

    /**
     * The warrant, a slider of three steps from off to strict: its level at the end of the title, the name of
     * each step beneath, and what the chosen one does below them.
     */
    @Composable
    private fun WarrantChoice(connected: Boolean) {
        val colors = MiuixTheme.colorScheme
        val levels = Warrant.Level.entries
        BasicComponent(
            title = stringResource(R.string.warrant),
            endActions = {
                Text(text = stringResource(wordingOf(warrant).name), color = colors.onSurfaceVariantActions)
            },
            insideMargin = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp),
        )
        Slider(
            value = warrant.step.toFloat(),
            onValueChange = { chooseWarrant(Warrant.Level.of(Math.round(it))) },
            valueRange = 0f..levels.last().step.toFloat(),
            steps = levels.size - 2,
            enabled = connected,
            hapticEffect = SliderDefaults.SliderHapticEffect.None,
            showKeyPoints = true,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 6.dp)) {
            levels.forEachIndexed { index, level ->
                Text(
                    text = stringResource(wordingOf(level).mark),
                    fontSize = 12.sp,
                    color = if (level == warrant) colors.primary else colors.onSurfaceVariantSummary,
                    textAlign = when (index) {
                        0 -> TextAlign.Start
                        levels.lastIndex -> TextAlign.End
                        else -> TextAlign.Center
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Text(
            text = stringResource(wordingOf(warrant).summary),
            fontSize = 13.sp,
            color = colors.onSurfaceVariantSummary,
            modifier = Modifier.padding(horizontal = 16.dp).padding(top = 10.dp, bottom = 14.dp),
        )
    }

    /** A chosen app's line: how face continues, and the waiver while a warrant is required. */
    @Composable
    private fun summaryOf(app: AppEntry): String {
        val step = stringResource(
            if (app.packageName in awaiting) R.string.continue_awaited else R.string.continue_auto,
        )
        val isWaived = warrant != Warrant.Level.OFF && app.packageName in waived
        return if (isWaived) stringResource(R.string.warrant_waived_mark, step) else step
    }

    /**
     * A chosen app's options, in a sheet: whether face continues by itself, whether it is waived from the
     * warrant while one is required, and leaving the list. Drawn as the screen is, white on the grey ground,
     * so that a switch left off shows as plainly as it does there.
     */
    @Composable
    private fun Options(app: AppEntry, onDismiss: () -> Unit) {
        var show by remember(app.packageName) { mutableStateOf(true) }
        SuperBottomSheet(
            show = show,
            title = app.label,
            backgroundColor = MiuixTheme.colorScheme.surface,
            onDismissRequest = { show = false },
            onDismissFinished = onDismiss,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Card {
                    SuperSwitch(
                        title = stringResource(R.string.auto_continue),
                        summary = stringResource(R.string.auto_continue_summary),
                        checked = app.packageName !in awaiting,
                        onCheckedChange = { setAutoContinue(app, it) },
                    )
                    if (warrant != Warrant.Level.OFF) {
                        SuperSwitch(
                            title = stringResource(R.string.warrant_waived),
                            summary = stringResource(R.string.warrant_waived_summary),
                            checked = app.packageName in waived,
                            onCheckedChange = { setWaived(app, it) },
                        )
                    }
                }
                TextButton(
                    text = stringResource(R.string.remove),
                    colors = ButtonDefaults.textButtonColors(color = MiuixTheme.colorScheme.surfaceContainer),
                    onClick = {
                        toggle(app)
                        show = false
                    },
                    enabled = !locked,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                )
            }
        }
    }

    /**
     * The language button and its list. The choice is the app's own language, which Android keeps and applies
     * itself, recreating the screen; following the system clears it.
     */
    @Composable
    private fun LanguageChoice() {
        var show by remember { mutableStateOf(false) }
        val options = listOf(stringResource(R.string.language_system)) + Language.OFFERED.map { it.second }
        val chosen = remember { Language.chosen(this@SettingsActivity) }
        Box {
            IconButton(onClick = { show = true }) {
                Icon(
                    imageVector = Marks.Globe,
                    contentDescription = stringResource(R.string.language),
                    tint = MiuixTheme.colorScheme.onSurface,
                )
            }
            SuperListPopup(
                show = show,
                alignment = PopupPositionProvider.Align.End,
                onDismissRequest = { show = false },
            ) {
                ListPopupColumn {
                    options.forEachIndexed { index, option ->
                        DropdownImpl(
                            text = option,
                            optionSize = options.size,
                            isSelected = index == chosen,
                            index = index,
                            onSelectedIndexChange = {
                                show = false
                                if (it != chosen) Language.choose(this@SettingsActivity, it)
                            },
                        )
                    }
                }
            }
        }
    }

    /** What FacePass is, its version, and who made it, with the way to its repository. */
    @Composable
    private fun About(onDismiss: () -> Unit) {
        var show by remember { mutableStateOf(true) }
        val icon = remember { bitmap(packageManager.getApplicationIcon(packageName), ICON_LARGE_PX) }
        val version = remember {
            runCatching { packageManager.getPackageInfo(packageName, 0).versionName }.getOrNull().orEmpty()
        }
        SuperBottomSheet(
            show = show,
            backgroundColor = MiuixTheme.colorScheme.surface,
            onDismissRequest = { show = false },
            onDismissFinished = onDismiss,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                icon?.let { Image(bitmap = it, contentDescription = null, modifier = Modifier.size(72.dp)) }
                Spacer(modifier = Modifier.height(12.dp))
                Text(text = stringResource(R.string.app_name), fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    text = stringResource(R.string.about_version, version),
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    fontSize = 14.sp,
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.about_intro),
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    fontSize = 15.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 8.dp),
                )
                Spacer(modifier = Modifier.height(20.dp))
                Card(modifier = Modifier.fillMaxWidth()) {
                    SuperArrow(
                        title = AUTHOR,
                        summary = stringResource(R.string.about_author),
                        onClick = { runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(REPOSITORY))) } },
                    )
                }
            }
        }
    }

    @Composable
    private fun Line(text: String) {
        Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
            Text(text = text, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
        }
    }

    @Composable
    private fun AppIcon(app: AppEntry) {
        val icon by produceState(icons.get(app.packageName), app.packageName) {
            if (value == null) {
                value = withContext(Dispatchers.IO) {
                    runCatching { app.info.loadIcon(packageManager) }.getOrNull()?.let { bitmap(it, ICON_PX) }
                }?.also { icons.put(app.packageName, it) }
            }
        }
        Box(modifier = Modifier.padding(end = 14.dp).size(42.dp)) {
            icon?.let { Image(bitmap = it, contentDescription = null, modifier = Modifier.size(42.dp)) }
        }
    }

    private fun bitmap(icon: Drawable, px: Int): ImageBitmap? =
        runCatching { icon.toBitmap(px, px).asImageBitmap() }.getOrNull()

    /**
     * The apps listed below the search: without a query, those not chosen; with one, every app it matches,
     * the chosen among them, so that a chosen app is found where it is looked for.
     */
    private fun found(all: List<AppEntry>, query: String, showSystem: Boolean): List<AppEntry> =
        if (query.isEmpty()) {
            all.filter { it.packageName !in selected && (showSystem || !it.isSystem) }
        } else {
            all.filter {
                (it.packageName in selected || showSystem || !it.isSystem) &&
                    (it.label.contains(query, ignoreCase = true) || it.packageName.contains(query, ignoreCase = true))
            }
        }

    /** Each step is kept at once and shown at once, as a scan shows it, until the drag rests. */
    private fun onSpanDragged(value: Float) {
        val step = Math.round(value).coerceIn(FluidSpan.MIN, FluidSpan.MAX)
        if (step != span) tick()
        span = step
        prefs?.edit()?.putInt(FluidSpan.KEY, step)?.apply()
        preview.dragged(step)
    }

    private fun onServiceChanged(service: XposedService?) {
        val connected = service?.let { runCatching { it.getRemotePreferences(Whitelist.PREFS_GROUP) }.getOrNull() }
        prefs = connected
        selected = connected?.getStringSet(Whitelist.KEY_PACKAGES, null)?.toSet().orEmpty()
        awaiting = connected?.getStringSet(Assent.KEY_PACKAGES, null)?.toSet().orEmpty()
        span = (connected?.getInt(FluidSpan.KEY, FluidSpan.MIN) ?: FluidSpan.MIN).coerceIn(FluidSpan.MIN, FluidSpan.MAX)
        keyTrial = connected?.getBoolean(KeyTrial.KEY, false) == true
        val off = Warrant.Level.OFF.step
        warrant = Warrant.Level.of(connected?.getInt(Warrant.KEY_LEVEL, off) ?: off)
        waived = connected?.getStringSet(Warrant.KEY_WAIVED, null)?.toSet().orEmpty()
        notice = null
    }

    private fun loadApps() {
        val pm = packageManager
        val selfPackage = packageName
        worker.execute {
            val loaded = pm.getInstalledApplications(PackageManager.ApplicationInfoFlags.of(0))
                .asSequence()
                .filter { it.packageName != selfPackage }
                .map {
                    AppEntry(
                        packageName = it.packageName,
                        label = it.loadLabel(pm).toString(),
                        isSystem = it.flags and
                            (ApplicationInfo.FLAG_SYSTEM or ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0,
                        info = it,
                    )
                }
                .sortedBy { it.label.lowercase() }
                .toList()
            runOnUiThread { if (!isDestroyed) apps = loaded }
        }
    }

    private fun toggle(app: AppEntry) {
        if (locked) return
        val editablePrefs = prefs ?: return
        selected = if (app.packageName in selected) selected - app.packageName else selected + app.packageName
        editablePrefs.edit().putStringSet(Whitelist.KEY_PACKAGES, HashSet(selected)).apply()
        notice = null
    }

    private fun toggleLock() {
        locked = !locked
        getPreferences(MODE_PRIVATE).edit().putBoolean(KEY_LOCKED, locked).apply()
    }

    private fun setAutoContinue(app: AppEntry, on: Boolean) {
        val editablePrefs = prefs ?: return
        awaiting = if (on) awaiting - app.packageName else awaiting + app.packageName
        editablePrefs.edit().putStringSet(Assent.KEY_PACKAGES, HashSet(awaiting)).apply()
    }

    private fun chooseKeyTrial(on: Boolean) {
        val editablePrefs = prefs ?: return
        keyTrial = on
        editablePrefs.edit().putBoolean(KeyTrial.KEY, on).apply()
    }

    /**
     * Kept only when the step changes, not at every move of the drag. Each change is felt, firmly and at every
     * step; Miuix's own is felt at the two ends alone.
     */
    private fun chooseWarrant(level: Warrant.Level) {
        val editablePrefs = prefs ?: return
        if (level == warrant) return
        window.decorView.performHapticFeedback(HapticFeedbackConstants.GESTURE_THRESHOLD_ACTIVATE)
        warrant = level
        editablePrefs.edit().putInt(Warrant.KEY_LEVEL, level.step).apply()
    }

    /** The length's step passed: the tick Android gives a segmented slider, as the device's motor plays it. */
    private fun tick() {
        window.decorView.performHapticFeedback(HapticFeedbackConstants.SEGMENT_TICK)
    }

    private fun setWaived(app: AppEntry, on: Boolean) {
        val editablePrefs = prefs ?: return
        waived = if (on) waived + app.packageName else waived - app.packageName
        editablePrefs.edit().putStringSet(Warrant.KEY_WAIVED, HashSet(waived)).apply()
    }

    /** A level's words: its name beside the title, its mark beneath the slider, and what it does. */
    private class Wording(@StringRes val name: Int, @StringRes val mark: Int, @StringRes val summary: Int)

    private fun wordingOf(level: Warrant.Level) = when (level) {
        Warrant.Level.OFF -> Wording(R.string.warrant_off, R.string.warrant_off, R.string.warrant_off_summary)
        Warrant.Level.LOOSE ->
            Wording(R.string.warrant_loose, R.string.warrant_loose_mark, R.string.warrant_loose_summary)
        Warrant.Level.STRICT ->
            Wording(R.string.warrant_strict, R.string.warrant_strict_mark, R.string.warrant_strict_summary)
    }

    private companion object {
        const val ICON_PX = 126
        const val ICON_LARGE_PX = 216

        const val AUTHOR = "axiom-fn"
        const val REPOSITORY = "https://github.com/axiom-fn/FacePass"
        const val ICON_CACHE = 200

        /** Whether the choice of apps is locked, in the activity's own preferences. */
        const val KEY_LOCKED = "apps_locked"
    }
}
