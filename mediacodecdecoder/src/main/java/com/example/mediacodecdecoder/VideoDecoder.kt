package com.example.mediacodecdecoder

import android.media.MediaCodec
import android.media.MediaFormat
import android.util.Log
import android.view.Surface
import android.view.SurfaceHolder
import android.view.SurfaceView
import com.example.mediacodecdecoder.core.IExtractor
import java.nio.ByteBuffer

class VideoDecoder(path: String,
    sfv: SurfaceView?,
    surface: Surface?) : BaseDecoder(path){
    private val TAG = "VideoDecoder"
    private val mSurfaceView = sfv
    private var mSurface = surface

    override fun check(): Boolean {
        if(mSurfaceView == null && mSurface == null){
            Log.e(TAG, "SurfaceView和Surface都为空，至少需要一个不为空")
            mStateListener?.decoderError(this,"显示屏为空")
            return false
        }
        return true
    }

    override fun initExtractor(path: String): IExtractor? {
        Log.i(TAG, "initVideoExtractor: ----------------------")
        return VideoExtractor(path)
    }

    override fun initSpecParams(format: MediaFormat) {
    }

   override fun getSurface(): Surface? {
        return mSurface
    }
    override fun configCodec(codec: MediaCodec, format: MediaFormat): Boolean {
        if (mSurface != null){
            codec.configure(format,mSurface,null,0)
            notifyDecode()
        }else{
            mSurfaceView?.holder?.addCallback(object : SurfaceHolder.Callback2{
                override fun surfaceRedrawNeeded(holder: SurfaceHolder) {
                }

                override fun surfaceCreated(holder: SurfaceHolder) {
                    mSurface = holder.surface
                    configCodec(codec,format)
                }

                override fun surfaceChanged(
                    holder: SurfaceHolder,
                    format: Int,
                    width: Int,
                    height: Int
                ) {
                }

                override fun surfaceDestroyed(holder: SurfaceHolder) {
                }

            })
        }
        return true
    }

    override fun initRender(): Boolean {
        return true
    }

    override fun render(outputBuffers: ByteBuffer, bufferInfo: MediaCodec.BufferInfo) {

    }

    override fun doneDecode() {

    }
}