package com.del.simple_inventory_sorter.client;

import com.del.simple_inventory_sorter.SimpleInventorySorter;
import com.del.simple_inventory_sorter.config.ClientConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;

public class SorterConfigScreen extends Screen {
    private static final String KEY = "config." + SimpleInventorySorter.MOD_ID + ".";
    private static final int ROW_WIDTH = 310;
    private static final int OFFSET_LIMIT = 1000;

    private final Screen parent;

    private boolean showSort = ClientConfig.SHOW_SORT.get();
    private boolean showColumns = ClientConfig.SHOW_COLUMNS.get();
    private boolean showRows = ClientConfig.SHOW_ROWS.get();
    private boolean showPlayer = ClientConfig.SHOW_PLAYER_INVENTORY_IN_CONTAINERS.get();
    private String offsetX = String.valueOf(ClientConfig.OFFSET_X.get());
    private String offsetY = String.valueOf(ClientConfig.OFFSET_Y.get());
    private final List<String> excluded = new ArrayList<>(ClientConfig.EXCLUDED_SCREENS.get());
    private final List<String> forced = new ArrayList<>(ClientConfig.FORCED_SCREENS.get());
    private final List<String> offsets = new ArrayList<>(ClientConfig.SCREEN_OFFSETS.get());
    private String pendingExcluded = "";
    private String pendingForced = "";
    private String pendingOffset = "";

    private OptionList list;
    private Button doneButton;
    private boolean needsRebuild;

