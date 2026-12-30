package dev.verityagent.client;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.verityagent.VerityConfig;
import dev.verityagent.VerityMod;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

public class VerityConfigScreen extends Screen {
    private static final int ROW = 24;
    private static final int STEP = 28;
    private static final int FIELD = 34;
    private static final int TOP = 8;
    private static final float OUT_MS = 160;
    private static final int IMAGE_WIDTH = 1280;
    private static final int IMAGE_HEIGHT = 661;

    /** Where a widget rests, and when it starts sliding in. */
    private record Slot(ClickableWidget widget, int x, int order, boolean rightSide) {}

    private final Screen parent;
    private final VerityConfig original = VerityConfig.get().copy();
    private VerityConfig config = VerityConfig.get().copy();
    private final List<Slot> slots = new ArrayList<>();

    private VerityConfig.Provider page; // null = home
    private long opened = Util.getMeasuringTimeMs();
    private long leaving;
    private Runnable next;

    private Identifier background = image("home");
    private Identifier previous = background;
    private long fadeStart;
    private float panX;
    private float panY;
    private long lastFrame = Util.getMeasuringTimeMs();

    public VerityConfigScreen(Screen parent) {
        super(Text.translatable("screen.verity_agent.title"));
        this.parent = parent;
    }

    private static Identifier image(String name) {
        return VerityMod.id("textures/gui/" + name + ".png");
    }

    private static Text providerName(VerityConfig.Provider provider) {
        return Text.translatable("provider.verity_agent." + provider.name().toLowerCase(Locale.ROOT));
    }

    private int leftWidth() {
        return Math.max(180, (int) (width * 0.36f));
    }

    @Override
    protected void init() {
        slots.clear();
        int order = 0;
        int y = TOP;
        if (page == null) {
            for (VerityConfig.Provider provider : VerityConfig.Provider.values()) {
                row(y, providerName(provider), MenuRow.WHITE, true, order++, () -> leave(() -> show(provider)));
                y += STEP;
            }
            for (VerityConfig.Provider provider : VerityConfig.Provider.values()) {
                row(y, useText(provider), MenuRow.RED, false, order++, () -> use(provider));
                y += STEP;
            }
        } else {
            switch (page) {
                case OPENAI -> {
                    field("key", y, config.openaiKey, true, order++, s -> config.openaiKey = s);
                    field("model", y += FIELD + 4, config.openaiModel, false, order++, s -> config.openaiModel = s);
                }
                case GEMINI -> {
                    field("key", y, config.geminiKey, true, order++, s -> config.geminiKey = s);
                    field("model", y += FIELD + 4, config.geminiModel, false, order++, s -> config.geminiModel = s);
                }
                case CUSTOM -> {
                    field("url", y, config.customUrl, false, order++, s -> config.customUrl = s);
                    field("model", y += FIELD + 4, config.customModel, false, order++, s -> config.customModel = s);
                    field("key_optional", y += FIELD + 4, config.customKey, true, order++, s -> config.customKey = s);
                }
            }
            VerityConfig.Provider current = page;
            row(y + FIELD + 4, useText(current), MenuRow.RED, false, order, () -> use(current));
        }
        int rightWidth = Math.max(90, (int) (width * 0.18f));
        side(TOP, rightWidth, Text.translatable("screen.verity_agent.back"), 0, this::close);
        side(TOP + STEP, rightWidth, Text.translatable("screen.verity_agent.revert"), 1, () -> leave(() -> {
            config = original.copy();
            show(page);
        }));
        place();
    }

    private Text useText(VerityConfig.Provider provider) {
        Text text = Text.translatable("screen.verity_agent.use", providerName(provider));
        return config.provider == provider ? Text.literal("\u25CF ").append(text) : text;
    }

    /** Changes the choice in place, so the menu does not replay its animation. */
    private void use(VerityConfig.Provider provider) {
        config.provider = provider;
        clearAndInit();
    }

    private void row(int y, Text text, int color, boolean chevron, int order, Runnable action) {
        MenuRow row = new MenuRow(leftWidth(), ROW, text, color, false, chevron, action);
        row.setY(y);
        addDrawableChild(row);
        slots.add(new Slot(row, 0, order, false));
    }

    private void side(int y, int rowWidth, Text text, int order, Runnable action) {
        MenuRow row = new MenuRow(rowWidth, ROW, text, MenuRow.WHITE, true, false, action);
        row.setY(y);
        addDrawableChild(row);
        slots.add(new Slot(row, width - rowWidth, order, true));
    }

