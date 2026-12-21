package com.del.simple_inventory_sorter.client;

import com.del.simple_inventory_sorter.SimpleInventorySorter;
import com.del.simple_inventory_sorter.sort.SortMode;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

public class SortButton extends AbstractButton {
    public static final int SIZE = 10;
    public static final int GAP = 2;

    private static final int HALF = SIZE / 2;
    private static final int COLOR_NORMAL = 0xFFE0E0E0;
    private static final int COLOR_HOVER = 0xFFFFFFA0;
    private static final int COLOR_INACTIVE = 0xFFA0A0A0;

    private final SortMode mode;
    private final Runnable action;

    public SortButton(SortMode mode, Runnable action) {
        super(0, 0, SIZE, SIZE, Component.translatable("button." + SimpleInventorySorter.MOD_ID + "." + mode.getName()));
        this.mode = mode;
        this.action = action;
        setTooltip(Tooltip.create(getMessage()));
    }

    @Override
    public void onPress() {
        action.run();
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        int v = !active ? 46 : isHovered() ? 86 : 66;
        int x = getX();
        int y = getY();
        RenderSystem.enableBlend();
        graphics.blit(WIDGETS_LOCATION, x, y, 1, v + 1, HALF, HALF);
        graphics.blit(WIDGETS_LOCATION, x + HALF, y, 199 - HALF, v + 1, HALF, HALF);
        graphics.blit(WIDGETS_LOCATION, x, y + HALF, 1, v + 19 - HALF, HALF, HALF);
        graphics.blit(WIDGETS_LOCATION, x + HALF, y + HALF, 199 - HALF, v + 19 - HALF, HALF, HALF);

        int color = !active ? COLOR_INACTIVE : isHovered() ? COLOR_HOVER : COLOR_NORMAL;
        switch (mode) {
            case SORT -> {
                graphics.fill(x + 3, y + 3, x + 7, y + 4, color);
                graphics.fill(x + 5, y + 4, x + 6, y + 5, color);
                graphics.fill(x + 4, y + 5, x + 5, y + 6, color);
                graphics.fill(x + 3, y + 6, x + 7, y + 7, color);
            }
            case COLUMNS -> {
                graphics.fill(x + 3, y + 3, x + 4, y + 7, color);
                graphics.fill(x + 6, y + 3, x + 7, y + 7, color);
            }
            case ROWS -> {
                graphics.fill(x + 3, y + 3, x + 7, y + 4, color);
                graphics.fill(x + 3, y + 6, x + 7, y + 7, color);
            }
        }
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
