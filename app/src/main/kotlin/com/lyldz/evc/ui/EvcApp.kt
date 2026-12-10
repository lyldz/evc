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
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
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

private enum class Screen { HOME, SETTINGS, GYM }

private enum class Tab(val title: String, val icon: Int) {
    ONE_REP_MAX("1RM & RPE", R.drawable.ic_calculator),
    PLATES("Plaka", R.drawable.ic_barbell),
    HISTORY("Geçmiş", R.drawable.ic_history),
    STATS("İstatistik", R.drawable.ic_stats),
}

private const val UNDO_MS = 5_000L

@Composable
fun EvcApp(viewModel: MainViewModel) {
    val loaded by viewModel.data.collectAsStateWithLifecycle()
    val data = loaded ?: return
    val checkStatus by viewModel.checkStatus.collectAsStateWithLifecycle()
    val update: (AppData.() -> AppData) -> Unit = viewModel::update

    var tab by rememberSaveable { mutableStateOf(Tab.ONE_REP_MAX) }
    // Salonum hem Plaka'dan hem Ayarlar'dan açılır; geri tuşu geldiği yere döner.
    var stack by rememberSaveable { mutableStateOf(listOf(Screen.HOME.name)) }
    val screen = Screen.valueOf(stack.last())
    val focus = LocalFocusManager.current
    fun open(next: Screen) {
        focus.clearFocus()
        stack = stack + next.name
    }
    fun back() {
        focus.clearFocus()
        if (stack.size > 1) stack = stack.dropLast(1)
    }
    BackHandler(enabled = stack.size > 1) { back() }

    val oneRepMaxList = rememberLazyListState()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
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
                    Modifier.fillMaxWidth().statusBarsPadding().height(64.dp).padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    when (screen) {
                        Screen.HOME -> {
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
                            if (tab == Tab.PLATES) {
                                IconAction(R.drawable.ic_gym, "Salonum", { open(Screen.GYM) })
                            }
                            IconAction(R.drawable.ic_settings, "Ayarlar", { open(Screen.SETTINGS) })
                        }
                        else -> {
                            IconAction(R.drawable.ic_back, "Geri", ::back)
                            Text(
                                if (screen == Screen.GYM) "Salonum" else "Ayarlar",
                                style = MaterialTheme.typography.titleLarge,
                            )
                        }
                    }
                }
            }
        },
        bottomBar = {
            if (screen == Screen.HOME) {
                SlidingSegments(
                    count = Tab.entries.size,
                    selected = tab.ordinal,
                    onSelect = {
                        focus.clearFocus()
                        tab = Tab.entries[it]
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    height = 64.dp,
                ) { index, color ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(painterResource(Tab.entries[index].icon), contentDescription = null, tint = color)
                        Text(Tab.entries[index].title, color = color, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).imePadding()) {
            data.availableUpdate()?.takeIf { screen == Screen.HOME }?.let { UpdateBanner(it) }
            AnimatedContent(
                targetState = screen to tab,
                transitionSpec = {
                    fun order(state: Pair<Screen, Tab>) = state.first.ordinal * Tab.entries.size + state.second.ordinal
                    val forward = order(targetState) > order(initialState)
                    val direction = if (forward) 1 else -1
                    (fadeIn(Motion.medium()) + slideInHorizontally(Motion.medium()) { direction * it / 8 }) togetherWith
                        (fadeOut(Motion.small()) + slideOutHorizontally(Motion.medium()) { -direction * it / 8 })
                },
                label = "screen",
            ) { (shownScreen, shownTab) ->
                when (shownScreen) {
                    Screen.HOME -> when (shownTab) {
                        Tab.ONE_REP_MAX -> OneRepMaxScreen(
                            data = data,
                            listState = oneRepMaxList,
                            update = update,
                            onSendToPlate = {
                                focus.clearFocus()
                                update { sendToPlate(it) }
                                tab = Tab.PLATES
                            },
                            onDeleteRecord = ::deleteRecord,
                            onSaved = { lift, id ->
                                offerUndo("${lift.title} geçmişe kaydedildi") { copy(history = history.remove(lift, id)) }
                            },
                        )
                        Tab.PLATES -> PlateScreen(data, update) { open(Screen.GYM) }
                        Tab.HISTORY -> HistoryScreen(data, update, ::deleteRecord)
                        Tab.STATS -> StatsScreen(data)
                    }
                    Screen.SETTINGS -> SettingsScreen(data, checkStatus, update, viewModel::checkForUpdate) { open(Screen.GYM) }
                    Screen.GYM -> GymScreen(data, update, ::offerUndo)
                }
            }
        }
    }
}

@Composable
private fun RowScope.Title() {
    Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Image(painterResource(R.drawable.ic_evc_mark), contentDescription = null, modifier = Modifier.size(30.dp))
        Text("Evc", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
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
        Modifier.fillMaxWidth().padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("Yeni sürüm: v${update.version}", Modifier.weight(1f), color = MaterialTheme.colorScheme.primary)
        PressButton("İndir", { openDownload(context, update) }, primary = true)
    }
}
