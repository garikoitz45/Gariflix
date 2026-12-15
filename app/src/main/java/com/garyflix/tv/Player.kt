package com.garyflix.tv

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import android.content.pm.ActivityInfo
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.C as MediaC
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.delay

@Composable
fun PlayerScreen(repo: Repo, r: Route.Play, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val activity = ctx as? Activity
    var error by remember { mutableStateOf<String?>(null) }
    val selectedEngine = remember { repo.getSetting("player_engine", "exo") }
    val externalPackage = remember {
        when (selectedEngine) {
            "vlc" -> "org.videolan.vlc"
            "mpv" -> "is.xyz.mpv"
            "ace" -> "org.acestream.media"
            "vmp" -> repo.getSetting("vmp_package", "").trim()
            else -> ""
        }
    }

    // Only create the internal player when it is the selected engine.
    // External engines must not initialize a hidden ExoPlayer instance.
    val exo = remember(selectedEngine, r.url, r.key) {
        if (selectedEngine != "exo") {
            null
        } else {
            val httpFactory = DefaultHttpDataSource.Factory()
                .setConnectTimeoutMs(30_000)
                .setReadTimeoutMs(240_000)
                .setAllowCrossProtocolRedirects(true)
            val dataSourceFactory = DefaultDataSource.Factory(ctx, httpFactory)
            ExoPlayer.Builder(ctx)
                .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
                .build().apply {
                // Audio order: Spain Spanish, Latin American Spanish, generic Spanish.
                // English is not an automatic fallback; Media3 keeps the source default
                // when none of the preferred Spanish tracks is available.
                val audioOrder = when (repo.getSetting("audio_language", "es-ES")) {
                    "es-419" -> arrayOf("es-419", "es-ES", "es")
                    else -> arrayOf("es-ES", "es-419", "es")
                }
                val languages = if (r.media.type.equals("anime", true))
                    audioOrder + "en" else audioOrder
                trackSelectionParameters = trackSelectionParameters.buildUpon()
                    .setPreferredAudioLanguages(*languages)
                    .build()
                setMediaItem(MediaItem.fromUri(r.url))
                val resume = repo.positionFor(r.key)
                if (resume > 5) seekTo(resume * 1000L)
                playWhenReady = true
                prepare()
            }
        }
    }

    LaunchedEffect(r.url, selectedEngine) {
        Toast.makeText(
            ctx,
            "Engine=$selectedEngine | URL='${r.url}'",
            Toast.LENGTH_LONG
        ).show()
        if (selectedEngine != "exo") {
            if (externalPackage.isBlank()) {
                error = "Configura el paquete de VMP Player en Ajustes."
            } else {
                try {
                    val intent = Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(Uri.parse(r.url), "video/*")
                        setPackage(externalPackage)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    if (intent.resolveActivity(ctx.packageManager) == null) {
                        error = "No se encuentra el reproductor seleccionado: $externalPackage"
                    } else {
                        ctx.startActivity(intent)
                    }
                } catch (e: Exception) {
                    error = "No se pudo abrir el reproductor: ${e.message ?: "error desconocido"}"
                }
            }
        }
    }

    fun save() {
        val player = exo ?: return
        val d = player.duration
        if (d > 0 && d != MediaC.TIME_UNSET) {
            repo.saveProgress(
                r.key, r.media.type, r.title, r.media.poster, r.url,
                (player.currentPosition / 1000).toInt(), (d / 1000).toInt(),
            )
        }
    }

    DisposableEffect(exo, r.url) {
        val listener = object : Player.Listener {
            override fun onPlayerError(e: PlaybackException) {
                error = buildString {
                    append(e.errorCodeName)
                    append(": ")
                    append(e.message ?: e.cause?.message ?: "Error de reproducción")
                    e.cause?.message?.takeIf { it.isNotBlank() && it != e.message }?.let {
                        append("\n").append(it)
                    }
                }
            }
        }
        exo?.addListener(listener)
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        val controller = activity?.window?.let { WindowCompat.getInsetsController(it, it.decorView) }
        controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller?.hide(WindowInsetsCompat.Type.systemBars())
        onDispose {
            save()
            exo?.removeListener(listener)
            exo?.release()
            // VLC y otros reproductores externos consumen este servidor local.
            // No detenerlo al cerrar la pantalla: el reproductor externo sigue usándolo.
            if (selectedEngine == "exo" && r.url.startsWith("http://127.0.0.1:")) {
                TorrentEngine.stop()
            }
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            controller?.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    LaunchedEffect(exo) {
        if (exo != null) {
            while (true) {
                delay(15_000)
                save()
            }
        }
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        if (exo != null) {
            AndroidView(
                factory = { c ->
                    PlayerView(c).apply {
                        player = exo
                        useController = true
                        keepScreenOn = true
                        isFocusable = true
                        requestFocus()
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )
        }
        Box(Modifier.align(Alignment.TopStart).padding(12.dp)) {
            Tv(onClose, shape = androidx.compose.foundation.shape.RoundedCornerShape(24.dp)) {
                Text("✕", modifier = Modifier.background(Color(0x99000000)).padding(horizontal = 14.dp, vertical = 8.dp))
            }
        }
        val err = error
        if (err != null) {
            Column(Modifier.align(Alignment.Center).background(Color(0xCC000000)).padding(20.dp)) {
                Text("No se pudo reproducir", color = Color.White)
                Text(err, color = C.dim, modifier = Modifier.padding(top = 6.dp, bottom = 12.dp))
                Btn("Volver", primary = true, onClick = onClose)
            }
        }
    }
}
