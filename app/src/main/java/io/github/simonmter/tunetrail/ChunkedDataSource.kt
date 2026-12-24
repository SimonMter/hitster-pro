package io.github.simonmter.tunetrail

import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.HttpDataSource
import androidx.media3.datasource.TransferListener

private const val CHUNK = 512L * 1024

/**
 * Downloads over HTTP as a series of short range requests. YouTube slows a single open-ended
 * request to roughly playback speed, which is far too slow for fast forwarding.
 */
@OptIn(UnstableApi::class)
class ChunkedDataSource(private val http: HttpDataSource) : DataSource {
    private lateinit var spec: DataSpec
    private var position = 0L
    private var end = C.LENGTH_UNSET.toLong() // exclusive
    private var chunkLeft = 0L

    override fun addTransferListener(transferListener: TransferListener) = http.addTransferListener(transferListener)

    override fun open(dataSpec: DataSpec): Long {
        spec = dataSpec
        position = dataSpec.position
        end = if (dataSpec.length == C.LENGTH_UNSET.toLong()) C.LENGTH_UNSET.toLong() else position + dataSpec.length
        openChunk()
        return if (end == C.LENGTH_UNSET.toLong()) end else end - dataSpec.position
    }

    private fun openChunk() {
        val length = if (end == C.LENGTH_UNSET.toLong()) CHUNK else minOf(CHUNK, end - position)
        http.open(spec.buildUpon().setPosition(position).setLength(length).build())
        chunkLeft = length
        if (end == C.LENGTH_UNSET.toLong()) {
            // "bytes 0-524287/3456789" tells the size of the whole file.
            val total = http.responseHeaders.entries
                .firstOrNull { it.key.equals("Content-Range", ignoreCase = true) }
                ?.value?.firstOrNull()?.substringAfter('/')?.toLongOrNull()
            if (total != null) {
                end = total
                chunkLeft = minOf(length, total - position)
            }
        }
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (length == 0) return 0
        if (position == end) return C.RESULT_END_OF_INPUT
        if (chunkLeft == 0L) {
            http.close()
            openChunk()
        }
        val read = http.read(buffer, offset, minOf(length.toLong(), chunkLeft).toInt())
        if (read == C.RESULT_END_OF_INPUT) return read
        position += read
        chunkLeft -= read
        return read
    }

    override fun getUri(): Uri? = http.uri

    override fun getResponseHeaders(): Map<String, List<String>> = http.responseHeaders

    override fun close() = http.close()
}
