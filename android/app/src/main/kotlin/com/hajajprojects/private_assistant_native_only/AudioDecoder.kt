package com.hajajprojects.private_assistant_native_only

import android.media.MediaExtractor
import android.media.MediaCodec
import android.media.MediaFormat
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

object AudioDecoder {
    // Decode various audio formats to mono 16-bit WAV bytes using MediaExtractor + MediaCodec
    @JvmStatic
    fun decodeToMonoWav(inputPath: String): ByteArray {
        val extractor = MediaExtractor()
        extractor.setDataSource(inputPath)
        var trackIndex = -1
        for (i in 0 until extractor.trackCount) {
            val fmt = extractor.getTrackFormat(i)
            val mime = fmt.getString(MediaFormat.KEY_MIME)
            if (mime != null && mime.startsWith("audio/")) { trackIndex = i; break }
        }
        if (trackIndex < 0) throw RuntimeException("No audio track found in $inputPath")
        extractor.selectTrack(trackIndex)
        val format = extractor.getTrackFormat(trackIndex)
        val mime = format.getString(MediaFormat.KEY_MIME) ?: throw RuntimeException("Unknown mime")
        val sampleRate = if (format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) format.getInteger(MediaFormat.KEY_SAMPLE_RATE) else 16000
        val channelCount = if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) format.getInteger(MediaFormat.KEY_CHANNEL_COUNT) else 1

        val codec = MediaCodec.createDecoderByType(mime)
        codec.configure(format, null, null, 0)
        codec.start()

        val bufferInfo = MediaCodec.BufferInfo()
        val pcmOut = ByteArrayOutputStream()
        var sawInputEOS = false
        var sawOutputEOS = false

        while (!sawOutputEOS) {
            if (!sawInputEOS) {
                val inIndex = codec.dequeueInputBuffer(10000)
                if (inIndex >= 0) {
                    val inputBuf = codec.getInputBuffer(inIndex)!!
                    val sampleSize = extractor.readSampleData(inputBuf, 0)
                    if (sampleSize < 0) {
                        codec.queueInputBuffer(inIndex, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                        sawInputEOS = true
                    } else {
                        val pts = extractor.sampleTime
                        codec.queueInputBuffer(inIndex, 0, sampleSize, pts, 0)
                        extractor.advance()
                    }
                }
            }

            val outIndex = codec.dequeueOutputBuffer(bufferInfo, 10000)
            if (outIndex >= 0) {
                val outBuf = codec.getOutputBuffer(outIndex)!!
                val chunk = ByteArray(bufferInfo.size)
                outBuf.get(chunk)
                outBuf.clear()
                if (bufferInfo.size > 0) pcmOut.write(chunk)
                codec.releaseOutputBuffer(outIndex, false)
                if (bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) sawOutputEOS = true
            } else if (outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                // format changed
            }
        }

        codec.stop(); codec.release(); extractor.release()

        var pcmBytes = pcmOut.toByteArray()

        if (channelCount > 1) {
            val src = ByteBuffer.wrap(pcmBytes).order(ByteOrder.LITTLE_ENDIAN)
            val frames = pcmBytes.size / 2 / channelCount
            val mono = ByteArray(frames * 2)
            val dst = ByteBuffer.wrap(mono).order(ByteOrder.LITTLE_ENDIAN)
            for (i in 0 until frames) {
                var acc = 0
                for (ch in 0 until channelCount) {
                    if (!src.hasRemaining()) break
                    acc += src.short.toInt()
                }
                val avg = (acc / channelCount).toShort()
                dst.putShort(avg)
            }
            pcmBytes = mono
        }

        val out = ByteArrayOutputStream()
        fun writeIntLE(v: Int) { out.write(byteArrayOf((v and 0xff).toByte(), ((v shr 8) and 0xff).toByte(), ((v shr 16) and 0xff).toByte(), ((v shr 24) and 0xff).toByte())) }
        fun writeShortLE(v: Int) { out.write(byteArrayOf((v and 0xff).toByte(), ((v shr 8) and 0xff).toByte())) }

        out.write("RIFF".toByteArray())
        writeIntLE(36 + pcmBytes.size)
        out.write("WAVE".toByteArray())
        out.write("fmt ".toByteArray())
        writeIntLE(16)
        writeShortLE(1)
        writeShortLE(1)
        writeIntLE(sampleRate)
        writeIntLE(sampleRate * 2)
        writeShortLE(2)
        writeShortLE(16)
        out.write("data".toByteArray())
        writeIntLE(pcmBytes.size)
        out.write(pcmBytes)

        return out.toByteArray()
    }
}
