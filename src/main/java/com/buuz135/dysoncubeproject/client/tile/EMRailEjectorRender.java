package com.buuz135.dysoncubeproject.client.tile;

import com.buuz135.dysoncubeproject.block.EMRailEjectorControllerBlock;
import com.buuz135.dysoncubeproject.block.tile.EMRailEjectorBlockEntity;
import com.buuz135.dysoncubeproject.client.DCPExtraModels;
import com.buuz135.dysoncubeproject.client.DCPRenderTypes;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import javax.annotation.Nullable;

public class EMRailEjectorRender implements BlockEntityRenderer<EMRailEjectorBlockEntity, EMRailEjectorRender.State> {

    /**
     * Half width (blocks) of the camera-facing quads used for the electric arc segments.
     * The arcs used to be 2-vertex segments pushed into a QUADS buffer; they are now real thin quads.
     */
    private static final float ARC_HALF_WIDTH = 0.024f; // tuned in game (0.012 looked too thin)

    // Jitter for the charging arcs (was level.getRandom() during rendering)
    private final RandomSource random = RandomSource.create();

    public static class State extends BlockEntityRenderState {
        public boolean hasLevel;
        public float yaw;
        public float pitch;
        public long gameTime;
        public float partialTicks;
        public float maxProgress;
        public float progress;
        public float sinceShot;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(EMRailEjectorBlockEntity entity, State state, float partialTicks, Vec3 cameraPosition, @Nullable ModelFeatureRenderer.CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(entity, state, partialTicks, cameraPosition, breakProgress);
        state.yaw = entity.getCurrentYaw();
        state.pitch = entity.getCurrentPitch();
        state.partialTicks = partialTicks;
        state.hasLevel = entity.getLevel() != null;
        if (state.hasLevel) {
            state.gameTime = entity.getLevel().getGameTime();
            state.maxProgress = entity.getProgressBarComponent().getMaxProgress();
            state.progress = entity.getProgressBarComponent().getProgress();
            state.sinceShot = state.gameTime - entity.getLastExecution();
        }
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        int light = state.lightCoords;
        poseStack.pushPose();
        RayReceiverRender.submitModel(collector, poseStack, DCPExtraModels.EM_RAILEJECTOR_BASE, light, state.breakProgress);

        poseStack.translate(0, 2.5, 0);
        poseStack.mulPose(Axis.YP.rotationDegrees(-90));

        poseStack.translate(1, 0, 0);
        poseStack.mulPose(Axis.YP.rotationDegrees(-90));
        poseStack.mulPose(Axis.ZP.rotationDegrees(90));

        // Aim gun by current yaw/pitch
        poseStack.rotateAround(Axis.XP.rotationDegrees(360 - state.yaw), 0, 0.5f, 0.5f);
        poseStack.rotateAround(Axis.ZP.rotationDegrees(360 - state.pitch), 0, 0.5f, 0.5f);

        // Render the gun
        RayReceiverRender.submitModel(collector, poseStack, DCPExtraModels.EM_RAILEJECTOR_GUN, light, state.breakProgress);

        // Futuristic charging effect: electric arcs around the muzzle just before firing
        if (state.hasLevel) {
            long gameTime = state.gameTime;
            float partialTicks = state.partialTicks;
            float period = state.maxProgress; // ticks for full cycle
            float shootWindow = 28f; // ticks we show the projectile
            float chargeWindow = 85f; // ticks before shot used to show electricity
            float t = state.progress;
            // CHARGING ANIMATION
            if (t >= period - chargeWindow) {
                float chargeT = (t - (period - chargeWindow)) / chargeWindow; // 0..1
                float intensity = 0 + (float) Math.pow(chargeT, 3.0); // ramp up

                poseStack.pushPose();
                // Move to muzzle area (approximate) in local gun space
                poseStack.translate(0.12, 0.45, 0.5);

                int segments = 7;
                float baseRadius = 0.62f + 0.05f * (float) Math.sin((gameTime + partialTicks) * 0.2f);
                float jitter = 0.05f;
                int r = 100;
                int g = 200;
                int b = 255;
                int a = Math.min(255, 60 + (int) (195 * intensity));
                float rf = r / 255f, gf = g / 255f, bf = b / 255f, af = a / 255f;

                // Precompute the jittery segments (two endpoints each) forming rough arcs around the barrel (YZ plane circle)
                int rings = (int) Math.ceil(38 * chargeT);
                float[] arcs = new float[rings * segments * 6];
                int idx = 0;
                for (int ring = 0; ring < 38 * chargeT; ring++) {
                    float ringOffsetX = 0.05f * ring; // along barrel
                    for (int i = 0; i < segments; i++) {
                        float seed = i * 17.0f + ring * 31.0f + random.nextFloat() * 6f;
                        float ang = (float) Math.toRadians((i * (360f / segments)) + (float) Math.sin((gameTime + partialTicks + seed) * 0.6f) * 20f);
                        float ang2 = ang + (float) Math.toRadians(10 + (float) Math.sin((gameTime + partialTicks + seed * 1.37f) * 0.9f) * 12f);
                        float rad1 = baseRadius + (float) Math.sin((gameTime + partialTicks + seed) * 0.8f) * jitter;
                        float rad2 = baseRadius + 0.07f + (float) Math.sin((gameTime + partialTicks + seed * 0.77f) * 0.8f) * jitter;

                        float y1 = (float) (Math.cos(ang) * rad1);
                        float z1 = (float) (Math.sin(ang) * rad1);
                        float y2 = (float) (Math.cos(ang2) * rad2);
                        float z2 = (float) (Math.sin(ang2) * rad2);

                        // Slight expansion as it charges
                        float expand = 0.04f * intensity;
                        y1 *= (1.0f + expand);
                        z1 *= (1.0f + expand);
                        y2 *= (1.0f + expand);
                        z2 *= (1.0f + expand);

                        // First point, second point (small advancement along barrel axis)
                        arcs[idx++] = 0.0f + ringOffsetX;
                        arcs[idx++] = y1;
                        arcs[idx++] = z1;
                        arcs[idx++] = 0.12f + ringOffsetX;
                        arcs[idx++] = y2;
                        arcs[idx++] = z2;
                    }
                }
                int arcFloats = idx;
                collector.submitCustomGeometry(poseStack, DCPRenderTypes.RAIL_ELECTRIC, (pose, lines) -> {
                    for (int k = 0; k < arcFloats; k += 6) {
                        emitSegment(lines, pose.pose(), arcs[k], arcs[k + 1], arcs[k + 2], arcs[k + 3], arcs[k + 4], arcs[k + 5], intensity, rf, gf, bf, af);
                    }
                });
                poseStack.popPose();
            }

            t = state.sinceShot;
            //AFTER SHOOTING ANIMATION
            float progress = t / shootWindow; // 0..1
            if (t > 0 && t < shootWindow) {
                // 1) Rail beam: bright cross-shaped beam along barrel
                poseStack.pushPose();
                // Muzzle location approximation in local gun space
                poseStack.translate(0.12, 0.45, 0.5);

                float beamLen = 160.0f * ((2.0f - progress * 2)); // very long
                float halfW = 0.10f + 0.06f * (1.0f - progress); // width tapers over time
                // Peak at start, decay over window
                float beamIntensity = 1.2f * (1.0f - progress);
                collector.submitCustomGeometry(poseStack, DCPRenderTypes.RAIL_BEAM, (pose, beam) -> {
                    float r = 0.9f, g = 1.0f, b = 1.0f, a = 1.0f;
                    // Quad 1: vertical ribbon (vary Y, Z=0)
                    // order CCW for front face; culling disabled anyway
                    beam.addVertex(pose, 0.0f, -halfW, 0.0f).setUv(beamIntensity, 0).setColor(r, g, b, a);
                    beam.addVertex(pose, beamLen, -halfW, 0.0f).setUv(beamIntensity, 0).setColor(r, g, b, a);
                    beam.addVertex(pose, beamLen, halfW, 0.0f).setUv(beamIntensity, 0).setColor(r, g, b, a);
                    beam.addVertex(pose, 0.0f, halfW, 0.0f).setUv(beamIntensity, 0).setColor(r, g, b, a);

                    // Quad 2: horizontal ribbon (vary Z, Y=0)
                    beam.addVertex(pose, 0.0f, 0.0f, -halfW).setUv(beamIntensity, 0).setColor(r, g, b, a);
                    beam.addVertex(pose, beamLen, 0.0f, -halfW).setUv(beamIntensity, 0).setColor(r, g, b, a);
                    beam.addVertex(pose, beamLen, 0.0f, halfW).setUv(beamIntensity, 0).setColor(r, g, b, a);
                    beam.addVertex(pose, 0.0f, 0.0f, halfW).setUv(beamIntensity, 0).setColor(r, g, b, a);
                });

                poseStack.popPose();
            }

            // 2) Shockwave ring at the muzzle for first few ticks
            float shockDur = 6.0f;
            if (t > 0 && t < shockDur) {
                poseStack.pushPose();
                poseStack.translate(0.12, 0.45, 0.5);
                float radius = 0.2f + 0.9f * (t / shockDur);
                collector.submitCustomGeometry(poseStack, DCPRenderTypes.RAIL_ELECTRIC, (pose, lines) -> {
                    int segs = 32;
                    float rf = 1.0f, gf = 1.0f, bf = 1.0f, af = 1.0f;
                    for (int depth = 0; depth < 7; depth++) {
                        for (int i = 0; i < segs; i++) {
                            double a0 = (Math.PI * 2 * i) / segs;
                            double a1 = (Math.PI * 2 * (i + 1)) / segs;
                            float y0 = (float) (Math.cos(a0) * radius);
                            float z0 = (float) (Math.sin(a0) * radius);
                            float y1 = (float) (Math.cos(a1) * radius);
                            float z1 = (float) (Math.sin(a1) * radius);
                            emitSegment(lines, pose.pose(), depth * 0.5f, y0, z0, depth * 0.5f, y1, z1, 1.0f, rf, gf, bf, af);
                        }
                    }
                });
                poseStack.popPose();
            }

            // Render a small projectile cube shooting out periodically
            if (t > 0 && t < shootWindow) {

                float distance = 0.5f + progress * 1000f; // blocks from muzzle
                poseStack.pushPose();
                // Move to muzzle area (approximate) in local gun space
                poseStack.translate(0.75, -0.1, 0);
                // Move forward along barrel direction (local +X)
                poseStack.translate(distance, 0, 0);
                // Render small cube projectile
                RayReceiverRender.submitModel(collector, poseStack, DCPExtraModels.EM_RAILEJECTOR_PROJECTILE, light, state.breakProgress);

                // Additive glow sprite using rail beam shader
                collector.submitCustomGeometry(poseStack, DCPRenderTypes.RAIL_BEAM, (pose, glow) -> {
                    float glowIntensity = 1.2f;
                    float s = 0.18f; // half size
                    float r = 0.9f, g = 1.0f, b = 1.0f, a = 1.0f;
                    // Two tiny cross quads centered at the projectile
                    glow.addVertex(pose, -s, -s, 0.0f).setUv(glowIntensity, 0).setColor(r, g, b, a);
                    glow.addVertex(pose, s, -s, 0.0f).setUv(glowIntensity, 0).setColor(r, g, b, a);
                    glow.addVertex(pose, s, s, 0.0f).setUv(glowIntensity, 0).setColor(r, g, b, a);
                    glow.addVertex(pose, -s, s, 0.0f).setUv(glowIntensity, 0).setColor(r, g, b, a);

                    glow.addVertex(pose, -s, 0.0f, -s).setUv(glowIntensity, 0).setColor(r, g, b, a);
                    glow.addVertex(pose, s, 0.0f, -s).setUv(glowIntensity, 0).setColor(r, g, b, a);
                    glow.addVertex(pose, s, 0.0f, s).setUv(glowIntensity, 0).setColor(r, g, b, a);
                    glow.addVertex(pose, -s, 0.0f, s).setUv(glowIntensity, 0).setColor(r, g, b, a);
                });

                poseStack.popPose();
            }
        }

        poseStack.popPose();
    }

