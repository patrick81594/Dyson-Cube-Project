package com.buuz135.dysoncubeproject.client;

import com.buuz135.dysoncubeproject.DysonCubeProject;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;

import java.util.List;

/**
 * Render pipelines for the mod's custom shaders (replaces the 1.21.1 ShaderInstance + shader json setup).
 * <p>
 * Custom per-draw uniforms are not possible through RenderType draws (only the built-in UBOs are bound), so:
 * time and camera position come from the vanilla {@code Globals} UBO, and per-instance parameters
 * (valid flag, hex size, intensity, ...) are passed per vertex in {@code UV0}.
 */
public class DCPRenderPipelines {

    // Old shader json blend was src_alpha / one_minus_src_alpha; old RenderType: LEQUAL depth test, no depth write, no cull
    public static final RenderPipeline HOLOGRAM = translucent("hologram", "hologram", BlendFunction.TRANSLUCENT, true);
    public static final RenderPipeline HOLO_HEX = translucent("holo_hex", "holo_hex", BlendFunction.TRANSLUCENT, true);
    // Sky variant: no depth state, like the vanilla celestial pipelines
    public static final RenderPipeline HOLO_HEX_SKY = translucent("holo_hex_sky", "holo_hex", BlendFunction.TRANSLUCENT, false);
    // Only used while an Iris shader pack is active (see DCPIrisCompat): same as HOLO_HEX_SKY, plus Sampler0 so the pack's
    // textured sky program has a texture to sample. Iris replaces our GLSL, so the sampler is unused when shaders are off.
    public static final RenderPipeline HOLO_HEX_SKY_IRIS = RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET, RenderPipelines.GLOBALS_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath(DysonCubeProject.MODID, "pipeline/holo_hex_sky_iris"))
            .withVertexShader(Identifier.fromNamespaceAndPath(DysonCubeProject.MODID, "core/holo_hex"))
            .withFragmentShader(Identifier.fromNamespaceAndPath(DysonCubeProject.MODID, "core/holo_hex"))
            .withSampler("Sampler0")
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withCull(false)
            .withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS)
            .build();
    // Old shader json blend was src_alpha / one (additive) == BlendFunction.LIGHTNING
    public static final RenderPipeline RAIL_BEAM = translucent("rail_beam", "rail_beam", BlendFunction.LIGHTNING, true);
    public static final RenderPipeline RAIL_ELECTRIC = translucent("rail_electric", "rail_electric", BlendFunction.LIGHTNING, true);

    public static final List<RenderPipeline> ALL = List.of(HOLOGRAM, HOLO_HEX, HOLO_HEX_SKY, RAIL_BEAM, RAIL_ELECTRIC);

    private static RenderPipeline translucent(String name, String shader, BlendFunction blend, boolean depthTest) {
        var shaderId = Identifier.fromNamespaceAndPath(DysonCubeProject.MODID, "core/" + shader);
        var builder = RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET, RenderPipelines.GLOBALS_SNIPPET)
                .withLocation(Identifier.fromNamespaceAndPath(DysonCubeProject.MODID, "pipeline/" + name))
                .withVertexShader(shaderId)
                .withFragmentShader(shaderId)
                .withColorTargetState(new ColorTargetState(blend))
                .withCull(false)
                .withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS);
        if (depthTest) {
            builder.withDepthStencilState(new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, false));
        }
        // With Iris installed the pack's textured program replaces our GLSL and samples Sampler0 (a white texture is bound by
        // DCPRenderTypes). Without Iris nothing changes. Our own GLSL ignores the sampler.
        if (DCPIrisCompat.isIrisLoaded()) builder.withSampler("Sampler0");
        return builder.build();
    }

    public static void register(RegisterRenderPipelinesEvent event) {
        ALL.forEach(event::registerPipeline);
        if (DCPIrisCompat.isIrisLoaded()) event.registerPipeline(HOLO_HEX_SKY_IRIS);
    }
}
