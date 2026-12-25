package com.example.mediacodecdecoder.core

import com.example.mediacodecdecoder.BaseDecoder

interface IDecoderStateListener {
    fun decoderPrepare(decoder: IDecoder)
    fun decoderFinish(decoder: IDecoder)
    fun decoderPause(decoder: IDecoder)
    fun decoderRunning(decoder: IDecoder)
    fun decoderError(decoder: IDecoder, string: String)
    fun decoderDestroy(decoder: IDecoder)
}
