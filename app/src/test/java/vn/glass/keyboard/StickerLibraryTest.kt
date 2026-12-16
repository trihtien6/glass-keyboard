package vn.glass.keyboard

import android.graphics.Bitmap
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.FileOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class StickerLibraryTest {
    private val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()

    @Before fun clean() = StickerStore.deleteAllMine(ctx)

    private fun type(item: StickerStore.Item) = (item as StickerStore.Item.Builtin).let { Stickers.ALL[it.index].type }

    private fun png(name: String): File {
        val f = File(StickerStore.userDir(ctx), name)
        FileOutputStream(f).use { Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.PNG, 100, it) }
        return f
    }

    @Test fun everyBuiltinHasTags() {
        for (s in Stickers.ALL) assertTrue("thiếu từ khoá: ${s.type}", StickerLibrary.BUILTIN_TAGS[s.type].orEmpty().isNotEmpty())
    }

    @Test fun searchByTypedWords() {
        // cụm "cảm ơn" → sticker cảm ơn đứng đầu, gõ có dấu hay không dấu đều được
        assertTrue(type(StickerLibrary.search(ctx, "cảm", "ơn")[0]).endsWith("thanks"))
        assertTrue(type(StickerLibrary.search(ctx, "cam", "on")[0]).endsWith("thanks"))
        assertTrue(StickerLibrary.search(ctx, "", "đói").map(::type).contains("bao_hungry"))
        assertTrue(StickerLibrary.search(ctx, "", "hả").map(::type).contains("muop_what"))
        // 1 chữ cái hoặc từ không liên quan → không gợi ý
        assertEquals(0, StickerLibrary.search(ctx, "", "a").size)
        assertEquals(0, StickerLibrary.search(ctx, "", "xyzq").size)
        assertTrue(StickerLibrary.search(ctx, "", "yêu", 3).size <= 3)
    }

    @Test fun tagsFromFileName() {
        val t = StickerLibrary.tagsFromName("z_1734000000000_0004_meo_cry_01.png")
        assertTrue(t.containsAll(listOf("meo", "cry", "khóc")))
        assertTrue("01" !in t && "z" !in t)
        assertTrue(StickerLibrary.tagsFromName("happyFace.gif").containsAll(listOf("happy", "face", "vui")))
    }

    @Test fun parseTagJsonShapes() {
        val a = StickerLibrary.parseTagJson("""[{"file":"img/A.png","tags":["vui","cười"]},{"filename":"b.gif","keywords":"buồn, khóc"}]""")
        assertEquals(listOf("vui", "cười"), a["a.png"])
        assertEquals(listOf("buồn", "khóc"), a["b.gif"])
        val b = StickerLibrary.parseTagJson("""{"name":"bộ","stickers":[{"image":"c.webp","emoji":"😀","title":"cười to"}]}""")
        assertEquals(listOf("😀", "cười to"), b["c.webp"])
        val c = StickerLibrary.parseTagJson("""{"d.png":["chào"],"e.jpg":"ngủ"}""")
        assertEquals(listOf("chào"), c["d.png"]); assertEquals(listOf("ngủ"), c["e.jpg"])
        assertEquals(0, StickerLibrary.parseTagJson("không phải json").size)
    }

    @Test fun packsRecentAndMineSearch() {
        val f1 = png("z_1_0000_cat_sleep.png"); val f2 = png("z_1_0001_cat_eat.png"); val f3 = png("s_5.png")
        StickerLibrary.register(ctx, listOf(f1, f2), "Mèo nhà", mapOf(f1.name to listOf("ngủ ngon")))
        StickerLibrary.register(ctx, listOf(f3), StickerLibrary.MINE)
        var names = StickerLibrary.packs(ctx).map { it.name }
        assertTrue(names.containsAll(listOf("Mèo nhà", StickerLibrary.MINE, "Bao", "Mướp", "Mặt tròn")))
        assertTrue(StickerLibrary.RECENT !in names)

        // từ khoá trong JSON và từ đoán theo tên file đều tìm ra; sticker của tôi đứng trước
        val hits = StickerLibrary.search(ctx, "ngủ", "ngon")
        assertEquals(f1, (hits[0] as StickerStore.Item.Mine).file)
        assertTrue(StickerLibrary.search(ctx, "", "ăn").any { it is StickerStore.Item.Mine && it.file == f2 })

        StickerLibrary.recordUse(ctx, StickerStore.Item.Builtin(9))
        StickerLibrary.recordUse(ctx, StickerStore.Item.Mine(f2))
        val packs = StickerLibrary.packs(ctx)
        assertEquals(StickerLibrary.RECENT, packs[0].name)
        assertEquals(StickerStore.Item.Mine(f2), packs[0].items[0])

        StickerLibrary.renamePack(ctx, "Mèo nhà", "Mèo")
        assertEquals("Mèo", StickerLibrary.packOf(ctx, f1))
        assertEquals(2, StickerLibrary.deletePack(ctx, "Mèo"))
        names = StickerLibrary.packs(ctx).map { it.name }
        assertTrue("Mèo" !in names)
        // sticker đã xoá cũng biến khỏi Gần đây
        assertEquals(listOf<StickerStore.Item>(StickerStore.Item.Builtin(9)), StickerLibrary.recent(ctx))
    }
}
