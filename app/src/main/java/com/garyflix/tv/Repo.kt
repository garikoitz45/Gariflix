package com.garyflix.tv

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap

fun JSONObject.str(k: String): String? = if (isNull(k)) null else optString(k).ifBlank { null }

private fun <T> SnapshotStateList<T>.setTo(items: List<T>) {
    clear()
    addAll(items)
}

private fun JSONArray.objs(): List<JSONObject> = (0 until length()).mapNotNull { optJSONObject(it) }

private fun JSONArray.stringValues(): List<String> =
    (0 until length()).mapNotNull { index ->
        optString(index).takeIf { it.isNotBlank() && it != "null" }
    }

private fun supportsStreams(manifest: JSONObject, type: String): Boolean {
    // El manifiesto puede omitir "types" o declarar los recursos con formatos
    // distintos. En esos casos no descartamos el addon: probamos su endpoint
    // /stream y dejamos que responda si ofrece fuentes para este contenido.
    val manifestTypes = manifest.optJSONArray("types")?.stringValues().orEmpty()
    if (manifestTypes.isNotEmpty() && manifestTypes.none { it.equals(type, ignoreCase = true) }) {
        return false
    }

    val resources = manifest.optJSONArray("resources") ?: return true
    val streamResources = (0 until resources.length()).mapNotNull { index ->
        when (val resource = resources.opt(index)) {
            is String -> if (resource.equals("stream", ignoreCase = true)) null else null
            is JSONObject -> if (resource.str("name")?.equals("stream", ignoreCase = true) == true) {
                resource.optJSONArray("types")?.stringValues()
            } else null
            else -> null
        }
    }

    // Si el manifiesto no permite identificar con certeza sus recursos,
    // no bloqueamos la consulta: algunos addons usan manifests incompletos.
    if (streamResources.isEmpty()) return true
    return streamResources.any { supportedTypes ->
        supportedTypes.isNullOrEmpty() || supportedTypes.any { it.equals(type, ignoreCase = true) }
    }
}
private fun streamRequestId(manifest: JSONObject, type: String, id: String, aliases: Map<String, String>): String? {
    val resources = manifest.optJSONArray("resources")
    if (resources == null) return id

    val streamResources = resources.objs().filter { resource ->
        resource.str("name")?.equals("stream", ignoreCase = true) == true &&
            (resource.optJSONArray("types")?.stringValues().isNullOrEmpty() ||
                resource.optJSONArray("types")?.stringValues()?.any { it.equals(type, ignoreCase = true) } == true)
    }
    val prefixGroups = streamResources.mapNotNull { it.optJSONArray("idPrefixes")?.stringValues() }
    val prefixes = if (prefixGroups.isNotEmpty()) prefixGroups.flatten().distinct()
        else manifest.optJSONArray("idPrefixes")?.stringValues().orEmpty()

    if (prefixes.isEmpty() || prefixes.any { id.startsWith(it) }) return id
    val alias = aliases[id] ?: return null
    return alias.takeIf { candidate -> prefixes.any { candidate.startsWith(it) } }
}


/**
 * Datos de la app: sesión, biblioteca, progreso y complementos.
 * Todo se guarda en local (funciona sin cuenta) y, si hay sesión, se sincroniza con la API.
 */
class Repo(ctx: Context) {
    private val sp = ctx.getSharedPreferences("garyflix", Context.MODE_PRIVATE)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val manifests = ConcurrentHashMap<String, JSONObject>()
    private val streamIds = ConcurrentHashMap<String, String>()
    private val urls = ConcurrentHashMap<String, String>()
    private var access: String? = sp.getString("access", null)
    private var refresh: String? = sp.getString("refresh", null)

    var apiBaseState by mutableStateOf(sp.getString("api", null) ?: BuildConfig.DEFAULT_API)
        private set
    var user by mutableStateOf(readUser())
        private set
    var syncing by mutableStateOf(false)
        private set
    var lastSync by mutableStateOf("")
        private set

    val library = mutableStateListOf<Media>()
    val addons = mutableStateListOf<Addon>()
    val history = mutableStateListOf<Hist>()

