package dev.verityagent.client;

import dev.verityagent.VerityEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;

public class BoxRenderer<T extends VerityEntity> extends EntityRenderer<T> {
    public BoxRenderer(EntityRendererFactory.Context context) {
        super(context);
        shadowRadius = 0.4f;
    }

    @Override
    public void render(T entity, float yaw, float tickDelta, MatrixStack matrices,
                       VertexConsumerProvider consumers, int light) {
        VerityMesh.renderBox(matrices, consumers, light, entity.getYaw());
        super.render(entity, yaw, tickDelta, matrices, consumers, light);
    }

    @Override
    public Identifier getTexture(T entity) {
        return VerityMesh.BOX_TEXTURE;
    }
}
