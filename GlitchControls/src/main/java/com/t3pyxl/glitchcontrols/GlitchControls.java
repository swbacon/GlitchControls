package com.t3pyxl.glitchcontrols;

import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class GlitchControls implements ModInitializer {
    public static final String MOD_ID = "glitchcontrols";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        LOGGER.info("Glitch Controls loaded. F / Shift+F packet interception is enabled.");
    }
}