    fun getSetting(key: String, default: String): String =
        sp.getString(key, default) ?: default

    fun saveSetting(key: String, value: String) {
        sp.edit().putString(key, value).apply()
    }

    init {
        library.setTo(readList("library").mapNotNull { runCatching { mediaFrom(it) }.getOrNull() })
        addons.setTo(readList("addons").mapNotNull { runCatching { addonFrom(it) }.getOrNull() })
        history.setTo(readList("history").mapNotNull { runCatching { histFrom(it) }.getOrNull() })
        runCatching {
            val j = JSONObject(sp.getString("urls", "{}") ?: "{}")
            j.keys().forEach { k -> urls[k] = j.getString(k) }
        }
    }

    // ---------- persistencia local ----------

    private fun readUser(): User? {
        val s = sp.getString("user", null) ?: return null
        return try {
            val j = JSONObject(s)
            User(j.getString("id"), j.getString("email"), j.getString("displayName"))
        } catch (e: Exception) {
            null
        }
    }

    private fun readList(key: String): List<JSONObject> = try {
        JSONArray(sp.getString(key, "[]") ?: "[]").objs()
    } catch (e: Exception) {
        emptyList()
    }

    private fun mediaJson(m: Media) = JSONObject().put("id", m.id).put("type", m.type).put("name", m.name)
        .put("poster", m.poster).put("background", m.background).put("description", m.description)
        .put("year", m.year).put("directUrl", m.directUrl)
        .put("genres", JSONArray(m.genres))

    private fun mediaFrom(o: JSONObject) = Media(
        o.getString("id"), o.str("type") ?: "movie", o.str("name") ?: o.getString("id"),
        o.str("poster"), o.str("background"), o.str("description"), o.str("year"), o.str("directUrl"),
        o.optJSONArray("genres")?.let { a ->
            (0 until a.length()).mapNotNull { i ->
                a.optString(i).takeIf { it.isNotBlank() }
            }
        } ?: emptyList(),
    )

    private fun addonJson(a: Addon) = JSONObject().put("id", a.id).put("manifestUrl", a.manifestUrl)
        .put("name", a.name).put("version", a.version).put("logo", a.logo)
        .put("description", a.description).put("serverId", a.serverId)

    private fun addonFrom(o: JSONObject) = Addon(
        o.getString("id"), o.getString("manifestUrl"), o.str("name") ?: "Addon",
        o.str("version") ?: "", o.str("logo"), o.str("description"), o.str("serverId"),
    )

    private fun histJson(h: Hist) = JSONObject().put("mediaId", h.mediaId).put("type", h.type)
        .put("title", h.title).put("poster", h.poster).put("pos", h.pos).put("dur", h.dur)

    private fun histFrom(o: JSONObject) = Hist(
        o.getString("mediaId"), o.str("type") ?: "movie", o.str("title") ?: "", o.str("poster"),
        o.optInt("pos"), o.optInt("dur"),
    )

    private fun persist() {
        sp.edit()
            .putString("library", JSONArray(library.map { mediaJson(it) }).toString())
            .putString("addons", JSONArray(addons.map { addonJson(it) }).toString())
            .putString("history", JSONArray(history.map { histJson(it) }).toString())
            .putString("urls", JSONObject(urls as Map<*, *>).toString())
            .apply()
    }

    // ---------- servidor y sesión ----------

    fun setApiBase(v: String) {
        var s = v.trim().trimEnd('/')
        if (s.isNotEmpty() && !s.startsWith("http://") && !s.startsWith("https://")) s = "http://$s"
        apiBaseState = s
        sp.edit().putString("api", s).apply()
    }

    private fun saveSession(a: String, r: String, u: User) {
        access = a
        refresh = r
        user = u
        sp.edit().putString("access", a).putString("refresh", r)
            .putString("user", JSONObject().put("id", u.id).put("email", u.email).put("displayName", u.displayName).toString())
            .apply()
    }

    private fun clearSession() {
        access = null
        refresh = null
        user = null
        sp.edit().remove("access").remove("refresh").remove("user").apply()
    }

