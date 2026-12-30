package dev.verityagent.client;

import dev.verityagent.VerityEntity;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;

public class VerityRenderer extends EntityRenderer<VerityEntity> {
    public VerityRenderer(EntityRendererFactory.Context context) {
        super(context);
        shadowRadius = 0.25f;
    }

    @Override
    public void render(VerityEntity entity, float yaw, float tickDelta, MatrixStack matrices,
                       VertexConsumerProvider consumers, int light) {
        matrices.push();
        matrices.translate(0, 0.25, 0);
        VerityMesh.render(matrices, consumers, light, OverlayTexture.DEFAULT_UV, 0.5f, entity.getYaw());
        matrices.pop();
        super.render(entity, yaw, tickDelta, matrices, consumers, light);
    }

    @Override
    public Identifier getTexture(VerityEntity entity) {
        return VerityMesh.TEXTURE;
    }
}
