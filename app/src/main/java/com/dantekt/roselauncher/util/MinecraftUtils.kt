package com.dantekt.roselauncher.util

import com.dantekt.roserelay.codec.CodecRegistry

object MinecraftUtils {
    val RECOMMENDED_VERSION: String
        get() = "v${CodecRegistry.CURRENT_VERSION}"
}
