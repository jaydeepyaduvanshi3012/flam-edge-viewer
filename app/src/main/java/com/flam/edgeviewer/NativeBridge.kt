package com.flam.edgeviewer

object NativeBridge {
    init { System.loadLibrary("edgeproc") }
    external fun stringFromJNI(): String
    external fun processFrameToBase64(yBuffer: java.nio.ByteBuffer, width: Int, height: Int, applyCanny: Boolean): String
}
