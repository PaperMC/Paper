package org.bukkit.craftbukkit.map;

import java.util.Map;
import io.papermc.paper.adventure.PaperAdventure;
import net.minecraft.core.Holder;
import net.minecraft.world.level.saveddata.maps.MapDecoration;
import net.minecraft.world.level.saveddata.maps.MapDecorationType;
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.map.MapCanvas;
import org.bukkit.map.MapCursor;
import org.bukkit.map.MapCursorCollection;
import org.bukkit.map.MapRenderer;
import org.bukkit.map.MapView;

public class CraftMapRenderer extends MapRenderer {

    private final MapItemSavedData worldMap;

    public CraftMapRenderer(MapItemSavedData worldMap) {
        super(false);
        this.worldMap = worldMap;
    }

    @Override
    public void render(MapView map, MapCanvas canvas, Player player) {
        // Map
        for (int y = 0; y < 128; ++y) {
            for (int x = 0; x < 128; ++x) {
                canvas.setPixel(x, y, this.worldMap.colors[y * 128 + x]);
            }
        }

        // Cursors
        MapCursorCollection cursors = canvas.getCursors();
        while (cursors.size() > 0) {
            cursors.removeCursor(cursors.getCursor(0));
        }

        for (Map.Entry<String, MapDecoration> entry : this.worldMap.decorations.entrySet()) {
            String key = entry.getKey();
            MapDecoration decoration = entry.getValue();
            if (isPlayerMarker(decoration.type())) {
                if (io.papermc.paper.FeatureHooks.isMapMarkerHiddenFrom(this.worldMap, key, player.getName())) continue;
                // If this cursor is for a player check visibility with vanish system
                Player other = Bukkit.getPlayerExact(key);
                if (other != null && !player.canSee(other)) {
                    continue;
                }
            }

            cursors.addCursor(new MapCursor(
                decoration.x(),
                decoration.y(),
                (byte) (decoration.rot() & 15),
                CraftMapCursor.CraftType.minecraftHolderToBukkit(decoration.type()),
                true,
                decoration.name().isEmpty() ? null : PaperAdventure.asAdventure(decoration.name().get())
            ));
        }
    }

    public static boolean isPlayerMarker(Holder<MapDecorationType> type) {
        return type.is(MapDecorationTypes.PLAYER) || type.is(MapDecorationTypes.PLAYER_OFF_MAP) || type.is(MapDecorationTypes.PLAYER_OFF_LIMITS);
    }
}
