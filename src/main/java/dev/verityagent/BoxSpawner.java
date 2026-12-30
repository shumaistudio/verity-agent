package dev.verityagent;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.datafixer.DataFixTypes;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.PersistentState;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Puts a single box next to the first player of a world. */
public final class BoxSpawner {
    /** One box per world, shared by everyone. */
    private static final class BoxState extends PersistentState {
        boolean spawned;
        boolean opened;

        static BoxState read(NbtCompound nbt, RegistryWrapper.WrapperLookup lookup) {
            BoxState state = new BoxState();
            state.spawned = nbt.getBoolean("spawned");
            state.opened = nbt.getBoolean("opened");
            return state;
        }

        @Override
        public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup lookup) {
            nbt.putBoolean("spawned", spawned);
            nbt.putBoolean("opened", opened);
            return nbt;
        }
    }

    private static final PersistentState.Type<BoxState> TYPE =
            new PersistentState.Type<>(BoxState::new, BoxState::read, DataFixTypes.LEVEL);
    private static final Map<UUID, Integer> WAITING = new HashMap<>();

    public static void register() {
        // Wait a moment after joining so the surroundings are loaded
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
                WAITING.put(handler.getPlayer().getUuid(), 40));
        ServerTickEvents.END_SERVER_TICK.register(BoxSpawner::tick);
    }

    private static BoxState state(MinecraftServer server) {
        return server.getOverworld().getPersistentStateManager().getOrCreate(TYPE, "verity_agent_box");
    }

    public static boolean isOpened(MinecraftServer server) {
        return state(server).opened;
    }

    public static void markOpened(MinecraftServer server) {
        BoxState state = state(server);
        state.spawned = true;
        state.opened = true;
        state.markDirty();
    }

    private static void tick(MinecraftServer server) {
        if (WAITING.isEmpty()) return;
        WAITING.entrySet().removeIf(entry -> {
            ServerPlayerEntity player = server.getPlayerManager().getPlayer(entry.getKey());
            if (player == null) return true;
            if (entry.getValue() > 0 || !player.isAlive() || player.isSpectator()) {
                entry.setValue(entry.getValue() - 1);
                return false;
            }
            BoxState state = state(server);
            if (!state.spawned && place(player)) {
                state.spawned = true;
                state.markDirty();
            }
            return true;
        });
    }

    private static boolean place(ServerPlayerEntity player) {
        ServerWorld world = player.getServerWorld();
        BoxEntity box = new BoxEntity(VerityMod.BOX, world);
        Direction facing = player.getHorizontalFacing();
        Direction[] sides = {facing, facing.rotateYClockwise(), facing.rotateYCounterclockwise(), facing.getOpposite()};
        for (Direction side : sides) {
            for (int dy : new int[]{0, 1, -1, 2, -2, -3}) {
                BlockPos pos = player.getBlockPos().offset(side, 2).up(dy);
                box.refreshPositionAndAngles(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5,
                        side.getOpposite().asRotation(), 0);
                if (world.getFluidState(pos).isEmpty() && world.isSpaceEmpty(box)
                        && !world.isSpaceEmpty(box.getBoundingBox().offset(0, -0.1, 0))) {
                    return world.spawnEntity(box);
                }
            }
        }
        // No good spot (in the air, in water...): put it where the player is
        box.refreshPositionAndAngles(player.getX(), player.getY(), player.getZ(), player.getYaw() + 180, 0);
        return world.spawnEntity(box);
    }
}
