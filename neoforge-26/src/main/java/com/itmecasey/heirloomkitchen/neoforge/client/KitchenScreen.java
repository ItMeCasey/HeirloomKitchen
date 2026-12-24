package com.itmecasey.heirloomkitchen.neoforge.client;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.screen.CoreContainerScreen;
import com.itmecasey.barelycore.api.client.widget.ProgressArrow;
import com.itmecasey.barelycore.api.theme.Theme.Color;
import com.itmecasey.heirloomkitchen.neoforge.KitchenMenu;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** Every station's screen: the progress arrow and, where fuel burns, the batches left in it. */
public class KitchenScreen extends CoreContainerScreen<KitchenMenu> {
    private ProgressArrow arrow;

    public KitchenScreen(KitchenMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, menu.top + 92);
        inventoryLabelY = menu.top - 1;
    }

    @Override
    protected void initWidgets() {
        if (menu.station.recipes) {
            arrow = addRenderableWidget(new ProgressArrow(panelLeft() + 96, panelTop() + 27, 24, 16, 0));
        }
    }

    @Override
    protected void updateWidgets() {
        if (arrow != null) {
            arrow.update(menu.progress(), 1000);
        }
    }

    @Override
    protected void drawBackground(Canvas canvas, int mouseX, int mouseY, float partialTick) {
        super.drawBackground(canvas, mouseX, mouseY, partialTick);
        if (menu.station.fuel) {
            canvas.text(Component.literal(Integer.toString(menu.batches())), panelLeft() + 28, panelTop() + 59,
                    canvas.color(Color.TEXT_MUTED));
        }
    }
}
