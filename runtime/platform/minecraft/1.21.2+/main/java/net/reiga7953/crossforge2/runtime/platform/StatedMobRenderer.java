package net.reiga7953.crossforge2.runtime.platform;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.spi.MobFactory;
import net.reiga7953.crossforge2.spi.MobPose;

import java.util.function.BiConsumer;

/** クライアント専用。{@link CrossForgeMobRenderer} のうち、描く前に写しを取る所。影、火、名札は、親と、それを呼ぶ側が描く。 */
abstract class StatedMobRenderer extends EntityRenderer<CrossForgeMob, StatedMobRenderer.State> {
    static final class State extends EntityRenderState {
        MobPose pose;
        Id texture;
        float scale;
        float shadowScale;
        boolean red;
    }

    private final MobFactory factory;

    StatedMobRenderer(EntityRendererProvider.Context context, MobFactory factory) {
        super(context);
        this.factory = factory;
        shadowRadius = factory.shadow();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(CrossForgeMob mob, State state, float partialTick) {
        super.extractRenderState(mob, state, partialTick);
        state.pose = mob.pose(partialTick);
        state.texture = factory.texture(mob.synced());
        state.scale = mob.getScale();
        state.shadowScale = mob.getScale() * mob.getAgeScale() * mob.stageScale();
        state.red = mob.hurtTime > 0 || mob.deathTime > 0;
    }

    @Override
    protected float getShadowRadius(State state) {
        return super.getShadowRadius(state) * state.shadowScale;
    }

    /** 頂点を書く処理。1.21.9 からは後で呼ばれるので、使う値を先に取り出しておく。 */
    BiConsumer<PoseStack.Pose, VertexConsumer> vertices(State state, int light) {
        MobPose pose = state.pose;
        int overlay = OverlayTexture.pack(0, OverlayTexture.v(state.red));
        return (last, out) -> MobVertices.add(last, out, factory, pose, light, overlay);
    }
}
