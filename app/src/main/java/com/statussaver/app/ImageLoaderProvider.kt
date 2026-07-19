package com.statussaver.app

import android.content.Context
import coil.ImageLoader
import coil.decode.VideoFrameDecoder

object ImageLoaderProvider {
    @Volatile private var instance: ImageLoader? = null

    fun get(context: Context): ImageLoader {
        return instance ?: synchronized(this) {
            instance ?: ImageLoader.Builder(context.applicationContext)
                .components { add(VideoFrameDecoder.Factory()) }
                .build()
                .also { instance = it }
        }
    }
}
