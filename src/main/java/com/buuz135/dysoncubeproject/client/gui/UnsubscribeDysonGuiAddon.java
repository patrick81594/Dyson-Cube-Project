package com.buuz135.dysoncubeproject.client.gui;

import com.buuz135.dysoncubeproject.DysonCubeProject;
import com.buuz135.dysoncubeproject.network.ClientSubscribeSphereMessage;
import com.hrznstudio.titanium.api.client.AssetTypes;
import com.hrznstudio.titanium.client.screen.addon.BasicScreenAddon;
import com.hrznstudio.titanium.client.screen.asset.IAssetProvider;
import com.hrznstudio.titanium.util.AssetUtil;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * Simple clickable addon that allows cycling the Dyson Sphere subscription.
 * It sends a button message with the selected sphere id to the server container.
 */
public class UnsubscribeDysonGuiAddon extends BasicScreenAddon {


    public UnsubscribeDysonGuiAddon(int posX, int posY) {
        super(posX, posY);
    }

    @Override
    public int getXSize() {
        return 14;
    }

    @Override
    public int getYSize() {
        return 14;
    }

    @Override
    public void drawForegroundLayer(GuiGraphicsExtractor guiGraphics, Screen screen, IAssetProvider iAssetProvider, int guiX, int guiY, int mouseX, int mouseY, float partialTicks) {
        // no-op
    }

    @Override
    public void drawBackgroundLayer(GuiGraphicsExtractor guiGraphics, Screen screen, IAssetProvider assets, int guiX, int guiY, int mouseX, int mouseY, float partialTicks) {
        // Draw simple button rectangle
        int x = guiX + getPosX();
        int y = guiY + getPosY();
        AssetUtil.drawAsset(guiGraphics, screen, assets.getAsset(AssetTypes.BUTTON_SIDENESS_PUSH), x, y);
    }

    @Override
    public boolean isMouseOver(double mouseX, double mouseY) {
        return super.isMouseOver(mouseX, mouseY);
    }

    @Override
    public List<Component> getTooltipLines() {
        return List.of(Component.translatable("gui.dysoncubeproject.unsubscribe"));
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        // 26.1.2 port: Titanium's isMouseOver takes screen coordinates and subtracts the GUI position itself
        if (isMouseOver(mouseX, mouseY)) {
            DysonCubeProject.NETWORK.sendToServer(new ClientSubscribeSphereMessage("-"));
            return true;
        }
        return false;
    }

}
