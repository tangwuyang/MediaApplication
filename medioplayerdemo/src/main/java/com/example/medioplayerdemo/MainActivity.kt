package com.example.medioplayerdemo

import android.os.Bundle
import android.os.Environment
import android.widget.Button
import android.widget.MediaController
import android.widget.Toast
import android.widget.VideoView
import androidx.appcompat.app.AppCompatActivity
import java.io.File

class MainActivity : AppCompatActivity() {

    private lateinit var videoView: VideoView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val dir = getExternalFilesDir(Environment.DIRECTORY_MOVIES)
        dir?.mkdirs()

        videoView = findViewById(R.id.videoView)

        findViewById<Button>(R.id.btnPlay).setOnClickListener {
            playLocalVideo()
        }
    }

    private fun playLocalVideo() {
        // 等价于旧 API Environment.getExternalStorageDirectory()
        // 实际路径：
        // /storage/emulated/0/Android/data/你的包名/files/Movies/test.mp4
        val videoFile = File(
            getExternalFilesDir(Environment.DIRECTORY_MOVIES),
            "mvtest.mp4"
        )

        Toast.makeText(
            this,
            "视频路径：${videoFile.absolutePath}",
            Toast.LENGTH_LONG
        ).show()

        if (!videoFile.exists()) {
            Toast.makeText(
                this,
                "文件不存在：${videoFile.absolutePath}",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val mediaController = MediaController(this)
        mediaController.setAnchorView(videoView)

        videoView.setVideoPath(videoFile.absolutePath)
        videoView.setMediaController(mediaController)

        videoView.setOnPreparedListener {
            Toast.makeText(this, "开始播放", Toast.LENGTH_SHORT).show()
            videoView.start()
        }

        videoView.setOnErrorListener { _, what, extra ->
            Toast.makeText(
                this,
                "播放失败：what=$what, extra=$extra, path=${videoFile.absolutePath}",
                Toast.LENGTH_LONG
            ).show()
            true
        }

        videoView.requestFocus()
    }

    override fun onDestroy() {
        super.onDestroy()
        videoView.stopPlayback()
    }
}