    /**
     * Emits one electric arc segment (local points 1 and 2) as a thin quad facing the camera.
     * The level pose stack is camera-relative with no view rotation, so the camera sits at the origin of the transformed space.
     * UV0.x carries the intensity, UV0.y the seed source the shader used to derive from the (transformed) endpoint YZ.
     */
    private static void emitSegment(VertexConsumer vc, Matrix4f pose, float x1, float y1, float z1, float x2, float y2, float z2,
                                    float intensity, float r, float g, float b, float a) {
        Vector3f p1 = pose.transformPosition(x1, y1, z1, new Vector3f());
        Vector3f p2 = pose.transformPosition(x2, y2, z2, new Vector3f());
        Vector3f dir = new Vector3f(p2).sub(p1);
        Vector3f view = new Vector3f(p1).add(p2).mul(0.5f);
        Vector3f side = dir.cross(view, new Vector3f());
        if (side.lengthSquared() < 1.0e-12f) return;
        side.normalize(ARC_HALF_WIDTH);
        float seed1 = p1.y * 12.9898f + p1.z * 78.233f;
        float seed2 = p2.y * 12.9898f + p2.z * 78.233f;
        vc.addVertex(p1.x - side.x, p1.y - side.y, p1.z - side.z).setUv(intensity, seed1).setColor(r, g, b, a);
        vc.addVertex(p2.x - side.x, p2.y - side.y, p2.z - side.z).setUv(intensity, seed2).setColor(r, g, b, a);
        vc.addVertex(p2.x + side.x, p2.y + side.y, p2.z + side.z).setUv(intensity, seed2).setColor(r, g, b, a);
        vc.addVertex(p1.x + side.x, p1.y + side.y, p1.z + side.z).setUv(intensity, seed1).setColor(r, g, b, a);
    }

    @Override
    public AABB getRenderBoundingBox(EMRailEjectorBlockEntity blockEntity) {
        return EMRailEjectorControllerBlock.MULTIBLOCK_STRUCTURE.getAABB(blockEntity.getBlockPos());
    }
}
