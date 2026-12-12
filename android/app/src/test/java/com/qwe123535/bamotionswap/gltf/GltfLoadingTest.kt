package com.qwe123535.bamotionswap.gltf

import com.qwe123535.bamotionswap.engine.ModelLoader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * End-to-end test of the GLB path that feeds everything else: build a minimal binary glTF in
 * memory, parse it, and load it into an engine model.
 */
class GltfLoadingTest {

    private fun assertClose(expected: Float, actual: Float, eps: Float = 1e-4f) =
        assertEquals(expected.toDouble(), actual.toDouble(), eps.toDouble())

    /** Assembles a GLB container: 12-byte header, JSON chunk (space padded), BIN chunk (zero padded). */
    private fun buildGlb(json: String, bin: ByteArray): ByteArray {
        val jsonBytes = json.toByteArray(Charsets.UTF_8)
        val jsonPad = (4 - jsonBytes.size % 4) % 4
        val binPad = (4 - bin.size % 4) % 4
        val total = 12 + 8 + jsonBytes.size + jsonPad + 8 + bin.size + binPad
        val bb = ByteBuffer.allocate(total).order(ByteOrder.LITTLE_ENDIAN)
        bb.putInt(0x46546C67) // "glTF"
        bb.putInt(2)
        bb.putInt(total)
        bb.putInt(jsonBytes.size + jsonPad)
        bb.putInt(0x4E4F534A) // JSON
        bb.put(jsonBytes)
        repeat(jsonPad) { bb.put(' '.code.toByte()) }
        bb.putInt(bin.size + binPad)
        bb.putInt(0x004E4942) // BIN
        bb.put(bin)
        repeat(binPad) { bb.put(0) }
        return bb.array()
    }

    private val triangleJson = """
        {
          "asset": {"version": "2.0"},
          "scene": 0,
          "scenes": [{"nodes": [0]}],
          "nodes": [{"name": "Root", "mesh": 0}],
          "meshes": [{"name": "Tri", "primitives": [{"attributes": {"POSITION": 0}, "indices": 1, "mode": 4}]}],
          "accessors": [
            {"bufferView": 0, "componentType": 5126, "count": 3, "type": "VEC3", "min": [0, 0, 0], "max": [1, 1, 0]},
            {"bufferView": 1, "componentType": 5123, "count": 3, "type": "SCALAR"}
          ],
          "bufferViews": [
            {"buffer": 0, "byteOffset": 0, "byteLength": 36},
            {"buffer": 0, "byteOffset": 36, "byteLength": 6}
          ],
          "buffers": [{"byteLength": 42}]
        }
    """.trimIndent()

    private fun triangleBin(): ByteArray = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
        putFloat(0f); putFloat(0f); putFloat(0f)
        putFloat(1f); putFloat(0f); putFloat(0f)
        putFloat(0f); putFloat(1f); putFloat(0f)
        putShort(0); putShort(1); putShort(2)
    }.array()

    @Test
    fun parsesAndLoadsAMinimalTriangle() {
        val doc = GltfDoc.parseGlb(buildGlb(triangleJson, triangleBin()))
        assertEquals(1L, doc.nodes.size.toLong())
        assertEquals(1L, doc.meshes.size.toLong())

        val model = ModelLoader.load("Tri", doc)
        assertEquals(1L, model.meshes.size.toLong())
        val prim = model.meshes[0].primitives[0]
        assertEquals(3L, prim.vertexCount.toLong())
        assertEquals(3L, prim.indices.size.toLong())
        assertEquals(2L, prim.indices[2].toLong())

        // second vertex is (1,0,0), third is (0,1,0)
        assertClose(1f, prim.positions[3])
        assertClose(1f, prim.positions[7])
    }

    @Test
    fun boundsCoverTheVertices() {
        val model = ModelLoader.load("Tri", GltfDoc.parseGlb(buildGlb(triangleJson, triangleBin())))
        assertTrue(model.bounds.isValid)
        assertClose(0f, model.bounds.minX)
        assertClose(0f, model.bounds.minY)
        assertClose(1f, model.bounds.maxX)
        assertClose(1f, model.bounds.maxY)
    }

    @Test
    fun rejectsFilesThatAreNotGlb() {
        val notGlb = ByteArray(12).also { it[0] = 'X'.code.toByte() }
        assertThrows(IllegalArgumentException::class.java) { GltfDoc.parseGlb(notGlb) }
    }

    @Test
    fun rejectsGlbWithoutAJsonChunk() {
        // header only: magic, version 2, length 12
        val header = ByteBuffer.allocate(12).order(ByteOrder.LITTLE_ENDIAN).apply {
            putInt(0x46546C67); putInt(2); putInt(12)
        }.array()
        assertThrows(IllegalArgumentException::class.java) { GltfDoc.parseGlb(header) }
    }
}
