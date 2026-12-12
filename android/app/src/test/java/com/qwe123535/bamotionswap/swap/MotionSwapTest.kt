package com.qwe123535.bamotionswap.swap

import com.qwe123535.bamotionswap.engine.Aabb
import com.qwe123535.bamotionswap.engine.LoadedModel
import com.qwe123535.bamotionswap.engine.Node
import com.qwe123535.bamotionswap.engine.Quat
import com.qwe123535.bamotionswap.engine.Scene
import com.qwe123535.bamotionswap.engine.Skeleton
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Motion swap is the app's headline feature and used to crash / pose wrongly on the device, so the
 * world-space transfer is pinned down here with hand-built rigs.
 */
class MotionSwapTest {

    private fun assertClose(expected: Float, actual: Float, eps: Float = 1e-3f) =
        assertEquals(expected.toDouble(), actual.toDouble(), eps.toDouble())

    /**
     * A model whose skeleton has one joint node per [boneNames] entry, all parented to a root node.
     * [rootName] is empty for the "no bones at all" case.
     */
    private fun model(
        name: String,
        boneNames: List<String>,
        height: Float = 1.5f,
        rootName: String = "root",
    ): LoadedModel {
        val scene = Scene()
        val root = Node(0, rootName)
        scene.nodes.add(root)
        scene.roots.add(root)
        scene.rootNode = root

        val jointNodes = ArrayList<Int>()
        val jointNames = ArrayList<String>()
        for ((i, bone) in boneNames.withIndex()) {
            val node = Node(i + 1, bone)
            node.parent = root
            root.children.add(node)
            scene.nodes.add(node)
            jointNodes.add(i + 1)
            jointNames.add(bone)
        }
        val skeleton = Skeleton(jointNodes.toIntArray(), jointNames.toTypedArray(), FloatArray(boneNames.size * 16))
        scene.resetPose()
        scene.updateWorldTransforms()
        return LoadedModel(
            name = name,
            scene = scene,
            meshes = emptyList(),
            materials = emptyList(),
            skeletons = listOf(skeleton),
            clips = mutableListOf(),
            bounds = Aabb(),
            height = height,
            textureImages = emptyList(),
            textureMimeTypes = emptyList(),
        )
    }

    @Test
    fun modelsWithoutBonesCannotSwap() {
        val bare = model("bare", emptyList(), rootName = "")
        assertFalse(MotionSwap.canSwap(bare))
        assertFalse(MotionSwap.apply(model("target", listOf("Bip001 Spine")), bare))
    }

    @Test
    fun rotationIsTransferredToTheMatchingBone() {
        val target = model("target", listOf("Bip001 Spine"))
        val donor = model("donor", listOf("Bip001 Spine"))

        val quarter = FloatArray(4)
        Quat.fromAxisAngle(quarter, 0f, 1f, 0f, (Math.PI / 2).toFloat())
        System.arraycopy(quarter, 0, donor.scene.nodes[1].rotation, 0, 4)
        donor.scene.updateWorldTransforms()

        assertTrue(MotionSwap.apply(target, donor))

        val rotated = target.scene.nodes[1].rotation
        // 90° about Y → (0, sin45°, 0, cos45°)
        assertClose(0.7071068f, rotated[1])
        assertClose(0.7071068f, rotated[3])
    }

    @Test
    fun bonesMissingFromTheDonorStayAtRest() {
        val target = model("target", listOf("Bip001 Spine", "Bip001 Head"))
        val donor = model("donor", listOf("Bip001 Spine"))

        val quarter = FloatArray(4)
        Quat.fromAxisAngle(quarter, 0f, 1f, 0f, (Math.PI / 2).toFloat())
        System.arraycopy(quarter, 0, donor.scene.nodes[1].rotation, 0, 4)
        donor.scene.updateWorldTransforms()

        assertTrue(MotionSwap.apply(target, donor))

        // Spine follows the donor, Head has no donor bone and keeps its rest rotation (identity).
        assertClose(0.7071068f, target.scene.nodes[1].rotation[1])
        assertClose(0f, target.scene.nodes[2].rotation[1])
        assertClose(1f, target.scene.nodes[2].rotation[3])
    }

    @Test
    fun rootTranslationDeltaIsScaledByHeight() {
        val target = model("target", listOf("Bip001 Spine"), height = 3f)
        val donor = model("donor", listOf("Bip001 Spine"), height = 1.5f)

        // the donor's root *bone* (the first Bip001 node) moves 1 unit up from rest
        donor.scene.nodes[1].translation[1] = 1f
        donor.scene.updateWorldTransforms()

        assertTrue(MotionSwap.apply(target, donor))

        // height ratio = 3 / 1.5 = 2 → the target root bone should move 2 units
        assertClose(2f, target.scene.nodes[1].translation[1])
    }

    @Test
    fun swappingTwiceIsStable() {
        val target = model("target", listOf("Bip001 Spine"))
        val donor = model("donor", listOf("Bip001 Spine"))
        val quarter = FloatArray(4)
        Quat.fromAxisAngle(quarter, 0f, 1f, 0f, (Math.PI / 2).toFloat())
        System.arraycopy(quarter, 0, donor.scene.nodes[1].rotation, 0, 4)
        donor.scene.updateWorldTransforms()

        MotionSwap.apply(target, donor)
        val first = target.scene.nodes[1].rotation.copyOf()
        MotionSwap.apply(target, donor)

        for (i in 0 until 4) assertClose(first[i], target.scene.nodes[1].rotation[i])
    }
}
