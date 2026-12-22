package com.lyldz.evc.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/** Üstte kayan göstergeli sekmeler, altında yana kaydırılan sayfalar. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TabbedPages(
    titles: List<String>,
    modifier: Modifier = Modifier,
    state: PagerState = rememberPagerState { titles.size },
    page: @Composable (Int) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current
    LaunchedEffect(state.settledPage) { focus.clearFocus() }
    Column(modifier.fillMaxSize()) {
        PrimaryTabRow(selectedTabIndex = state.targetPage, containerColor = MaterialTheme.colorScheme.surface) {
            titles.forEachIndexed { index, title ->
                Tab(
                    selected = state.targetPage == index,
                    onClick = {
                        focus.clearFocus()
                        scope.launch { state.animateScrollToPage(index) }
                    },
                    unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    text = { Text(title, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false) },
                )
            }
        }
        HorizontalPager(state = state, modifier = Modifier.fillMaxSize()) { page(it) }
    }
}

/** Bir sekmenin kaydırılabilir içeriği. */
@Composable
fun PageColumn(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content,
    )
}
