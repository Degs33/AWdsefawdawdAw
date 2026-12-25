package com.dawnward.client;

import com.dawnward.relic.FortuneMenu;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

/** A reel of items that spins fast, slows down and lands on the server's pick. */
public class FortuneScreen extends AbstractContainerScreen<FortuneMenu> {
    private static final int WINNER = 40;
    private final List<ItemStack> reel = new ArrayList<>();
    private final Random random = new Random();
    private int seen;
    private long started;
    private int lastTick = -1;

    public FortuneScreen(FortuneMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 176;
        imageHeight = 188;
        seen = menu.spins.get();
        fill(ItemStack.EMPTY);
    }

    private void fill(ItemStack winner) {
        List<Item> all = new ArrayList<>(ForgeRegistries.ITEMS.getValues());
        reel.clear();
        for (int i = 0; i < WINNER + 6; i++) reel.add(new ItemStack(all.get(1 + random.nextInt(all.size() - 1))));
        if (!winner.isEmpty()) reel.set(WINNER, winner);
    }

    /** 0 to 1, easing out, over the same time the server waits. */
    private float progress() {
        if (started == 0) return 0;
        float t = Math.min(1F, (System.currentTimeMillis() - started) / (FortuneMenu.SPIN_TICKS * 50F));
        return 1 - (float) Math.pow(1 - t, 3);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (menu.spins.get() != seen) {
            seen = menu.spins.get();
            fill(new ItemStack(Item.byId(menu.result.get())));
            started = System.currentTimeMillis();
        }
        int tick = (int) (progress() * WINNER);
        if (started != 0 && tick != lastTick && minecraft != null) {
            lastTick = tick;
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_HAT.value(),
                tick == WINNER ? 2.0F : 1.2F));
        }
    }

    private boolean overButton(double mx, double my) {
        return mx >= leftPos + 54 && mx < leftPos + 154 && my >= topPos + 60 && my < topPos + 80;
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mx, int my) {
        int x = leftPos;
        int y = topPos;
        float t = Gfx.time();
        Gfx.liquid(g, x, y, imageWidth, imageHeight, 0xFF1C0F2E, 0xFFC0488C);
        for (int i = 0; i < 20; i++) {
            boolean lit = (i + (int) (t * (progress() > 0 && progress() < 1 ? 16 : 3))) % 3 == 0;
            g.fill(x + 5 + i * 9, y + 17, x + 8 + i * 9, y + 20, lit ? 0xFFFFE664 : 0xFF6E4A28);
        }
        g.fill(x + 6, y + 23, x + 170, y + 53, 0xFF08060F);
        float offset = progress() * WINNER * 28;
        g.enableScissor(x + 6, y + 23, x + 170, y + 53);
        for (int i = 0; i < reel.size(); i++) {
            int cx = x + 88 - 8 + (int) (i * 28 - offset);
            if (cx > x - 16 && cx < x + 180 && started != 0) g.renderItem(reel.get(i), cx, y + 30);
        }
        g.disableScissor();
        g.fill(x + 87, y + 22, x + 89, y + 29, 0xFFFFE664);
        g.fill(x + 87, y + 47, x + 89, y + 54, 0xFFFFE664);
        boolean done = started != 0 && progress() >= 1;
        if (done) {
            for (int i = 0; i < 36; i++) {
                double a = i * Math.PI / 18 + t * 2;
                double r = 16 + (t * 30 + i * 7) % 26;
                int px = x + 88 + (int) (Math.cos(a) * r);
                int py = y + 38 + (int) (Math.sin(a) * r * 0.55);
                g.fill(px, py, px + 2, py + 2, i % 2 == 0 ? 0xFFFFE664 : 0xFF64FFE6);
            }
        }
        g.fill(x + 21, y + 61, x + 39, y + 79, 0xFF50E6E6);
        g.fill(x + 22, y + 62, x + 38, y + 78, 0xFF12303A);
        g.fill(x + 54, y + 60, x + 154, y + 80, overButton(mx, my) ? 0xFFFFD250 : 0xFFE09628);
        g.drawCenteredString(font, "SPIN  (1 diamond)", x + 104, y + 66, 0xFFFFFF);
        for (var slot : menu.slots) {
            if (slot.index > 0) g.fill(x + slot.x - 1, y + slot.y - 1, x + slot.x + 17, y + slot.y + 17, 0x88000000);
        }
        g.drawCenteredString(font, done ? reel.get(WINNER).getHoverName() : Component.literal("Try your luck"),
            x + 88, y + 88, 0xFFE664);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        g.drawCenteredString(font, title, imageWidth / 2, 6, 0xFFFFFF);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (overButton(mx, my) && minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, 0);
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        renderBackground(g);
        super.render(g, mx, my, partial);
        renderTooltip(g, mx, my);
    }
}
