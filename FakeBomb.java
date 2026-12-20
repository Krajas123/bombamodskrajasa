package pl.twojnick.bombamod;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

/** Stan efektu - wszystko lokalne, tylko wizualne. */
public final class FakeBomb {
    public static final long LAG_MS = 10_000;   // faza 1: bardzo mocne lagi
    public static final long TOTAL_MS = 20_000; // po LAG_MS gracz znika

    private static final class Bomb {
        final String nick;
        final long start;
        boolean init, hang, frozen, announced;
        int stateTicks;
        double fx, fy, fz;
        float yaw, pitch, head, body;

        Bomb(String nick, long start) { this.nick = nick; this.start = start; }
    }

    private static final Map<String, Bomb> RUNNING = new ConcurrentHashMap<>();
    private static final Set<String> KICKED = ConcurrentHashMap.newKeySet();

    private FakeBomb() {}

    private static String norm(String s) {
        if (s == null) return "";
        String stripped = Formatting.strip(s);
        return (stripped == null ? "" : stripped).toLowerCase(Locale.ROOT);
    }

    private static boolean hit(String k, PlayerEntity p) {
        return k.equals(norm(p.getName().getString()))
            || k.equals(norm(p.getNameForScoreboard()))
            || norm(p.getDisplayName().getString()).contains(k);
    }

    private static PlayerEntity find(MinecraftClient mc, String key) {
        if (mc.world == null) return null;
        for (PlayerEntity p : mc.world.getPlayers()) {
            if (p != mc.player && hit(key, p)) return p;
        }
        return null;
    }

    public static void start(String nick) {
        String k = norm(nick);
        if (RUNNING.containsKey(k) || KICKED.contains(k)) return;
        RUNNING.put(k, new Bomb(nick, System.currentTimeMillis()));
    }

    public static void restore(String nick) {
        String k = norm(nick);
        RUNNING.remove(k);
        KICKED.remove(k);
    }

    /** -1 = nie wystartowano; 0..TOTAL_MS = w trakcie; TOTAL_MS = zakonczone */
    public static long elapsed(String nick) {
        String k = norm(nick);
        if (KICKED.contains(k)) return TOTAL_MS;
        Bomb b = RUNNING.get(k);
        if (b == null) return -1;
        return Math.min(TOTAL_MS, System.currentTimeMillis() - b.start);
    }

    public static boolean playerNearby(String nick) {
        return find(MinecraftClient.getInstance(), norm(nick)) != null;
    }

    /** Wolane co klatke z mixina - gracz jest ukryty dopiero po fazie lagow. */
    public static boolean shouldHide(PlayerEntity p) {
        if (RUNNING.isEmpty() && KICKED.isEmpty()) return false;
        for (String k : KICKED) {
            if (hit(k, p)) return true;
        }
        for (Map.Entry<String, Bomb> e : RUNNING.entrySet()) {
            if (hit(e.getKey(), p)) {
                return System.currentTimeMillis() - e.getValue().start >= LAG_MS;
            }
        }
        return false;
    }

    private static void capture(Bomb b, PlayerEntity t, double ox, double oz) {
        b.fx = t.getX() + ox;
        b.fy = t.getY();
        b.fz = t.getZ() + oz;
        b.yaw = t.getYaw();
        b.pitch = t.getPitch();
        b.head = t.getHeadYaw();
        b.body = t.getBodyYaw();
    }

    private static void pin(Bomb b, PlayerEntity t, double jx, double jy, double jz) {
        t.setPosition(b.fx + jx, b.fy + jy, b.fz + jz);
        t.setVelocity(0, 0, 0);
        t.setYaw(b.yaw);
        t.setPitch(b.pitch);
        t.setHeadYaw(b.head);
        t.setBodyYaw(b.body);
    }

    private static void boom(MinecraftClient mc, PlayerEntity t, ThreadLocalRandom r) {
        double x = t.getX(), y = t.getY() + 0.9, z = t.getZ();
        mc.world.addParticle(ParticleTypes.EXPLOSION, x, y, z, 0, 0, 0);
        for (int i = 0; i < 24; i++) {
            mc.world.addParticle(ParticleTypes.POOF,
                x + (r.nextDouble() - 0.5) * 0.8, y + (r.nextDouble() - 0.5) * 1.2, z + (r.nextDouble() - 0.5) * 0.8,
                (r.nextDouble() - 0.5) * 0.3, r.nextDouble() * 0.2, (r.nextDouble() - 0.5) * 0.3);
        }
        for (int i = 0; i < 20; i++) {
            mc.world.addParticle(ParticleTypes.FIREWORK, x, y, z,
                (r.nextDouble() - 0.5) * 0.5, r.nextDouble() * 0.4, (r.nextDouble() - 0.5) * 0.5);
        }
    }

    public static void tick(MinecraftClient mc) {
        if (RUNNING.isEmpty()) return;
        ThreadLocalRandom r = ThreadLocalRandom.current();
        long now = System.currentTimeMillis();

        for (Map.Entry<String, Bomb> e : RUNNING.entrySet()) {
            Bomb b = e.getValue();
            long el = now - b.start;

            if (el >= TOTAL_MS) {
                RUNNING.remove(e.getKey());
                KICKED.add(e.getKey());
                continue;
            }

            if (mc.inGameHud != null) {
                mc.inGameHud.setOverlayMessage(
                    Text.literal("Bomba na router • " + (int) Math.ceil((TOTAL_MS - el) / 1000.0) + "s")
                        .formatted(Formatting.RED), false);
            }

            PlayerEntity target = find(mc, e.getKey());

            if (el >= LAG_MS) {
                if (!b.announced) {
                    b.announced = true;
                    if (target != null && mc.world != null) boom(mc, target, r);
                    if (mc.inGameHud != null) {
                        mc.inGameHud.getChatHud().addMessage(
                            Text.literal(b.nick + " left the game").formatted(Formatting.YELLOW));
                    }
                }
                continue;
            }

            if (target == null || mc.world == null) continue;

            // iskry wokol gracza podczas lagow
            for (int i = 0; i < 2; i++) {
                mc.world.addParticle(ParticleTypes.ELECTRIC_SPARK,
                    target.getX() + (r.nextDouble() - 0.5) * 1.2,
                    target.getY() + r.nextDouble() * 1.9,
                    target.getZ() + (r.nextDouble() - 0.5) * 1.2, 0, 0, 0);
            }

            if (!b.init) {
                b.init = true;
                b.hang = !target.isOnGround();   // skakal -> wisi w powietrzu
                capture(b, target, 0, 0);
                b.frozen = true;
                b.stateTicks = 0;
            }

            if (b.hang) {
                // wisi w miejscu z drobnym drzeniem
                pin(b, target,
                    (r.nextDouble() - 0.5) * 0.06, (r.nextDouble() - 0.5) * 0.04, (r.nextDouble() - 0.5) * 0.06);
                continue;
            }

            // na ziemi: dlugie zamrozenia + szarpniecia do prawdziwej pozycji
            if (--b.stateTicks <= 0) {
                if (b.frozen) {
                    b.frozen = false;
                    b.stateTicks = 3 + r.nextInt(3);
                } else {
                    b.frozen = true;
                    b.stateTicks = 14 + r.nextInt(23);
                    double ang = r.nextDouble() * Math.PI * 2;
                    double dist = 0.3 + r.nextDouble() * 0.7;
                    capture(b, target, Math.cos(ang) * dist, Math.sin(ang) * dist);
                }
            }
            if (b.frozen) pin(b, target, 0, 0, 0);
        }
    }
}