    private fun errorOf(r: Resp, fallback: String): String {
        if (r.code == 0) return "No se pudo conectar con el servidor"
        val msg = try { JSONObject(r.body).optString("error") } catch (e: Exception) { "" }
        return msg.ifBlank { "$fallback (${r.code})" }
    }

    /** Llamada autenticada con renovación automática del token. */
    private fun authed(method: String, path: String, body: JSONObject? = null): Resp {
        if (apiBaseState.isBlank() || access == null) return Resp(0, "sin sesión")
        var r = Net.call(method, apiBaseState + path, body, access)
        if (r.code == 401 && refresh != null) {
            val rr = Net.call("POST", "$apiBaseState/auth/refresh", JSONObject().put("refreshToken", refresh))
            if (rr.ok) {
                val na = try { JSONObject(rr.body).optString("accessToken") } catch (e: Exception) { "" }
                if (na.isNotBlank()) {
                    access = na
                    sp.edit().putString("access", na).apply()
                    r = Net.call(method, apiBaseState + path, body, access)
                }
            } else if (rr.code == 401) {
                clearSession()
            }
        }
        return r
    }

    /** Devuelve un mensaje de error o null si todo fue bien. */
    suspend fun auth(register: Boolean, email: String, password: String, name: String): String? =
        withContext(Dispatchers.IO) {
            if (apiBaseState.isBlank()) return@withContext "Escribe la URL del servidor"
            if (email.isBlank() || password.isBlank()) return@withContext "Rellena email y contraseña"
            if (register && password.length < 8) return@withContext "La contraseña debe tener 8 caracteres o más"
            if (register && name.trim().length < 2) return@withContext "Escribe un nombre (mínimo 2 letras)"
            val body = JSONObject().put("email", email.trim()).put("password", password)
            if (register) body.put("displayName", name.trim())
            val r = Net.call("POST", apiBaseState + if (register) "/auth/register" else "/auth/login", body)
            if (!r.ok) return@withContext errorOf(r, "Error")
            try {
                val j = JSONObject(r.body)
                val u = j.getJSONObject("user")
                saveSession(
                    j.getString("accessToken"), j.getString("refreshToken"),
                    User(u.getString("id"), u.getString("email"), u.getString("displayName")),
                )
            } catch (e: Exception) {
                return@withContext "Respuesta del servidor no válida"
            }
            doSync()
            null
        }

    fun logout() {
        val rt = refresh
        scope.launch { if (rt != null) authed("POST", "/auth/logout", JSONObject().put("refreshToken", rt)) }
        clearSession()
        // Evita mezclar datos de una cuenta con otra en el mismo dispositivo.
        library.clear(); addons.clear(); history.clear(); urls.clear()
        persist()
    }

    suspend fun sync() = withContext(Dispatchers.IO) { doSync() }

