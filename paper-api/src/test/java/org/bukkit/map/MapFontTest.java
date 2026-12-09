package org.bukkit.map;

import org.bukkit.ChatColor;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class MapFontTest {

    private static MapFont font() {
        final MapFont font = new MapFont();
        font.setChar('a', new MapFont.CharacterSprite(5, 8, new boolean[5 * 8]));
        font.setChar('b', new MapFont.CharacterSprite(3, 8, new boolean[3 * 8]));
        font.setChar('0', new MapFont.CharacterSprite(4, 8, new boolean[4 * 8]));
        font.setChar(';', new MapFont.CharacterSprite(2, 8, new boolean[2 * 8]));
        return font;
    }

    @Test
    public void colorCodesDoNotAddWidth() {
        final MapFont font = font();
        assertEquals(9, font.getWidth("ab")); // 5 + 1 (spacing) + 3
        assertEquals(9, font.getWidth(ChatColor.COLOR_CHAR + "0;ab"));
    }

    @Test
    public void newlineReturnsWidestLine() {
        final MapFont font = font();
        assertEquals(5, font.getWidth("a\nb"));
        assertEquals(9, font.getWidth("ab\na"));
    }
}