    private void field(String key, int y, String value, boolean secret, int order, Consumer<String> setter) {
        Text label = Text.translatable("screen.verity_agent." + key);
        FieldBar bar = new FieldBar(label, y, order);
        addDrawable(bar);
        TextFieldWidget field = new TextFieldWidget(textRenderer, 0, y + 19, leftWidth() - 24, 12, label);
        field.setDrawsBackground(false);
        field.setMaxLength(1024);
        if (secret) {
            field.setRenderTextProvider((text, index) ->
                    OrderedText.styledForwardsVisitedString("*".repeat(text.length()), Style.EMPTY));
        }
        field.setText(value);
        field.setChangedListener(setter);
        addDrawableChild(field);
        slots.add(new Slot(field, 10, order, false));
    }

    private class FieldBar implements net.minecraft.client.gui.Drawable {
        private final Text label;
        private final int y;
        private final int order;

        FieldBar(Text label, int y, int order) {
            this.label = label;
            this.y = y;
            this.order = order;
        }

        @Override
        public void render(DrawContext context, int mouseX, int mouseY, float delta) {
            int x = offset(order, leftWidth(), false);
            context.fill(x, y, x + leftWidth(), y + FIELD, 0xA0101014);
            context.fill(x + leftWidth() - 3, y, x + leftWidth(), y + FIELD, MenuRow.WHITE);
            context.drawTextWithShadow(textRenderer, label, x + 10, y + 6, 0xFFFF55);
            context.fill(x + 10, y + 30, x + leftWidth() - 14, y + 31, 0x60FFFFFF);
        }
    }

    /** Horizontal distance from the resting position: eases in one after another, and out all together. */
    private int offset(int order, int distance, boolean rightSide) {
        long now = Util.getMeasuringTimeMs();
        float in = MathHelper.clamp((now - opened - order * 45) / 280f, 0, 1);
        float hidden = (float) Math.pow(1 - in, 3);
        if (next != null) {
            float out = MathHelper.clamp((now - leaving) / OUT_MS, 0, 1);
            hidden = Math.max(hidden, out * out);
        }
        int shift = Math.round(hidden * (distance + 16));
        return rightSide ? shift : -shift;
    }

    private void place() {
        for (Slot slot : slots) {
            int distance = slot.rightSide() ? slot.widget().getWidth() : leftWidth();
            slot.widget().setX(slot.x() + offset(slot.order(), distance, slot.rightSide()));
        }
    }

    private void leave(Runnable then) {
        if (next != null) return;
        next = then;
        leaving = Util.getMeasuringTimeMs();
    }

    private void show(VerityConfig.Provider target) {
        page = target;
        Identifier wanted = image(target == null ? "home" : target.name().toLowerCase(Locale.ROOT));
        if (!wanted.equals(background)) {
            previous = background;
            background = wanted;
            fadeStart = Util.getMeasuringTimeMs();
        }
        opened = Util.getMeasuringTimeMs();
        clearAndInit();
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        if (next != null && Util.getMeasuringTimeMs() - leaving >= OUT_MS) {
            Runnable action = next;
            next = null;
            action.run();
            if (client.currentScreen != this) return;
        }
        place();
        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        long now = Util.getMeasuringTimeMs();
        float ease = 1 - (float) Math.exp(-(now - lastFrame) / 130f);
        lastFrame = now;
        panX = MathHelper.lerp(ease, panX, MathHelper.clamp(mouseX / (float) width * 2 - 1, -1, 1));
        panY = MathHelper.lerp(ease, panY, MathHelper.clamp(mouseY / (float) height * 2 - 1, -1, 1));

        float fade = MathHelper.clamp((now - fadeStart) / 350f, 0, 1);
        drawImage(context, fade < 1 ? previous : background, 1);
        if (fade < 1) drawImage(context, background, fade);
        context.fill(0, 0, width, height, 0x20000000);
    }

    /** Covers the screen with 12% to spare, so moving with the mouse never uncovers an edge. */
    private void drawImage(DrawContext context, Identifier texture, float alpha) {
        float scale = Math.max(width / (float) IMAGE_WIDTH, height / (float) IMAGE_HEIGHT) * 1.12f;
        int w = MathHelper.ceil(IMAGE_WIDTH * scale);
        int h = MathHelper.ceil(IMAGE_HEIGHT * scale);
        client.getTextureManager().getTexture(texture).setFilter(true, false);
        context.getMatrices().push();
        context.getMatrices().translate((width - w) / 2f * (1 + panX * 0.9f), (height - h) / 2f * (1 + panY * 0.9f), 0);
        RenderSystem.enableBlend();
        context.setShaderColor(1, 1, 1, alpha);
        context.drawTexture(texture, 0, 0, w, h, 0, 0, IMAGE_WIDTH, IMAGE_HEIGHT, IMAGE_WIDTH, IMAGE_HEIGHT);
        context.setShaderColor(1, 1, 1, 1);
        RenderSystem.disableBlend();
        context.getMatrices().pop();
    }

    /** Back button and Esc: up one level, or save and leave. */
    @Override
    public void close() {
        if (page != null) {
            leave(() -> show(null));
        } else {
            leave(() -> {
                VerityConfig.save(config);
                client.setScreen(parent);
            });
        }
    }
}
