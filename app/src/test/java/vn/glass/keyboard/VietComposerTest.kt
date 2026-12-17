package vn.glass.keyboard

import org.junit.Assert.assertEquals
import org.junit.Test
import vn.glass.keyboard.VietComposer.Method.TELEX
import vn.glass.keyboard.VietComposer.Method.VNI

class VietComposerTest {

    private fun telex(raw: String, want: String) = assertEquals(raw, want, VietComposer.compose(raw, TELEX))
    private fun vni(raw: String, want: String) = assertEquals(raw, want, VietComposer.compose(raw, VNI))

    /** Phím xoá bỏ dấu thanh trước: "cử" → "cư" → "c". */
    @Test fun removeToneForBackspace() {
        assertEquals('ư', VietComposer.removeTone('ử'))
        assertEquals('a', VietComposer.removeTone('á'))
        assertEquals('Ê', VietComposer.removeTone('Ệ'))
        assertEquals('y', VietComposer.removeTone('ỹ'))
        assertEquals(null, VietComposer.removeTone('ư'))   // không còn dấu thanh → xoá cả chữ
        assertEquals(null, VietComposer.removeTone('c'))
        assertEquals(null, VietComposer.removeTone('đ'))
    }

    @Test fun telexRequiredWords() {
        telex("chaof", "chào"); telex("tooi", "tôi"); telex("ddi", "đi"); telex("hocj", "học")
        telex("vieetj", "việt"); telex("nguwowif", "người"); telex("dduwowcj", "được")
        telex("khoong", "không"); telex("hoaf", "hoà"); telex("thuyr", "thuỷ"); telex("quas", "quá")
        telex("gias", "giá"); telex("nuwowcs", "nước"); telex("tieengs", "tiếng"); telex("own", "ơn")
        telex("tuyeetj", "tuyệt"); telex("vowis", "với"); telex("dduwowngf", "đường")
        telex("phims", "phím"); telex("luoon", "luôn")
    }

    @Test fun telexModifiers() {
        telex("aa", "â"); telex("aw", "ă"); telex("ee", "ê"); telex("oo", "ô"); telex("ow", "ơ")
        telex("uw", "ư"); telex("w", "ư"); telex("uow", "ươ"); telex("dd", "đ")
    }

    @Test fun telexCancelAndRemove() {
        telex("chaoff", "chaof")   // gõ lặp phím dấu để huỷ
        telex("aaa", "aa")         // gõ lặp phím mũ để huỷ
        telex("hoafz", "hoa")      // z xoá dấu
        telex("hoaz", "hoaz")      // z không có dấu thì là chữ z
        telex("ddd", "đd")
    }

    @Test fun telexTonesAndCase() {
        telex("as", "á"); telex("af", "à"); telex("ar", "ả"); telex("ax", "ã"); telex("aj", "ạ")
        telex("Vieetj", "Việt"); telex("DDUWOWNGF", "ĐƯỜNG"); telex("giowf", "giờ"); telex("quyeets", "quyết")
        telex("muwa", "mưa"); telex("gif", "gì")
    }

    @Test fun vniWords() {
        vni("chao2", "chào"); vni("to6i", "tôi"); vni("d9i", "đi"); vni("hoc5", "học")
        vni("vie6t5", "việt"); vni("nguoi72", "người"); vni("d9uoc75", "được"); vni("hoa2", "hoà")
        vni("thuy3", "thuỷ"); vni("qua1", "quá"); vni("a8", "ă"); vni("hoa20", "hoa")
    }

    @Test fun strip() {
        assertEquals("duong", VietComposer.strip("đường"))
        assertEquals("Viet", VietComposer.strip("Việt"))
    }
}
