package com.buuz135.dysoncubeproject.client.render;

import com.buuz135.dysoncubeproject.Config;
import com.buuz135.dysoncubeproject.client.DCPIrisCompat;
import com.buuz135.dysoncubeproject.client.DCPRenderTypes;
import com.buuz135.dysoncubeproject.world.ClientDysonSphere;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

public class SkyRender {

    // Holo hex shader parameters (UV0): hex size, and 0 = pattern anchored to the raw (sky local) position, no camera offset
    private static final float HEX_SIZE = 25f;
    private static final float HEX_WORLD_ANCHORED = 0f;

    public static void onAfterSky(RenderLevelStageEvent.AfterSky event) {
        // Drawn after vanilla sky (sun/moon) so we render "on top of the sun"
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.level.isRainingAt(mc.player.getOnPos())) return;

        var subscribedTo = ClientDysonSphere.DYSON_SPHERE_PROGRESS.getSubscribedPlayers().getOrDefault(mc.player.getStringUUID(), mc.player.getStringUUID());
        var sphere = ClientDysonSphere.DYSON_SPHERE_PROGRESS.getSpheres().getOrDefault(subscribedTo, null);

        if (sphere == null) return;
        var progress = (float) sphere.getProgress();
        if (Config.SHOW_AT_MAX_PROGRESS) progress = 1f;

        var skyState = event.getLevelRenderState().skyRenderState;
        // The AfterSky event has no pose stack; the camera rotation is already on RenderSystem's model-view stack (like vanilla sky rendering)
        PoseStack pose = new PoseStack();
        MultiBufferSource.BufferSource buffer = mc.renderBuffers().bufferSource();

        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-90.0F));
        // Iris tilts the sun's arc by the pack's sunPathRotation at this point of the chain (after YP(-90), before the sun angle)
        boolean shaderPack = DCPIrisCompat.shaderPackActive();
        if (shaderPack) pose.mulPose(Axis.ZP.rotationDegrees(DCPIrisCompat.sunPathRotation()));
        pose.mulPose(Axis.XP.rotationDegrees(90));
        // Same angle the vanilla sun uses (was level.getTimeOfDay(partialTick) * 360 degrees)
        pose.mulPose(Axis.XP.rotation(skyState.sunAngle));

        pose.translate(-30.0f, 0.0f, -310.0f);

        // Build a square in local XY plane; shader expects half-extent ~30 (it divides by 60.0 for UV)
        float s = 30.0f;
        float r = 0.5f, g = 0.9f, b = 0.9f, a = 0.7f;
        // Under a shader pack only the flat vertex colour survives (our GLSL normally brightens it a lot), and the pack's
        // sky blending washed the 0.7 alpha out ("mostly transparent" in game) -> full alpha on the Iris path only.
        if (shaderPack) a = 1.0f;
        a *= skyState.rainBrightness; // 1 - rain level

        // With a shader pack the pack's textured sky program draws this (flat colour, sampling a white texture), otherwise our GLSL
        RenderType renderType = shaderPack ? DCPRenderTypes.HOLO_HEX_SKY_IRIS : DCPRenderTypes.HOLO_HEX_SKY;
        VertexConsumer vc = buffer.getBuffer(renderType);

        // Quad (counter-clockwise) at z=0 in local space after transformations
        emit(vc, pose, 0, s, 0.0f, r, g, b, a);
        emit(vc, pose, s * 2 * progress, s, 0.0f, r, g, b, a);
        emit(vc, pose, s * 2 * progress, -s, 0.0f, r, g, b, a);
        emit(vc, pose, 0, -s, 0.0f, r, g, b, a);

        pose.popPose();

        // Flush this render type so it draws now, inside the sky pass
        buffer.endBatch(renderType);
    }

    private static void emit(VertexConsumer vc, PoseStack pose, float x, float y, float z, float r, float g, float b, float a) {
        vc.addVertex(pose.last(), x, y, z).setUv(HEX_SIZE, HEX_WORLD_ANCHORED).setColor(r, g, b, a);
    }

}
