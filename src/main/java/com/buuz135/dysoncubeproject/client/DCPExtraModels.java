package com.buuz135.dysoncubeproject.client;

import com.buuz135.dysoncubeproject.DysonCubeProject;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.standalone.SimpleUnbakedStandaloneModel;
import net.neoforged.neoforge.client.model.standalone.StandaloneModelKey;
import javax.annotation.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;

public class DCPExtraModels {

    private static final Map<StandaloneModelKey<BlockStateModelPart>, Identifier> MODELS = new LinkedHashMap<>();

    public static final StandaloneModelKey<BlockStateModelPart> EM_RAILEJECTOR_GUN = key("block/em_railejector_gun");
    public static final StandaloneModelKey<BlockStateModelPart> EM_RAILEJECTOR_BASE = key("block/em_railejector_base");
    public static final StandaloneModelKey<BlockStateModelPart> EM_RAILEJECTOR_PROJECTILE = key("block/em_railejector_projectile");

    public static final StandaloneModelKey<BlockStateModelPart> RAY_RECEIVER_BASE = key("block/ray_receiver_base");
    public static final StandaloneModelKey<BlockStateModelPart> RAY_RECEIVER_PLATE = key("block/ray_receiver_plate");
    public static final StandaloneModelKey<BlockStateModelPart> RAY_RECEIVER_LENS = key("block/ray_receiver_lens");
    public static final StandaloneModelKey<BlockStateModelPart> RAY_RECEIVER_LENS_STANDS = key("block/ray_receiver_lens_stands");

    private static StandaloneModelKey<BlockStateModelPart> key(String path) {
        var id = Identifier.fromNamespaceAndPath(DysonCubeProject.MODID, path);
        var key = new StandaloneModelKey<BlockStateModelPart>(id::toString);
        MODELS.put(key, id);
        return key;
    }

    public static void register(ModelEvent.RegisterStandalone event) {
        MODELS.forEach((key, id) -> event.register(key, SimpleUnbakedStandaloneModel.simpleModelWrapper(id)));
    }

    @Nullable
    public static BlockStateModelPart get(StandaloneModelKey<BlockStateModelPart> key) {
        return Minecraft.getInstance().getModelManager().getStandaloneModel(key);
    }
}
