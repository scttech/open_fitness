package com.scttech.android.kotlin.openfitness.debug

import java.io.IOException
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import kotlin.concurrent.thread

/**
 * Serves one FIT workout to any GET on the loopback address, which is where Garmin Connect makes the
 * watch app's request from. Nothing off this phone can reach it.
 */
class WatchTestServer(private val workout: ByteArray, private val onServed: () -> Unit) : AutoCloseable {

    private val socket = ServerSocket(PORT, BACKLOG, InetAddress.getByName("127.0.0.1"))

    init {
        thread(name = "watch-test-server", isDaemon = true) {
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
        // Read through the blank line that ends the headers, so closing doesn't reset the connection.
        generateSequence { request.readLine() }.takeWhile { it.isNotEmpty() }.count()
        val headers = "HTTP/1.1 200 OK\r\n" +
            "Content-Type: application/vnd.ant.fit\r\n" +
            "Content-Length: ${workout.size}\r\n" +
            "Connection: close\r\n\r\n"
        client.getOutputStream().apply {
            write(headers.toByteArray(Charsets.US_ASCII))
            write(workout)
            flush()
        }
        onServed()
    }

    override fun close() = socket.close()

    private companion object {
        const val PORT = 8765
        const val BACKLOG = 4
        const val TIMEOUT_MILLIS = 5_000
    }
}
