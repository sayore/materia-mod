package com.chipfactory.common;

import com.chipfactory.common.data.ChipFactoryRecipeReloadListener;
import com.chipfactory.core.recipe.CoreRecipeBook;
import com.mojang.logging.LogUtils;
import org.slf4j.Logger;

public final class ChipFactoryMod {
    public static final String MOD_ID = "chipfactory";
    public static final Logger LOGGER = LogUtils.getLogger();

    private ChipFactoryMod() {}

    public static CoreRecipeBook recipes() {
        return ChipFactoryRecipeReloadListener.activeRecipes();
    }
}
