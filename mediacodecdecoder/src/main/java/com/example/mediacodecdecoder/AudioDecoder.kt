package com.example.mediacodecdecoder

import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.MediaCodec
import android.media.MediaFormat
import android.util.Log
import android.view.Surface
import com.example.mediacodecdecoder.core.IExtractor
import java.nio.ByteBuffer

class AudioDecoder(path: String) : BaseDecoder(path) {
    /**采样率*/
    private var mSampleRate = -1

    /**声音通道数量*/
    private var mChannels = 1

    /**PCM采样位数*/
    private var mPCMEncodeBit = AudioFormat.ENCODING_PCM_16BIT

    /**音频播放器*/
    private var mAudioTrack: AudioTrack? = null

    /**音频数据缓存*/
    private var mAudioOutTempBuf: ShortArray? = null

    override fun check(): Boolean {
        return true
    }

    override fun initExtractor(path: String): IExtractor {
        return AudioExtractor(path)
    }

    override fun initSpecParams(format: MediaFormat) {
        try {
            mChannels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            mSampleRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            mPCMEncodeBit = if (format.containsKey(MediaFormat.KEY_PCM_ENCODING)) format.getInteger(
                MediaFormat.KEY_PCM_ENCODING
            )
            else AudioFormat.ENCODING_PCM_16BIT
        } catch (e: Exception) {
            Log.d(TAG, "initSpecParams: $e")
        }
    }

    override fun configCodec(codec: MediaCodec, format: MediaFormat): Boolean {
        codec.configure(format, null, null, 0)
        return true
    }

    override fun initRender(): Boolean {
        val chanel = if (mChannels == 1) AudioFormat.CHANNEL_OUT_MONO
        else AudioFormat.CHANNEL_OUT_STEREO

        //获取最小缓存区
        val minBufferSize = AudioTrack.getMinBufferSize(mSampleRate, chanel, mPCMEncodeBit)
        mAudioOutTempBuf = ShortArray(minBufferSize / 2)
        mAudioTrack = AudioTrack(
            AudioManager.STREAM_MUSIC, //播放类型：音乐
            mSampleRate, //采样率
            chanel, //通道
            mPCMEncodeBit, //采样位数
            minBufferSize, //缓冲区大小
            AudioTrack.MODE_STREAM) //播放模式
        mAudioTrack?.play()
        return true
    }

    override fun render(outputBuffers: ByteBuffer, bufferInfo: MediaCodec.BufferInfo) {
        if (mAudioOutTempBuf!!.size < bufferInfo.size/2){
            mAudioOutTempBuf = ShortArray(bufferInfo.size/2)
        }
        outputBuffers.position(0)
        outputBuffers.asShortBuffer().get(mAudioOutTempBuf,0,bufferInfo.size/2)
        mAudioTrack!!.write(mAudioOutTempBuf!!,0,bufferInfo.size/2)
    }

    override fun getSurface(): Surface? {
        TODO("Not yet implemented")
    }

    override fun doneDecode() {
        mAudioTrack?.stop()
        mAudioTrack?.release()
    }
}