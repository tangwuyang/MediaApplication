package com.example.mediocodecvideoonlydemo

import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.os.Bundle
import android.os.Environment
import android.util.Log
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.io.File
import java.nio.ByteBuffer
import kotlin.concurrent.thread

class MainActivity : AppCompatActivity() {

    companion object {
        private const val TAG = "MediaCodecDemo"
        private const val TIMEOUT_US = 10_000L
    }

    private lateinit var surfaceView: SurfaceView

    private var extractor: MediaExtractor? = null
    private var decoder: MediaCodec? = null

    @Volatile
    private var isPlaying = false

    private var playThread: Thread? = null

    private var pendingPlay = false
    private var decodeSurface: android.view.Surface? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        surfaceView = findViewById(R.id.surfaceView)

        surfaceView.holder.addCallback(object : SurfaceHolder.Callback {
            override fun surfaceCreated(holder: SurfaceHolder) {
                decodeSurface = holder.surface
                if (pendingPlay) {
                    pendingPlay = false
                    startPlayback(holder.surface)
                }
            }

            override fun surfaceChanged(
                holder: SurfaceHolder,
                format: Int,
                width: Int,
                height: Int
            ) {
            }

            override fun surfaceDestroyed(holder: SurfaceHolder) {
                decodeSurface = null
                stopPlayback()
            }
        })

        findViewById<Button>(R.id.btnPlay).setOnClickListener {
            val surface = decodeSurface

            if (surface == null) {
                pendingPlay = true
                Toast.makeText(this, "等待 Surface 创建...", Toast.LENGTH_SHORT).show()
            } else {
                startPlayback(surface)
            }
        }
    }

    private fun getVideoFile(): File {
        return File(
            getExternalFilesDir(Environment.DIRECTORY_MOVIES),
            "mvtest.mp4"
        )
    }

    private fun startPlayback(surface: android.view.Surface) {
        stopPlayback()

        val videoFile = getVideoFile()

        if (!videoFile.exists()) {
            Toast.makeText(
                this,
                "文件不存在：${videoFile.absolutePath}",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        isPlaying = true

        playThread = thread {
            try {
                playVideo(videoFile, surface)
            } catch (e: Exception) {
                Log.e(TAG, "播放失败", e)
                runOnUiThread {
                    Toast.makeText(this, "播放失败：${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun playVideo(file: File, surface: android.view.Surface) {
        val mediaExtractor = MediaExtractor()
        extractor = mediaExtractor

        mediaExtractor.setDataSource(file.absolutePath)

        val trackCount = mediaExtractor.trackCount
        var videoTrackIndex = -1
        var videoFormat: MediaFormat? = null

        // 查找视频轨
        for (i in 0 until trackCount) {
            val format = mediaExtractor.getTrackFormat(i)
            val mime = format.getString(MediaFormat.KEY_MIME) ?: continue

            Log.d(TAG, "track=$i, mime=$mime")

            if (mime.startsWith("video/")) {
                videoTrackIndex = i
                videoFormat = format
                break
            }
        }

        if (videoTrackIndex < 0 || videoFormat == null) {
            throw IllegalStateException("没有找到视频轨道")
        }

        val mime = videoFormat.getString(MediaFormat.KEY_MIME)
            ?: throw IllegalStateException("无法获取视频 MIME 类型")

        // 选择视频轨道
        mediaExtractor.selectTrack(videoTrackIndex)

        // 创建解码器，并把输出绑定到 Surface
        val mediaDecoder = MediaCodec.createDecoderByType(mime)
        decoder = mediaDecoder

        mediaDecoder.configure(videoFormat, surface, null, 0)
        mediaDecoder.start()

        val info = MediaCodec.BufferInfo()

        var sawInputEOS = false
        var sawOutputEOS = false

        while (isPlaying && !sawOutputEOS) {
            if (!sawInputEOS) {
                val inputBufferIndex = mediaDecoder.dequeueInputBuffer(TIMEOUT_US)

                if (inputBufferIndex >= 0) {
                    val inputBuffer = mediaDecoder.getInputBuffer(inputBufferIndex)
                        ?: throw IllegalStateException("inputBuffer 为空")

                    inputBuffer.clear()

                    val sampleSize = mediaExtractor.readSampleData(inputBuffer, 0)

                    if (sampleSize < 0) {
                        // 输入结束
                        mediaDecoder.queueInputBuffer(
                            inputBufferIndex,
                            0,
                            0,
                            0L,
                            MediaCodec.BUFFER_FLAG_END_OF_STREAM
                        )
                        sawInputEOS = true
                    } else {
                        val presentationTimeUs = mediaExtractor.sampleTime

                        mediaDecoder.queueInputBuffer(
                            inputBufferIndex,
                            0,
                            sampleSize,
                            presentationTimeUs,
                            0
                        )

                        mediaExtractor.advance()
                    }
                }
            }

            val outputBufferIndex = mediaDecoder.dequeueOutputBuffer(info, TIMEOUT_US)

            when {
                outputBufferIndex >= 0 -> {
                    if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) {
                        sawOutputEOS = true
                    }

                    // 渲染到 Surface
                    mediaDecoder.releaseOutputBuffer(outputBufferIndex, true)

                    /*
                     * 最小 Demo：这里依赖解码器和 Surface 自身显示。
                     * 严格按视频帧率播放时，应根据 presentationTimeUs 做节奏控制。
                     */
                }

                outputBufferIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                    Log.d(TAG, "输出格式变化：${mediaDecoder.outputFormat}")
                }

                outputBufferIndex == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                    // 暂时没有可用 buffer
                }
            }
        }

        releaseDecoder()
        releaseExtractor()
    }

    private fun stopPlayback() {
        isPlaying = false

        playThread?.let {
            if (it != Thread.currentThread()) {
                it.interrupt()
                it.join(500)
            }
        }
        playThread = null

        releaseDecoder()
        releaseExtractor()
    }

    private fun releaseDecoder() {
        try {
            decoder?.stop()
        } catch (_: Exception) {
        }

        try {
            decoder?.release()
        } catch (_: Exception) {
        }

        decoder = null
    }

    private fun releaseExtractor() {
        try {
            extractor?.release()
        } catch (_: Exception) {
        }

        extractor = null
    }

    override fun onDestroy() {
        super.onDestroy()
        stopPlayback()
    }
}