package com.buuz135.dysoncubeproject.client.render;

import com.buuz135.dysoncubeproject.block.DefaultMultiblockControllerBlock;
import com.buuz135.dysoncubeproject.client.DCPRenderTypes;
import com.buuz135.dysoncubeproject.multiblock.MultiblockStructure;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ExtractBlockOutlineRenderStateEvent;

/**
 * Multiblock placement preview, drawn around the targeted block while holding a multiblock controller.
 * Was a RenderHighlightEvent.Block listener; now the data is extracted in ExtractBlockOutlineRenderStateEvent and drawn
 * by a CustomBlockOutlineRenderer (which never cancels the vanilla outline).
 */
public class HologramRender {

    public static void onExtractOutline(ExtractBlockOutlineRenderStateEvent event) {
        Player player = Minecraft.getInstance().player;
        if (player == null) return;

        // Check if the player is holding a multiblock controller in either hand
        DefaultMultiblockControllerBlock<?> controller = getHeldController(player.getMainHandItem());
        if (controller == null) controller = getHeldController(player.getOffhandItem());
        if (controller == null) return;

        BlockHitResult hit = event.getHitResult();
        BlockPos anchor = hit.getBlockPos().relative(hit.getDirection());

        Level level = event.getLevel();
        MultiblockStructure structure = controller.getMultiblockStructure();
        int sizeX = structure.getSizeX();
        int sizeY = structure.getSizeY();
        int sizeZ = structure.getSizeZ();
        if (sizeX <= 0 || sizeY <= 0 || sizeZ <= 0) return;

        // Controller sits at bottom-center of the structure footprint
        int halfX = sizeX / 2; // floor
        int halfZ = sizeZ / 2; // floor
        BlockPos min = anchor.offset(-halfX, 0, -halfZ);
        BlockPos max = min.offset(sizeX, sizeY, sizeZ);

        boolean valid = structure.validateSpace(level, anchor);

        double eps = 0.0025D;
        double minX = min.getX() - eps;
        double minY = min.getY() - eps;
        double minZ = min.getZ() - eps;
        double maxX = max.getX() + eps;
        double maxY = max.getY() + eps;
        double maxZ = max.getZ() + eps;

        // Hologram color: valid = cyan/teal pulse, invalid = red/orange pulse
        float time = (float) (level.getGameTime() % 2000);
        float s = (float) (0.5 + 0.5 * Math.sin(time * 0.02));
        float r = valid ? (0.2f + 0.3f * (1.0f - s)) : (0.8f + 0.2f * s);
        float g = valid ? (0.9f * s + 0.4f * (1.0f - s)) : (0.2f + 0.2f * (1.0f - s));
        float b = valid ? (0.9f) : (0.1f + 0.2f * (1.0f - s));

        int centerX = min.getX() + halfX;
        int centerY = min.getY();
        int centerZ = min.getZ() + halfZ;

        event.addCustomRenderer((outlineState, bufferSource, pose, translucentPass, levelRenderState) -> {
            // Called once after translucent features and once after translucent terrain: draw once, in the later pass
            if (!translucentPass) return false;
            Vec3 cam = levelRenderState.cameraRenderState.pos;
            pose.pushPose();
            pose.translate(-cam.x, -cam.y, -cam.z);

            // Draw hologram faces with custom shader
            VertexConsumer quad = bufferSource.getBuffer(DCPRenderTypes.HOLOGRAM);
            float faceAlpha = 0.85f; // base alpha; shader modulates further
            // Slight inset to avoid z-fighting with world blocks
            double inset = 0.0025;
            float validParam = valid ? 1.0f : 0.0f;

            drawBoxFaces(pose, quad, validParam, minX + inset, minY + inset + 0.001, minZ + inset, maxX - inset, maxY - inset, maxZ - inset, r, g, b, faceAlpha);

            double cMinX = centerX + 0.002;
            double cMinY = centerY + 0.002;
            double cMinZ = centerZ + 0.002;
            double cMaxX = centerX + 1.0 - 0.002;
            double cMaxY = centerY + 1.0 - 0.002;
            double cMaxZ = centerZ + 1.0 - 0.002;
            float hr = valid ? 0.35f : 1.0f;
            float hg = valid ? 1.0f : 0.35f;
            float hb = valid ? 1.0f : 0.25f;
            float ha = 0.95f;
            drawBoxFaces(pose, quad, validParam, cMinX, cMinY, cMinZ, cMaxX, cMaxY, cMaxZ, hr, hg, hb, ha);

            bufferSource.endBatch(DCPRenderTypes.HOLOGRAM);
            pose.popPose();
            // Never suppress the vanilla outline
            return false;
        });
    }


