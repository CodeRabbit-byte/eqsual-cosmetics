package com.eqsual.cosmetics;

import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Shared constants for the eqsual Cosmetics mod. */
public final class EqsualCosmetics {
    public static final String MOD_ID = "eqsual_cosmetics";
    public static final String MOD_NAME = "eqsual Cosmetics";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_NAME);

    private EqsualCosmetics() {
    }

    public static Identifier id(String path) {
        return Identifier.of(MOD_ID, path);
    }
}
