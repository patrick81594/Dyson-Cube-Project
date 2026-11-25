package com.buuz135.dysoncubeproject.item;

import com.buuz135.dysoncubeproject.DCPAttachments;
import com.hrznstudio.titanium.module.DeferredRegistryHelper;
import com.hrznstudio.titanium.tab.TitaniumTab;
import net.minecraft.world.item.Item;

public class DysonComponentItem extends Item {

    public DysonComponentItem(int solarSail, int beam, TitaniumTab tab) {
        super(DeferredRegistryHelper.applyItemRegistrationId(new Properties().component(DCPAttachments.SOLAR_SAIL, solarSail).component(DCPAttachments.BEAM, beam)));
        tab.getTabList().add(this);
    }

    // TODO(port): Item#verifyComponentsAfterLoad no longer exists in 26.1; the override was a pure pass-through so it was removed.
}
