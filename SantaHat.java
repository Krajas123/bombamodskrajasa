package pl.twojnick.bombamod;

import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraft.client.render.entity.PlayerEntityRenderer;

/** Wlacznik czapki + rejestracja jej renderowania na graczach. */
public final class SantaHat {
    public static boolean enabled = true;

    private SantaHat() {}

    public static void register() {
        LivingEntityFeatureRendererRegistrationCallback.EVENT.register(
            (entityType, entityRenderer, registrationHelper, context) -> {
                if (entityRenderer instanceof PlayerEntityRenderer playerRenderer) {
                    registrationHelper.register(new SantaHatFeature(playerRenderer));
                }
            });
    }
}
