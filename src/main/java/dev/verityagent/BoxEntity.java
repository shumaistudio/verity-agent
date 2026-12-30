package dev.verityagent;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

/** The cardboard box Verity arrives in. Right-click to let it out. */
public class BoxEntity extends VerityEntity {
    public BoxEntity(EntityType<? extends BoxEntity> type, World world) {
        super(type, world);
    }

    @Override
    public ActionResult interact(PlayerEntity player, Hand hand) {
        if (isRemoved()) return ActionResult.PASS;
        if (getWorld() instanceof ServerWorld world && player instanceof ServerPlayerEntity serverPlayer) {
            VerityEntity verity = new VerityEntity(VerityMod.ENTITY, world);
            float yaw = (float) Math.toDegrees(Math.atan2(getX() - player.getX(), player.getZ() - getZ()));
            verity.refreshPositionAndAngles(getX(), getY(), getZ(), yaw, 0);
            if (!world.spawnEntity(verity)) return ActionResult.FAIL;
            world.spawnParticles(ParticleTypes.POOF, getX(), getY() + 0.4, getZ(), 20, 0.3, 0.3, 0.3, 0.02);
            playSound(SoundEvents.ENTITY_ITEM_PICKUP, 1.0f, 0.6f);
            discard();
            BoxSpawner.markOpened(world.getServer());
            VerityBrain.greet(serverPlayer);
        }
        return ActionResult.success(getWorld().isClient);
    }
}
