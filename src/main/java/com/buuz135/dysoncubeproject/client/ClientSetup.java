package com.buuz135.dysoncubeproject.client;

import com.buuz135.dysoncubeproject.DCPAttachments;
import com.buuz135.dysoncubeproject.DCPContent;
import com.buuz135.dysoncubeproject.block.tile.EMRailEjectorBlockEntity;
import com.buuz135.dysoncubeproject.block.tile.RayReceiverBlockEntity;
import com.buuz135.dysoncubeproject.client.render.HologramRender;
import com.buuz135.dysoncubeproject.client.render.SkyRender;
import com.buuz135.dysoncubeproject.client.tile.EMRailEjectorRender;
import com.buuz135.dysoncubeproject.client.tile.RayReceiverRender;
import com.hrznstudio.titanium.event.handler.EventManager;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ExtractBlockOutlineRenderStateEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

public class ClientSetup {

    public static void init() {
        EventManager.forge(ExtractBlockOutlineRenderStateEvent.class).process(HologramRender::onExtractOutline).subscribe();
        EventManager.forge(RenderLevelStageEvent.AfterSky.class).process(SkyRender::onAfterSky).subscribe();
        EventManager.mod(RegisterRenderPipelinesEvent.class).process(DCPRenderPipelines::register).subscribe();
        EventManager.mod(FMLClientSetupEvent.class).process(event -> event.enqueueWork(DCPIrisCompat::init)).subscribe();
        EventManager.mod(ModelEvent.RegisterStandalone.class).process(DCPExtraModels::register).subscribe();
        EventManager.mod(EntityRenderersEvent.RegisterRenderers.class).process(event -> {
            event.registerBlockEntityRenderer((BlockEntityType<? extends EMRailEjectorBlockEntity>) DCPContent.Blocks.EM_RAILEJECTOR_CONTROLLER.type().get(), context -> new EMRailEjectorRender());
            event.registerBlockEntityRenderer((BlockEntityType<? extends RayReceiverBlockEntity>) DCPContent.Blocks.RAY_RECEIVER_CONTROLLER.type().get(), context -> new RayReceiverRender());
        }).subscribe();
        EventManager.forge(ItemTooltipEvent.class).process(itemTooltipEvent -> {
            var stack = itemTooltipEvent.getItemStack();
            if (stack.getOrDefault(DCPAttachments.SOLAR_SAIL, 0) > 0) {
                itemTooltipEvent.getToolTip().add(Component.translatable("tooltip.dysoncubeproject.contains_solar_sails", stack.getOrDefault(DCPAttachments.SOLAR_SAIL, 0))
                        .withColor(DCPContent.CYAN_COLOR));
            }
            if (stack.getOrDefault(DCPAttachments.BEAM, 0) > 0) {
                itemTooltipEvent.getToolTip().add(Component.translatable("tooltip.dysoncubeproject.contains_beams", stack.getOrDefault(DCPAttachments.BEAM, 0))
                        .withColor(DCPContent.CYAN_COLOR));
            }
            if (stack.is(DCPContent.Blocks.EM_RAILEJECTOR_CONTROLLER.asItem())) {
                itemTooltipEvent.getToolTip().add(Component.translatable("tooltip.dysoncubeproject.power_optional")
                        .withColor(DCPContent.CYAN_COLOR));
            }
        }).subscribe();
    }
}
