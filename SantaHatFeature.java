package pl.twojnick.bombamod;

import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;

/** Czapka Mikolaja rysowana z kilku szescianow (tekstury welny z gry). */
public class SantaHatFeature extends FeatureRenderer<PlayerEntityRenderState, PlayerEntityModel> {
    private static final Identifier RED = Identifier.ofVanilla("textures/block/red_wool.png");
    private static final Identifier WHITE = Identifier.ofVanilla("textures/block/white_wool.png");

    public SantaHatFeature(FeatureRendererContext<PlayerEntityRenderState, PlayerEntityModel> context) {
        super(context);
    }

    @Override
    public void render(MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light,
                       PlayerEntityRenderState state, float limbAngle, float limbDistance) {
        if (!SantaHat.enabled) return;

        matrices.push();
        this.getContextModel().getHead().rotate(matrices);
        MatrixStack.Entry e = matrices.peek();

        // czerwony stozek opadajacy do tylu (wspolrzedne w pikselach modelu, y w gore = minus)
        VertexConsumer red = vertexConsumers.getBuffer(RenderLayer.getEntityCutoutNoCull(RED));
        box(e, red, light, -3.8f, -10.6f, -3.8f, 3.8f, -8.4f, 3.8f);
        box(e, red, light, -3.1f, -12.4f, -2.2f, 3.1f, -10.6f, 4.0f);
        box(e, red, light, -2.4f, -13.8f, -0.8f, 2.4f, -12.4f, 4.0f);
        box(e, red, light, -1.8f, -13.6f, 1.6f, 1.8f, -11.8f, 5.2f);
        box(e, red, light, -1.5f, -12.0f, 3.6f, 1.5f, -10.0f, 6.4f);

        // bialy brzeg i pompon
        VertexConsumer white = vertexConsumers.getBuffer(RenderLayer.getEntityCutoutNoCull(WHITE));
        box(e, white, light, -4.5f, -9.0f, -4.5f, 4.5f, -7.2f, 4.5f);
        box(e, white, light, -1.7f, -10.6f, 5.4f, 1.7f, -7.2f, 8.8f);

        matrices.pop();
    }

    private static void box(MatrixStack.Entry e, VertexConsumer vc, int light,
                            float ax, float ay, float az, float bx, float by, float bz) {
        float x0 = ax / 16f, y0 = ay / 16f, z0 = az / 16f;
        float x1 = bx / 16f, y1 = by / 16f, z1 = bz / 16f;
        // gora (w przestrzeni modelu y rosnie w dol)
        quad(e, vc, light, 0, -1, 0, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1);
        // dol
        quad(e, vc, light, 0, 1, 0, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0);
        // przod
        quad(e, vc, light, 0, 0, -1, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0);
        // tyl
        quad(e, vc, light, 0, 0, 1, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1);
        // lewo
        quad(e, vc, light, -1, 0, 0, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0);
        // prawo
        quad(e, vc, light, 1, 0, 0, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1);
    }

    private static void quad(MatrixStack.Entry e, VertexConsumer vc, int light,
                             float nx, float ny, float nz,
                             float ax, float ay, float az, float bx, float by, float bz,
                             float cx, float cy, float cz, float dx, float dy, float dz) {
        Matrix4f m = e.getPositionMatrix();
        vc.vertex(m, ax, ay, az).color(255, 255, 255, 255).texture(0f, 0f)
            .overlay(OverlayTexture.DEFAULT_UV).light(light).normal(e, nx, ny, nz);
        vc.vertex(m, bx, by, bz).color(255, 255, 255, 255).texture(1f, 0f)
            .overlay(OverlayTexture.DEFAULT_UV).light(light).normal(e, nx, ny, nz);
        vc.vertex(m, cx, cy, cz).color(255, 255, 255, 255).texture(1f, 1f)
            .overlay(OverlayTexture.DEFAULT_UV).light(light).normal(e, nx, ny, nz);
        vc.vertex(m, dx, dy, dz).color(255, 255, 255, 255).texture(0f, 1f)
            .overlay(OverlayTexture.DEFAULT_UV).light(light).normal(e, nx, ny, nz);
    }
}
