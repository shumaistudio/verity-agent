package dev.verityagent;

import net.minecraft.block.piston.PistonBehavior;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.MovementType;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** Cannot walk (no AI at all) and cannot be harmed. */
public class VerityEntity extends Entity {
    public VerityEntity(EntityType<? extends VerityEntity> type, World world) {
        super(type, world);
    }

    @Override protected void initDataTracker(DataTracker.Builder builder) {}
    @Override protected void readCustomDataFromNbt(NbtCompound nbt) {}
    @Override protected void writeCustomDataToNbt(NbtCompound nbt) {}

    @Override
    public void tick() {
        super.tick();
        applyGravity();
        move(MovementType.SELF, getVelocity());
        Vec3d v = getVelocity();
        // Slides to a stop after being thrown; it never moves by itself
        double friction = isOnGround() ? 0.5 : 0.98;
        setVelocity(v.x * friction, isOnGround() ? 0 : v.y * 0.98, v.z * friction);
    }

    @Override protected double getGravity() { return 0.04; }
    @Override public boolean damage(DamageSource source, float amount) { return false; }
    @Override public boolean isInvulnerableTo(DamageSource source) { return true; }
    @Override public boolean isFireImmune() { return true; }
    @Override public void kill() {}
    @Override public boolean canHit() { return !isRemoved(); }
    @Override public PistonBehavior getPistonBehavior() { return PistonBehavior.IGNORE; }

    @Override
    protected void tickInVoid() {
        setPosition(getX(), getWorld().getBottomY() + 1, getZ());
        setVelocity(Vec3d.ZERO);
        setNoGravity(true);
    }

    @Override
    public ActionResult interact(PlayerEntity player, Hand hand) {
        if (isRemoved()) return ActionResult.PASS;
        if (!getWorld().isClient) {
            ItemStack stack = new ItemStack(VerityMod.ITEM);
            // If the inventory is full, Verity simply stays where it is
            if (player.getInventory().getEmptySlot() < 0 || !player.getInventory().insertStack(stack)) {
                return ActionResult.FAIL;
            }
            playSound(SoundEvents.ENTITY_ITEM_PICKUP, 1.0f, 1.2f);
            discard();
        }
        return ActionResult.success(getWorld().isClient);
    }
}
