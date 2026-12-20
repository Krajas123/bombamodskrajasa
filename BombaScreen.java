package pl.twojnick.bombamod;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.Locale;
import java.util.Random;

public class BombaScreen extends Screen {
    private static final String[] RANGES = {"192.0.2.", "198.51.100.", "203.0.113."};
    private static final String[] ISPS = {"NETWAVE SP. Z O.O.", "TELKOMET S.A.", "LUMINET POLSKA SP. Z O.O.", "ORBITCOM S.A."};

    private static final int W = 420, H = 336;
    private static final int RED = 0xFFD42A3C, WHITE = 0xFFF4F4F4, GOLD = 0xFFFFD54A, GREEN = 0xFF3DDC84;
    private static final int[] BULBS = {0xFFFF3B3B, 0xFFFFD54A, 0xFF3DDC84, 0xFF4DA3FF};
    private static final int FLAKES = 70;

    private static final long[] LOG_AT = {0, 1200, 4000, 10000, 15000};
    private static final String[] LOG_TXT = {
        "[*] Łączenie z %IP%...",
        "[+] Połączono • wysyłanie pakietów",
        "[!] Router przeciążony • rosną opóźnienia",
        "[!] Host przestał odpowiadać",
        "[+] Router zresetowany • cel offline"
    };
    private static final int[] LOG_COL = {0xFF7F8C86, GREEN, 0xFFE0A040, 0xFFFF6B6B, GREEN};

    private final long openTime = System.currentTimeMillis();
    private final String nick;
    private final String[] ips = new String[2];
    private final String[] isps = new String[2];
    private final int[] hits = new int[2];
    private final boolean[] online = {true, false};
    private int activeCard = -1;

    private long clickTime = -1;
    private int clickX, clickY;

    private final float[] fx = new float[FLAKES], fy = new float[FLAKES], fs = new float[FLAKES];

    public BombaScreen(String nick) {
        super(Text.literal("Bomba"));
        this.nick = nick;
        Random r = new Random(nick.toLowerCase().hashCode());
        for (int i = 0; i < 2; i++) {
            ips[i] = RANGES[r.nextInt(RANGES.length)] + (1 + r.nextInt(253));
            isps[i] = ISPS[r.nextInt(ISPS.length)];
            hits[i] = 5 + r.nextInt(30);
        }
        Random sr = new Random(7);
        for (int i = 0; i < FLAKES; i++) {
            fx[i] = sr.nextFloat() * W;
            fy[i] = sr.nextFloat() * H;
            fs[i] = 12 + sr.nextFloat() * 22;
        }
    }

    @Override public boolean shouldPause() { return false; }

    @Override
    public void renderBackground(DrawContext ctx, int mx, int my, float delta) { }

    private int px() { return width / 2 - W / 2; }
    private int py() { return height / 2 - H / 2; }
    private int cardX(int i) { return px() + 16 + i * 202; }
    private int cardY() { return py() + 70; }
    private int btnX(int i) { return cardX(i) + 188 - 72; }
    private int btnY() { return cardY() + 110 - 28; }

    /** Skala: dopasowanie do malych ekranow + animacja wejscia. */
    private float scaleNow(long now) {
        float base = Math.min(1f, (height - 10f) / H);
        float t = Math.min(1f, (now - openTime) / 260f);
        float ease = 1f - (1f - t) * (1f - t);
        return base * (0.92f + 0.08f * ease);
    }

    private static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public boolean mouseClicked(double mx0, double my0, int button) {
        float sc = scaleNow(System.currentTimeMillis());
        double mx = (mx0 - width / 2.0) / sc + width / 2.0;
        double my = (my0 - height / 2.0) / sc + height / 2.0;
        if (button == 0) {
            if (in(mx, my, px() + W - 70, py() + 24, 56, 18)) { close(); return true; }
            for (int i = 0; i < 2; i++) {
                if (in(mx, my, btnX(i), btnY(), 64, 18)) {
                    if (FakeBomb.elapsed(nick) == -1) {
                        activeCard = i;
                        FakeBomb.start(nick);
                        clickTime = System.currentTimeMillis();
                        clickX = btnX(i) + 32;
                        clickY = btnY() + 9;
                    }
                    return true;
                }
            }
        }
        return super.mouseClicked(mx0, my0, button);
    }