    private fun doSync() {
        if (user == null) return
        syncing = true
        try {
            // Biblioteca
            val lr = authed("GET", "/library")
            if (lr.ok) {
                val remote = JSONArray(lr.body).objs()
                val remoteIds = remote.map { it.getString("mediaId") }.toSet()
                val merged = ArrayList<Media>()
                for (o in remote) {
                    val id = o.getString("mediaId")
                    merged += library.firstOrNull { it.id == id }
                        ?: Media(id, o.str("mediaType") ?: "movie", o.str("title") ?: id, o.str("poster"))
                }
                for (m in library.toList()) if (m.id !in remoteIds) { pushLibrary(m); merged += m }
                library.setTo(merged)
            }
            // Progreso
            val hr = authed("GET", "/history")
            if (hr.ok) {
                val remote = JSONArray(hr.body).objs().map {
                    Hist(
                        it.getString("mediaId"), it.str("mediaType") ?: "movie", it.str("title") ?: "",
                        it.str("poster"), it.optInt("positionSec"), it.optInt("durationSec"),
                    )
                }
                val ids = remote.map { it.mediaId }.toSet()
                val local = history.toList().filter { it.mediaId !in ids }
                local.forEach { pushHistory(it) }
                history.setTo(remote + local)
            }
            // Complementos
            val ar = authed("GET", "/addons")
            if (ar.ok) {
                val remote = JSONArray(ar.body).objs().map {
                    Addon(
                        it.getString("manifestId"), it.getString("manifestUrl"), it.str("name") ?: "Addon",
                        it.str("version") ?: "", it.str("logo"), it.str("description"), it.getString("id"),
                    )
                }
                val urlsRemote = remote.map { it.manifestUrl }.toSet()
                val merged = ArrayList(remote)
                for (a in addons.toList()) if (a.manifestUrl !in urlsRemote) {
                    val sr = authed("POST", "/addons/install", JSONObject().put("manifestUrl", a.manifestUrl))
                    val sid = if (sr.ok) runCatching { JSONObject(sr.body).getJSONObject("addon").getString("id") }.getOrNull() else null
                    merged += a.copy(serverId = sid)
                }
                addons.setTo(merged)
            }
            persist()
            lastSync = "Sincronizado"
        } catch (e: Exception) {
            lastSync = "Error al sincronizar"
        } finally {
            syncing = false
        }
    }

    // ---------- biblioteca y progreso ----------

    fun inLibrary(id: String) = library.any { it.id == id }

    private fun pushLibrary(m: Media) {
        val b = JSONObject().put("mediaId", m.id).put("mediaType", m.type).put("title", m.name)
        if (m.poster != null && (m.poster.startsWith("http://") || m.poster.startsWith("https://"))) b.put("poster", m.poster)
        authed("POST", "/library", b)
    }

    fun toggleLibrary(m: Media) {
        if (inLibrary(m.id)) {
            library.removeAll { it.id == m.id }
            if (user != null) scope.launch { authed("DELETE", "/library/" + Uri.encode(m.id)) }
        } else {
            library.add(0, m)
            if (user != null) scope.launch { pushLibrary(m) }
        }
        persist()
    }

    private fun pushHistory(h: Hist) {
        val b = JSONObject().put("mediaId", h.mediaId).put("mediaType", h.type).put("title", h.title)
            .put("positionSec", h.pos).put("durationSec", h.dur)
        if (h.poster != null && (h.poster.startsWith("http://") || h.poster.startsWith("https://"))) b.put("poster", h.poster)
        authed("POST", "/history", b)
    }

    fun saveProgress(key: String, type: String, title: String, poster: String?, url: String?, pos: Int, dur: Int) {
        if (dur <= 0) return
        val h = Hist(key, type, title, poster, pos, dur)
        history.removeAll { it.mediaId == key }
        history.add(0, h)
        if (url != null) urls[key] = url
        persist()
        if (user != null) scope.launch { pushHistory(h) }
    }

    fun positionFor(key: String): Int {
        val h = history.firstOrNull { it.mediaId == key } ?: return 0
        return if (h.finished) 0 else h.pos
    }

    fun urlFor(key: String): String? = urls[key]

    // ---------- complementos (protocolo Stremio) ----------

    private fun normalize(raw: String): String {
        var u = raw.trim()
        if (u.startsWith("stremio://")) u = "https://" + u.removePrefix("stremio://")
        if (!u.endsWith("manifest.json")) u = u.trimEnd('/') + "/manifest.json"
        return u
    }

    suspend fun installAddon(raw: String): String? = withContext(Dispatchers.IO) {
        if (raw.isBlank()) return@withContext "Escribe la URL del manifest.json"
        val url = normalize(raw)
        val r = Net.call("GET", url)
        if (!r.ok) return@withContext if (r.code == 0) "No se pudo conectar con el complemento" else "No se pudo descargar el manifest (${r.code})"
        val m = try { JSONObject(r.body) } catch (e: Exception) { return@withContext "El manifest no es un JSON válido" }
        val id = m.str("id")
        val name = m.str("name")
        if (id == null || name == null) return@withContext "Manifest inválido (falta id o name)"
        manifests[url] = m
        var addon = Addon(id, url, name, m.str("version") ?: "", m.str("logo") ?: m.str("icon"), m.str("description"))
        if (user != null) {
            val sr = authed("POST", "/addons/install", JSONObject().put("manifestUrl", url))
            if (sr.ok) {
                val sid = runCatching { JSONObject(sr.body).getJSONObject("addon").getString("id") }.getOrNull()
                addon = addon.copy(serverId = sid)
            }
        }
        addons.removeAll { it.manifestUrl == url }
        addons.add(0, addon)
        persist()
        null
    }

