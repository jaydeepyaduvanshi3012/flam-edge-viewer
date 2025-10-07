package com.flam.edgeviewer

object NativeBridge {
    init { System.loadLibrary("edgeproc") }
    external fun processFrameToRgbaInto(yBuffer: java.nio.ByteBuffer, width: Int, height: Int, applyCanny: Boolean, outRgba: java.nio.ByteBuffer)
}