    private static DefaultMultiblockControllerBlock<?> getHeldController(ItemStack stack) {
        if (stack == null) return null;
        if (stack.getItem() instanceof BlockItem blockItem && blockItem.getBlock() instanceof DefaultMultiblockControllerBlock<?> controller) {
            return controller;
        }
        return null;
    }

    private static void drawBoxFaces(PoseStack pose, VertexConsumer vc, float valid, double minX, double minY, double minZ, double maxX, double maxY, double maxZ, float r, float g, float b, float a) {
        // Bottom (y = minY)
        emit(vc, pose, valid, (float) minX, (float) minY, (float) minZ, r, g, b, a);
        emit(vc, pose, valid, (float) maxX, (float) minY, (float) minZ, r, g, b, a);
        emit(vc, pose, valid, (float) maxX, (float) minY, (float) maxZ, r, g, b, a);
        emit(vc, pose, valid, (float) minX, (float) minY, (float) maxZ, r, g, b, a);
        // Top (y = maxY)
        emit(vc, pose, valid, (float) minX, (float) maxY, (float) minZ, r, g, b, a);
        emit(vc, pose, valid, (float) minX, (float) maxY, (float) maxZ, r, g, b, a);
        emit(vc, pose, valid, (float) maxX, (float) maxY, (float) maxZ, r, g, b, a);
        emit(vc, pose, valid, (float) maxX, (float) maxY, (float) minZ, r, g, b, a);
        // North (z = minZ)
        emit(vc, pose, valid, (float) minX, (float) minY, (float) minZ, r, g, b, a);
        emit(vc, pose, valid, (float) minX, (float) maxY, (float) minZ, r, g, b, a);
        emit(vc, pose, valid, (float) maxX, (float) maxY, (float) minZ, r, g, b, a);
        emit(vc, pose, valid, (float) maxX, (float) minY, (float) minZ, r, g, b, a);
        // South (z = maxZ)
        emit(vc, pose, valid, (float) minX, (float) minY, (float) maxZ, r, g, b, a);
        emit(vc, pose, valid, (float) maxX, (float) minY, (float) maxZ, r, g, b, a);
        emit(vc, pose, valid, (float) maxX, (float) maxY, (float) maxZ, r, g, b, a);
        emit(vc, pose, valid, (float) minX, (float) maxY, (float) maxZ, r, g, b, a);
        // West (x = minX)
        emit(vc, pose, valid, (float) minX, (float) minY, (float) minZ, r, g, b, a);
        emit(vc, pose, valid, (float) minX, (float) minY, (float) maxZ, r, g, b, a);
        emit(vc, pose, valid, (float) minX, (float) maxY, (float) maxZ, r, g, b, a);
        emit(vc, pose, valid, (float) minX, (float) maxY, (float) minZ, r, g, b, a);
        // East (x = maxX)
        emit(vc, pose, valid, (float) maxX, (float) minY, (float) minZ, r, g, b, a);
        emit(vc, pose, valid, (float) maxX, (float) maxY, (float) minZ, r, g, b, a);
        emit(vc, pose, valid, (float) maxX, (float) maxY, (float) maxZ, r, g, b, a);
        emit(vc, pose, valid, (float) maxX, (float) minY, (float) maxZ, r, g, b, a);
    }

    private static void emit(VertexConsumer vc, PoseStack pose, float valid, float x, float y, float z, float r, float g, float b, float a) {
        vc.addVertex(pose.last(), x, y, z).setUv(valid, 0).setColor(r, g, b, a);
    }
}