    fun removeAddon(a: Addon) {
        addons.removeAll { it.manifestUrl == a.manifestUrl }
        persist()
        val sid = a.serverId
        if (sid != null && user != null) scope.launch { authed("DELETE", "/addons/" + Uri.encode(sid)) }
    }

    private suspend fun manifestOf(a: Addon): JSONObject? {
        manifests[a.manifestUrl]?.let { return it }
        val r = withContext(Dispatchers.IO) { Net.call("GET", a.manifestUrl) }
        if (!r.ok) return null
        val m = try { JSONObject(r.body) } catch (e: Exception) { return null }
        manifests[a.manifestUrl] = m
        return m
    }

    suspend fun catalogsOf(a: Addon): List<CatalogRef> {
        val m = manifestOf(a) ?: return emptyList()
        val arr = m.optJSONArray("catalogs") ?: return emptyList()
        return arr.objs().map { c ->
            var required = false
            var search = false
            c.optJSONArray("extra")?.objs()?.forEach { e ->
                if (e.optBoolean("isRequired")) required = true
                if (e.optString("name") == "search") search = true
            }
            val id = c.optString("id")
            CatalogRef(a, c.optString("type"), id, c.str("name") ?: id, search, required)
        }
    }

    private fun parseMetas(body: String): List<Media> {
        val arr = try { JSONObject(body).optJSONArray("metas") } catch (e: Exception) { null } ?: return emptyList()
        return arr.objs().mapNotNull { metaToMedia(it) }
    }

    private fun metaToMedia(o: JSONObject): Media? {
        val id = o.str("id") ?: return null
        return Media(
            id, o.str("type") ?: "movie", o.str("name") ?: id, o.str("poster"), o.str("background"),
            o.str("description"), o.str("releaseInfo") ?: o.str("year"),
            genres = o.optJSONArray("genres")?.let { a ->
                (0 until a.length()).mapNotNull { i ->
                    a.optString(i).takeIf { it.isNotBlank() }
                }
            } ?: emptyList(),
        )
    }

    suspend fun loadCatalog(c: CatalogRef, search: String? = null): List<Media> = withContext(Dispatchers.IO) {
        val extra = if (search != null) "/search=" + Uri.encode(search) else ""
        val r = Net.call("GET", "${c.addon.base}/catalog/${Uri.encode(c.type)}/${Uri.encode(c.id)}$extra.json")
        if (r.ok) parseMetas(r.body) else emptyList()
    }

    suspend fun search(q: String): List<Media> = coroutineScope {
        val cats = addons.toList().map { async { catalogsOf(it) } }.awaitAll().flatten().filter { it.searchable }
        val found = cats.map { async { loadCatalog(it, q) } }.awaitAll().flatten()
        found.distinctBy { it.id }
    }

