package com.goldskinmc.enchantingtablestyles.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PaintTest {
    @Test
    void packsColourAndFinish() {
        int face = Paint.of(0xFF8000, Paint.Finish.PAINT);
        assertTrue(Paint.present(face));
        assertEquals(0xFF8000, Paint.rgb(face));
        assertEquals(Paint.Finish.PAINT, Paint.finish(face));
        assertEquals(Paint.Finish.STAIN, Paint.finish(Paint.of(0, Paint.Finish.STAIN)));
        assertTrue(Paint.present(Paint.of(0, Paint.Finish.STAIN)), "black is still paint");
        int light = Paint.of(0x123456, Paint.Finish.LIGHT);
        assertEquals(Paint.Finish.LIGHT, Paint.finish(light));
        assertEquals(0x123456, Paint.rgb(light));
        // Paint saved before the light stain (bit 25 alone) still reads as paint
        assertEquals(Paint.Finish.PAINT, Paint.finish((1 << 24) | (1 << 25) | 0xFF0000));
        assertFalse(Paint.present(Paint.NONE));
    }

    @Test
    void multipliesAbgr() {
        // White vertex (ABGR 0xFFFFFFFF) times red gives red: R in the low byte
        assertEquals(0xFF0000FF, Paint.multiplyAbgr(0xFFFFFFFF, 0xFF0000));
        assertEquals(0x80000000, Paint.multiplyAbgr(0x80FFFFFF, 0x000000));
        assertEquals(0xFF7F7F7F, Paint.multiplyAbgr(0xFFFFFFFF, 0x7F7F7F));
    }

    @Test
    void bareFaces() {
        assertTrue(Paint.bare(null));
        assertTrue(Paint.bare(new int[6]));
        int[] faces = new int[6];
        faces[3] = Paint.of(0x123456, Paint.Finish.STAIN);
        assertFalse(Paint.bare(faces));
    }

    @Test
    void areas() {
        int cloth = Paint.areaKey("cloth");
        int corners = Paint.areaKey("corners");
        int[] p = Paint.withArea(null, cloth, Paint.of(0x3070D0, Paint.Finish.LIGHT));
        assertEquals(8, p.length);
        assertFalse(Paint.bare(p), "an area alone is paint");
        assertTrue(Paint.anyArea(p));
        p = Paint.withArea(p, corners, Paint.material("gold"));
        assertEquals("gold", Paint.materialName(Paint.area(p, corners)));
        assertEquals(Paint.Finish.MATERIAL, Paint.finish(Paint.area(p, corners)));
        p = Paint.withArea(p, cloth, Paint.of(0xFF0000, Paint.Finish.STAIN));
        assertEquals(0xFF0000, Paint.rgb(Paint.area(p, cloth)));
        assertEquals(10, p.length, "replaced, not added");
        int[] faces = new int[6];
        faces[2] = Paint.of(0x00FF00, Paint.Finish.STAIN);
        p = Paint.withFaces(p, faces);
        assertEquals(10, p.length, "faces replaced, areas kept");
        p = Paint.withArea(Paint.withArea(p, cloth, Paint.NONE), corners, Paint.NONE);
        assertEquals(6, p.length);
        assertTrue(Paint.bare(Paint.withFaces(p, new int[6])));
    }

    @Test
    void parsesHex() {
        assertEquals(0xAB12EF, Paint.parseHex("#ab12ef"));
        assertEquals(0x00FF00, Paint.parseHex("00FF00"));
    }

    @Test
    void masonryAndTrimMaterialsKeepTheirNames() {
        for (String m : Paint.MASONRY) {
            int paint = Paint.material(m);
            assertTrue(Paint.isMasonry(paint));
            assertEquals(m, Paint.materialName(paint));
            assertFalse(Paint.isDye(paint));
        }
        for (String m : Paint.MATERIALS) {
            int paint = Paint.material(m);
            assertFalse(Paint.isMasonry(paint));
            assertEquals(m, Paint.materialName(paint));
        }
        assertEquals("quartz", Paint.materialName(Paint.material("quartz")));
        assertEquals("crying_obsidian", Paint.materialName(Paint.material("crying_obsidian")));
        assertEquals(java.util.List.of("obsidian", "crying_obsidian", "blackstone", "deepslate"), Paint.MASONRY);
    }
}
