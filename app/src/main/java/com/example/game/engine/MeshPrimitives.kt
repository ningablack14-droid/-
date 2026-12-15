package com.example.game.engine

import android.opengl.GLES30
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer

/**
 * Interleaved vertex format: pos(3) + normal(3) + uv(2) = 8 floats (32 bytes)
 */
class GlMesh(vertices: FloatArray) {
    val vertexCount: Int = vertices.size / 8
    private val vboId: Int
    private val vaoId: Int

    init {
        val vao = IntArray(1)
        val vbo = IntArray(1)
        GLES30.glGenVertexArrays(1, vao, 0)
        GLES30.glGenBuffers(1, vbo, 0)
        vaoId = vao[0]
        vboId = vbo[0]

        val buf: FloatBuffer = ByteBuffer.allocateDirect(vertices.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .put(vertices)
        buf.position(0)

        GLES30.glBindVertexArray(vaoId)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vboId)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, vertices.size * 4, buf, GLES30.GL_STATIC_DRAW)

        val stride = 8 * 4
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, stride, 0)
        GLES30.glEnableVertexAttribArray(1)
        GLES30.glVertexAttribPointer(1, 3, GLES30.GL_FLOAT, false, stride, 3 * 4)
        GLES30.glEnableVertexAttribArray(2)
        GLES30.glVertexAttribPointer(2, 2, GLES30.GL_FLOAT, false, stride, 6 * 4)

        GLES30.glBindVertexArray(0)
    }

    fun draw() {
        GLES30.glBindVertexArray(vaoId)
        GLES30.glDrawArrays(GLES30.GL_TRIANGLES, 0, vertexCount)
        GLES30.glBindVertexArray(0)
    }

    fun release() {
        GLES30.glDeleteBuffers(1, intArrayOf(vboId), 0)
        GLES30.glDeleteVertexArrays(1, intArrayOf(vaoId), 0)
    }
}

object MeshFactory {
    /** Unit cube centered at origin (-0.5..0.5) with per-face normals and UV tiling. */
    fun createUnitCube(uScale: Float = 1f, vScale: Float = 1f): GlMesh {
        val d = floatArrayOf(
            // Front (+Z)
            -0.5f,-0.5f, 0.5f,  0f,0f,1f,  0f,vScale,
             0.5f,-0.5f, 0.5f,  0f,0f,1f,  uScale,vScale,
             0.5f, 0.5f, 0.5f,  0f,0f,1f,  uScale,0f,
            -0.5f,-0.5f, 0.5f,  0f,0f,1f,  0f,vScale,
             0.5f, 0.5f, 0.5f,  0f,0f,1f,  uScale,0f,
            -0.5f, 0.5f, 0.5f,  0f,0f,1f,  0f,0f,
            // Back (-Z)
             0.5f,-0.5f,-0.5f,  0f,0f,-1f, 0f,vScale,
            -0.5f,-0.5f,-0.5f,  0f,0f,-1f, uScale,vScale,
            -0.5f, 0.5f,-0.5f,  0f,0f,-1f, uScale,0f,
             0.5f,-0.5f,-0.5f,  0f,0f,-1f, 0f,vScale,
            -0.5f, 0.5f,-0.5f,  0f,0f,-1f, uScale,0f,
             0.5f, 0.5f,-0.5f,  0f,0f,-1f, 0f,0f,
            // Left (-X)
            -0.5f,-0.5f,-0.5f, -1f,0f,0f,  0f,vScale,
            -0.5f,-0.5f, 0.5f, -1f,0f,0f,  uScale,vScale,
            -0.5f, 0.5f, 0.5f, -1f,0f,0f,  uScale,0f,
            -0.5f,-0.5f,-0.5f, -1f,0f,0f,  0f,vScale,
            -0.5f, 0.5f, 0.5f, -1f,0f,0f,  uScale,0f,
            -0.5f, 0.5f,-0.5f, -1f,0f,0f,  0f,0f,
            // Right (+X)
             0.5f,-0.5f, 0.5f,  1f,0f,0f,  0f,vScale,
             0.5f,-0.5f,-0.5f,  1f,0f,0f,  uScale,vScale,
             0.5f, 0.5f,-0.5f,  1f,0f,0f,  uScale,0f,
             0.5f,-0.5f, 0.5f,  1f,0f,0f,  0f,vScale,
             0.5f, 0.5f,-0.5f,  1f,0f,0f,  uScale,0f,
             0.5f, 0.5f, 0.5f,  1f,0f,0f,  0f,0f,
            // Top (+Y)
            -0.5f, 0.5f, 0.5f,  0f,1f,0f,  0f,vScale,
             0.5f, 0.5f, 0.5f,  0f,1f,0f,  uScale,vScale,
             0.5f, 0.5f,-0.5f,  0f,1f,0f,  uScale,0f,
            -0.5f, 0.5f, 0.5f,  0f,1f,0f,  0f,vScale,
             0.5f, 0.5f,-0.5f,  0f,1f,0f,  uScale,0f,
            -0.5f, 0.5f,-0.5f,  0f,1f,0f,  0f,0f,
            // Bottom (-Y)
            -0.5f,-0.5f,-0.5f,  0f,-1f,0f, 0f,vScale,
             0.5f,-0.5f,-0.5f,  0f,-1f,0f, uScale,vScale,
             0.5f,-0.5f, 0.5f,  0f,-1f,0f, uScale,0f,
            -0.5f,-0.5f,-0.5f,  0f,-1f,0f, 0f,vScale,
             0.5f,-0.5f, 0.5f,  0f,-1f,0f, uScale,0f,
            -0.5f,-0.5f, 0.5f,  0f,-1f,0f, 0f,0f
        )
        return GlMesh(d)
    }

