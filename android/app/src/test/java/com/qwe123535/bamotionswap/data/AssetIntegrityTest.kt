package com.qwe123535.bamotionswap.data

import com.qwe123535.bamotionswap.interaction.CafeData
import com.qwe123535.bamotionswap.interaction.VictoryData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Guards the bundled assets. These are the files that get regenerated when the model library is
 * synced, and a half-finished sync (missing icon, missing Chinese name, broken JSON) would only
 * show up as a blank tile on the device — so the checks run in CI on every build.
 *
 * Unit tests run with the module directory as the working directory, hence the relative paths.
 */
class AssetIntegrityTest {

    private val assets: File by lazy {
        val dir = System.getProperty("user.dir") ?: "."
        listOf(
            File("src/main/assets"),
            File("app/src/main/assets"),
            File(dir, "src/main/assets"),
            File(dir, "app/src/main/assets"),
        ).firstOrNull { it.isDirectory } ?: File("src/main/assets")
    }

    private fun read(name: String): String {
        val f = File(assets, name)
        assertTrue("缺少资源文件: ${f.absolutePath}", f.exists())
        return f.readText()
    }

    @Test
    fun manifestIsConsistent() {
        val manifest = Manifest.parse(read("models.json"))
        assertTrue("模型数量异常: ${manifest.models.size}", manifest.models.size >= 300)
        assertEquals("模型名重复", manifest.models.size, manifest.byName.size)
        assertTrue("模型文件名缺失", manifest.models.all { it.file.isNotEmpty() })
        assertTrue("固定 commit 缺失", manifest.commit.length >= 7)
    }

    @Test
    fun everyModelHasAnIconFile() {
        val manifest = Manifest.parse(read("models.json"))
        val missing = manifest.models.filter { entry ->
            entry.iconAsset.isEmpty() || !File(assets, entry.iconAsset).exists()
        }
        assertTrue("缺图标的模型: " + missing.take(5).map { it.name + " -> " + it.iconAsset }, missing.isEmpty())
    }

    @Test
    fun everyModelHasAChineseName() {
        val manifest = Manifest.parse(read("models.json"))
        @Suppress("UNCHECKED_CAST")
        val names = com.qwe123535.bamotionswap.gltf.Json.parse(read("name-zh.json")) as? Map<String, Any?>
            ?: error("name-zh.json is not an object")
        val missing = manifest.models.map { it.name }.filter { names[it] == null }
        assertTrue("缺中文名的模型: " + missing.take(5), missing.isEmpty())
    }

    @Test
    fun studentInfoCoversMostStudents() {
        val manifest = Manifest.parse(read("models.json"))
        val info = StudentInfo.parse(read("student-info.json"))
        val students = manifest.models.filter { !it.isNpc }
        val tagged = students.count { info.codesFor(it).isNotEmpty() }
        // 少数 NPC / 载具没有分类数据，但学生应该几乎都有
        assertTrue("分类覆盖率过低: $tagged/${students.size}", tagged > students.size * 0.9)
    }

    @Test
    fun cafeDataParsesFromTheRealAsset() {
        val cafe = CafeData.parse(read("cafe_interactions.json"))
        assertTrue("家具互动数量异常: ${cafe.interactions.size}", cafe.interactions.size >= 200)
        assertTrue("家具定义缺失", cafe.furniture.isNotEmpty())
        assertTrue("互动缺少 id 或家具", cafe.interactions.all { it.id.isNotEmpty() && it.furnitureId.isNotEmpty() })
        assertTrue("互动时长异常", cafe.interactions.all { it.duration > 0f })
    }

    @Test
    fun victoryDataParsesFromTheRealAsset() {
        val groups = VictoryData.parse(read("victory-interactions.json"))
        assertTrue("胜利动作数量异常: ${groups.size}", groups.size >= 10)
        assertTrue("胜利动作缺少槽位", groups.all { it.slots.isNotEmpty() })
    }

    @Test
    fun furnitureNamesCoverTheInteractionFurniture() {
        val cafe = CafeData.parse(read("cafe_interactions.json"))
        @Suppress("UNCHECKED_CAST")
        val names = com.qwe123535.bamotionswap.gltf.Json.parse(read("furniture-names.json")) as? Map<String, Any?>
            ?: error("furniture-names.json is not an object")
        val missing = cafe.interactions.map { it.furnitureId }.distinct().filter { names[it] == null }
        assertTrue("缺家具名的家具: " + missing.take(5), missing.isEmpty())
    }
}
