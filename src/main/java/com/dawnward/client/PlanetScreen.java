package com.dawnward.client;

import com.dawnward.relic.Planet;
import com.dawnward.relic.PlanetMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** A living orrery. Click a planet to load it into the staff. */
public class PlanetScreen extends AbstractContainerScreen<PlanetMenu> {
    public PlanetScreen(PlanetMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 240;
        imageHeight = 210;
    }

    private int planetX(int i) {
        return leftPos + 120 + (int) (Math.cos(angle(i)) * (26 + i * 11));
    }

    private int planetY(int i) {
        return topPos + 106 + (int) (Math.sin(angle(i)) * (26 + i * 11) * 0.66);
    }

    private double angle(int i) {
        return Gfx.time() * (0.55 - i * 0.05) + i * 2.4;
    }

    private int under(double mx, double my) {
        for (int i = Planet.values().length - 1; i >= 0; i--) {
            if (Math.hypot(mx - planetX(i), my - planetY(i)) <= 10) return i;
        }
        return -1;
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mx, int my) {
        Gfx.liquid(g, leftPos, topPos, imageWidth, imageHeight, 0xFF0C0A24, 0xFF5B3FC4);
        float pulse = (float) Math.sin(Gfx.time() * 3);
        Gfx.disc(g, leftPos + 120, topPos + 106, 15 + (int) (pulse * 2), 0xFFFFC832);
        Planet[] planets = Planet.values();
        int hover = under(mx, my);
        for (int i = 0; i < planets.length; i++) {
            for (int k = 0; k < 72; k++) {
                int x = leftPos + 120 + (int) (Math.cos(k * Math.PI / 36) * (26 + i * 11));
                int y = topPos + 106 + (int) (Math.sin(k * Math.PI / 36) * (26 + i * 11) * 0.66);
                g.fill(x, y, x + 1, y + 1, 0x55FFFFFF);
            }
        }
        for (int i = 0; i < planets.length; i++) {
            int x = planetX(i);
            int y = planetY(i);
            int r = i == hover ? 9 : 5 + (i == 4 ? 3 : i == 5 ? 2 : 0);
            if (i == menu.selected.get()) Gfx.disc(g, x, y, r + 3 + (int) (pulse * 1.5F), 0xFFFFFFFF);
            Gfx.disc(g, x, y, r, planets[i].color);
            if (planets[i] == Planet.SATURN) g.fill(x - r - 5, y, x + r + 6, y + 1, 0xFFF5E6B4);
        }
        int shown = hover >= 0 ? hover : Math.floorMod(menu.selected.get(), planets.length);
        g.drawCenteredString(font, planets[shown].title, leftPos + 120, topPos + 8, planets[shown].color);
        g.drawCenteredString(font, planets[shown].power, leftPos + 120, topPos + 194, 0xFFFFFF);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int hit = under(mx, my);
        if (hit >= 0 && minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, hit);
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        renderBackground(g);
        super.render(g, mx, my, partial);
    }
}