    /** Vertical double-sided quad centered at origin (-0.5..0.5 in X and Y). */
    fun createQuad(): GlMesh {
        val d = floatArrayOf(
            -0.5f,-0.5f,0f, 0f,0f,1f, 0f,1f,
             0.5f,-0.5f,0f, 0f,0f,1f, 1f,1f,
             0.5f, 0.5f,0f, 0f,0f,1f, 1f,0f,
            -0.5f,-0.5f,0f, 0f,0f,1f, 0f,1f,
             0.5f, 0.5f,0f, 0f,0f,1f, 1f,0f,
            -0.5f, 0.5f,0f, 0f,0f,1f, 0f,0f
        )
        return GlMesh(d)
    }

    /** Door leaf anchored at left hinge edge (X from 0..1, Y from 0..1, Z from -0.5..0.5). */
    fun createHingedDoorMesh(): GlMesh {
        val raw = floatArrayOf(
            // Front (+Z)
            0f,0f,0.5f, 0f,0f,1f, 0f,1f,
            1f,0f,0.5f, 0f,0f,1f, 1f,1f,
            1f,1f,0.5f, 0f,0f,1f, 1f,0f,
            0f,0f,0.5f, 0f,0f,1f, 0f,1f,
            1f,1f,0.5f, 0f,0f,1f, 1f,0f,
            0f,1f,0.5f, 0f,0f,1f, 0f,0f,
            // Back (-Z)
            1f,0f,-0.5f, 0f,0f,-1f, 0f,1f,
            0f,0f,-0.5f, 0f,0f,-1f, 1f,1f,
            0f,1f,-0.5f, 0f,0f,-1f, 1f,0f,
            1f,0f,-0.5f, 0f,0f,-1f, 0f,1f,
            0f,1f,-0.5f, 0f,0f,-1f, 1f,0f,
            1f,1f,-0.5f, 0f,0f,-1f, 0f,0f,
            // Edges
            0f,0f,-0.5f, -1f,0f,0f, 0f,1f,
            0f,0f, 0.5f, -1f,0f,0f, 0.1f,1f,
            0f,1f, 0.5f, -1f,0f,0f, 0.1f,0f,
            0f,0f,-0.5f, -1f,0f,0f, 0f,1f,
            0f,1f, 0.5f, -1f,0f,0f, 0.1f,0f,
            0f,1f,-0.5f, -1f,0f,0f, 0f,0f,

            1f,0f, 0.5f,  1f,0f,0f, 0f,1f,
            1f,0f,-0.5f,  1f,0f,0f, 0.1f,1f,
            1f,1f,-0.5f,  1f,0f,0f, 0.1f,0f,
            1f,0f, 0.5f,  1f,0f,0f, 0f,1f,
            1f,1f,-0.5f,  1f,0f,0f, 0.1f,0f,
            1f,1f, 0.5f,  1f,0f,0f, 0f,0f
        )
        return GlMesh(raw)
    }
}
