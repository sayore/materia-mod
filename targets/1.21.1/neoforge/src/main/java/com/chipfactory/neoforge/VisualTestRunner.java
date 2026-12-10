package com.chipfactory.neoforge;

import com.chipfactory.common.ChipFactoryMod;
import com.chipfactory.common.client.CircuitBoardScreen;
import com.chipfactory.common.command.LaboratoryBuilder;

import com.chipfactory.common.ChipFactoryMod;
import com.chipfactory.common.command.LaboratoryBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.AccessibilityOnboardingScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.io.File;

/**
 * Dev-only automated flat-world visual test driver.
 * Dormant unless {@code -Dchipfactory.visualTest=true} is passed to the JVM.
 */
@EventBusSubscriber(modid = ChipFactoryMod.MOD_ID, value = Dist.CLIENT)
public final class VisualTestRunner {

    private static final boolean ENABLED = Boolean.getBoolean("chipfactory.visualTest");

    private enum Stage {
        WAIT_TITLE,
        CREATING_WORLD,
        SETUP_SCENE,
        WAIT_HALL,
        SHOT_HALL,
        WAIT_BAY1_2,
        SHOT_BAY1_2,
        WAIT_BAY3_5,
        SHOT_BAY3_5,
        WAIT_BAY6,
        SHOT_BAY6,
        OPEN_UI_SILICON,
        SHOT_UI_SILICON,
        OPEN_UI_HEATMAP,
        SHOT_UI_HEATMAP,
        DONE
    }

    private static Stage stage = Stage.WAIT_TITLE;
    private static int waitTicks = 0;
    private static LaboratoryBuilder.LabAnchor anchor = null;

    private VisualTestRunner() {}

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (!ENABLED || stage == Stage.DONE) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();

        if (stage == Stage.WAIT_TITLE) {
            mc.options.pauseOnLostFocus = false;
            mc.options.tutorialStep = TutorialSteps.NONE;
            mc.getTutorial().stop();
            if (mc.screen instanceof AccessibilityOnboardingScreen) {
                mc.options.onboardAccessibility = false;
                mc.options.save();
                mc.setScreen(new TitleScreen());
                return;
            }
            if (mc.screen instanceof TitleScreen) {
                stage = Stage.CREATING_WORLD;
                String folderName = "chipfactory_lab_world_" + System.currentTimeMillis();
                ChipFactoryMod.LOGGER.info("[VisualTest] Creating Research Laboratory world '{}'...", folderName);
                LevelSettings settings = new LevelSettings(
                        "ChipFactory Research Lab",
                        GameType.CREATIVE,
                        false,
                        Difficulty.PEACEFUL,
                        true,
                        new GameRules(),
                        WorldDataConfiguration.DEFAULT
                );
                mc.createWorldOpenFlows().createFreshLevel(
                        folderName,
                        settings,
                        new WorldOptions(42L, false, false),
                        registries -> registries.registryOrThrow(Registries.WORLD_PRESET)
                                .getHolderOrThrow(WorldPresets.FLAT)
                                .value()
                                .createWorldDimensions(),
                        mc.screen
                );
            }
            return;
        }

        if (mc.player == null || mc.level == null) {
            return;
        }
        MinecraftServer server = mc.getSingleplayerServer();
        if (server == null) {
            return;
        }

        if (stage == Stage.CREATING_WORLD) {
            stage = Stage.SETUP_SCENE;
            waitTicks = 25;
            return;
        }

        if (waitTicks > 0) {
            waitTicks--;
            return;
        }

