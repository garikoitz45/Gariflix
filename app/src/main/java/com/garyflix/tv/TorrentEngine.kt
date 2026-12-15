package com.garyflix.tv

import android.content.Context
import android.util.Log
import org.libtorrent4j.*
import org.libtorrent4j.alerts.*
import java.io.File
import java.io.RandomAccessFile
import java.net.ServerSocket
import java.net.InetAddress
import java.net.Socket
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import kotlin.concurrent.thread

object TorrentEngine {
    @Volatile private var manager: SessionManager? = null
    @Volatile private var server: ServerSocket? = null
    @Volatile private var activeHandle: TorrentHandle? = null
    @Volatile private var activeFile: File? = null
    @Volatile private var activeOffset = 0L
    @Volatile private var activePieceLength = 0
    @Volatile private var activeSize = 0L

    fun start(
        context: Context,
        stream: StreamOption,
        onResult: (String?, String?) -> Unit
    ) {
        thread(name = "Gariflix-Torrent-Start") {
            try {
                // Solo puede existir una sesión torrent activa: al cambiar de capítulo
                // se cierra la anterior antes de iniciar la fuente seleccionada.
                stop()
                val magnet = stream.magnetUri
                    ?: throw IllegalArgumentException("La fuente no contiene un magnet válido")
                val hash = stream.infoHash
                    ?: Regex("(?i)btih:([a-f0-9]{40})").find(magnet)
                        ?.groupValues?.get(1)
                    ?: throw IllegalArgumentException("No se pudo identificar el hash del torrent")

                val sha1 = Sha1Hash.parseHex(hash)
                val saveDir = File(context.getExternalFilesDir(null) ?: context.filesDir, "torrents")
                if (!saveDir.exists() && !saveDir.mkdirs()) {
                    throw IllegalStateException("No se pudo crear el almacenamiento torrent")
                }

                val sm = manager ?: SessionManager().also {
                    it.start()
                    it.startDht()
                    manager = it
                }

                val metadataLatch = CountDownLatch(1)
                val resultHandle = AtomicReference<TorrentHandle?>()
                val listener = object : AlertListener {
                    override fun types(): IntArray = intArrayOf(
                        AlertType.METADATA_RECEIVED.swig(),
                        AlertType.METADATA_FAILED.swig()
                    )

                    override fun alert(alert: Alert<*>) {
                        if (alert is MetadataReceivedAlert &&
                            alert.handle().infoHash().toHex().equals(hash, true)
                        ) {
                            resultHandle.set(alert.handle())
                            metadataLatch.countDown()
                        } else if (alert is MetadataFailedAlert &&
                            alert.handle().infoHash().toHex().equals(hash, true)
                        ) {
                            metadataLatch.countDown()
                        }
                    }
                }

                sm.addListener(listener)
                try {
                    sm.download(magnet, saveDir, TorrentFlags.SEQUENTIAL_DOWNLOAD)

                    var handle: TorrentHandle? = null
                    for (attempt in 0 until 60) {
                        handle = sm.find(sha1)
                        if (handle != null) break
                        Thread.sleep(500)
                    }

                    val foundHandle = handle ?: throw IllegalStateException(
                        "No se pudo iniciar el torrent. Comprueba la fuente."
                    )

                    if (foundHandle.torrentFile() == null &&
                        !metadataLatch.await(180, TimeUnit.SECONDS)
                    ) {
                        throw IllegalStateException("Tiempo agotado esperando los metadatos del torrent")
                    }

                    val readyHandle = resultHandle.get() ?: foundHandle
                    val info = readyHandle.torrentFile()
                        ?: throw IllegalStateException("El torrent no contiene metadatos")
                    val files = info.files()
                    val selected = stream.fileIdx?.takeIf {
                        it >= 0 && it < files.numFiles() && !files.padFileAt(it)
                    } ?: (0 until files.numFiles()).firstOrNull {
                        val name = files.fileName(it).lowercase()
                        !files.padFileAt(it) &&
                            files.fileSize(it) > 0 &&
                            listOf(".mkv", ".mp4", ".avi", ".mov", ".webm", ".m4v")
                                .any(name::endsWith)
                    } ?: throw IllegalStateException("No se encontró ningún archivo de vídeo")

                    for (i in 0 until files.numFiles()) {
                        readyHandle.filePriority(i, Priority.IGNORE)
                    }
                    readyHandle.filePriority(selected, Priority.DEFAULT)
                    readyHandle.resume()

                    val video = File(files.filePath(selected, saveDir.absolutePath))
                    video.parentFile?.mkdirs()

                    activeHandle = readyHandle
                    activeFile = video
                    activeOffset = files.fileOffset(selected)
                    activePieceLength = info.pieceLength()
                    activeSize = files.fileSize(selected)

                    val url = startHttpServer()
                    onResult(url, null)
                } finally {
                    sm.removeListener(listener)
                }
            } catch (e: Exception) {
                onResult(null, e.message ?: "Error iniciando el torrent")
            }
        }
    }

