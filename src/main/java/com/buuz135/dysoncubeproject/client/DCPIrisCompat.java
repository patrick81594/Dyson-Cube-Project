package com.buuz135.dysoncubeproject.client;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.logging.LogUtils;
import net.neoforged.fml.ModList;
import org.slf4j.Logger;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

/**
 * Optional Iris (shader pack) support, all through reflection so there is no compile or runtime dependency.
 * <p>
 * Iris does not use our GLSL: it only draws a custom {@link RenderPipeline} if the mod assigns it to one of Iris's own
 * programs through {@code net.irisshaders.iris.api.v0.IrisApi#assignPipeline(RenderPipeline, IrisProgram)}.
 * Any failure disables the compat and is logged once; it never throws to the caller.
 */
public final class DCPIrisCompat {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String API_CLASS = "net.irisshaders.iris.api.v0.IrisApi";
    private static final String PROGRAM_CLASS = "net.irisshaders.iris.api.v0.IrisProgram";

    private static boolean initialized;
    private static boolean usable;
    private static boolean warned;
    private static Object api;
    private static MethodHandle isShaderPackInUse;
    private static MethodHandle getSunPathRotation;

    private DCPIrisCompat() {
    }

    public static boolean isIrisLoaded() {
        return ModList.get() != null && ModList.get().isLoaded("iris");
    }

    /** Assigns our pipelines to Iris programs. Safe to call more than once (only the first call does anything). */
    public static synchronized void init() {
        if (initialized) return;
        initialized = true;
        if (!isIrisLoaded()) return;
        try {
            Class<?> apiClass = Class.forName(API_CLASS);
            Class<?> programClass = Class.forName(PROGRAM_CLASS);
            MethodHandles.Lookup lookup = MethodHandles.publicLookup();
            api = lookup.findStatic(apiClass, "getInstance", MethodType.methodType(apiClass)).invoke();
            MethodHandle assign = lookup.findVirtual(apiClass, "assignPipeline", MethodType.methodType(void.class, RenderPipeline.class, programClass)).bindTo(api);
            isShaderPackInUse = lookup.findVirtual(apiClass, "isShaderPackInUse", MethodType.methodType(boolean.class)).bindTo(api);
            getSunPathRotation = lookup.findVirtual(apiClass, "getSunPathRotation", MethodType.methodType(float.class)).bindTo(api);

            // Each pipeline may be assigned only once (Iris throws IllegalStateException on a second assignment).
            // Textured sky program; POSITION_TEX_COLOR gives the perfect SKY_TEXTURED_COLOR match.
            assign.invoke(DCPRenderPipelines.HOLO_HEX_SKY_IRIS, enumValue(programClass, "SKY_TEXTURED"));
            usable = true;
            // World effects (block entities): POSITION_TEX_COLOR matches TEXTURED_COLOR perfectly. Other translucent/beam/entity
            // programs use different vertex layouts and would garble our buffers.
            Object textured = enumValue(programClass, "TEXTURED");
            for (RenderPipeline pipeline : new RenderPipeline[]{DCPRenderPipelines.HOLOGRAM, DCPRenderPipelines.HOLO_HEX,
                    DCPRenderPipelines.RAIL_BEAM, DCPRenderPipelines.RAIL_ELECTRIC}) {
                try {
                    assign.invoke(pipeline, textured);
                } catch (Throwable t) {
                    disableWorld(pipeline, t);
                }
            }
            LOGGER.info("Iris compat applied (sky overlay -> SKY_TEXTURED, world effects -> TEXTURED)");
        } catch (Throwable t) {
            disable(t);
        }
    }

    /** True when Iris is present, the compat is working and a shader pack is currently active. */
    public static boolean shaderPackActive() {
        if (!usable) return false;
        try {
            return (boolean) isShaderPackInUse.invoke();
        } catch (Throwable t) {
            disable(t);
            return false;
        }
    }

    /** The active pack's sun path rotation in degrees (the tilt of the sun's arc), 0 if unavailable. */
    public static float sunPathRotation() {
        if (!usable) return 0f;
        try {
            return (float) getSunPathRotation.invoke();
        } catch (Throwable t) {
            disable(t);
            return 0f;
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Object enumValue(Class<?> enumClass, String name) {
        return Enum.valueOf((Class) enumClass, name);
    }

    private static void disableWorld(RenderPipeline pipeline, Throwable t) {
        if (!warned) {
            warned = true;
            LOGGER.warn("Failed to assign {} to an Iris program ({})", pipeline.getLocation(), t.toString());
        }
    }

    private static void disable(Throwable t) {
        usable = false;
        if (!warned) {
            warned = true;
            LOGGER.warn("Failed to apply Iris compatibility, the sun overlay may be invisible with shader packs ({})", t.toString());
        }
    }
}
