package com.buuz135.dysoncubeproject.datagen;


import com.buuz135.dysoncubeproject.DCPContent;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.DataGenerator;
import net.minecraft.data.recipes.*;

import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.common.conditions.RegisteredCondition;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.Tags;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import java.util.function.Supplier;

public class DCPRecipesProvider extends RecipeProvider.Runner {

    private final Supplier<List<Block>> blocksToProcess;

    public DCPRecipesProvider(DataGenerator generatorIn, Supplier<List<Block>> blocksToProcess, CompletableFuture<HolderLookup.Provider> registries) {
        super(generatorIn.getPackOutput(), registries);
        this.blocksToProcess = blocksToProcess;
    }

    @Override
    protected RecipeProvider createRecipeProvider(HolderLookup.Provider registries, RecipeOutput output) {
        return new DCPRecipes(registries, output);
    }

    @Override
    public String getName() {
        return "Recipes";
    }

    private static class DCPRecipes extends RecipeProvider {

        protected DCPRecipes(HolderLookup.Provider registries, RecipeOutput output) {
            super(registries, output);
        }

    @Override
    protected void buildRecipes() {
        RecipeOutput consumer = this.output;
        recipe(DCPContent.Blocks.EM_RAILEJECTOR_CONTROLLER.block().get())
                .pattern("DRB")
                .pattern("RCB")
                .pattern("SSS")
                .define('D', Tags.Items.GEMS_DIAMOND)
                .define('R', Tags.Items.DUSTS_REDSTONE)
                .define('B', DCPContent.Items.BEAM.get())
                .define('C', Tags.Items.STORAGE_BLOCKS_COPPER)
                .define('S', Items.SMOOTH_STONE_SLAB)
                .save(consumer);
        recipe(DCPContent.Items.SOLAR_SAIL.get())
                .pattern("GCG")
                .pattern("GCG")
                .pattern("LCL")
                .define('G', Tags.Items.GLASS_PANES_COLORLESS)
                .define('C', Tags.Items.INGOTS_COPPER)
                .define('L', Tags.Items.GEMS_LAPIS)
                .save(consumer);
        recipe(DCPContent.Items.SOLAR_SAIL_PACKAGE.get())
                .pattern("GGG")
                .pattern("GIG")
                .pattern("GGG")
                .define('G', DCPContent.Items.SOLAR_SAIL.get())
                .define('I', Tags.Items.STORAGE_BLOCKS_IRON)
                .save(consumer);
        recipe(DCPContent.Items.BEAM.get(), 2)
                .pattern("NIN")
                .pattern("BIB")
                .pattern("NIN")
                .define('N', Tags.Items.NUGGETS_IRON)
                .define('I', Tags.Items.STORAGE_BLOCKS_IRON)
                .define('B', Items.IRON_BARS)
                .save(consumer);
        recipe(DCPContent.Items.BEAM_PACKAGE.get())
                .pattern(" G ")
                .pattern("GIG")
                .pattern(" G ")
                .define('G', DCPContent.Items.BEAM.get())
                .define('I', Tags.Items.STORAGE_BLOCKS_COPPER)
                .save(consumer);
        recipe(DCPContent.Blocks.RAY_RECEIVER_CONTROLLER.asItem())
                .pattern("SSS")
                .pattern("NBN")
                .pattern("III")
                .define('S', DCPContent.Items.SOLAR_SAIL.get())
                .define('N', Items.SMOOTH_STONE_SLAB)
                .define('I', Tags.Items.STORAGE_BLOCKS_IRON)
                .define('B', DCPContent.Items.BEAM.get())
                .save(consumer);
    }
    
        // 26.1.2 port: replaces Titanium's TitaniumShapedRecipeBuilder, whose define(TagKey) resolves tags through
        // BuiltInRegistries.ITEM (no tags bound during datagen -> "Missing tag c:gems/diamond"). Same output as before:
        // "has_item" unlock criterion from the first ingredient, recipe id = result item id, RegisteredCondition on the result.
        private Shaped recipe(ItemLike result) {
            return recipe(result, 1);
        }

        private Shaped recipe(ItemLike result, int count) {
            return new Shaped(shaped(RecipeCategory.MISC, result, count), result);
        }

        private final class Shaped {
            private final ShapedRecipeBuilder delegate;
            private final ResourceKey<Item> resultKey;
            private boolean criterion;

            private Shaped(ShapedRecipeBuilder delegate, ItemLike result) {
                this.delegate = delegate;
                this.resultKey = ResourceKey.create(Registries.ITEM, BuiltInRegistries.ITEM.getKey(result.asItem()));
            }

            Shaped pattern(String row) {
                delegate.pattern(row);
                return this;
            }

            Shaped define(Character symbol, TagKey<Item> tag) {
                if (!criterion) {
                    criterion = true;
                    delegate.unlockedBy("has_item", has(tag));
                }
                delegate.define(symbol, tag);
                return this;
            }

            Shaped define(Character symbol, ItemLike item) {
                if (!criterion) {
                    criterion = true;
                    delegate.unlockedBy("has_item", has(item));
                }
                delegate.define(symbol, item);
                return this;
            }

            void save(RecipeOutput out) {
                delegate.save(out.withConditions(new RegisteredCondition<>(resultKey)),
                        ResourceKey.create(Registries.RECIPE, resultKey.identifier()));
            }
        }
    }
}
