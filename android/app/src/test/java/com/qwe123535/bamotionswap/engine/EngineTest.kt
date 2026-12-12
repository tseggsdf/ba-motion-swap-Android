package com.qwe123535.bamotionswap.engine

import com.qwe123535.bamotionswap.gltf.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * JVM unit tests for the parts of the engine that carry no Android dependencies.
 *
 * These run in CI (`gradle :app:testDebugUnitTest`) so a regression in the animation maths or in
 * the motion-swap guards fails the build before an APK is published.
 */
class EngineTest {

    private fun assertClose(expected: Float, actual: Float, eps: Float = 1e-4f) =
        assertEquals(expected.toDouble(), actual.toDouble(), eps.toDouble())

    private fun sceneOf(vararg nodes: Node): Scene {
        val scene = Scene()
        for (n in nodes) scene.nodes.add(n)
        for (n in nodes) if (n.parent == null) scene.roots.add(n)
        scene.rootNode = nodes.firstOrNull()
        return scene
    }

    private fun translateTrack(node: Int, times: FloatArray, values: FloatArray, interp: Interpolation) =
        Track(node, TrackPath.TRANSLATION, times, values, 3, interp)

    // ---- Track.findIndex ---------------------------------------------------------------------

    @Test
    fun findIndexPicksTheKeyframeAtOrBeforeTheTime() {
        val track = translateTrack(
            0,
            floatArrayOf(0f, 1f, 2f),
            floatArrayOf(0f, 0f, 0f, 1f, 0f, 0f, 2f, 0f, 0f),
            Interpolation.LINEAR,
        )
        assertEquals(0L, track.findIndex(-5f).toLong())
        assertEquals(0L, track.findIndex(0f).toLong())
        assertEquals(0L, track.findIndex(0.75f).toLong())
        assertEquals(1L, track.findIndex(1f).toLong())
        assertEquals(1L, track.findIndex(1.99f).toLong())
        assertEquals(2L, track.findIndex(2f).toLong())
        assertEquals(2L, track.findIndex(99f).toLong())
    }

    @Test
    fun findIndexOnEmptyTrackIsMinusOne() {
        val track = translateTrack(0, FloatArray(0), FloatArray(0), Interpolation.LINEAR)
        assertEquals(-1L, track.findIndex(0f).toLong())
    }

    // ---- sampling ----------------------------------------------------------------------------

    @Test
    fun linearTranslationIsInterpolatedAtScrubTime() {
        val node = Node(0, "root")
        val scene = sceneOf(node)
        val player = AnimationPlayer()
        val clip = Clip(
            "walk",
            1f,
            listOf(translateTrack(0, floatArrayOf(0f, 1f), floatArrayOf(0f, 0f, 0f, 10f, 0f, 0f), Interpolation.LINEAR)),
        )
        player.setClip(clip)
        player.scrubTime = 0.5f
        player.apply(scene)
        assertClose(5f, node.translation[0])
        assertClose(0f, node.translation[1])
    }

    @Test
    fun stepInterpolationHoldsThePreviousKey() {
        val node = Node(0, "root")
        val scene = sceneOf(node)
        val player = AnimationPlayer()
        val clip = Clip(
            "switch",
            1f,
            listOf(translateTrack(0, floatArrayOf(0f, 1f), floatArrayOf(0f, 0f, 0f, 10f, 0f, 0f), Interpolation.STEP)),
        )
        player.setClip(clip)
        player.scrubTime = 0.99f
        player.apply(scene)
        assertClose(0f, node.translation[0])
    }

    @Test
    fun cubicSplineHitsBothEndpointsAndTheMidpoint() {
        val node = Node(0, "root")
        val scene = sceneOf(node)
        // two keys, three components, zero tangents: (inTangent, value, outTangent) per key
        val values = floatArrayOf(
            0f, 0f, 0f, 1f, 2f, 3f, 0f, 0f, 0f,
            0f, 0f, 0f, 4f, 5f, 6f, 0f, 0f, 0f,
        )
        val track = translateTrack(0, floatArrayOf(0f, 1f), values, Interpolation.CUBICSPLINE)
        val player = AnimationPlayer()
        player.setClip(Clip("cubic", 1f, listOf(track)))

        player.scrubTime = 0f
        player.apply(scene)
        assertClose(1f, node.translation[0])

        player.scrubTime = 0.5f
        player.apply(scene)
        assertClose(2.5f, node.translation[0])
        assertClose(3.5f, node.translation[1])
        assertClose(4.5f, node.translation[2])

        player.scrubTime = 1f
        player.apply(scene)
        assertClose(4f, node.translation[0])
    }

    @Test
    fun weightsChannelGrowsTheMorphArray() {
        val node = Node(0, "mouth")
        val scene = sceneOf(node)
        val player = AnimationPlayer()
        val track = Track(
            0,
            TrackPath.WEIGHTS,
            floatArrayOf(0f, 1f),
            floatArrayOf(0f, 0f, 1f, 1f),
            2,
            Interpolation.LINEAR,
        )
        player.setClip(Clip("mouth", 1f, listOf(track)))
        player.scrubTime = 0.5f
        player.apply(scene)
        assertEquals(2L, node.morphWeights.size.toLong())
        assertClose(0.5f, node.morphWeights[0])
        assertClose(0.5f, node.morphWeights[1])
    }

