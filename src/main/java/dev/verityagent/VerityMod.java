package dev.verityagent;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.command.CommandManager;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;

public class VerityMod implements ModInitializer {
    public static final String ID = "verity_agent";
    public static EntityType<VerityEntity> ENTITY;
    public static Item ITEM;
    public static EntityType<BoxEntity> BOX;

    public static Identifier id(String path) {
        return Identifier.of(ID, path);
    }

    private static void toEntity(ItemEntity item) {
        if (item.isRemoved() || item.getItemAge() >= 5999 || !item.getStack().isOf(ITEM)) return;
        World world = item.getWorld();
        VerityEntity verity = new VerityEntity(ENTITY, world);
        PlayerEntity player = world.getClosestPlayer(item, 16);
        float yaw = player == null ? 0 : (float) Math.toDegrees(
                Math.atan2(item.getX() - player.getX(), player.getZ() - item.getZ()));
        verity.refreshPositionAndAngles(item.getX(), item.getY(), item.getZ(), yaw, 0);
        verity.setVelocity(item.getVelocity());
        if (world.spawnEntity(verity)) item.discard();
    }

    @Override
    public void onInitialize() {
        VerityConfig.load();
        ENTITY = Registry.register(Registries.ENTITY_TYPE, id("verity"),
                EntityType.Builder.<VerityEntity>create(VerityEntity::new, SpawnGroup.MISC)
                        .dimensions(0.5f, 0.5f)
                        .maxTrackingRange(10)
                        .build("verity"));
        BOX = Registry.register(Registries.ENTITY_TYPE, id("box"),
                EntityType.Builder.<BoxEntity>create(BoxEntity::new, SpawnGroup.MISC)
                        .dimensions(0.8f, 0.6f)
                        .maxTrackingRange(10)
                        .build("box"));
        BoxSpawner.register();
        ITEM = Registry.register(Registries.ITEM, id("verity"),
                new VerityItem(new Item.Settings().maxCount(1).fireproof()));
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.TOOLS).register(entries -> entries.add(ITEM));

        ServerMessageEvents.CHAT_MESSAGE.register((message, sender, params) ->
                VerityBrain.onChat(sender, message.getSignedContent()));

        // A dropped Verity turns back into the entity. This waits until the end of the tick,
        // because /give spawns a short-lived fake item that must not be converted.
        List<ItemEntity> dropped = new ArrayList<>();
        ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if (entity instanceof ItemEntity item && item.getStack().isOf(ITEM)) dropped.add(item);
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (dropped.isEmpty()) return;
            List<ItemEntity> items = new ArrayList<>(dropped);
            dropped.clear();
            items.forEach(VerityMod::toEntity);
        });

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                dispatcher.register(CommandManager.literal("verity")
                        .then(CommandManager.literal("reload")
                                .requires(source -> source.hasPermissionLevel(2))
                                .executes(ctx -> {
                                    VerityConfig.load();
                                    ctx.getSource().sendFeedback(() -> Text.translatable("message.verity_agent.reloaded"), false);
                                    return 1;
                                }))
                        .then(CommandManager.literal("reset").executes(ctx -> {
                            VerityBrain.reset(ctx.getSource().getPlayerOrThrow().getUuid());
                            ctx.getSource().sendFeedback(() -> Text.translatable("message.verity_agent.reset"), false);
                            return 1;
                        }))));
    }
}
