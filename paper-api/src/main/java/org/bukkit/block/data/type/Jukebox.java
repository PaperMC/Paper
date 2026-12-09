package org.bukkit.block.data.type;

import org.bukkit.block.data.BlockData;

/**
 * 'has_record' is a quick flag to check whether this jukebox has a record
 * inside it.
 */
public interface Jukebox extends BlockData {

    /**
     * Gets the value of the 'has_record' property.
     *
     * @return the 'has_record' value
     */
    boolean hasRecord();

    /**
     * Sets the value of the 'has_record' property.
     *
     * @param hasRecord the new 'has_record' value
     */
    void setHasRecord(boolean hasRecord);

    /**
     * Gets the value of the 'playlist_mode' property.
     *
     * @return the 'playlist_mode' value
     */
    boolean isPlaylistMode();

    /**
     * Sets the value of the 'playlist_mode' property.
     *
     * @param playlistMode the new 'playlist_mode' value
     */
    void setPlaylistMode(boolean playlistMode);
}
