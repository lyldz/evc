package com.lyldz.evc.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lyldz.evc.BuildConfig
import com.lyldz.evc.R
import com.lyldz.evc.data.AppData
import com.lyldz.evc.domain.Lift
import com.lyldz.evc.domain.LiftRecord
import com.lyldz.evc.domain.Update
import com.lyldz.evc.domain.WeightUnit
import com.lyldz.evc.domain.label
import com.lyldz.evc.ui.components.IconAction
import com.lyldz.evc.ui.components.PressButton
import com.lyldz.evc.ui.components.SlidingSegments
import com.lyldz.evc.ui.components.TextSegments
import com.lyldz.evc.ui.screens.GymScreen
import com.lyldz.evc.ui.screens.HistoryScreen
import com.lyldz.evc.ui.screens.OneRepMaxScreen
import com.lyldz.evc.ui.screens.PlateScreen
import com.lyldz.evc.ui.screens.SettingsScreen
import com.lyldz.evc.ui.screens.StatsScreen
import com.lyldz.evc.ui.theme.Motion
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/** Alt menü; Salonum bir sekmenin üstüne açılır. */
private enum class Tab(val title: String, val icon: Int) {
    CALCULATE("Hesapla", R.drawable.ic_calculator),
    PLATES("Plaka", R.drawable.ic_barbell),
    HISTORY("Geçmiş", R.drawable.ic_history),
    STATS("İstatistik", R.drawable.ic_stats),
    SETTINGS("Ayarlar", R.drawable.ic_settings),
}

private const val UNDO_MS = 5_000L

@Composable
fun EvcApp(viewModel: MainViewModel) {
    val loaded by viewModel.data.collectAsStateWithLifecycle()
    val data = loaded ?: return
    val checkStatus by viewModel.checkStatus.collectAsStateWithLifecycle()
    val saveFailed by viewModel.saveFailed.collectAsStateWithLifecycle()
    val update: (AppData.() -> AppData) -> Unit = viewModel::update

    var tab by rememberSaveable { mutableStateOf(Tab.CALCULATE) }
    // Salonum hem Plaka'dan hem Ayarlar'dan açılır; geri tuşu geldiği yere döner.
    var gymOpen by rememberSaveable { mutableStateOf(false) }
    val focus = LocalFocusManager.current
    fun show(next: Tab) {
        focus.clearFocus()
        gymOpen = false
        tab = next
    }
    fun openGym() {
        focus.clearFocus()
        gymOpen = true
    }
    fun back() {
        focus.clearFocus()
        gymOpen = false
    }
    BackHandler(enabled = gymOpen) { back() }

    // Sekme değiştirip dönünce üst sekme ve kaydırma konumu korunur.
    val saved = rememberSaveableStateHolder()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(saveFailed) {
        if (saveFailed) {
            snackbar.showSnackbar("Değişiklikler kaydedilemedi. Disk alanını kontrol et.")
        }
    }
    fun offerUndo(message: String, undo: AppData.() -> AppData) {
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            val result = withTimeoutOrNull(UNDO_MS) {
                snackbar.showSnackbar(message, actionLabel = "Geri al", duration = SnackbarDuration.Indefinite)
            }
            if (result == SnackbarResult.ActionPerformed) update(undo)
        }
    }

    fun deleteRecord(lift: Lift, record: LiftRecord) {
        update { copy(history = history.remove(lift, record.id)) }
        offerUndo("Kayıt silindi") { copy(history = history.add(lift, record)) }
    }

    UpdateNotification(data) { version -> update { copy(notifiedVersion = version) } }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            Surface(color = MaterialTheme.colorScheme.surface) {
                Row(
                    Modifier.fillMaxWidth().statusBarsPadding().height(56.dp).padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (gymOpen) {
                        IconAction(R.drawable.ic_back, "Geri", ::back)
                        Text("Salonum", style = MaterialTheme.typography.titleLarge)
                    } else {
                        Title()
                        TextSegments(
                            options = WeightUnit.entries.map { it.label },
                            selected = data.unit.ordinal,
                            onSelect = {
                                focus.clearFocus()
                                update { withUnit(WeightUnit.entries[it]) }
                            },
                            modifier = Modifier.width(96.dp),
                        )
                        if (tab == Tab.PLATES) IconAction(R.drawable.ic_gym, "Salonum", ::openGym)
                    }
                }
            }
        },
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
                SlidingSegments(
                    count = Tab.entries.size,
                    selected = tab.ordinal,
                    onSelect = { show(Tab.entries[it]) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    height = 60.dp,
                ) { index, color ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(painterResource(Tab.entries[index].icon), contentDescription = null, tint = color)
                        Text(Tab.entries[index].title, color = color, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    }
                }
            }
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).imePadding()) {
            data.availableUpdate()?.takeIf { !gymOpen }?.let { UpdateBanner(it) }
            AnimatedContent(
                targetState = tab to gymOpen,
                transitionSpec = {
                    fun order(state: Pair<Tab, Boolean>) = state.first.ordinal * 2 + if (state.second) 1 else 0
                    val direction = if (order(targetState) > order(initialState)) 1 else -1
                    (fadeIn(Motion.medium()) + slideInHorizontally(Motion.medium()) { direction * it / 12 }) togetherWith
                        (fadeOut(Motion.small()) + slideOutHorizontally(Motion.medium()) { -direction * it / 12 })
                },
                label = "screen",
            ) { (shownTab, shownGym) ->
                saved.SaveableStateProvider(if (shownGym) "GYM" else shownTab.name) {
                    if (shownGym) {
                        GymScreen(data, update, ::offerUndo)
                    } else {
                        when (shownTab) {
                            Tab.CALCULATE -> OneRepMaxScreen(
                                data = data,
                                update = update,
                                onSendToPlate = {
                                    focus.clearFocus()
                                    update { sendToPlate(it) }
                                    // Plaka hep Hedef sekmesiyle açılır.
                                    saved.removeState(Tab.PLATES.name)
                                    tab = Tab.PLATES
                                },
                                onDeleteRecord = ::deleteRecord,
                                onSaved = { lift, id ->
                                    offerUndo("${lift.title} geçmişe kaydedildi") { copy(history = history.remove(lift, id)) }
                                },
                            )
                            Tab.PLATES -> PlateScreen(data, update, ::openGym)
                            Tab.HISTORY -> HistoryScreen(data, update, ::deleteRecord)
                            Tab.STATS -> StatsScreen(data, update)
                            Tab.SETTINGS -> SettingsScreen(data, checkStatus, update, viewModel::checkForUpdate, ::openGym)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RowScope.Title() {
    Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Image(painterResource(R.drawable.ic_evc_mark), contentDescription = null, modifier = Modifier.size(30.dp))
        Text("Evc", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, maxLines = 1)
        Text(
            "v${BuildConfig.VERSION_NAME}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@Composable
private fun UpdateBanner(update: Update) {
    val context = LocalContext.current
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("Yeni sürüm: v${update.version}", Modifier.weight(1f), color = MaterialTheme.colorScheme.primary)
        PressButton("İndir", { openDownload(context, update) }, primary = true)
    }
}
