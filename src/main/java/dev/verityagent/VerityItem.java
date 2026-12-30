package dev.verityagent;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public class VerityItem extends Item {
    public VerityItem(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        World world = context.getWorld();
        if (!world.isClient) {
            BlockPos pos = context.getBlockPos().offset(context.getSide());
            VerityEntity verity = new VerityEntity(VerityMod.ENTITY, world);
            PlayerEntity player = context.getPlayer();
            float yaw = player == null ? 0 : player.getYaw() + 180;
            verity.refreshPositionAndAngles(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, yaw, 0);
            if (!world.isSpaceEmpty(verity) || !world.spawnEntity(verity)) return ActionResult.FAIL;
            world.playSound(null, pos, SoundEvents.ENTITY_ITEM_FRAME_PLACE, SoundCategory.NEUTRAL, 1.0f, 1.2f);
            // Creative mode restores the count of the used stack afterwards,
            // so replace the hand slot itself instead of decrementing
            if (player != null) {
                player.setStackInHand(context.getHand(), ItemStack.EMPTY);
            } else {
                context.getStack().decrement(1);
            }
        }
        return ActionResult.success(world.isClient);
    }
}
