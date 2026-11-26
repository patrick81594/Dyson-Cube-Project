package com.buuz135.dysoncubeproject.block.tile;

import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import com.buuz135.dysoncubeproject.client.DCPClientHooks;

import com.buuz135.dysoncubeproject.block.DefaultMultiblockControllerBlock;
import com.hrznstudio.titanium.annotation.Save;
import com.hrznstudio.titanium.block.BasicTileBlock;
import com.hrznstudio.titanium.block.tile.BasicTile;
import com.hrznstudio.titanium.block.tile.ITickableBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.BlockDestructionProgress;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;

public class MultiblockStructureBlockEntity extends BasicTile<MultiblockStructureBlockEntity> implements ITickableBlockEntity<MultiblockStructureBlockEntity> {

    @Save
    private BlockPos controllerPos;

    // Transient cache for this placeholder block's split shape
    private VoxelShape cachedShape;

    public MultiblockStructureBlockEntity(BasicTileBlock<MultiblockStructureBlockEntity> base, BlockEntityType<?> blockEntityType, BlockPos pos, BlockState state) {
        super(base, blockEntityType, pos, state);
    }

    public BlockPos getControllerPos() {
        return controllerPos;
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (controllerPos != null && this.level != null && this.level.getBlockState(controllerPos).getBlock() instanceof DefaultMultiblockControllerBlock<?>) {
            this.level.destroyBlock(controllerPos, true);
        }
    }

    @Override
    public void clientTick(Level level, BlockPos pos, BlockState state, MultiblockStructureBlockEntity blockEntity) {
        if (controllerPos != null && level.isClientSide()) {
            DCPClientHooks.forwardDestroyProgress(pos, controllerPos);
        }
    }

    @Override
    public InteractionResult onActivated(Player player, InteractionHand hand, Direction facing, double hitX, double hitY, double hitZ) {
        if (controllerPos != null && this.level.getBlockEntity(controllerPos) instanceof BasicTile<?> controller) {
            return controller.onActivated(player, hand, facing, hitX, hitY, hitZ);
        }
        return super.onActivated(player, hand, facing, hitX, hitY, hitZ);
    }

    public void setControllerPos(BlockPos controllerPos) {
        this.controllerPos = controllerPos;
        // Invalidate cached shape when controller changes
        this.cachedShape = null;
        markForUpdate();
    }

    public VoxelShape getCachedShape() {
        return cachedShape;
    }

    public void setCachedShape(VoxelShape cachedShape) {
        this.cachedShape = cachedShape;
    }

    // 26.1.2 port: Titanium 4.0.17's BasicTile#getUpdatePacket writes the @Save fields at the top level of the tag, but
    // BasicTile#loadAdditional only reads them from "TitaniumData" (and Titanium no longer overrides onDataPacket), so
    // block updates (markForUpdate) never reached the client. Use the chunk-load update tag, which contains "TitaniumData".
    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
