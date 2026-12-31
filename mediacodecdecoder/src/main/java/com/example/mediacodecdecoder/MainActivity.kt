package com.example.mediacodecdecoder

import android.Manifest.permission.READ_MEDIA_IMAGES
import android.Manifest.permission.READ_MEDIA_VIDEO
import android.Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.util.Log
import android.view.SurfaceView
import androidx.activity.enableEdgeToEdge
import androidx.annotation.RequiresApi
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import java.io.File
import java.util.concurrent.Executor
import java.util.concurrent.Executors

class MainActivity : AppCompatActivity() {
    @RequiresApi(Build.VERSION_CODES.VANILLA_ICE_CREAM)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        val dir = getExternalFilesDir(Environment.DIRECTORY_MOVIES)
        dir?.mkdirs()

//        requestPermissions(arrayOf(READ_MEDIA_IMAGES, READ_MEDIA_VIDEO, READ_MEDIA_VISUAL_USER_SELECTED),199)
        initPlayer()
    }

    private fun initPlayer(){
        val path = getExternalFilesDir(Environment.DIRECTORY_MOVIES)?.absolutePath +"/mvtest.mp4"
        Log.i("TAG", "initPlayer: --------------$path ----${File(path).exists()}")
        //创建线程池
        val threadPool = Executors.newFixedThreadPool(2)
        //创建视频解码器
        val videoDecoder = VideoDecoder(path,findViewById<SurfaceView>(R.id.sfv),null)
        threadPool.execute(videoDecoder)

        //创建音频解码器
        val audioDecoder = AudioDecoder(path)
//        threadPool.execute(audioDecoder)

        //开启播放
        videoDecoder.goOn()
//        audioDecoder.goOn()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String?>,
        grantResults: IntArray,
        deviceId: Int
    ) {
        if (requestCode == 199 ){
            initPlayer()
        }
    }
}