package za.co.neroland.nerocoasters.block;

import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
//? if >=1.21.6 {
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
//?} else {
/*import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
*///?}

import za.co.neroland.nerocoasters.music.Song;
import za.co.neroland.nerocoasters.network.CoasterNetwork;
import za.co.neroland.nerocoasters.network.RidePayloads;
import za.co.neroland.nerocoasters.registry.ModBlockEntities;

/** Holds the song a Ride Speaker was given from a disk: its notes and nothing else. */
public class RideSpeakerBlockEntity extends BlockEntity {

    /** How far a speaker is heard, in blocks, and a little more. */
    private static final double HEARD = 40;
    /** Ticks until the same player is sent the same song again: they may have been somewhere else meanwhile. */
    private static final int AGAIN = 200;

    private Song song = Song.NONE;
    /** When who was sent it; memory only. */
    private final Map<ServerPlayer, Long> told = new WeakHashMap<>();

    public RideSpeakerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.RIDE_SPEAKER.get(), pos, state);
    }

    public Song song() {
        return song;
    }

    public void setSong(Song next) {
        song = next;
        told.clear();
        setChanged();
    }

    /** Sends the song to whoever is near enough to hear it, before the state says that it plays. */
    void tell(ServerLevel server) {
        if (song.size() == 0) {
            return;
        }
        long now = server.getGameTime();
        for (ServerPlayer player : server.players()) {
            Long before = told.get(player);
            if (worldPosition.closerToCenterThan(player.position(), HEARD) && (before == null || now - before >= AGAIN)
                    && CoasterNetwork.send(player, new RidePayloads.SpeakerSong(worldPosition, song))) {
                told.put(player, now);
            }
        }
    }

    //? if >=1.21.6 {
    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        song = input.read("song", Song.CODEC).orElse(Song.NONE);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (song.size() > 0) {
            output.store("song", Song.CODEC, song);
        }
    }
    //?} else {
    /*@Override
    protected void loadAdditional(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        song = !tag.contains("song") ? Song.NONE
                : Song.CODEC.parse(NbtOps.INSTANCE, tag.get("song")).result().orElse(Song.NONE);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (song.size() > 0) {
            Song.CODEC.encodeStart(NbtOps.INSTANCE, song).result().ifPresent(saved -> tag.put("song", saved));
        }
    }
    *///?}
}
