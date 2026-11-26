package com.buuz135.dysoncubeproject.client.tile;

import com.buuz135.dysoncubeproject.client.DCPIrisCompat;
import com.buuz135.dysoncubeproject.block.RayReceiverControllerBlock;
import com.buuz135.dysoncubeproject.block.tile.RayReceiverBlockEntity;
import com.buuz135.dysoncubeproject.client.DCPExtraModels;
import com.buuz135.dysoncubeproject.client.DCPRenderTypes;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import com.mojang.blaze3d.vertex.SheetedDecalTextureGenerator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.model.standalone.StandaloneModelKey;

import javax.annotation.Nullable;
import java.util.List;

public class RayReceiverRender implements BlockEntityRenderer<RayReceiverBlockEntity, RayReceiverRender.State> {

    // Holo hex shader parameters (UV0): hex size and "anchor pattern to world" (adds the camera position in the shader)
    private static final float HEX_SIZE = 0.75f;
    private static final float HEX_WORLD_ANCHORED = 1f;

    public static class State extends BlockEntityRenderState {
        public float pitch;
    }

    private static void drawBoxTopFace(PoseStack.Pose pose, VertexConsumer vc, double minX, double minY, double minZ, double maxX, double maxY, double maxZ, float r, float g, float b, float a) {
        // Top (y = maxY)
        emit(vc, pose, (float) minX, (float) maxY, (float) minZ, r, g, b, a);
        emit(vc, pose, (float) minX, (float) maxY, (float) maxZ, r, g, b, a);
        emit(vc, pose, (float) maxX, (float) maxY, (float) maxZ, r, g, b, a);
        emit(vc, pose, (float) maxX, (float) maxY, (float) minZ, r, g, b, a);
    }

    private static void drawBoxSideFace(PoseStack.Pose pose, VertexConsumer vc, double minX, double minY, double minZ, double maxX, double maxY, double maxZ, float r, float g, float b, float a) {

        // North (z = minZ)
        emit(vc, pose, (float) minX, (float) minY, (float) minZ, r, g, b, a);
        emit(vc, pose, (float) minX, (float) maxY, (float) minZ, r, g, b, a);
        emit(vc, pose, (float) maxX, (float) maxY, (float) minZ, r, g, b, a);
        emit(vc, pose, (float) maxX, (float) minY, (float) minZ, r, g, b, a);
        // South (z = maxZ)
        emit(vc, pose, (float) minX, (float) minY, (float) maxZ, r, g, b, a);
        emit(vc, pose, (float) maxX, (float) minY, (float) maxZ, r, g, b, a);
        emit(vc, pose, (float) maxX, (float) maxY, (float) maxZ, r, g, b, a);
        emit(vc, pose, (float) minX, (float) maxY, (float) maxZ, r, g, b, a);
        // West (x = minX)
        emit(vc, pose, (float) minX, (float) minY, (float) minZ, r, g, b, a);
        emit(vc, pose, (float) minX, (float) minY, (float) maxZ, r, g, b, a);
        emit(vc, pose, (float) minX, (float) maxY, (float) maxZ, r, g, b, a);
        emit(vc, pose, (float) minX, (float) maxY, (float) minZ, r, g, b, a);
        // East (x = maxX)
        emit(vc, pose, (float) maxX, (float) minY, (float) minZ, r, g, b, a);
        emit(vc, pose, (float) maxX, (float) maxY, (float) minZ, r, g, b, a);
        emit(vc, pose, (float) maxX, (float) maxY, (float) maxZ, r, g, b, a);
        emit(vc, pose, (float) maxX, (float) minY, (float) maxZ, r, g, b, a);
    }

    private static void emit(VertexConsumer vc, PoseStack.Pose pose, float x, float y, float z, float r, float g, float b, float a) {
        vc.addVertex(pose, x, y, z).setUv(HEX_SIZE, HEX_WORLD_ANCHORED).setColor(r, g, b, a);
    }

    /**
     * Submits one of the standalone block models as solid geometry (was ModelBlockRenderer#renderModel with RenderType.solid()).
     */
    static void submitModel(SubmitNodeCollector collector, PoseStack poseStack, StandaloneModelKey<BlockStateModelPart> key, int light,
                            @Nullable ModelFeatureRenderer.CrumblingOverlay crumbling) {
        BlockStateModelPart part = DCPExtraModels.get(key);
        if (part == null) return;
        collector.submitBlockModel(poseStack, RenderTypes.solidMovingBlock(), List.of(part), BlockModelRenderState.EMPTY_TINTS, light, OverlayTexture.NO_OVERLAY, 0);
        if (crumbling != null) submitCrumbling(collector, poseStack, part, crumbling);
    }