    private void drawTree(DrawContext ctx, int cx, int top, long now) {
        boolean tw = (now / 500) % 2 == 0;
        ctx.fill(cx - 1, top, cx + 1, top + 2, GOLD);
        for (int i = 0; i < 6; i++) {
            int half = 1 + i * 2;
            int ty = top + 2 + i * 3;
            ctx.fill(cx - half, ty, cx + half, ty + 3, (i % 2 == 0) ? 0xFF1E8A4C : 0xFF167A40);
        }
        ctx.fill(cx - 2, top + 20, cx + 2, top + 25, 0xFF6B4423);
        ctx.fill(cx - 3, top + 9, cx - 1, top + 11, tw ? 0xFFFF3B3B : GOLD);
        ctx.fill(cx + 2, top + 12, cx + 4, top + 14, tw ? GOLD : 0xFF4DA3FF);
        ctx.fill(cx - 5, top + 15, cx - 3, top + 17, tw ? 0xFF4DA3FF : 0xFFFF3B3B);
    }

    private float intensity(long el) {
        if (el < 0) return 0.08f;
        if (el >= FakeBomb.TOTAL_MS) return 0.02f;
        float t = Math.min(1f, el / 3000f);
        return 0.25f + 0.75f * t;
    }

    @Override
    public void render(DrawContext ctx, int mx0, int my0, float delta) {
        long now = System.currentTimeMillis();
        long el = FakeBomb.elapsed(nick);
        int x = px(), y = py();

        ctx.fill(0, 0, width, height, 0x77000000);

        float sc = scaleNow(now);
        int mx = (int) ((mx0 - width / 2.0) / sc + width / 2.0);
        int my = (int) ((my0 - height / 2.0) / sc + height / 2.0);

        ctx.getMatrices().push();
        ctx.getMatrices().translate(width / 2f, height / 2f, 0f);
        ctx.getMatrices().scale(sc, sc, 1f);
        ctx.getMatrices().translate(-width / 2f, -height / 2f, 0f);

        // panel + ramka
        ctx.fill(x - 1, y - 1, x + W + 1, y + H + 1, 0xFF2E6B4A);
        ctx.fillGradient(x, y, x + W, y + H, 0xF20D1B24, 0xF2070D12);

        // laska cukrowa
        for (int sx = 0; sx < W; sx += 10) {
            ctx.fill(x + sx, y, Math.min(x + W, x + sx + 10), y + 3, ((sx / 10) % 2 == 0) ? RED : WHITE);
        }

        // lancuch swiatelek
        for (int sx = 0; sx < W; sx += 4) {
            int sag = (int) (5 * Math.abs(Math.sin(sx * Math.PI / 70.0)));
            ctx.fill(x + sx, y + 8 + sag, x + sx + 4, y + 9 + sag, 0xFF4A4A4A);
        }
        for (int sx = 7; sx < W - 4; sx += 14) {
            int idx = sx / 14;
            int sag = (int) (5 * Math.abs(Math.sin(sx * Math.PI / 70.0)));
            int base = BULBS[idx % 4];
            boolean on = ((now / 450) + idx) % 2 == 0;
            int col = on ? base : (0xFF000000 | ((base >> 1) & 0x7F7F7F));
            if (on) ctx.fill(x + sx - 1, y + 8 + sag, x + sx + 5, y + 15 + sag, (0x33 << 24) | (base & 0xFFFFFF));
            ctx.fill(x + sx, y + 9 + sag, x + sx + 4, y + 14 + sag, col);
        }

        // choinka + nick
        drawTree(ctx, x + 30, y + 22, now);
        ctx.drawText(textRenderer, Text.literal(nick).formatted(Formatting.BOLD), x + 54, y + 26, 0xFFFFFFFF, true);
        ctx.drawText(textRenderer, "Wesołych Świąt • Skanowanie hostów", x + 54, y + 39, 0xFF6FD38F, false);

        // zamknij
        boolean hc = in(mx, my, x + W - 70, y + 24, 56, 18);
        ctx.fill(x + W - 70, y + 24, x + W - 14, y + 42, hc ? 0xFF2A3A33 : 0xFF17231F);
        ctx.drawCenteredTextWithShadow(textRenderer, "ZAMKNIJ", x + W - 42, y + 29, 0xFFCCCCCC);

        // karty
        for (int i = 0; i < 2; i++) {
            int cx = cardX(i), cy = cardY();
            boolean active = activeCard == i && el != -1;
            int border = 0xFF2A4A3A;
            if (active) {
                if (el >= FakeBomb.TOTAL_MS) border = GREEN;
                else border = ((now / 250) % 2 == 0) ? RED : GOLD;
            }
            ctx.fill(cx - 1, cy - 1, cx + 189, cy + 111, border);
            ctx.fillGradient(cx, cy, cx + 188, cy + 110, 0xFF121B22, 0xFF0C1218);

            ctx.drawText(textRenderer, hits[i] + " wystąpień", cx + 10, cy + 10, 0xFF8A9AA3, false);
            String st = online[i] ? "● ONLINE" : "● OFFLINE";
            ctx.drawText(textRenderer, st, cx + 188 - 10 - textRenderer.getWidth(st), cy + 10,
                online[i] ? GREEN : 0xFFE5484D, false);

            ctx.getMatrices().push();
            ctx.getMatrices().scale(1.3f, 1.3f, 1f);
            ctx.drawText(textRenderer, ips[i], (int) ((cx + 10) / 1.3f), (int) ((cy + 30) / 1.3f), 0xFFFFFFFF, true);
            ctx.getMatrices().pop();

            ctx.drawText(textRenderer, isps[i], cx + 10, cy + 52, 0xFF6C8176, false);

            if (active && clickTime != -1 && now - clickTime < 450) {
                int a = (int) (110 * (1 - (now - clickTime) / 450f));
                ctx.fill(cx, cy, cx + 188, cy + 110, (a << 24) | 0xFFFFFF);
            }

            boolean idle = el == -1;
            boolean hb = in(mx, my, btnX(i), btnY(), 64, 18) && idle;
            int c1 = hb ? 0xFFFF3B61 : RED;
            int c2 = hb ? 0xFFB8153A : 0xFF9C1236;
            if (!idle) { c1 = 0xFF2E2A2E; c2 = 0xFF211E22; }
            ctx.fillGradient(btnX(i), btnY(), btnX(i) + 64, btnY() + 18, c1, c2);
            ctx.fill(btnX(i), btnY(), btnX(i) + 64, btnY() + 1, idle ? 0x55FFFFFF : 0x22FFFFFF);
            ctx.drawCenteredTextWithShadow(textRenderer, "BOMBA", btnX(i) + 32, btnY() + 5, idle ? 0xFFFFFFFF : 0xFF777777);
        }

        // pasek postepu - cukrowy
        int bx = x + 16, by = y + 198, bw = W - 32;
        ctx.fill(bx - 1, by - 1, bx + bw + 1, by + 9, 0xFF2A4A3A);
        ctx.fill(bx, by, bx + bw, by + 8, 0xFF0C1218);
        float p = el < 0 ? 0f : Math.min(1f, el / (float) FakeBomb.TOTAL_MS);
        int fw = (int) (bw * p);
        if (fw > 0) {
            int off = (int) ((now / 50) % 16);
            int m = 0;
            for (int sx = -16 + off; sx < fw; sx += 8, m++) {
                int a = Math.max(0, sx), b = Math.min(fw, sx + 8);
                if (b > a) ctx.fill(bx + a, by, bx + b, by + 8, (m % 2 == 0) ? RED : WHITE);
            }
        }

        String ip = ips[activeCard >= 0 ? activeCard : 0];
        String status;
        int sc2 = 0xFFE6E6E6;
        if (el == -1) {
            status = "Gotowy do ataku";
        } else if (el < FakeBomb.TOTAL_MS) {
            status = "Bomba na router " + ip + "... " + (int) Math.ceil((FakeBomb.TOTAL_MS - el) / 1000.0) + "s";
            sc2 = GOLD;
        } else {
            status = "Bomba na router zakończona • /odbomb " + nick + " aby przywrócić";
            sc2 = GREEN;
        }
        ctx.drawText(textRenderer, status, bx, by + 14, sc2, true);

        float inten = intensity(el);
        if (el == -1) {
            boolean near = FakeBomb.playerNearby(nick);
            ctx.drawText(textRenderer,
                near ? "Gracz w zasięgu" : "Gracza nie widać w pobliżu - sprawdź nick albo podejdź bliżej",
                bx, by + 28, near ? 0xFF4F8F6A : 0xFFE0A040, false);
        } else {
            String stats = String.format(Locale.ROOT, "PKT/s %.2fM • PING %dms",
                inten * 1.9f, (int) (40 + inten * 4960));
            ctx.drawText(textRenderer, stats, bx + bw - textRenderer.getWidth(stats), by + 28,
                el >= FakeBomb.TOTAL_MS ? 0xFF4F8F6A : 0xFFFF6B6B, false);
        }

        // wykres ruchu
        int gx = x + 16, gy = y + 240, gw = W - 32, gh = 40;
        ctx.fill(gx - 1, gy - 1, gx + gw + 1, gy + gh + 1, 0xFF2A4A3A);
        ctx.fill(gx, gy, gx + gw, gy + gh, 0xFF0A0F14);
        for (int i = 0; i * 5 + 4 <= gw; i++) {
            double v = 0.5 + 0.5 * Math.sin(now / 90.0 + i * 0.55);
            double w2 = 0.6 + 0.4 * Math.sin(i * 1.7 + now / 400.0);
            float f = (float) Math.max(0.03, Math.min(1.0, inten * (0.35 + 0.65 * v * w2)));
            int bh = Math.max(1, (int) (gh * f));
            int red = (int) (60 + 195 * f), grn = (int) (220 - 150 * f);
            int col = 0xFF000000 | (red << 16) | (grn << 8) | 0x50;
            ctx.fill(gx + i * 5, gy + gh - bh, gx + i * 5 + 4, gy + gh, col);
        }

        // log
        int shown = 0;
        if (el >= 0) {
            for (int i = 0; i < LOG_AT.length; i++) if (el >= LOG_AT[i]) shown = i + 1;
        }
        if (shown == 0) {
            ctx.drawText(textRenderer, "Oczekiwanie na rozkaz...", x + 16, y + 286, 0xFF3F4F47, false);
        } else {
            int first = Math.max(0, shown - 3);
            for (int i = first, row = 0; i < shown; i++, row++) {
                ctx.drawText(textRenderer, LOG_TXT[i].replace("%IP%", ip), x + 16, y + 286 + row * 10, LOG_COL[i], false);
            }
        }

        // konfetti po kliknieciu
        if (clickTime != -1 && now - clickTime < 1300) {
            float t = (now - clickTime) / 1000f;
            int[] pal = {0xFFFF3B61, GOLD, GREEN, 0xFFFFFFFF, 0xFF4DA3FF};
            for (int i = 0; i < 30; i++) {
                double ang = i * 0.2094 + (i % 3) * 0.3;
                double sp = 45 + (i % 5) * 20;
                int pxp = (int) (clickX + Math.cos(ang) * sp * t);
                int pyp = (int) (clickY + Math.sin(ang) * sp * t + 40 * t * t);
                int a = (int) Math.max(0, 255 * (1 - t / 1.3f));
                ctx.fill(pxp, pyp, pxp + 3, pyp + 3, (a << 24) | (pal[i % 5] & 0xFFFFFF));
            }
        }

        // snieg
        for (int i = 0; i < FLAKES; i++) {
            float yy = (fy[i] + (now / 1000f) * fs[i]) % H;
            float xx = fx[i] + (float) Math.sin(now / 700.0 + i) * 4;
            int sx = x + (int) (((xx % W) + W) % W);
            int sy = y + (int) yy;
            int size = (i % 3 == 0) ? 2 : 1;
            ctx.fill(sx, sy, sx + size, sy + size, 0xCCFFFFFF);
        }

        ctx.getMatrices().pop();
    }
}
