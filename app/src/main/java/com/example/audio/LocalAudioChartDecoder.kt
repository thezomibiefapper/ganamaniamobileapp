package com.example.audio

import android.content.Context
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sqrt

data class DecodedEnvelopes(
    val lowEnv: FloatArray,
    val midEnv: FloatArray,
    val highEnv: FloatArray,
    val durationMs: Double,
)

/**
 * Decodes a device-local audio file via MediaExtractor + MediaCodec directly into
 * 10ms multi-band RMS envelopes (low < 150 Hz, mid, high > 3800 Hz) with constant tiny RAM usage.
 */
object LocalAudioChartDecoder {
    suspend fun decodeEnvelopes(context: Context, uri: Uri): DecodedEnvelopes = withContext(Dispatchers.IO) {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            extractor.setDataSource(context, uri, null)
            var audioTrackIndex = -1
            var trackFormat: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME) ?: ""
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    trackFormat = fmt
                    break
                }
            }
            if (audioTrackIndex < 0 || trackFormat == null) {
                error("No audio track found in selected file.")
            }

            extractor.selectTrack(audioTrackIndex)
            val mime = trackFormat.getString(MediaFormat.KEY_MIME)!!
            var sampleRate = trackFormat.getIntegerOrDefault(MediaFormat.KEY_SAMPLE_RATE, 44100)
            var channelCount = trackFormat.getIntegerOrDefault(MediaFormat.KEY_CHANNEL_COUNT, 2)
            val metaDurationUs = if (trackFormat.containsKey(MediaFormat.KEY_DURATION)) {
                trackFormat.getLong(MediaFormat.KEY_DURATION)
            } else 0L

            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(trackFormat, null, null, 0)
            codec.start()

            var aLow = 1.0 - exp(-2.0 * PI * 150.0 / sampleRate)
            var aHigh = exp(-2.0 * PI * 3800.0 / sampleRate)
            var hopFrames = max(1, (sampleRate * 0.01).roundToInt())

            var lp1 = 0.0
            var lp2 = 0.0
            var hp = 0.0
            var prevX = 0.0

            var sumLo = 0.0
            var sumMid = 0.0
            var sumHi = 0.0
            var hopSamples = 0
            var totalFrames = 0L

            val lowList = ArrayList<Float>(16384)
            val midList = ArrayList<Float>(16384)
            val highList = ArrayList<Float>(16384)

            val info = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false
            var isFloatPcm = false

            while (!outputDone) {
                if (!inputDone) {
                    val inIdx = codec.dequeueInputBuffer(10_000)
                    if (inIdx >= 0) {
                        val inBuf = codec.getInputBuffer(inIdx)!!
                        val sampleSize = extractor.readSampleData(inBuf, 0)
                        if (sampleSize < 0) {
                            codec.queueInputBuffer(inIdx, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            codec.queueInputBuffer(inIdx, 0, sampleSize, extractor.sampleTime, 0)
                            extractor.advance()
                        }
                    }
                }

                val outIdx = codec.dequeueOutputBuffer(info, 10_000)
                when {
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val outFmt = codec.outputFormat
                        sampleRate = outFmt.getIntegerOrDefault(MediaFormat.KEY_SAMPLE_RATE, sampleRate)
                        channelCount = outFmt.getIntegerOrDefault(MediaFormat.KEY_CHANNEL_COUNT, channelCount)
                        val enc = outFmt.getIntegerOrDefault(MediaFormat.KEY_PCM_ENCODING, AudioFormat.ENCODING_PCM_16BIT)
                        isFloatPcm = enc == AudioFormat.ENCODING_PCM_FLOAT
                        aLow = 1.0 - exp(-2.0 * PI * 150.0 / sampleRate)
                        aHigh = exp(-2.0 * PI * 3800.0 / sampleRate)
                        hopFrames = max(1, (sampleRate * 0.01).roundToInt())
                    }
                    outIdx >= 0 -> {
                        if (info.size > 0) {
                            val outBuf = codec.getOutputBuffer(outIdx)!!
                            outBuf.position(info.offset)
                            outBuf.limit(info.offset + info.size)
                            outBuf.order(ByteOrder.LITTLE_ENDIAN)

                            val ch = max(1, channelCount)
                            if (isFloatPcm) {
                                val fBuf = outBuf.asFloatBuffer()
                                val frames = fBuf.remaining() / ch
                                var f = 0
                                while (f < frames) {
                                    var sum = 0.0
                                    for (c in 0 until ch) sum += fBuf.get(f * ch + c)
                                    val x = sum / ch
                                    lp1 += aLow * (x - lp1)
                                    lp2 += aLow * (lp1 - lp2)
                                    hp = aHigh * (hp + x - prevX)
                                    prevX = x
                                    val lo = lp2
                                    val hi = hp
                                    val mid = x - lo - hi
                                    sumLo += lo * lo
                                    sumMid += mid * mid
                                    sumHi += hi * hi
                                    hopSamples++
                                    totalFrames += 2
                                    if (hopSamples * 2 >= hopFrames) {
                                        val inv = 1.0 / max(1, hopSamples)
                                        lowList.add(sqrt(sumLo * inv).toFloat())
                                        midList.add(sqrt(sumMid * inv).toFloat())
                                        highList.add(sqrt(sumHi * inv).toFloat())
                                        sumLo = 0.0; sumMid = 0.0; sumHi = 0.0; hopSamples = 0
                                    }
                                    f += 2
                                }
                            } else {
                                val sBuf = outBuf.asShortBuffer()
                                val frames = sBuf.remaining() / ch
                                var f = 0
                                while (f < frames) {
                                    var sum = 0.0
                                    for (c in 0 until ch) sum += sBuf.get(f * ch + c) / 32768.0
                                    val x = sum / ch
                                    lp1 += aLow * (x - lp1)
                                    lp2 += aLow * (lp1 - lp2)
                                    hp = aHigh * (hp + x - prevX)
                                    prevX = x
                                    val lo = lp2
                                    val hi = hp
                                    val mid = x - lo - hi
                                    sumLo += lo * lo
                                    sumMid += mid * mid
                                    sumHi += hi * hi
                                    hopSamples++
                                    totalFrames += 2
                                    if (hopSamples * 2 >= hopFrames) {
                                        val inv = 1.0 / max(1, hopSamples)
                                        lowList.add(sqrt(sumLo * inv).toFloat())
                                        midList.add(sqrt(sumMid * inv).toFloat())
                                        highList.add(sqrt(sumHi * inv).toFloat())
                                        sumLo = 0.0; sumMid = 0.0; sumHi = 0.0; hopSamples = 0
                                    }
                                    f += 2
                                }
                            }
                        }
                        codec.releaseOutputBuffer(outIdx, false)
                        if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            outputDone = true
                        }
                    }
                }
            }

            val decodedDurMs = (totalFrames.toDouble() / sampleRate) * 1000.0
            val durMs = max(decodedDurMs, metaDurationUs / 1000.0)
            DecodedEnvelopes(
                lowEnv = lowList.toFloatArray(),
                midEnv = midList.toFloatArray(),
                highEnv = highList.toFloatArray(),
                durationMs = durMs,
            )
        } finally {
            try { codec?.stop() } catch (_: Throwable) {}
            try { codec?.release() } catch (_: Throwable) {}
            try { extractor.release() } catch (_: Throwable) {}
        }
    }

    private fun MediaFormat.getIntegerOrDefault(key: String, default: Int): Int =
        if (containsKey(key)) getInteger(key) else default
}
