package com.arthou.ducurrency.client;

import com.arthou.ducurrency.network.AdminPlayerEntry;
import com.arthou.ducurrency.network.ServerboundAdminActionPayload;
import com.arthou.ducurrency.network.ServerboundAdminRefreshPayload;
import com.arthou.ducurrency.util.MoneyFormat;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public final class CurrencyAdminScreen extends Screen {
    private static final int PANEL_WIDTH = 500;
    private static final int PANEL_HEIGHT = 286;
    private static final int ROW_HEIGHT = 20;

    private List<AdminPlayerEntry> players;
    private List<AdminPlayerEntry> filteredPlayers = List.of();
    private UUID selectedPlayerId;
    private int scroll;
    private int panelLeft;
    private int panelTop;
    private int panelWidth;
    private int panelHeight;
    private int listLeft;
    private int listTop;
    private int listWidth;
    private int listBottom;
    private int detailsLeft;
    private EditBox searchBox;
    private EditBox amountBox;
    private EditBox targetBox;
    private Button setButton;
    private Button addButton;
    private Button removeButton;
    private Button transferButton;
    private Component status = Component.empty();

    public CurrencyAdminScreen(List<AdminPlayerEntry> players) {
        super(Component.translatable("screen.ducurrency.admin.title"));
        this.players = new ArrayList<>(players);
        if (!players.isEmpty()) {
            this.selectedPlayerId = players.getFirst().playerId();
        }
        filterPlayers("");
    }

    @Override
    protected void init() {
        panelWidth = Math.min(PANEL_WIDTH, width - 20);
        panelHeight = Math.min(PANEL_HEIGHT, height - 20);
        panelLeft = (width - panelWidth) / 2;
        panelTop = (height - panelHeight) / 2;
        listLeft = panelLeft + 14;
        listTop = panelTop + 69;
        listWidth = Math.max(170, Math.min(218, panelWidth / 2 - 20));
        listBottom = panelTop + panelHeight - 16;
        detailsLeft = listLeft + listWidth + 14;

        searchBox = new EditBox(
            font, listLeft, panelTop + 47, listWidth, 16,
            Component.translatable("screen.ducurrency.admin.search")
        );
        searchBox.setHint(Component.translatable("screen.ducurrency.admin.search"));
        searchBox.setMaxLength(64);
        searchBox.setResponder(this::filterPlayers);
        addRenderableWidget(searchBox);

        int detailsWidth = panelLeft + panelWidth - 14 - detailsLeft;
        amountBox = new EditBox(
            font, detailsLeft, panelTop + 91, detailsWidth, 18,
            Component.translatable("screen.ducurrency.admin.amount")
        );
        amountBox.setHint(Component.translatable("screen.ducurrency.admin.amount_hint"));
        amountBox.setMaxLength(18);
        amountBox.setFilter(value -> value.matches("\\d*"));
        addRenderableWidget(amountBox);

        targetBox = new EditBox(
            font, detailsLeft, panelTop + 134, detailsWidth, 18,
            Component.translatable("screen.ducurrency.admin.target")
        );
        targetBox.setHint(Component.translatable("screen.ducurrency.admin.target_hint"));
        targetBox.setMaxLength(64);
        addRenderableWidget(targetBox);

        int gap = 4;
        int smallWidth = (detailsWidth - gap * 2) / 3;
        setButton = addRenderableWidget(Button.builder(
            Component.translatable("screen.ducurrency.admin.set"),
            button -> sendAction(ServerboundAdminActionPayload.Action.SET)
        ).bounds(detailsLeft, panelTop + 166, smallWidth, 20).build());
        addButton = addRenderableWidget(Button.builder(
            Component.translatable("screen.ducurrency.admin.add"),
            button -> sendAction(ServerboundAdminActionPayload.Action.ADD)
        ).bounds(detailsLeft + smallWidth + gap, panelTop + 166, smallWidth, 20).build());
        removeButton = addRenderableWidget(Button.builder(
            Component.translatable("screen.ducurrency.admin.remove"),
            button -> sendAction(ServerboundAdminActionPayload.Action.REMOVE)
        ).bounds(detailsLeft + (smallWidth + gap) * 2, panelTop + 166, smallWidth, 20).build());

        transferButton = addRenderableWidget(Button.builder(
            Component.translatable("screen.ducurrency.admin.transfer"),
            button -> sendAction(ServerboundAdminActionPayload.Action.TRANSFER)
        ).bounds(detailsLeft, panelTop + 194, detailsWidth, 20).build());

        int utilityWidth = (detailsWidth - gap) / 2;
        addRenderableWidget(Button.builder(
            Component.translatable("screen.ducurrency.admin.refresh"),
            button -> PacketDistributor.sendToServer(new ServerboundAdminRefreshPayload())
        ).bounds(detailsLeft, panelTop + panelHeight - 38, utilityWidth, 20).build());
        addRenderableWidget(Button.builder(
            Component.translatable("gui.done"),
            button -> onClose()
        ).bounds(detailsLeft + utilityWidth + gap, panelTop + panelHeight - 38, utilityWidth, 20).build());

        updateButtonState();
    }

    public void updatePlayers(List<AdminPlayerEntry> updatedPlayers) {
        players = new ArrayList<>(updatedPlayers);
        String query = searchBox == null ? "" : searchBox.getValue();
        filterPlayers(query);
        if (selectedPlayerId == null || selected() == null) {
            selectedPlayerId = filteredPlayers.isEmpty() ? null : filteredPlayers.getFirst().playerId();
        }
        status = Component.translatable("screen.ducurrency.admin.updated");
        updateButtonState();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        graphics.fillGradient(
            panelLeft - 4, panelTop - 4, panelLeft + panelWidth + 4, panelTop + panelHeight + 4,
            0xF0140E02, 0xF05C3E05
        );
        graphics.fill(panelLeft, panelTop, panelLeft + panelWidth, panelTop + panelHeight, 0xF0181B14);
        graphics.fill(panelLeft, panelTop, panelLeft + panelWidth, panelTop + 25, 0xFFF2C84B);
        graphics.fill(panelLeft, panelTop + 25, panelLeft + panelWidth, panelTop + 27, 0xFF8A5A00);

        graphics.drawCenteredString(font, title, panelLeft + panelWidth / 2, panelTop + 8, 0xFF2C2105);
        graphics.drawString(
            font,
            Component.translatable("screen.ducurrency.admin.players", players.size()),
            listLeft, panelTop + 34, 0xFFF6D76F, false
        );

        drawPlayerList(graphics, mouseX, mouseY);
        drawDetails(graphics);
        updateButtonState();
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private void drawPlayerList(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.fill(listLeft - 2, listTop - 2, listLeft + listWidth + 2, listBottom + 2, 0xFF8A5A00);
        graphics.fill(listLeft, listTop, listLeft + listWidth, listBottom, 0xE9070A08);

        int visibleRows = visibleRows();
        int end = Math.min(filteredPlayers.size(), scroll + visibleRows);
        for (int index = scroll; index < end; index++) {
            AdminPlayerEntry entry = filteredPlayers.get(index);
            int rowY = listTop + (index - scroll) * ROW_HEIGHT;
            boolean selected = entry.playerId().equals(selectedPlayerId);
            boolean hovered = mouseX >= listLeft && mouseX < listLeft + listWidth
                && mouseY >= rowY && mouseY < rowY + ROW_HEIGHT;
            int color = selected ? 0xCC76540B : hovered ? 0xAA34351B : (index % 2 == 0 ? 0x6621271E : 0x66171C15);
            graphics.fill(listLeft + 1, rowY + 1, listLeft + listWidth - 1, rowY + ROW_HEIGHT - 1, color);
            graphics.fill(listLeft + 5, rowY + 8, listLeft + 9, rowY + 12, entry.online() ? 0xFF55E875 : 0xFF737A73);
            graphics.drawString(font, trim(entry.name(), 16), listLeft + 13, rowY + 6, 0xFFFFFFFF, false);

            String balance = MoneyFormat.currency(entry.balanceCents());
            int balanceX = listLeft + listWidth - 6 - font.width(balance);
            graphics.drawString(font, balance, balanceX, rowY + 6, 0xFFF6D76F, false);
        }

        if (filteredPlayers.size() > visibleRows) {
            int trackX = listLeft + listWidth - 3;
            int trackHeight = listBottom - listTop - 4;
            int thumbHeight = Math.max(10, trackHeight * visibleRows / filteredPlayers.size());
            int maxScroll = filteredPlayers.size() - visibleRows;
            int thumbY = listTop + 2 + (trackHeight - thumbHeight) * scroll / maxScroll;
            graphics.fill(trackX, listTop + 2, trackX + 2, listBottom - 2, 0xFF332A12);
            graphics.fill(trackX, thumbY, trackX + 2, thumbY + thumbHeight, 0xFFF2C84B);
        }
    }

    private void drawDetails(GuiGraphics graphics) {
        int detailsRight = panelLeft + panelWidth - 14;
        graphics.fill(detailsLeft - 2, panelTop + 33, detailsRight + 2, panelTop + 78, 0xFF8A5A00);
        graphics.fill(detailsLeft, panelTop + 35, detailsRight, panelTop + 76, 0xCC22271D);

        AdminPlayerEntry selected = selected();
        if (selected == null) {
            graphics.drawCenteredString(
                font, Component.translatable("screen.ducurrency.admin.no_selection"),
                (detailsLeft + detailsRight) / 2, panelTop + 52, 0xFFB8B8B8
            );
        } else {
            graphics.drawString(font, selected.name(), detailsLeft + 8, panelTop + 42, 0xFFFFFFFF, false);
            String balance = MoneyFormat.currency(selected.balanceCents());
            graphics.drawString(font, balance, detailsRight - 8 - font.width(balance), panelTop + 42, 0xFFF6D76F, false);
            graphics.drawString(
                font,
                Component.translatable(selected.online() ? "screen.ducurrency.admin.online" : "screen.ducurrency.admin.offline"),
                detailsLeft + 8, panelTop + 58, selected.online() ? 0xFF55E875 : 0xFF8C928C, false
            );
        }

        graphics.drawString(font, Component.translatable("screen.ducurrency.admin.amount"), detailsLeft, panelTop + 81, 0xFFD9D9D9, false);
        graphics.drawString(font, Component.translatable("screen.ducurrency.admin.target"), detailsLeft, panelTop + 124, 0xFFD9D9D9, false);
        if (!status.getString().isEmpty()) {
            graphics.drawCenteredString(font, status, (detailsLeft + detailsRight) / 2, panelTop + 222, 0xFFF6D76F);
        }
    }

    private void sendAction(ServerboundAdminActionPayload.Action action) {
        AdminPlayerEntry selected = selected();
        if (selected == null) {
            status = Component.translatable("screen.ducurrency.admin.no_selection");
            return;
        }

        final long amount;
        try {
            amount = Long.parseLong(amountBox.getValue());
        } catch (NumberFormatException exception) {
            status = Component.translatable("screen.ducurrency.admin.invalid_amount");
            return;
        }

        if (action != ServerboundAdminActionPayload.Action.SET && amount <= 0) {
            status = Component.translatable("screen.ducurrency.admin.invalid_amount");
            return;
        }
        if (action == ServerboundAdminActionPayload.Action.TRANSFER && targetBox.getValue().isBlank()) {
            status = Component.translatable("screen.ducurrency.admin.target_required");
            return;
        }

        PacketDistributor.sendToServer(new ServerboundAdminActionPayload(
            selected.playerId(), targetBox.getValue().trim(), action, amount
        ));
        status = Component.translatable("screen.ducurrency.admin.processing");
    }

    private void filterPlayers(String query) {
        String normalized = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        filteredPlayers = players.stream()
            .filter(entry -> normalized.isEmpty() || entry.name().toLowerCase(Locale.ROOT).contains(normalized))
            .toList();
        scroll = 0;
    }

    private AdminPlayerEntry selected() {
        if (selectedPlayerId == null) {
            return null;
        }
        return players.stream().filter(entry -> entry.playerId().equals(selectedPlayerId)).findFirst().orElse(null);
    }

    private void updateButtonState() {
        boolean active = selected() != null;
        if (setButton != null) {
            setButton.active = active;
            addButton.active = active;
            removeButton.active = active;
            transferButton.active = active;
        }
    }

    private int visibleRows() {
        return Math.max(1, (listBottom - listTop) / ROW_HEIGHT);
    }

    private String trim(String value, int maxCharacters) {
        return value.length() <= maxCharacters ? value : value.substring(0, maxCharacters - 1) + "…";
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && mouseX >= listLeft && mouseX < listLeft + listWidth && mouseY >= listTop && mouseY < listBottom) {
            int index = scroll + ((int) mouseY - listTop) / ROW_HEIGHT;
            if (index >= 0 && index < filteredPlayers.size()) {
                AdminPlayerEntry selected = filteredPlayers.get(index);
                selectedPlayerId = selected.playerId();
                targetBox.setValue("");
                status = Component.empty();
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double deltaX, double deltaY) {
        if (mouseX >= listLeft && mouseX < listLeft + listWidth && mouseY >= listTop && mouseY < listBottom) {
            int maximum = Math.max(0, filteredPlayers.size() - visibleRows());
            scroll = Math.max(0, Math.min(maximum, scroll - (int) Math.signum(deltaY)));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, deltaX, deltaY);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
