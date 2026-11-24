package dev.corzlite;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class CorzScreen extends Screen {
    public CorzScreen() {
        super(Component.literal("Corz Lite"));
    }

    @Override
    protected void init() {
        int center = this.width / 2;
        int y = this.height / 2 - 55;

        this.addRenderableWidget(Button.builder(fpsLabel(), button -> {
            CorzLiteClient.showFps = !CorzLiteClient.showFps;
            button.setMessage(fpsLabel());
        }).bounds(center - 100, y, 200, 20).build());

        this.addRenderableWidget(Button.builder(coordsLabel(), button -> {
            CorzLiteClient.showCoordinates = !CorzLiteClient.showCoordinates;
            button.setMessage(coordsLabel());
        }).bounds(center - 100, y + 27, 200, 20).build());

        this.addRenderableWidget(Button.builder(sprintLabel(), button -> {
            CorzLiteClient.sprintAssist = !CorzLiteClient.sprintAssist;
            button.setMessage(sprintLabel());
        }).bounds(center - 100, y + 54, 200, 20).build());

        this.addRenderableWidget(Button.builder(Component.literal("Close"), button ->
            Minecraft.getInstance().setScreen(null)
        ).bounds(center - 100, y + 88, 200, 20).build());
    }

    private static Component fpsLabel() {
        return Component.literal("FPS display: " + (CorzLiteClient.showFps ? "ON" : "OFF"));
    }

    private static Component coordsLabel() {
        return Component.literal("Coordinates: " + (CorzLiteClient.showCoordinates ? "ON" : "OFF"));
    }

    private static Component sprintLabel() {
        return Component.literal("Sprint assist: " + (CorzLiteClient.sprintAssist ? "ON" : "OFF"));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(this.font, "CORZ LITE", this.width / 2, this.height / 2 - 95, 0xFF55CCFF);
        graphics.drawCenteredString(this.font, "Client menu prototype • 1.21.11", this.width / 2, this.height / 2 - 78, 0xFFFFFFFF);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
