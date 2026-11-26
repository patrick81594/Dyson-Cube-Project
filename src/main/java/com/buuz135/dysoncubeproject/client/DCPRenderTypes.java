package com.buuz135.dysoncubeproject.client;

import com.buuz135.dysoncubeproject.DysonCubeProject;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.resources.Identifier;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;

/**
 * Render types for the mod's custom pipelines. All of them are translucent (sorted on upload) and use
 * {@link com.mojang.blaze3d.vertex.DefaultVertexFormat#POSITION_TEX_COLOR}, where UV0 carries the per-instance shader parameters.
 */
public class DCPRenderTypes {

    /** UV0 = (valid ? 1 : 0, unused) */
    public static final RenderType HOLOGRAM = create("dysoncubeproject_hologram", DCPRenderPipelines.HOLOGRAM);
    /** UV0 = (hex size, camera offset weight: 1 = world anchored) */
    public static final RenderType HOLO_HEX = create("dysoncubeproject_holo_hex", DCPRenderPipelines.HOLO_HEX);
    /** Same as {@link #HOLO_HEX} but without depth testing, for the sky pass */
    public static final RenderType HOLO_HEX_SKY = create("dysoncubeproject_holo_hex_sky", DCPRenderPipelines.HOLO_HEX_SKY);
    /** Sky overlay while an Iris shader pack is active: samples a plain white texture on Sampler0 (the pack's program output is texture * vertex color) */
    public static final RenderType HOLO_HEX_SKY_IRIS = RenderType.create("dysoncubeproject_holo_hex_sky_iris",
            RenderSetup.builder(DCPRenderPipelines.HOLO_HEX_SKY_IRIS)
                    .withTexture("Sampler0", Identifier.fromNamespaceAndPath(DysonCubeProject.MODID, "textures/misc/white.png"))
                    .sortOnUpload().createRenderSetup());
    /** UV0 = (intensity, unused) */
    public static final RenderType RAIL_BEAM = create("dysoncubeproject_rail_beam", DCPRenderPipelines.RAIL_BEAM);
    /** UV0 = (intensity, seed source) */
    public static final RenderType RAIL_ELECTRIC = create("dysoncubeproject_rail_electric_lines", DCPRenderPipelines.RAIL_ELECTRIC);

    private static RenderType create(String name, RenderPipeline pipeline) {
        var setup = RenderSetup.builder(pipeline);
        // Matches the Sampler0 added to the pipelines when Iris is installed (see DCPRenderPipelines#translucent)
        if (DCPIrisCompat.isIrisLoaded()) setup = setup.withTexture("Sampler0", Identifier.fromNamespaceAndPath(DysonCubeProject.MODID, "textures/misc/white.png"));
        return RenderType.create(name, setup.sortOnUpload().createRenderSetup());
    }
}
