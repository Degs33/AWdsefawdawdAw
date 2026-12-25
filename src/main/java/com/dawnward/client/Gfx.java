package com.dawnward.client;

import net.minecraft.client.gui.GuiGraphics;

/** Drawing helpers for the flowing screens. */
final class Gfx {
    static float time() {
        return (System.currentTimeMillis() % 1_000_000L) / 1000F;
    }

    static int mix(int a, int b, float t) {
        t = Math.max(0, Math.min(1, t));
        int out = 0xFF000000;
        for (int shift = 0; shift <= 16; shift += 8) {
            int x = a >> shift & 255;
            int y = b >> shift & 255;
            out |= (int) (x + (y - x) * t) << shift;
        }
        return out;
    }

    /** A panel filled with slow liquid waves and a glowing rim. */
    static void liquid(GuiGraphics g, int x, int y, int w, int h, int deep, int bright) {
        float t = time();
        g.fill(x - 2, y - 2, x + w + 2, y + h + 2, mix(bright, deep, 0.5F + 0.5F * (float) Math.sin(t * 2)));
        g.fill(x, y, x + w, y + h, deep);
        for (int layer = 0; layer < 3; layer++) {
            for (int col = 0; col < w; col += 2) {
                double wave = Math.sin(col * 0.045 + t * (1.3 + layer * 0.5) + layer * 2) * 7
                    + Math.sin(col * 0.11 - t * 1.7) * 3;
                int top = y + (int) Math.max(0, Math.min(h - 1, h * (0.3 + layer * 0.22) + wave));
                g.fill(x + col, top, x + Math.min(w, col + 2), y + h, mix(deep, bright, 0.12F + layer * 0.1F));
                g.fill(x + col, top, x + Math.min(w, col + 2), top + 1, mix(deep, bright, 0.6F));
            }
        }
        for (int i = 0; i < 24; i++) {
            int px = x + 2 + (i * 53) % (w - 4);
            int py = y + h - 3 - (int) ((t * (8 + i % 5 * 4) + i * 37) % (h - 4));
            g.fill(px, py, px + 1, py + 1, mix(bright, 0xFFFFFF, 0.6F));
        }
    }

    static void disc(GuiGraphics g, int cx, int cy, int r, int color) {
        for (int dy = -r; dy <= r; dy++) {
            int half = (int) Math.sqrt(r * r - dy * dy);
            g.fill(cx - half, cy + dy, cx + half + 1, cy + dy + 1, mix(color, 0xFF101020, (dy + r) / (r * 3.0F)));
        }
        g.fill(cx - r / 3 - 1, cy - r / 2, cx - r / 3 + 1, cy - r / 2 + 2, mix(color, 0xFFFFFF, 0.7F));
    }
}
