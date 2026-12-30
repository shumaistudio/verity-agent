package dev.verityagent.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.narration.NarrationMessageBuilder;
import net.minecraft.client.gui.widget.PressableWidget;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;

/** A translucent bar with a coloured edge, which grows smoothly while hovered. */
public class MenuRow extends PressableWidget {
    static final int WHITE = 0xFFD8D8D8;
    static final int RED = 0xFFFF5A45;

    private final Runnable action;
    private final int color;
    private final boolean rightSide;
    private final boolean chevron;
    private float hover;
    private long last = System.nanoTime();

    MenuRow(int width, int height, Text text, int color, boolean rightSide, boolean chevron, Runnable action) {
        super(0, 0, width, height, text);
        this.color = color;
        this.rightSide = rightSide;
        this.chevron = chevron;
        this.action = action;
    }

    @Override
    public void onPress() {
        action.run();
    }

    @Override
    protected void renderWidget(DrawContext context, int mouseX, int mouseY, float delta) {
        long now = System.nanoTime();
        float seconds = Math.min(0.1f, (now - last) / 1.0e9f);
        last = now;
        hover = MathHelper.lerp(1 - (float) Math.exp(-14 * seconds), hover, isSelected() ? 1 : 0);

        TextRenderer font = MinecraftClient.getInstance().textRenderer;
        int grow = Math.round(hover * 10);
        int left = rightSide ? getX() - grow : getX();
        int right = rightSide ? getX() + width : getX() + width + grow;
        int alpha = 0x90 + Math.round(hover * 0x40);
        context.fill(left, getY(), right, getY() + height, alpha << 24 | 0x101014);
        int bar = 3 + Math.round(hover * 2);
        int barX = rightSide ? left : right - bar;
        context.fill(barX, getY(), barX + bar, getY() + height, color);

        int textY = getY() + (height - 8) / 2;
        int textX = rightSide ? right - 10 - font.getWidth(getMessage()) : left + 10 + Math.round(hover * 4);
        context.drawTextWithShadow(font, getMessage(), textX, textY, 0xFFFFFF);
        if (chevron) context.drawTextWithShadow(font, ">", right - bar - 12, textY, 0xFFFFFF);
    }

    @Override
    protected void appendClickableNarrations(NarrationMessageBuilder builder) {
        appendDefaultNarrations(builder);
    }
}
