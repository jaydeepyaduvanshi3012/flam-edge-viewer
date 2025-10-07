package com.flam.edgeviewer.gl

import android.content.Context
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.GLUtils
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10

class GLCameraView(context: Context) : GLSurfaceView(context) {
    private val renderer: TextureRenderer = TextureRenderer()

    init {
        setEGLContextClientVersion(2)
        setRenderer(renderer)
        renderMode = RENDERMODE_CONTINUOUSLY
    }

    fun updateFrame(width: Int, height: Int, rgba: ByteBuffer) {
        renderer.updateFrame(width, height, rgba)
    }

    private class TextureRenderer : Renderer {
        private var program = 0
        private var texId = 0
        private var frameWidth = 0
        private var frameHeight = 0
        @Volatile private var latestBuffer: ByteBuffer? = null

        private val vertexData: FloatBuffer = ByteBuffer.allocateDirect(4 * 4 * 2).order(ByteOrder.nativeOrder()).asFloatBuffer().apply {
            put(floatArrayOf(
                -1f, -1f,
                 1f, -1f,
                -1f,  1f,
                 1f,  1f
            ))
            position(0)
        }
        private val texCoordData: FloatBuffer = ByteBuffer.allocateDirect(4 * 4 * 2).order(ByteOrder.nativeOrder()).asFloatBuffer().apply {
            put(floatArrayOf(
                0f, 1f,
                1f, 1f,
                0f, 0f,
                1f, 0f
            ))
            position(0)
        }
        private val vertexShader = """
            attribute vec2 aPos;
            attribute vec2 aTex;
            varying vec2 vTex;
            void main(){
              vTex = aTex;
              gl_Position = vec4(aPos, 0.0, 1.0);
            }
        """.trimIndent()
        private val fragmentShader = """
            precision mediump float;
            varying vec2 vTex;
            uniform sampler2D uTex;
            void main(){
              gl_FragColor = texture2D(uTex, vTex);
            }
        """.trimIndent()

        fun updateFrame(w: Int, h: Int, rgba: ByteBuffer) {
            if (w <= 0 || h <= 0) return
            frameWidth = w; frameHeight = h
            latestBuffer = rgba
        }

        override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
            GLES20.glClearColor(0f, 0f, 0f, 1f)
            program = buildProgram(vertexShader, fragmentShader)
            val textures = IntArray(1)
            GLES20.glGenTextures(1, textures, 0)
            texId = textures[0]
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
        }

        override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
            GLES20.glViewport(0, 0, width, height)
        }

        override fun onDrawFrame(gl: GL10?) {
            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)
            val buf = latestBuffer
            if (buf != null && frameWidth > 0 && frameHeight > 0) {
                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
                if (buf.capacity() == frameWidth * frameHeight * 4) {
                    // Upload texture data
                    buf.position(0)
                    GLES20.glTexImage2D(
                        GLES20.GL_TEXTURE_2D, 0, GLES20.GL_RGBA,
                        frameWidth, frameHeight, 0,
                        GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, buf
                    )
                }
            }
            drawQuad()
        }

        private fun drawQuad() {
            GLES20.glUseProgram(program)
            val aPos = GLES20.glGetAttribLocation(program, "aPos")
            val aTex = GLES20.glGetAttribLocation(program, "aTex")
            val uTex = GLES20.glGetUniformLocation(program, "uTex")

            GLES20.glEnableVertexAttribArray(aPos)
            GLES20.glVertexAttribPointer(aPos, 2, GLES20.GL_FLOAT, false, 0, vertexData)

            GLES20.glEnableVertexAttribArray(aTex)
            GLES20.glVertexAttribPointer(aTex, 2, GLES20.GL_FLOAT, false, 0, texCoordData)

            GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
            GLES20.glUniform1i(uTex, 0)

            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)

            GLES20.glDisableVertexAttribArray(aPos)
            GLES20.glDisableVertexAttribArray(aTex)
        }

        private fun buildProgram(vs: String, fs: String): Int {
            fun compile(type: Int, src: String): Int {
                val s = GLES20.glCreateShader(type)
                GLES20.glShaderSource(s, src)
                GLES20.glCompileShader(s)
                val compiled = IntArray(1)
                GLES20.glGetShaderiv(s, GLES20.GL_COMPILE_STATUS, compiled, 0)
                if (compiled[0] == 0) {
                    val log = GLES20.glGetShaderInfoLog(s)
                    GLES20.glDeleteShader(s)
                    throw RuntimeException("Shader compile failed: $log")
                }
                return s
            }
            val v = compile(GLES20.GL_VERTEX_SHADER, vertexShader)
            val f = compile(GLES20.GL_FRAGMENT_SHADER, fragmentShader)
            val p = GLES20.glCreateProgram()
            GLES20.glAttachShader(p, v)
            GLES20.glAttachShader(p, f)
            GLES20.glLinkProgram(p)
            val linked = IntArray(1)
            GLES20.glGetProgramiv(p, GLES20.GL_LINK_STATUS, linked, 0)
            if (linked[0] == 0) {
                val log = GLES20.glGetProgramInfoLog(p)
                GLES20.glDeleteProgram(p)
                throw RuntimeException("Program link failed: $log")
            }
            return p
        }
    }
}