    /**
     * Break-progress crack decal over a model part. submitBlockModel has no crumbling parameter (in 1.21.1 the BE buffer
     * source was wrapped in a crumbling consumer), so this mirrors vanilla's breaking-block path
     * (BlockFeatureRenderer#renderBreakingBlockModelSubmits): the part's quads go through a SheetedDecalTextureGenerator
     * into ModelBakery.DESTROY_TYPES, with the decal anchored to the block entity's camera pose.
     */
    private static void submitCrumbling(SubmitNodeCollector collector, PoseStack poseStack, BlockStateModelPart part, ModelFeatureRenderer.CrumblingOverlay crumbling) {
        int stage = Mth.clamp(crumbling.progress(), 0, ModelBakery.DESTROY_TYPES.size() - 1);
        collector.submitCustomGeometry(poseStack, ModelBakery.DESTROY_TYPES.get(stage), (pose, buffer) -> {
            VertexConsumer decal = new SheetedDecalTextureGenerator(buffer, crumbling.cameraPose(), 1.0F);
            QuadInstance instance = new QuadInstance(); // white, full bright, no overlay
            for (Direction direction : Direction.values()) {
                for (BakedQuad quad : part.getQuads(direction)) decal.putBakedQuad(pose, quad, instance);
            }
            for (BakedQuad quad : part.getQuads(null)) decal.putBakedQuad(pose, quad, instance);
        });
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(RayReceiverBlockEntity blockEntity, State state, float partialTicks, Vec3 cameraPosition, @Nullable ModelFeatureRenderer.CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(blockEntity, state, partialTicks, cameraPosition, breakProgress);
        state.pitch = blockEntity.getCurrentPitch();
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        int light = state.lightCoords;
        poseStack.pushPose();
        submitModel(collector, poseStack, DCPExtraModels.RAY_RECEIVER_BASE, light, state.breakProgress);

        poseStack.translate(0, 2, 0);
        submitModel(collector, poseStack, DCPExtraModels.RAY_RECEIVER_PLATE, light, state.breakProgress);
        poseStack.pushPose();
        poseStack.translate(0, 2, 1);
        poseStack.mulPose(Axis.YP.rotationDegrees(90));
        submitModel(collector, poseStack, DCPExtraModels.RAY_RECEIVER_LENS_STANDS, light, state.breakProgress);

        poseStack.rotateAround(Axis.XP.rotationDegrees(-90), 0, 0.55f, 0.5f);
        poseStack.rotateAround(Axis.XP.rotationDegrees(360 - state.pitch - 180), 0, 0.55f, 0.5f);
        submitModel(collector, poseStack, DCPExtraModels.RAY_RECEIVER_LENS, light, state.breakProgress);

        poseStack.popPose();

        float r = 0.5f, g = 0.9f, b = 0.9f;
        // Under an Iris shader pack our hex GLSL is replaced by the pack's flat textured program, so the 0.85 alpha became an
        // almost opaque, flickering panel (seen in game). Shader path only: light tint, lifted slightly off the dish surface.
        boolean shaderPack = DCPIrisCompat.shaderPackActive();
        float topAlpha = shaderPack ? 0.35f : 0.85f;
        float sideAlpha = shaderPack ? 0.15f : 0.25f;
        double topY = shaderPack ? 0.305 : 0.3;
        collector.submitCustomGeometry(poseStack, DCPRenderTypes.HOLO_HEX, (pose, quad) -> {
            drawBoxTopFace(pose, quad, -1, 0, -1, 2, topY, 2, r, g, b, topAlpha);
            drawBoxSideFace(pose, quad, 0.2499, 0.5, 0.2499, 0.751, 1.75, 0.751, r, g, b, sideAlpha);
        });

        poseStack.popPose();
    }

    @Override
    public AABB getRenderBoundingBox(RayReceiverBlockEntity blockEntity) {
        return RayReceiverControllerBlock.MULTIBLOCK_STRUCTURE.getAABB(blockEntity.getBlockPos());
    }
}
