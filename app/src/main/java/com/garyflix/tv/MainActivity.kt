package com.garyflix.tv

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

sealed interface Route {
    data class Detail(val media: Media) : Route
    data class Play(val media: Media, val key: String, val title: String, val url: String) : Route
    data object Login : Route
}

class Nav {
    val stack = mutableStateListOf<Route>()
    var tab by mutableStateOf(0)
    fun push(r: Route) { stack.add(r) }
    fun pop() { if (stack.isNotEmpty()) stack.removeAt(stack.lastIndex) }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val repo = Repo(applicationContext)
        setContent { App(repo) }
    }
}

@Composable
fun App(repo: Repo) {
    val nav = remember { Nav() }
    var menuHidden by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { repo.sync() }
    BackHandler(enabled = nav.stack.isNotEmpty()) { nav.pop() }
    BackHandler(enabled = nav.stack.isEmpty() && nav.tab != 0) { nav.tab = 0 }
    BackHandler(enabled = menuHidden) { menuHidden = false }

    MaterialTheme(colorScheme = darkColorScheme(primary = C.red, background = C.bg, surface = C.bg, onSurface = Color.White)) {
        Surface(Modifier.fillMaxSize(), color = C.bg, contentColor = Color.White) {
            Box(
                Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)),
            ) {
                when (val top = nav.stack.lastOrNull()) {
                    is Route.Play -> PlayerScreen(repo, top) { nav.pop() }
                    is Route.Detail -> DetailScreen(repo, top.media, nav)
                    Route.Login -> LoginScreen(repo) { nav.pop() }
                    null -> Row(Modifier.fillMaxSize()) {
                        AnimatedVisibility(
                            visible = !menuHidden,
                            enter = expandHorizontally(animationSpec = tween(220)),
                            exit = shrinkHorizontally(animationSpec = tween(220)),
                        ) {
                            SideRail(repo, nav, onHideMenu = { menuHidden = true })
                        }
                        if (menuHidden) {
                            Box(
                                Modifier.width(18.dp).fillMaxHeight()
                                    .background(Color(0xFF101010))
                                    .clickable { menuHidden = false },
                            )
                        }
                        Box(Modifier.weight(1f).fillMaxHeight()) {
                            when (nav.tab) {
                                0 -> HomeScreen(repo, nav)
                                1 -> LibraryScreen(repo, nav)
                                2 -> AddonsScreen(repo, nav)
                                else -> SettingsScreen(repo, nav)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Panel lateral estrecho (rail).
 * - Por defecto ~56dp (solo iconos).
 * - Al enfocar se expande a ~148dp mostrando etiquetas.
 * - Se retrae automáticamente tras ~2,2 s sin foco.
 */
@Composable
fun SideRail(repo: Repo, nav: Nav, onHideMenu: () -> Unit) {
    var railFocused by remember { mutableStateOf(false) }
    var expanded by remember { mutableStateOf(false) }

    LaunchedEffect(railFocused) {
        if (railFocused) {
            expanded = true
        } else {
            delay(2200)
            if (!railFocused) expanded = false
        }
    }

    val tabs = listOf(
        "⌂" to "Inicio",
        "★" to "Biblioteca",
        "＋" to "Addons",
        "⚙" to "Ajustes",
    )

    Column(
        Modifier
            .fillMaxHeight()
            .width(if (expanded) 148.dp else 56.dp)
            .animateContentSize(animationSpec = tween(220))
            .background(Color(0xF00A0A0A))
            .border(width = 1.dp, color = C.line, shape = RoundedCornerShape(topEnd = 12.dp, bottomEnd = 12.dp))
            .onFocusChanged { railFocused = it.hasFocus || it.isFocused }
            .padding(vertical = 10.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            buildAnnotatedString {
                withStyle(SpanStyle(color = C.red, fontWeight = FontWeight.Black)) { append("G") }
                if (expanded) append("aryflix")
            },
            fontSize = if (expanded) 18.sp else 16.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1,
            overflow = TextOverflow.Clip,
            modifier = Modifier.padding(bottom = 14.dp, top = 4.dp),
        )

        tabs.forEachIndexed { i, (icon, label) ->
            val selected = nav.tab == i
            RailItem(
                icon = icon,
                label = label,
                selected = selected,
                expanded = expanded,
                onClick = { nav.tab = i },
                onFocused = { railFocused = true },
                onDoubleClick = onHideMenu,
            )
            Spacer(Modifier.height(4.dp))
        }

        Spacer(Modifier.weight(1f))

        val u = repo.user
        if (u != null) {
            RailItem(
                icon = "👤",
                label = u.displayName.take(10),
                selected = nav.tab == 3,
                expanded = expanded,
                onClick = { nav.tab = 3 },
                onFocused = { railFocused = true },
                onDoubleClick = onHideMenu,
            )
        } else {
            RailItem(
                icon = "↪",
                label = "Entrar",
                selected = false,
                expanded = expanded,
                onClick = { nav.push(Route.Login) },
                onFocused = { railFocused = true },
                onDoubleClick = onHideMenu,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RailItem(
    icon: String,
    label: String,
    selected: Boolean,
    expanded: Boolean,
    onClick: () -> Unit,
    onFocused: () -> Unit,
    onDoubleClick: () -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    val bg = when {
        selected -> Color(0x33E31B23)
        focused -> Color(0x22FFFFFF)
        else -> Color.Transparent
    }
    val shape = RoundedCornerShape(10.dp)

    Box(
        Modifier
            .fillMaxWidth()
            .onFocusChanged {
                focused = it.isFocused
                if (it.isFocused) onFocused()
            }
            .clip(shape)
            .background(bg)
            .then(if (focused || selected) Modifier.border(2.dp, if (selected) C.red else Color(0x66FFFFFF), shape) else Modifier)
            .combinedClickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
                onClick = onClick,
                onDoubleClick = onDoubleClick,
            )
            .padding(vertical = 10.dp, horizontal = 8.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                icon,
                fontSize = 18.sp,
                modifier = Modifier.width(24.dp),
                color = if (selected) Color.White else C.dim,
            )
            if (expanded) {
                Text(
                    label,
                    fontSize = 13.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) Color.White else C.dim,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
