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
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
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

class Nav(initialStack: List<Route> = emptyList(), initialTab: Int = 0) {
    val stack = mutableStateListOf<Route>().apply { addAll(initialStack) }
    var tab by mutableStateOf(initialTab)
    fun push(r: Route) { stack.add(r) }
    fun pop() { if (stack.isNotEmpty()) stack.removeAt(stack.lastIndex) }

    companion object {
        private fun encodeMedia(m: Media): List<Any?> = listOf(
            m.id,
            m.type,
            m.name,
            m.poster,
            m.background,
            m.description,
            m.year,
            m.directUrl,
            ArrayList(m.genres),
        )

        @Suppress("UNCHECKED_CAST")
        private fun decodeMedia(raw: List<Any?>): Media? {
            val id = raw.getOrNull(0) as? String ?: return null
            val type = raw.getOrNull(1) as? String ?: return null
            val name = raw.getOrNull(2) as? String ?: return null
            return Media(
                id = id,
                type = type,
                name = name,
                poster = raw.getOrNull(3) as? String,
                background = raw.getOrNull(4) as? String,
                description = raw.getOrNull(5) as? String,
                year = raw.getOrNull(6) as? String,
                directUrl = raw.getOrNull(7) as? String,
                genres = (raw.getOrNull(8) as? List<String>) ?: emptyList(),
            )
        }

        private fun encodeRoute(r: Route): List<Any?> = when (r) {
            is Route.Detail -> listOf("detail", encodeMedia(r.media))
            is Route.Play -> listOf("play", encodeMedia(r.media), r.key, r.title, r.url)
            Route.Login -> listOf("login")
        }

        @Suppress("UNCHECKED_CAST")
        private fun decodeRoute(item: Any?): Route? {
            val parts = item as? List<Any?> ?: return null
            return when (parts.getOrNull(0) as? String) {
                "detail" -> {
                    val m = decodeMedia((parts.getOrNull(1) as? List<Any?>) ?: return null) ?: return null
                    Route.Detail(m)
                }
                "play" -> {
                    val m = decodeMedia((parts.getOrNull(1) as? List<Any?>) ?: return null) ?: return null
                    val key = parts.getOrNull(2) as? String ?: return null
                    val title = parts.getOrNull(3) as? String ?: return null
                    val url = parts.getOrNull(4) as? String ?: return null
                    Route.Play(m, key, title, url)
                }
                "login" -> Route.Login
                else -> null
            }
        }

        val Saver = listSaver<Nav, Any>(
            save = { nav ->
                val encodedStack = ArrayList<Any>().apply {
                    for (route in nav.stack) add(encodeRoute(route))
                }
                listOf(nav.tab, encodedStack)
            },
            restore = { saved ->
                val restoredTab = (saved.getOrNull(0) as? Int) ?: 0
                val rawStack = saved.getOrNull(1) as? List<*>
                val restoredStack = rawStack?.mapNotNull(::decodeRoute) ?: emptyList()
                Nav(restoredStack, restoredTab)
            }
        )
    }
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
    val nav = rememberSaveable(saver = Nav.Saver) { Nav() }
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
                                1 -> CatalogSectionScreen(repo, nav, "movie")
                                2 -> CatalogSectionScreen(repo, nav, "series")
                                3 -> CatalogSectionScreen(repo, nav, "anime")
                                4 -> CatalogSectionScreen(repo, nav, "tv")
                                5 -> SearchSectionScreen(repo, nav)
                                6 -> LibraryScreen(repo, nav)
                                7 -> AddonsScreen(repo, nav)
                                8 -> WebSectionScreen()
                                9 -> ProfileSectionScreen(repo, nav)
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
    var expanded by remember { mutableStateOf(true) }



    val tabs = listOf(
        "⌂" to "Inicio",
        "▣" to "Películas",
        "▤" to "Series",
        "✦" to "Anime",
        "▣" to "TV",
        "⌕" to "Buscar",
        "★" to "Biblioteca",
        "＋" to "Fuentes",
        "◎" to "Web",
        "♙" to "Perfil",
    )

    Column(
        Modifier
            .fillMaxHeight()
            .width(204.dp)
            .animateContentSize(animationSpec = tween(220))
            .background(Color(0xFF080B12))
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

        RailItem(
            icon = "⚙",
            label = "Ajustes",
            selected = nav.tab == 10,
            expanded = true,
            onClick = { nav.tab = 10 },
            onFocused = {},
            onDoubleClick = onHideMenu,
        )

        Spacer(Modifier.weight(1f))

        if (repo.user == null) {
            RailItem(
                icon = "↪",
                label = "Iniciar sesión",
                selected = false,
                expanded = true,
                onClick = { nav.push(Route.Login) },
                onFocused = {},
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
    var lastClickAt by remember { mutableStateOf(0L) }
    val bg = when {
        selected -> Color(0xCC123A83)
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
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
                onClick = {
                    val now = android.os.SystemClock.elapsedRealtime()
                    if (lastClickAt != 0L && now - lastClickAt <= 500L) {
                        lastClickAt = 0L
                        onDoubleClick()
                    } else {
                        lastClickAt = now
                        onClick()
                    }
                },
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
