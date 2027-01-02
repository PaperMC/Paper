package io.papermc.paper.antixray;

import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.world.level.chunk.LevelChunk;

public class ChunkPacketInfo<T> {

    private ClientboundLevelChunkWithLightPacket chunkPacket;
    private final LevelChunk chunk;
    private final int[] indexes;
    private byte[] buffer;

    public ChunkPacketInfo(LevelChunk chunk) {
        this.chunk = chunk;
        indexes = new int[chunk.getSectionsCount()];
    }

    public ClientboundLevelChunkWithLightPacket getChunkPacket() {
        return chunkPacket;
    }

    public void setChunkPacket(ClientboundLevelChunkWithLightPacket chunkPacket) {
        this.chunkPacket = chunkPacket;
    }

    public LevelChunk getChunk() {
        return chunk;
    }

    public byte[] getBuffer() {
        return buffer;
    }

    public void setBuffer(byte[] buffer) {
        this.buffer = buffer;
    }

    // Index of the block states paletted container of the chunk section in the buffer
    public int getIndex(int chunkSectionIndex) {
        return indexes[chunkSectionIndex];
    }

    public void setIndex(int chunkSectionIndex, int index) {
        indexes[chunkSectionIndex] = index;
    }

    public boolean isWritten(int chunkSectionIndex) {
        // The block states can never start at index 0 because they are preceded by the block counts
        return indexes[chunkSectionIndex] != 0;
    }
}