    private fun startHttpServer(): String {
        server?.close()
        val socket = ServerSocket(0, 10, InetAddress.getByName("127.0.0.1"))
        server = socket

        thread(name = "Gariflix-Torrent-HTTP") {
            while (!socket.isClosed) {
                try {
                    val client = socket.accept()
                    thread(name = "Gariflix-Torrent-Client") {
                        try {
                            serve(client)
                        } catch (e: Exception) {
                            Log.e("GariflixTorrent", "Fallo sirviendo el vídeo por HTTP", e)
                            try { client.close() } catch (_: Exception) {}
                        }
                    }
                } catch (_: Exception) {
                    break
                }
            }
        }
        return "http://127.0.0.1:${socket.localPort}/video"
    }

    private fun serve(client: Socket) {
        client.soTimeout = 15000
        val input = client.getInputStream().bufferedReader()
        val request = input.readLine() ?: return
        val method = request.substringBefore(' ')
        var rangeHeader: String? = null

        while (true) {
            val line = input.readLine() ?: break
            if (line.isEmpty()) break
            if (line.startsWith("Range:", true)) {
                rangeHeader = line.substringAfter(':').trim()
            }
        }

        val file = activeFile ?: throw IllegalStateException("No hay vídeo seleccionado")
        val handle = activeHandle ?: throw IllegalStateException("Torrent no disponible")
        val size = activeSize
        val range = Regex("bytes=(\\d*)-(\\d*)", RegexOption.IGNORE_CASE)
            .matchEntire(rangeHeader.orEmpty())

        val rawStart = range?.groupValues?.get(1).orEmpty()
        val rawEnd = range?.groupValues?.get(2).orEmpty()
        val suffixLength = if (rawStart.isEmpty() && rawEnd.isNotEmpty()) rawEnd.toLongOrNull() else null
        val start = when {
            range == null -> 0L
            suffixLength != null && suffixLength > 0 -> (size - suffixLength).coerceAtLeast(0L)
            rawStart.isNotEmpty() -> rawStart.toLongOrNull() ?: size
            else -> size
        }
        val requestedEnd = when {
            range == null -> null
            rawStart.isEmpty() -> size - 1
            rawEnd.isNotEmpty() -> rawEnd.toLongOrNull()
            else -> null
        }
        if (rangeHeader != null && range == null || start >= size || start < 0) {
            client.getOutputStream().write(
                "HTTP/1.1 416 Range Not Satisfiable\r\nContent-Range: bytes */$size\r\nConnection: close\r\n\r\n"
                    .toByteArray()
            )
            client.close()
            return
        }

        val end = (requestedEnd ?: (size - 1)).coerceAtMost(size - 1)
        if (end < start) {
            client.getOutputStream().write(
                "HTTP/1.1 416 Range Not Satisfiable\r\nContent-Range: bytes */$size\r\nConnection: close\r\n\r\n".toByteArray()
            )
            client.close()
            return
        }
        val length = end - start + 1
        val partial = range != null

        // Esperar al primer bloque antes de enviar cabeceras: evita que VLC reciba
        // una respuesta HTTP válida y agote su espera sin recibir datos.
        if (method != "HEAD") {
            val firstPiece = ((activeOffset + start) / activePieceLength.toLong()).toInt()
            val firstByteEnd = minOf(end, start + 256L * 1024L - 1L)
            val lastPiece = ((activeOffset + firstByteEnd) / activePieceLength.toLong()).toInt()
            for (piece in firstPiece..lastPiece) awaitPiece(handle, piece)
        }

        val output = client.getOutputStream()
        val status = if (partial) "206 Partial Content" else "200 OK"

        output.write(
            buildString {
                append("HTTP/1.1 $status\r\n")
                val mime = when (file.extension.lowercase()) {
                    "mp4", "m4v" -> "video/mp4"
                    "mkv" -> "video/x-matroska"
                    "webm" -> "video/webm"
                    "avi" -> "video/x-msvideo"
                    "mov" -> "video/quicktime"
                    else -> "application/octet-stream"
                }
                append("Content-Type: $mime\r\n")
                append("Accept-Ranges: bytes\r\n")
                append("Content-Length: $length\r\n")
                if (partial) append("Content-Range: bytes $start-$end/$size\r\n")
                append("Connection: close\r\n\r\n")
            }.toByteArray()
        )
        output.flush()

        if (method == "HEAD") {
            client.close()
            return
        }

        val pieceLength = activePieceLength.toLong()
        if (pieceLength <= 0) throw IllegalStateException("Tamaño de pieza inválido")

        var position = start
        val buffer = ByteArray(256 * 1024)

        while (position <= end) {
            val chunkEnd = minOf(end, position + buffer.size - 1)
            val firstPiece = ((activeOffset + position) / pieceLength).toInt()
            val lastPiece = ((activeOffset + chunkEnd) / pieceLength).toInt()

            for (piece in firstPiece..lastPiece) {
                if (!handle.havePiece(piece)) {
                    handle.setPieceDeadline(piece, 0)
                    var waited = 0
                    while (!handle.havePiece(piece) && waited < 180000) {
                        Thread.sleep(250)
                        waited += 250
                    }
                    if (!handle.havePiece(piece)) {
                        throw IllegalStateException("Tiempo agotado descargando una pieza")
                    }
                }
            }

            var fileWait = 0
            while (!file.exists() && fileWait < 30000) {
                Thread.sleep(250)
                fileWait += 250
            }
            if (!file.exists()) {
                throw IllegalStateException("El archivo torrent todavía no está disponible")
            }

            val count = (chunkEnd - position + 1).toInt()
            RandomAccessFile(file, "r").use { raf ->
                raf.seek(position)
                raf.readFully(buffer, 0, count)
            }
            output.write(buffer, 0, count)
            output.flush()
            position += count
        }
        client.close()
    }


    private fun awaitPiece(handle: TorrentHandle, piece: Int) {
        if (piece < 0) throw IllegalStateException("Índice de pieza torrent no válido")
        if (handle.havePiece(piece)) return
        handle.setPieceDeadline(piece, 0)
        var waited = 0
        while (!handle.havePiece(piece) && waited < 180000) {
            Thread.sleep(250)
            waited += 250
        }
        if (!handle.havePiece(piece)) {
            throw IllegalStateException("Tiempo agotado descargando la pieza torrent")
        }
    }

    fun stop() {
        try { server?.close() } catch (_: Exception) {}
        server = null
        try { manager?.stop() } catch (_: Exception) {}
        manager = null
        activeHandle = null
        activeFile = null
        activeOffset = 0L
        activePieceLength = 0
        activeSize = 0L
    }
}
