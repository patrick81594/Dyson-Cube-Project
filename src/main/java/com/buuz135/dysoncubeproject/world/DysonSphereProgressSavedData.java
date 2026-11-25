package com.buuz135.dysoncubeproject.world;


import com.buuz135.dysoncubeproject.DysonCubeProject;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.HashMap;

public class DysonSphereProgressSavedData extends SavedData {

    public static final String ID = "dyson_sphere_progress";

    // TODO(port): SavedData now needs a SavedDataType (codec); storage path changes to data/dysoncubeproject/dyson_sphere_progress.dat so old saves are not migrated.
    public static final SavedDataType<DysonSphereProgressSavedData> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(DysonCubeProject.MODID, ID),
            level -> new DysonSphereProgressSavedData(),
            level -> CompoundTag.CODEC.xmap(
                    tag -> DysonSphereProgressSavedData.load(level.registryAccess(), tag),
                    data -> data.save(new CompoundTag(), level.registryAccess())));

    private HashMap<String, DysonSphereStructure> spheres;
    private HashMap<String, String> subscribedPlayers;

    public DysonSphereProgressSavedData() {
        super();
        this.spheres = new HashMap<>();
        this.subscribedPlayers = new HashMap<>();
    }

    public static DysonSphereProgressSavedData get(Level level) {
        if (level instanceof ServerLevel serverLevel) {
            ServerLevel serverWorld = serverLevel.getServer().getLevel(Level.OVERWORLD);
            DysonSphereProgressSavedData data = serverWorld.getDataStorage().computeIfAbsent(TYPE);
            return data;
        }
        return null;
    }

    public static DysonSphereProgressSavedData load(HolderLookup.Provider provider, CompoundTag compoundTag) {
        var data = new DysonSphereProgressSavedData();
        var spheres = compoundTag.getCompoundOrEmpty("spheres");
        for (String key : spheres.keySet()) {
            data.spheres.put(key, new DysonSphereStructure());
            data.spheres.get(key).deserializeNBT(provider, spheres.getCompoundOrEmpty(key));
        }
        var subscribedPlayers = compoundTag.getCompoundOrEmpty("subscribedPlayers");
        for (String key : subscribedPlayers.keySet()) {
            data.subscribedPlayers.put(key, subscribedPlayers.getStringOr(key, ""));
        }
        return data;
    }

    public CompoundTag save(CompoundTag compoundTag, HolderLookup.Provider provider) {
        var spheres = new CompoundTag();
        for (String key : this.spheres.keySet()) {
            spheres.put(key, this.spheres.get(key).serializeNBT(provider));
        }
        var subscribedPlayers = new CompoundTag();
        for (String key : this.subscribedPlayers.keySet()) {
            subscribedPlayers.putString(key, this.subscribedPlayers.get(key));
        }

        var tag = new CompoundTag();
        tag.put("spheres", spheres);
        tag.put("subscribedPlayers", subscribedPlayers);
        return tag;
    }

    public HashMap<String, DysonSphereStructure> getSpheres() {
        return spheres;
    }

    public HashMap<String, String> getSubscribedPlayers() {
        return subscribedPlayers;
    }

    public String getSubscribedFor(String playerUUID) {
        return subscribedPlayers.getOrDefault(playerUUID, playerUUID);
    }
}