    public SorterConfigScreen(Screen parent) {
        super(Component.translatable(KEY + "title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        double scroll = list == null ? 0 : list.getScrollAmount();
        list = new OptionList(minecraft);
        rebuild();
        list.setScrollAmount(scroll);
        addWidget(list);
        addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, b -> onClose())
                .bounds(width / 2 - 155, height - 27, 150, 20).build());
        doneButton = addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> save())
                .bounds(width / 2 + 5, height - 27, 150, 20).build());
        updateDone();
    }

    private void rebuild() {
        double scroll = list.getScrollAmount();
        list.clear();
        list.add(new CategoryEntry(Component.translatable(KEY + "buttons")));
        list.add(new BooleanEntry("show_sort", showSort, v -> showSort = v));
        list.add(new BooleanEntry("show_columns", showColumns, v -> showColumns = v));
        list.add(new BooleanEntry("show_rows", showRows, v -> showRows = v));
        list.add(new BooleanEntry("show_player", showPlayer, v -> showPlayer = v));

        list.add(new CategoryEntry(Component.translatable(KEY + "position")));
        list.add(new IntEntry("offset_x", offsetX, v -> offsetX = v));
        list.add(new IntEntry("offset_y", offsetY, v -> offsetY = v));

        addListSection("screen_offsets", offsets, pendingOffset, v -> pendingOffset = v,
                s -> ClientConfig.ScreenOffset.parse(s) != null);
        addListSection("excluded", excluded, pendingExcluded, v -> pendingExcluded = v, s -> !s.contains(" "));
        addListSection("forced", forced, pendingForced, v -> pendingForced = v, s -> !s.contains(" "));
        list.setScrollAmount(scroll);
    }

    private void addListSection(String name, List<String> values, String pending, Consumer<String> pendingSetter, Predicate<String> validator) {
        list.add(new CategoryEntry(Component.translatable(KEY + name)));
        list.add(new HintEntry(Component.translatable(KEY + name + ".hint")));
        for (String value : values) {
            list.add(new ListItemEntry(value, () -> {
                values.remove(value);
                needsRebuild = true;
            }));
        }
        list.add(new AddEntry(name, pending, pendingSetter, validator, value -> {
            if (!values.contains(value)) {
                values.add(value);
            }
            pendingSetter.accept("");
            needsRebuild = true;
        }));
    }

    private static Integer parseOffset(String text) {
        try {
            int value = Integer.parseInt(text.trim());
            return value >= -OFFSET_LIMIT && value <= OFFSET_LIMIT ? value : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private void updateDone() {
        if (doneButton != null) {
            doneButton.active = parseOffset(offsetX) != null && parseOffset(offsetY) != null;
        }
    }

    private void save() {
        Integer x = parseOffset(offsetX);
        Integer y = parseOffset(offsetY);
        if (x == null || y == null) {
            return;
        }
        ClientConfig.SHOW_SORT.set(showSort);
        ClientConfig.SHOW_COLUMNS.set(showColumns);
        ClientConfig.SHOW_ROWS.set(showRows);
        ClientConfig.SHOW_PLAYER_INVENTORY_IN_CONTAINERS.set(showPlayer);
        ClientConfig.OFFSET_X.set(x);
        ClientConfig.OFFSET_Y.set(y);
        ClientConfig.SCREEN_OFFSETS.set(List.copyOf(offsets));
        ClientConfig.EXCLUDED_SCREENS.set(List.copyOf(excluded));
        ClientConfig.FORCED_SCREENS.set(List.copyOf(forced));
        ClientConfig.SPEC.save();
        onClose();
    }

    @Override
    public void tick() {
        if (needsRebuild) {
            needsRebuild = false;
            list.setFocused(null);
            rebuild();
        }
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        list.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(font, title, width / 2, 8, 0xFFFFFF);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private class OptionList extends ContainerObjectSelectionList<Row> {
        OptionList(Minecraft minecraft) {
            super(minecraft, SorterConfigScreen.this.width, SorterConfigScreen.this.height, 24, SorterConfigScreen.this.height - 32, 24);
        }

        void clear() {
            clearEntries();
        }

        void add(Row entry) {
            addEntry(entry);
        }

        @Override
        public int getRowWidth() {
            return ROW_WIDTH;
        }

        @Override
        protected int getScrollbarPosition() {
            return width / 2 + ROW_WIDTH / 2 + 6;
        }
    }

    private abstract static class Row extends ContainerObjectSelectionList.Entry<Row> {
    }

    private abstract static class WidgetEntry extends Row {
        protected final List<AbstractWidget> widgets = new ArrayList<>();

        @Override
        public List<? extends GuiEventListener> children() {
            return widgets;
        }

        @Override
        public List<? extends NarratableEntry> narratables() {
            return widgets;
        }
    }

    private class CategoryEntry extends WidgetEntry {
        private final Component name;

        CategoryEntry(Component name) {
            this.name = name;
        }

        @Override
        public void render(GuiGraphics graphics, int index, int top, int left, int rowWidth, int rowHeight, int mouseX, int mouseY, boolean hovered, float partialTick) {
            graphics.drawCenteredString(font, name, width / 2, top + rowHeight - 9 - 3, 0xFFFFFF);
        }
    }

    private class HintEntry extends WidgetEntry {
        private final Component text;

        HintEntry(Component text) {
            this.text = text;
        }

        @Override
        public void render(GuiGraphics graphics, int index, int top, int left, int rowWidth, int rowHeight, int mouseX, int mouseY, boolean hovered, float partialTick) {
            graphics.drawString(font, font.plainSubstrByWidth(text.getString(), rowWidth), left, top + (rowHeight - 9) / 2, 0xA0A0A0);
        }
    }

    private class BooleanEntry extends WidgetEntry {
        private final Component label;
        private final CycleButton<Boolean> button;

        BooleanEntry(String name, boolean value, Consumer<Boolean> setter) {
            label = Component.translatable(KEY + name);
            button = CycleButton.onOffBuilder(value).displayOnlyValue()
                    .create(0, 0, 60, 20, label, (b, v) -> setter.accept(v));
            button.setTooltip(Tooltip.create(Component.translatable(KEY + name + ".tooltip")));
            widgets.add(button);
        }

        @Override
        public void render(GuiGraphics graphics, int index, int top, int left, int rowWidth, int rowHeight, int mouseX, int mouseY, boolean hovered, float partialTick) {
            graphics.drawString(font, label, left, top + (rowHeight - 9) / 2, 0xFFFFFF);
            button.setX(left + rowWidth - 60);
            button.setY(top);
            button.render(graphics, mouseX, mouseY, partialTick);
        }
    }

    private class IntEntry extends WidgetEntry {
        private final Component label;
        private final EditBox box;

        IntEntry(String name, String value, Consumer<String> setter) {
            label = Component.translatable(KEY + name);
            box = new EditBox(font, 0, 0, 58, 18, label);
            box.setMaxLength(5);
            box.setFilter(s -> s.matches("-?\\d*"));
            box.setValue(value);
            box.setTooltip(Tooltip.create(Component.translatable(KEY + name + ".tooltip")));
            box.setResponder(s -> {
                setter.accept(s);
                box.setTextColor(parseOffset(s) != null ? 0xE0E0E0 : 0xFF5555);
                updateDone();
            });
            box.setTextColor(parseOffset(value) != null ? 0xE0E0E0 : 0xFF5555);
            widgets.add(box);
        }

        @Override
        public void render(GuiGraphics graphics, int index, int top, int left, int rowWidth, int rowHeight, int mouseX, int mouseY, boolean hovered, float partialTick) {
            graphics.drawString(font, label, left, top + (rowHeight - 9) / 2, 0xFFFFFF);
            box.setX(left + rowWidth - 59);
            box.setY(top + 1);
            box.render(graphics, mouseX, mouseY, partialTick);
        }
    }

    private class ListItemEntry extends WidgetEntry {
        private final String value;
        private final Button remove;

        ListItemEntry(String value, Runnable onRemove) {
            this.value = value;
            remove = Button.builder(Component.translatable(KEY + "remove"), b -> onRemove.run()).size(50, 20).build();
            widgets.add(remove);
        }

        @Override
        public void render(GuiGraphics graphics, int index, int top, int left, int rowWidth, int rowHeight, int mouseX, int mouseY, boolean hovered, float partialTick) {
            graphics.drawString(font, font.plainSubstrByWidth(value, rowWidth - 58), left + 4, top + (rowHeight - 9) / 2, 0xE0E0E0);
            remove.setX(left + rowWidth - 50);
            remove.setY(top);
            remove.render(graphics, mouseX, mouseY, partialTick);
        }
    }

    private class AddEntry extends WidgetEntry {
        private final EditBox box;
        private final Button add;

        AddEntry(String name, String pending, Consumer<String> pendingSetter, Predicate<String> validator, Consumer<String> onAdd) {
            box = new EditBox(font, 0, 0, 0, 18, Component.translatable(KEY + name));
            box.setMaxLength(256);
            box.setHint(Component.translatable(KEY + name + ".example"));
            box.setValue(pending);
            add = Button.builder(Component.translatable(KEY + "add"), b -> {
                String value = box.getValue().trim();
                if (!value.isEmpty() && validator.test(value)) {
                    onAdd.accept(value);
                }
            }).size(50, 20).build();
            Runnable refresh = () -> {
                String value = box.getValue().trim();
                boolean valid = !value.isEmpty() && validator.test(value);
                add.active = valid;
                box.setTextColor(value.isEmpty() || valid ? 0xE0E0E0 : 0xFF5555);
            };
            box.setResponder(s -> {
                pendingSetter.accept(s);
                refresh.run();
            });
            refresh.run();
            widgets.add(box);
            widgets.add(add);
        }

        @Override
        public void render(GuiGraphics graphics, int index, int top, int left, int rowWidth, int rowHeight, int mouseX, int mouseY, boolean hovered, float partialTick) {
            box.setX(left + 1);
            box.setY(top + 1);
            box.setWidth(rowWidth - 56);
            box.render(graphics, mouseX, mouseY, partialTick);
            add.setX(left + rowWidth - 50);
            add.setY(top);
            add.render(graphics, mouseX, mouseY, partialTick);
        }
    }
}