    suspend fun loadMeta(m: Media): Detail {
        if (m.directUrl != null) return Detail(m)
        for (a in addons.toList()) {
            val r = withContext(Dispatchers.IO) { Net.call("GET", "${a.base}/meta/${Uri.encode(m.type)}/${Uri.encode(m.id, ":")}.json") }
            if (!r.ok) continue
            val meta = try { JSONObject(r.body).optJSONObject("meta") } catch (e: Exception) { null } ?: continue
            val full = metaToMedia(meta)?.let {
                it.copy(
                    type = m.type,
                    poster = it.poster ?: m.poster,
                    year = it.year ?: m.year,
                    genres = it.genres.ifEmpty { m.genres },
                )
            } ?: continue
            val imdbId = listOf("imdb_id", "imdbId").firstNotNullOfOrNull { key ->
                meta.str(key)?.trim()?.takeIf { it.startsWith("tt", ignoreCase = true) }
            }
            if (imdbId != null) {
                streamIds[m.id] = imdbId
                streamIds[full.id] = imdbId
            }
            val eps = (meta.optJSONArray("videos")?.objs() ?: emptyList()).mapNotNull { v ->
                val vid = v.str("id") ?: return@mapNotNull null
                val seasonNumber = v.optInt("season")
                val episodeNumber = v.optInt("episode", v.optInt("number"))
                if (imdbId != null && !vid.startsWith("tt", ignoreCase = true) && episodeNumber > 0) {
                    streamIds[vid] = "$imdbId:$seasonNumber:$episodeNumber"
                }
                Episode(vid, v.str("title") ?: v.str("name") ?: vid, seasonNumber, episodeNumber)
            }.sortedWith(compareBy({ it.season }, { it.number }))
            return Detail(full, eps)
        }
        return Detail(m)
    }

    suspend fun loadStreams(type: String, id: String, direct: String?): List<StreamOption> {
        if (direct != null) return listOf(StreamOption("Reproducir", direct))
        return coroutineScope {
            addons.toList().map { a ->
                async(Dispatchers.IO) {
                    val manifest = manifestOf(a) ?: return@async emptyList<StreamOption>()
                    if (!supportsStreams(manifest, type)) return@async emptyList<StreamOption>()
                    val requestId = streamRequestId(manifest, type, id, streamIds) ?: return@async emptyList<StreamOption>()
                    val r = Net.call("GET", "${a.base}/stream/${Uri.encode(type)}/${Uri.encode(requestId, ":")}.json")
                    if (!r.ok) return@async emptyList<StreamOption>()
                    val arr = try { JSONObject(r.body).optJSONArray("streams") } catch (e: Exception) { null }
                        ?: return@async emptyList<StreamOption>()
                    arr.objs().map { s ->
                        // Peerflix y otros addons Stremio pueden entregar el torrent
                        // como infoHash + sources, o como un magnet dentro de url.
                        val rawUrl = s.str("url") ?: s.str("magnet")
                        val magnet = rawUrl?.takeIf { it.startsWith("magnet:", true) }
                        val url = rawUrl?.takeUnless { it.startsWith("magnet:", true) }
                        val hash = s.str("infoHash")?.trim()
                            ?.removePrefix("urn:btih:")?.removePrefix("btih:")
                            ?.takeIf { it.isNotBlank() }
                        val trackers = s.optJSONArray("sources")?.let { sourceArray ->
                            (0 until sourceArray.length()).mapNotNull { i ->
                                val source = sourceArray.optString(i).trim()
                                when {
                                    source.startsWith("tracker:", ignoreCase = true) ->
                                        source.substringAfter(':').takeIf { it.isNotBlank() }
                                    source.startsWith("udp://", ignoreCase = true) ||
                                        source.startsWith("http://", ignoreCase = true) ||
                                        source.startsWith("https://", ignoreCase = true) -> source
                                    else -> null
                                }
                            }.distinct()
                        } ?: emptyList()
                        val fileIdx = listOf("fileIdx", "file_idx", "mapIdx")
                            .firstNotNullOfOrNull { key ->
                                if (s.has(key) && !s.isNull(key)) s.optInt(key).takeIf { it >= 0 } else null
                            }
                        val label = listOfNotNull(s.str("name"), s.str("title"), s.str("description"))
                            .distinct().joinToString(" · ").ifBlank { "Fuente" }
                        val externalUrl = s.str("externalUrl")
                        val note = when {
                            url != null || magnet != null -> null
                            hash != null -> null
                            externalUrl != null -> "Enlace externo: se abrirá fuera del reproductor"
                            else -> "Esta fuente no incluye una URL reproducible"
                        }
                        StreamOption("$label  (${a.name})", url, note, hash, fileIdx, trackers, magnet, externalUrl)
                    }
                }
            }.awaitAll().flatten()
        }
    }
}
