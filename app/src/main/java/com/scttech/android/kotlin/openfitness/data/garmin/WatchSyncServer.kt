package com.scttech.android.kotlin.openfitness.data.garmin

import java.io.IOException
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import kotlin.concurrent.thread

/**
 * Hands workouts to the watch app. Garmin Connect makes the watch's requests from this phone, so the
 * server listens on the loopback address only and nothing off the phone can reach it.
 *
 * [files] maps a path to its content type and bytes; [onServed] is told each path as it is sent.
 */
class WatchSyncServer(
    private val files: Map<String, Pair<String, ByteArray>>,
    private val onServed: (String) -> Unit,
) : AutoCloseable {

    private val socket = ServerSocket(PORT, BACKLOG, InetAddress.getByName("127.0.0.1"))

    init {
        thread(name = "watch-sync-server", isDaemon = true) {
            while (!socket.isClosed) {
                try {
                    socket.accept().use(::respond)
                } catch (_: IOException) {
                    // A dropped request, or close() interrupting accept(). The loop condition tells them apart.
                }
            }
        }
    }

    private fun respond(client: Socket) {
        client.soTimeout = TIMEOUT_MILLIS
        val request = client.getInputStream().bufferedReader()
        val path = request.readLine()?.split(' ')?.getOrNull(1)?.substringBefore('?') ?: return
        // Read through the blank line that ends the headers, so closing doesn't reset the connection.
        generateSequence { request.readLine() }.takeWhile { it.isNotEmpty() }.count()
        val file = files[path]
        val body = file?.second ?: ByteArray(0)
        val headers = "HTTP/1.1 ${if (file == null) "404 Not Found" else "200 OK"}\r\n" +
            "Content-Type: ${file?.first ?: "text/plain"}\r\n" +
            "Content-Length: ${body.size}\r\n" +
            "Connection: close\r\n\r\n"
        client.getOutputStream().apply {
            write(headers.toByteArray(Charsets.US_ASCII))
            write(body)
            flush()
        }
        if (file != null) onServed(path)
    }

    override fun close() = socket.close()

    private companion object {
        const val PORT = 8765
        const val BACKLOG = 4
        const val TIMEOUT_MILLIS = 5_000
    }
}
