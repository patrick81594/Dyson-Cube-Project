package com.buuz135.dysoncubeproject.datagen;


import com.buuz135.dysoncubeproject.DCPContent;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.ModelProvider;
import net.minecraft.client.data.models.model.ItemModelUtils;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

import java.util.List;
import java.util.stream.Stream;

public class DCPBlockstateProvider extends ModelProvider {

    public DCPBlockstateProvider(PackOutput output, String modid) {
        super(output, modid);
    }

    private static List<Block> blocks() {
        return List.of(DCPContent.Blocks.MULTIBLOCK_STRUCTURE.block().get(), DCPContent.Blocks.EM_RAILEJECTOR_CONTROLLER.block().get(), DCPContent.Blocks.RAY_RECEIVER_CONTROLLER.block().get());
    }

    private static List<Item> handModeledItems() {
        return List.of(DCPContent.Blocks.EM_RAILEJECTOR_CONTROLLER.asItem(), DCPContent.Blocks.RAY_RECEIVER_CONTROLLER.asItem(),
                DCPContent.Items.BEAM.get(), DCPContent.Items.BEAM_PACKAGE.get(), DCPContent.Items.SOLAR_SAIL.get(), DCPContent.Items.SOLAR_SAIL_PACKAGE.get());
    }

    @Override
    protected Stream<? extends Holder<Block>> getKnownBlocks() {
        return blocks().stream().map(Block::builtInRegistryHolder);
    }

    @Override
    protected Stream<? extends Holder<Item>> getKnownItems() {
        return Stream.concat(Stream.of(DCPContent.Blocks.MULTIBLOCK_STRUCTURE.asItem()), handModeledItems().stream()).map(Item::builtInRegistryHolder);
    }

    @Override
    protected void registerModels(BlockModelGenerators blockModels, ItemModelGenerators itemModels) {
        // Models are hand-written in src/main/resources; only the blockstate/item definitions are generated.
        for (Block block : blocks()) {
            blockModels.blockStateOutput.accept(BlockModelGenerators.createSimpleBlock(block, BlockModelGenerators.plainVariant(getModel(block))));
        }
        // multiblock_structure has no hand-written item model, the default (block model) is used for it
        for (Item item : handModeledItems()) {
            Identifier id = BuiltInRegistries.ITEM.getKey(item);
            blockModels.itemModelOutput.accept(item, ItemModelUtils.plainModel(Identifier.fromNamespaceAndPath(id.getNamespace(), "item/" + id.getPath())));
        }
    }

    public static Identifier getModel(Block block) {
        return Identifier.fromNamespaceAndPath(BuiltInRegistries.BLOCK.getKey(block).getNamespace(), "block/" + BuiltInRegistries.BLOCK.getKey(block).getPath());
    }
}
