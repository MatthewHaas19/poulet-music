package com.maxrave.simpmusic.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.compose.currentBackStackEntryAsState
import com.maxrave.simpmusic.ui.theme.scaledSp
import com.maxrave.simpmusic.ui.theme.typo
import org.jetbrains.compose.resources.stringResource
import kotlin.reflect.KClass

private val FADE = 14.dp

/** The phone's bottom bar: the mini player over named tabs, always open. */
@Composable
fun NuitBottomBar(
    navController: NavController,
    showAnalyticsTab: Boolean,
    showMixForYouTab: Boolean,
    reloadDestinationIfNeeded: (KClass<*>) -> Unit,
    miniPlayer: @Composable () -> Unit,
) {
    val entry by navController.currentBackStackEntryAsState()
    val tabs =
        listOfNotNull(
            BottomNavScreen.Home,
            BottomNavScreen.Search,
            BottomNavScreen.MixForYou.takeIf { showMixForYouTab },
            BottomNavScreen.Analytics.takeIf { showAnalyticsTab },
            BottomNavScreen.Library,
        )

    // A playlist opened from a tab belongs to no tab itself, so the last one shown stays lit.
    var selected by rememberSaveable { mutableIntStateOf(BottomNavScreen.Home.ordinal) }

    fun BottomNavScreen.isShown() = entry?.destination?.hierarchy?.any { it.hasRoute(destination::class) } == true
    LaunchedEffect(entry) { tabs.firstOrNull { it.isShown() }?.let { selected = it.ordinal } }

    NuitBottomBarContent(
        tabs = tabs,
        selected = selected,
        onSelect = { tab ->
            when {
                tab.isShown() -> reloadDestinationIfNeeded(tab.destination::class)

                tab.ordinal == selected -> navController.navigate(tab.destination) { launchSingleTop = true }

                else -> {
                    selected = tab.ordinal
                    navController.navigate(tab.destination) {
                        popUpTo(navController.graph.startDestinationId) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            }
        },
        miniPlayer = miniPlayer,
    )
}

@Composable
internal fun NuitBottomBarContent(
    tabs: List<BottomNavScreen>,
    selected: Int,
    onSelect: (BottomNavScreen) -> Unit,
    miniPlayer: @Composable () -> Unit,
) {
    val page = MaterialTheme.colorScheme.background
    val fade = with(LocalDensity.current) { FADE.toPx() }
    Column(
        // The page fades out over a short strip, and nothing of it shows behind the player or the tabs.
        Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(page.copy(alpha = 0f), page), endY = fade))
            .windowInsetsPadding(WindowInsets.navigationBars),
    ) {
        Spacer(Modifier.height(FADE))
        miniPlayer()
        Row(Modifier.fillMaxWidth().height(66.dp).selectableGroup()) {
            tabs.forEach { tab ->
                val isSelected = tab.ordinal == selected
                val color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .selectable(selected = isSelected, role = Role.Tab) { onSelect(tab) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                ) {
                    CompositionLocalProvider(LocalContentColor provides color) { tab.icon() }
                    Text(
                        text = stringResource(tab.title),
                        style = typo().bodySmall.copy(fontSize = scaledSp(12)),
                        color = color,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }
            }
        }
    }
}
