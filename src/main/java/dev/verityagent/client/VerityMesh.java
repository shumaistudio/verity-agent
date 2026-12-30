package dev.verityagent.client;

import dev.verityagent.VerityMod;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;
import org.joml.Vector3f;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Draws the supplied OBJ model directly. */
public final class VerityMesh {
    public static final Identifier TEXTURE = VerityMod.id("textures/verity.png");
    private static final Identifier MODEL = VerityMod.id("models/verity.obj");
    private static final float MODEL_RADIUS = 0.0722f;

    private record Vertex(float x, float y, float z, float u, float v, float nx, float ny, float nz) {}
    private static final Identifier BOX_MODEL = VerityMod.id("models/box.obj");
    public static final Identifier BOX_TEXTURE = VerityMod.id("textures/box.png");
    private static final Map<Identifier, List<Vertex>> CACHE = new HashMap<>();

    private static List<Vertex> load(Identifier model, boolean smooth) {
        List<float[]> positions = new ArrayList<>();
        List<float[]> uvs = new ArrayList<>();
        List<Vertex> out = new ArrayList<>();
        try (BufferedReader reader = MinecraftClient.getInstance().getResourceManager()
                .getResourceOrThrow(model).getReader()) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] p = line.trim().split("\\s+");
                if (p[0].equals("v")) {
                    positions.add(new float[]{Float.parseFloat(p[1]), Float.parseFloat(p[2]), Float.parseFloat(p[3])});
                } else if (p[0].equals("vt")) {
                    uvs.add(new float[]{Float.parseFloat(p[1]), 1 - Float.parseFloat(p[2])});
                } else if (p[0].equals("f")) {
                    // Triangles repeat their last corner to become quads
                    float[] a = positions.get(Integer.parseInt(p[1].split("/")[0]) - 1);
                    float[] b = positions.get(Integer.parseInt(p[2].split("/")[0]) - 1);
                    float[] d = positions.get(Integer.parseInt(p[3].split("/")[0]) - 1);
                    Vector3f face = new Vector3f(b[0] - a[0], b[1] - a[1], b[2] - a[2])
                            .cross(d[0] - a[0], d[1] - a[1], d[2] - a[2]).normalize();
                    for (int i = 0; i < 4; i++) {
                        String[] c = p[1 + Math.min(i, p.length - 2)].split("/");
                        float[] pos = positions.get(Integer.parseInt(c[0]) - 1);
                        float[] uv = uvs.get(Integer.parseInt(c[1]) - 1);
                        Vector3f n = smooth ? new Vector3f(pos[0], pos[1], pos[2]).normalize() : face;
                        out.add(new Vertex(pos[0], pos[1], pos[2], uv[0], uv[1], n.x, n.y, n.z));
                    }
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read " + model, e);
        }
        return out;
    }

    /** @param size diameter in blocks; yaw 0 faces +Z */
    public static void render(MatrixStack matrices, VertexConsumerProvider consumers, int light, int overlay,
                              float size, float yaw) {
        matrices.push();
        // The face of the model points to +X
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-yaw - 90));
        float scale = size / (2 * MODEL_RADIUS);
        matrices.scale(scale, scale, scale);
        emit(matrices, consumers, CACHE.computeIfAbsent(MODEL, m -> load(m, true)), TEXTURE, light, overlay);
        matrices.pop();
    }

    /** The box model is already in block units, with its bottom at y = 0. */
    public static void renderBox(MatrixStack matrices, VertexConsumerProvider consumers, int light, float yaw) {
        matrices.push();
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-yaw));
        matrices.scale(0.8f, 0.8f, 0.8f);
        emit(matrices, consumers, CACHE.computeIfAbsent(BOX_MODEL, m -> load(m, false)), BOX_TEXTURE,
                light, OverlayTexture.DEFAULT_UV);
        matrices.pop();
    }

    private static void emit(MatrixStack matrices, VertexConsumerProvider consumers, List<Vertex> quads,
                             Identifier texture, int light, int overlay) {
        MatrixStack.Entry entry = matrices.peek();
        VertexConsumer buffer = consumers.getBuffer(RenderLayer.getEntityCutoutNoCull(texture));
        for (Vertex v : quads) {
            buffer.vertex(entry, v.x, v.y, v.z)
                    .color(0xFFFFFFFF)
                    .texture(v.u, v.v)
                    .overlay(overlay)
                    .light(light)
                    .normal(entry, v.nx, v.ny, v.nz);
        }
    }
}
