package org.bukkit.map;

import org.bukkit.map.MapFont.CharacterSprite;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class MinecraftFontTest {

    @Test
    public void testBacktickHasItsOwnGlyph() {
        CharacterSprite backtick = MinecraftFont.Font.getChar('`');
        assertNotNull(backtick, "backtick should have a glyph");
        assertEquals(2, MinecraftFont.Font.getWidth("`"));
    }

    @Test
    public void testApostropheKeepsItsOwnGlyph() {
        CharacterSprite apostrophe = MinecraftFont.Font.getChar('\'');
        assertNotNull(apostrophe, "apostrophe should have a glyph");
        // the apostrophe is drawn in the top right of its cell, the backtick in the top left
        assertTrue(apostrophe.get(0, 1));
        assertFalse(apostrophe.get(0, 0));
    }
}