        switch (stage) {
            case SETUP_SCENE -> {
                mc.options.hideGui = true;
                server.execute(() -> {
                    ServerLevel sl = server.getLevel(Level.OVERWORLD);
                    if (sl == null) return;
                    sl.setDayTime(6000L);
                    sl.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, server);
                    sl.getGameRules().getRule(GameRules.RULE_WEATHER_CYCLE).set(false, server);
                    sl.setWeatherParameters(100000, 0, false, false);

                    BlockPos base = new BlockPos(0, -60, 0);
                    anchor = LaboratoryBuilder.buildLaboratory(sl, base);

                    ServerPlayer sp = server.getPlayerList().getPlayers().get(0);
                    sp.getAbilities().flying = true;
                    sp.onUpdateAbilities();
                    // Wide architectural overview of the entire 6-bay Research Laboratory Hall
                    sp.teleportTo(sl, base.getX() + 13.0, base.getY() + 13.5, base.getZ() + 26.5, 180.0f, 34.0f);
                });
                stage = Stage.WAIT_HALL;
                waitTicks = 70;
            }
            case WAIT_HALL -> {
                stage = Stage.SHOT_HALL;
                waitTicks = 5;
            }
            case SHOT_HALL -> {
                grabShot(mc, "lab_01_hall_overview.png");
                server.execute(() -> {
                    ServerLevel sl = server.getLevel(Level.OVERWORLD);
                    if (sl == null || anchor == null) return;
                    ServerPlayer sp = server.getPlayerList().getPlayers().get(0);
                    // North Wing: Bay 1 (Iron/Power) + Bay 2 (Silicon/Redstone Semiconductor)
                    sp.teleportTo(sl,
                            anchor.bay1IronLeader().getX() + 5.5,
                            anchor.bay1IronLeader().getY() + 4.8,
                            anchor.bay1IronLeader().getZ() + 8.5,
                            180.0f, 36.0f);
                });
                stage = Stage.WAIT_BAY1_2;
                waitTicks = 20;
            }
            case WAIT_BAY1_2 -> {
                stage = Stage.SHOT_BAY1_2;
                waitTicks = 4;
            }
            case SHOT_BAY1_2 -> {
                grabShot(mc, "lab_02_iron_and_silicon_bays.png");
                server.execute(() -> {
                    ServerLevel sl = server.getLevel(Level.OVERWORLD);
                    if (sl == null || anchor == null) return;
                    ServerPlayer sp = server.getPlayerList().getPlayers().get(0);
                    // Bay 5 (Component Mall) & Bay 3 (Steel)
                    sp.teleportTo(sl,
                            anchor.bay5MallLeader().getX() + 1.5,
                            anchor.bay5MallLeader().getY() + 3.2,
                            anchor.bay5MallLeader().getZ() + 5.2,
                            180.0f, 38.0f);
                });
                stage = Stage.WAIT_BAY3_5;
                waitTicks = 20;
            }
            case WAIT_BAY3_5 -> {
                stage = Stage.SHOT_BAY3_5;
                waitTicks = 4;
            }
            case SHOT_BAY3_5 -> {
                grabShot(mc, "lab_03_steel_and_mall_bays.png");
                server.execute(() -> {
                    ServerLevel sl = server.getLevel(Level.OVERWORLD);
                    if (sl == null || anchor == null) return;
                    ServerPlayer sp = server.getPlayerList().getPlayers().get(0);
                    // Bay 6: Encased O(1) Baked Module + Thermal Heatsinks + Water Cooling
                    sp.teleportTo(sl,
                            anchor.bay6BakedLeader().getX() + 1.0,
                            anchor.bay6BakedLeader().getY() + 3.0,
                            anchor.bay6BakedLeader().getZ() + 5.0,
                            180.0f, 36.0f);
                });
                stage = Stage.WAIT_BAY6;
                waitTicks = 20;
            }
            case WAIT_BAY6 -> {
                stage = Stage.SHOT_BAY6;
                waitTicks = 4;
            }
            case SHOT_BAY6 -> {
                grabShot(mc, "lab_04_baked_cooling_bay.png");
                stage = Stage.OPEN_UI_SILICON;
                waitTicks = 4;
            }
            case OPEN_UI_SILICON -> {
                mc.options.hideGui = false;
                if (anchor != null) {
                    mc.setScreen(new CircuitBoardScreen(anchor.bay2SiliconLeader()));
                }
                stage = Stage.SHOT_UI_SILICON;
                waitTicks = 12;
            }
            case SHOT_UI_SILICON -> {
                grabShot(mc, "lab_05_ui_silicon_bay.png");
                stage = Stage.OPEN_UI_HEATMAP;
                waitTicks = 4;
            }
            case OPEN_UI_HEATMAP -> {
                if (anchor != null) {
                    CircuitBoardScreen screen = new CircuitBoardScreen(anchor.bay1IronLeader());
                    screen.setShowPowerOverlay(true);
                    mc.setScreen(screen);
                }
                stage = Stage.SHOT_UI_HEATMAP;
                waitTicks = 12;
            }
            case SHOT_UI_HEATMAP -> {
                grabShot(mc, "lab_06_ui_power_heatmap.png");
                mc.setScreen(null);
                ChipFactoryMod.LOGGER.info("[VisualTest] All 6 Laboratory screenshots captured! Exiting cleanly.");
                stage = Stage.DONE;
                mc.stop();
            }
            default -> {}
        }
    }

    private static void grabShot(Minecraft mc, String fileName) {
        File outDir = new File(mc.gameDirectory, "screenshots");
        outDir.mkdirs();
        Screenshot.grab(mc.gameDirectory, fileName, mc.getMainRenderTarget(), msg ->
                ChipFactoryMod.LOGGER.info("[VisualTest] Saved screenshot {}: {}", fileName, msg.getString()));
    }
}