    /**
     * Regression test for the 2026-12-06 crash (`Index: 146, Size: 134`): a motion taken from a
     * model with more nodes than the target used to throw on the GL thread.
     */
    @Test
    fun trackPointingPastTheSceneIsSkipped() {
        val node = Node(0, "root")
        val scene = sceneOf(node)
        val player = AnimationPlayer()
        val clip = Clip(
            "foreign",
            1f,
            listOf(translateTrack(99, floatArrayOf(0f), floatArrayOf(7f, 7f, 7f), Interpolation.STEP)),
        )
        player.setClip(clip)
        player.apply(scene)
        assertClose(0f, node.translation[0])
    }

    @Test
    fun negativeTrackIndexIsSkipped() {
        val node = Node(0, "root")
        val scene = sceneOf(node)
        val player = AnimationPlayer()
        player.setClip(Clip("bad", 1f, listOf(translateTrack(-1, floatArrayOf(0f), floatArrayOf(7f, 7f, 7f), Interpolation.STEP))))
        player.apply(scene)
        assertClose(0f, node.translation[0])
    }

    // ---- playback ----------------------------------------------------------------------------

    @Test
    fun loopingAdvanceWrapsTheTime() {
        val player = AnimationPlayer()
        player.setClip(Clip("loop", 1f, emptyList()))
        player.loop = true
        player.playing = true
        player.advance(2.5f)
        assertClose(0.5f, player.time)
        assertClose(1f, player.duration)
    }

    @Test
    fun nonLoopingAdvanceStopsAtTheEnd() {
        val player = AnimationPlayer()
        player.setClip(Clip("once", 1f, emptyList()))
        player.loop = false
        player.playing = true
        player.advance(5f)
        assertClose(1f, player.time)
        assertTrue(!player.playing)
    }

    @Test
    fun setClipResetsTimeUnlessAskedToKeepIt() {
        val player = AnimationPlayer()
        player.setClip(Clip("a", 2f, emptyList()))
        player.playing = true
        player.advance(1f)
        assertClose(1f, player.time)
        player.setClip(Clip("b", 2f, emptyList()))
        assertClose(0f, player.time)
        player.advance(1.5f)
        player.setClip(Clip("c", 2f, emptyList()), keepTime = true)
        assertClose(1.5f, player.time)
    }

    // ---- maths -------------------------------------------------------------------------------

    @Test
    fun slerpHalfwayBetweenIdentityAndQuarterTurn() {
        val a = Quat.IDENTITY.copyOf()
        val b = FloatArray(4)
        Quat.fromAxisAngle(b, 0f, 1f, 0f, (Math.PI / 2).toFloat())
        val out = FloatArray(4)
        Quat.slerp(out, a, b, 0.5f)
        assertClose(0f, out[0])
        assertClose(0.3826834f, out[1])
        assertClose(0f, out[2])
        assertClose(0.9238795f, out[3])
    }

    @Test
    fun composeThenInvertReturnsTheOriginalPoint() {
        val t = floatArrayOf(1f, 2f, 3f)
        val q = floatArrayOf(0f, 0f, 0f, 1f)
        val s = floatArrayOf(1f, 1f, 1f)
        val m = FloatArray(16)
        Mat4.compose(m, t, q, s)

        val p = FloatArray(3)
        Mat4.transformPoint(p, m, 0f, 0f, 0f)
        assertClose(1f, p[0])
        assertClose(2f, p[1])
        assertClose(3f, p[2])

        val inv = FloatArray(16)
        assertTrue(Mat4.invert(inv, m))
        Mat4.transformPoint(p, inv, 1f, 2f, 3f)
        assertClose(0f, p[0])
        assertClose(0f, p[1])
        assertClose(0f, p[2])
    }

    @Test
    fun worldTransformFollowsTheParent() {
        val parent = Node(0, "parent")
        val child = Node(1, "child")
        child.parent = parent
        parent.children.add(child)
        parent.translation[0] = 1f
        child.translation[1] = 2f

        val scene = sceneOf(parent, child)
        scene.updateWorldTransforms()

        assertClose(1f, child.world[12])
        assertClose(2f, child.world[13])
    }

    @Test
    fun resetPoseRestoresTheRestPose() {
        val node = Node(0, "root")
        node.translation[0] = 5f
        node.saveRest()
        node.translation[0] = 9f
        node.resetToRest()
        assertClose(5f, node.translation[0])
    }

    // ---- clip list ---------------------------------------------------------------------------

    @Test
    fun recordedClipsAreHidden() {
        val idle = Clip("Idle", 1f, emptyList())
        val recorded = Clip("Recorded (1)", 1f, emptyList())
        assertEquals(listOf(idle), visibleClips(listOf(idle, recorded)))
        assertEquals(listOf(idle), visibleClips(listOf(idle)))
    }

    // ---- JSON --------------------------------------------------------------------------------

    @Test
    fun jsonParsesNestedObjectsAndArrays() {
        val parsed = Json.parse("""{"name":"Airi","count":3,"on":true,"tags":["a","b"],"nested":{"x":1.5}}""")
        assertTrue(parsed is Map<*, *>)
        @Suppress("UNCHECKED_CAST")
        val obj = parsed as Map<String, Any?>
        assertEquals("Airi", obj["name"])
        assertEquals(3.0, obj["count"] as Double, 0.0)
        assertTrue(obj["on"] == true)
        assertEquals(2L, (obj["tags"] as List<*>).size.toLong())
        assertNotNull(obj["nested"])
    }
}
