package com.cod3uchiha.aux

import android.net.Uri
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.TransferListener
import com.metrolist.innertubex.extraction.PlayableStream
import com.metrolist.innertubex.sabr.ExperimentalSabrApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import java.io.IOException
import java.io.PipedInputStream
import java.io.PipedOutputStream

@OptIn(ExperimentalSabrApi::class)
@UnstableApi
class SabrDataSource(private val playable: PlayableStream.Sabr) : DataSource {
    class Factory(private val playable: PlayableStream.Sabr) : DataSource.Factory {
        override fun createDataSource(): DataSource = SabrDataSource(playable)
    }

    private var input: PipedInputStream? = null
    private var output: PipedOutputStream? = null
    private var worker: kotlinx.coroutines.Job? = null
    private var workerScope: CoroutineScope? = null
    private var uri: Uri? = null

    override fun addTransferListener(transferListener: TransferListener) = Unit

    override fun open(dataSpec: DataSpec): Long {
        uri = dataSpec.uri
        val pipeIn = PipedInputStream(256 * 1024)
        val pipeOut = PipedOutputStream(pipeIn)
        input = pipeIn
        output = pipeOut
        val requestedByte = dataSpec.position
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        workerScope = scope
        worker = scope.launch {
            try {
                playable.audio(startMs = 0L).collect { chunk ->
                    val chunkEnd = chunk.startRange + chunk.data.size
                    if (chunkEnd > requestedByte) {
                        val skip = (requestedByte - chunk.startRange).coerceAtLeast(0L).toInt()
                        if (skip < chunk.data.size) {
                            pipeOut.write(chunk.data, skip, chunk.data.size - skip)
                            pipeOut.flush()
                        }
                    }
                }
            } catch (_: Exception) {
                // Closing the pipe wakes the player's blocking read.
            } finally {
                try { pipeOut.close() } catch (_: IOException) {}
            }
        }
        return C.LENGTH_UNSET.toLong()
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (length == 0) return 0
        return try {
            val count = input?.read(buffer, offset, length) ?: return C.RESULT_END_OF_INPUT
            if (count == -1) C.RESULT_END_OF_INPUT else count
        } catch (_: IOException) {
            C.RESULT_END_OF_INPUT
        }
    }

    override fun getUri(): Uri? = uri

    override fun getResponseHeaders(): Map<String, List<String>> = emptyMap()

    override fun close() {
        worker?.cancel()
        workerScope?.cancel()
        worker = null
        workerScope = null
        try { input?.close() } catch (_: IOException) {}
        try { output?.close() } catch (_: IOException) {}
        input = null
        output = null
        uri = null
    }
}
