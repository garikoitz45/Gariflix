package com.garyflix.tv

data class Media(
    val id: String,
    val type: String,
    val name: String,
    val poster: String? = null,
    val background: String? = null,
    val description: String? = null,
    val year: String? = null,
    val directUrl: String? = null,
    val genres: List<String> = emptyList(),
)

data class Episode(val id: String, val title: String, val season: Int, val number: Int)

data class Detail(val media: Media, val episodes: List<Episode> = emptyList())

data class Addon(
    val id: String,
    val manifestUrl: String,
    val name: String,
    val version: String,
    val logo: String?,
    val description: String?,
    val serverId: String? = null,
) {
    val base: String get() = manifestUrl.substringBeforeLast("/manifest.json").trimEnd('/')
}

data class CatalogRef(
    val addon: Addon,
    val type: String,
    val id: String,
    val name: String,
    val searchable: Boolean,
    val needsExtra: Boolean,
)

data class StreamOption(
    val title: String,
    val url: String?,
    val note: String? = null,
    val infoHash: String? = null,
    val fileIdx: Int? = null,
    val trackers: List<String> = emptyList(),
    val magnet: String? = null,
    val externalUrl: String? = null,
) {
    val isTorrent: Boolean
        get() = !infoHash.isNullOrBlank() || magnet?.startsWith("magnet:", true) == true

    val magnetUri: String?
        get() {
            val base = magnet?.trim()?.takeIf { it.startsWith("magnet:", true) }
                ?: infoHash?.trim()?.takeIf { it.isNotBlank() }?.let { hash ->
                    "magnet:?xt=urn:btih:${hash.removePrefix("urn:btih:").removePrefix("btih:")}"
                }
                ?: return null

            val existing = base.substringAfter('?', "")
            return buildString {
                append(base)
                trackers.asSequence()
                    .map { it.trim() }
                    .filter { it.isNotBlank() }
                    .filter { tracker ->
                        val encoded = java.net.URLEncoder.encode(tracker, "UTF-8")
                        !existing.contains("tr=$encoded") &&
                            !existing.contains("tr=${tracker}")
                    }
                    .distinct()
                    .forEach { tracker ->
                        append(if (base.contains('?')) '&' else '?')
                        append("tr=").append(java.net.URLEncoder.encode(tracker, "UTF-8"))
                    }
            }
        }
}

data class Hist(
    val mediaId: String,
    val type: String,
    val title: String,
    val poster: String?,
    val pos: Int,
    val dur: Int,
) {
    val finished: Boolean get() = dur > 0 && pos >= dur * 0.95
    val progress: Float get() = if (dur > 0) (pos.toFloat() / dur).coerceIn(0f, 1f) else 0f
}

data class User(val id: String, val email: String, val displayName: String)

object Demo {
    const val TEST_HLS = "http://168.228.44.241:9998/play/a0dz/index.m3u8"
    val items = listOf(
        Media(
            "demo-test-hls", "tv", "Stream de prueba (HLS)",
            description = "Canal HLS de prueba para comprobar el reproductor.",
            directUrl = TEST_HLS,
        ),
        Media(
            "demo-bbb", "movie", "Big Buck Bunny",
            poster = "https://peach.blender.org/wp-content/uploads/title_anouncement.jpg?x11217",
            description = "Película de animación abierta de la Blender Foundation.",
            directUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4",
        ),
        Media(
            "demo-elephants", "movie", "Elephants Dream",
            poster = "https://upload.wikimedia.org/wikipedia/commons/9/90/Elephants_Dream_s5_both.jpg",
            description = "Primer cortometraje abierto de la Blender Foundation.",
            directUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ElephantsDream.mp4",
        ),
    )
}

