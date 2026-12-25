package com.michaelsebero.manytweaks;

import net.minecraftforge.common.config.Config;
import net.minecraftforge.common.config.ConfigManager;
import net.minecraftforge.fml.client.event.ConfigChangedEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Config(modid = ManyTweaks.MOD_ID)
public final class ManyTweaksConfig {

    @Config.Comment("Hostile mobs attack villagers, and villagers run from them.")
    public static final Villagers villagers = new Villagers();

    @Config.Comment("A villager gives a discount to the player who killed a mob that was after it.")
    public static final GratefulVillagers gratefulVillagers = new GratefulVillagers();

    @Config.Comment("Wild wolves hunt players and animals.")
    public static final Wolves wolves = new Wolves();

    @Config.Comment("Wild wolves live in packs. Each pack has one alpha that roams far, and the others follow it and hunt with it.")
    public static final WolfPacks wolfPacks = new WolfPacks();

    @Config.Comment("Zombies break glass to reach players they can see through it. Needs the mobGriefing gamerule.")
    public static final Zombies zombies = new Zombies();

    @Config.Comment("Burning arrows, fireballs and other projectiles set fire to the block they hit. Mobs need the mobGriefing gamerule.")
    public static final FlamingProjectiles flamingProjectiles = new FlamingProjectiles();

    @Config.Comment("Right-click a slime with a dye to color it. The slimes it splits into keep the color. Does not include magma cubes.")
    public static final SlimeDyeing slimeDyeing = new SlimeDyeing();

    @Config.Comment("Tamed cats sometimes loaf instead of sitting: they lie down with their legs tucked under them.")
    public static final LoafingCats loafingCats = new LoafingCats();

    @Config.Comment("Endermen run away from cats and ocelots.")
    public static final ScaredEndermen scaredEndermen = new ScaredEndermen();

    @Config.Comment("An exploding creeper sets off the creepers around it.")
    public static final Creepers creepers = new Creepers();

    @Config.Comment("Creative players pass through walls and can see while inside them.")
    public static final CreativeNoclip creativeNoclip = new CreativeNoclip();

    @Config.Comment("Baby mobs have heads in proportion to their bodies, are slightly larger and grow little by little. Includes animals from other mods.")
    public static final BabyMobs babyMobs = new BabyMobs();

    @Config.Comment("Players start and respawn on dry land instead of next to water or lava. Off by default.")
    public static final SmartSpawn smartSpawn = new SmartSpawn();

    @Config.Comment("Banners stay visible as far as the render distance.")
    public static final Banners banners = new Banners();

    @Config.Comment("Screenshots are saved as lossless WebP, which is smaller than PNG.")
    public static final WebpScreenshots webpScreenshots = new WebpScreenshots();

    public static final class Villagers {
        @Config.Comment("Turns this whole tweak on or off.")
        public boolean enabled = true;

        @Config.Comment("Hostile mobs attack villagers.")
        public boolean mobsAttack = true;

        @Config.Comment("Villagers run from hostile mobs.")
        public boolean villagersFlee = true;

        @Config.Comment("Entity IDs that leave villagers alone. Villagers do not run from these.")
        public String[] peacefulMobs = {"minecraft:enderman"};
    }

    public static final class GratefulVillagers {
        @Config.Comment("Turns this whole tweak on or off.")
        public boolean enabled = true;

        @Config.Comment("How much cheaper trades are, in percent. Prices above 1 drop by at least 1 item, and no price drops below 1.")
        @Config.RangeInt(min = 1, max = 90)
        public int discountPercent = 25;

        @Config.Comment("How many Minecraft days the discount lasts. Saving the villager again starts the time over.")
        @Config.RangeInt(min = 1, max = 1000)
        public int days = 3;
    }

    public static final class Wolves {
        @Config.Comment("Turns this whole tweak on or off.")
        public boolean enabled = true;

        @Config.Comment("Wild wolves attack players, except those holding a bone, meat or fish.")
        public boolean attackPlayers = true;

        @Config.Comment("Wild wolves attack all other animals.")
        public boolean attackAnimals = true;

        @Config.Comment("How far away, in blocks, a wild wolf notices prey.")
        @Config.RangeDouble(min = 1.0, max = 64.0)
        public double range = 8.0;

        @Config.Comment("Wild wolves notice hurt players from farther away. The less health a player has, the farther.")
        public boolean smellBlood = true;

        @Config.Comment("How far away, in blocks, a wild wolf smells a player who is close to death.")
        @Config.RangeDouble(min = 1.0, max = 64.0)
        public double bloodRange = 32.0;
    }

    public static final class WolfPacks {
        @Config.Comment("Turns this whole tweak on or off.")
        public boolean enabled = true;

        @Config.Comment("Most wolves in one pack, including the alpha.")
        @Config.RangeInt(min = 1, max = 32)
        public int maxSize = 8;

        @Config.Comment("How far, in blocks, an alpha roams from the place where it became alpha. Wolves never enter land that has not been generated yet.")
        @Config.RangeInt(min = 16, max = 4096)
        public int roamRange = 256;

        @Config.Comment("Minutes a pack leaves animals alone after killing one, so that it does not empty the land. 0 turns this off.")
        @Config.RangeInt(min = 0, max = 1000)
        public int fullMinutes = 10;

        @Config.Comment("An alpha with at least one follower keeps the 5x5 chunks around it loaded, so its pack roams on when no player is near.")
        public boolean loadChunks = true;

        @Config.Comment("Most packs that keep chunks loaded at the same time. Each one costs up to 25 loaded chunks. Other packs stop while no player is near.")
        @Config.RangeInt(min = 0, max = 100)
        public int maxLoadedPacks = 4;
    }

    public static final class FlamingProjectiles {
        @Config.Comment("Turns this whole tweak on or off.")
        public boolean enabled = true;
    }

    public static final class SlimeDyeing {
        @Config.Comment("Turns this whole tweak on or off.")
        public boolean enabled = true;

        @Config.Comment("Dyed slimes never despawn. They still disappear in Peaceful.")
        public boolean keepDyed = true;

        @Config.Comment("Dyed slimes drop slimeballs of their color. These smelt into dye and also work as normal slimeballs in recipes.")
        public boolean coloredSlimeballs = true;
    }

    public static final class LoafingCats {
        @Config.Comment("Turns this whole tweak on or off.")
        public boolean enabled = true;

        @Config.Comment("Chance in percent, each time a cat sits down, that it loafs until it gets up again.")
        @Config.RangeInt(min = 0, max = 100)
        public int chancePercent = 50;
    }

    public static final class ScaredEndermen {
        @Config.Comment("Turns this whole tweak on or off.")
        public boolean enabled = true;

        @Config.Comment("Looking at an enderman calms it instead of making it angry while your cat follows you. A sitting cat does not count, and an enderman you hit still fights back.")
        public boolean catsProtectOwner = true;
    }

    public static final class Zombies {
        @Config.Comment("Turns this whole tweak on or off.")
        public boolean enabled = true;

        @Config.Comment("How far away, in blocks, a zombie notices players through glass.")
        @Config.RangeDouble(min = 1.0, max = 64.0)
        public double range = 16.0;

        @Config.Comment("Ticks a zombie needs to break glass. 20 ticks are one second.")
        @Config.RangeInt(min = 1, max = 1200)
        public int breakTicks = 60;
    }

    public static final class Creepers {
        @Config.Comment("Turns this whole tweak on or off.")
        public boolean enabled = true;

        @Config.Comment("Creepers within this many blocks are set off, along with any that the blast itself reaches.")
        @Config.RangeDouble(min = 0.0, max = 64.0)
        public double radius = 8.0;

        @Config.Comment("Ticks before a creeper that was set off explodes. A normal creeper takes 30.")
        @Config.RangeInt(min = 1, max = 200)
        public int fuseTicks = 15;
    }

    public static final class CreativeNoclip {
        @Config.Comment({"Turns this whole tweak on or off. In multiplayer the server must have it on as well.",
                "Floors stay solid, steps are still climbed and ladders still work."})
        public boolean enabled = true;
    }

    public static final class BabyMobs {
        @Config.Comment("Turns this whole tweak on or off.")
        public boolean enabled = true;

        @Config.Comment("Size of a newborn compared to the body of a normal baby. 1.0 keeps the normal size, 2.0 is as large as most adults.")
        @Config.RangeDouble(min = 0.5, max = 2.0)
        public double size = 1.2;

        @Config.Comment({"Babies and their hitboxes grow little by little until they are adults, instead of all at once.",
                "In multiplayer the server must have it on as well."})
        public boolean growGradually = true;

        @Config.Comment("Mobs whose babies are left as they are, such as \"minecraft:cow\", or \"somemod:*\" for a whole mod.")
        public String[] excludedMobs = {};
    }

    public static final class SmartSpawn {
        @Config.Comment({"Turns this whole tweak on or off. The spawn of a world is checked once, when the world is first loaded with this on,",
                "and moved to dry land nearby if needed. Players who respawn at a bed are never moved."})
        public boolean enabled = false;

        @Config.Comment("Blocks between the spawn and the nearest water or lava.")
        @Config.RangeInt(min = 1, max = 32)
        public int liquidDistance = 10;

        @Config.Comment("How far away, in blocks, to look for dry land.")
        @Config.RangeInt(min = 16, max = 10000)
        public int searchRange = 1000;
    }

    public static final class Banners {
        @Config.Comment("Turns this whole tweak on or off.")
        public boolean enabled = true;
    }

    public static final class WebpScreenshots {
        @Config.Comment("Turns this whole tweak on or off. When off, screenshots are saved as PNG.")
        public boolean enabled = true;

        @Config.Comment("Also keep a PNG copy next to every WebP screenshot.")
        public boolean alsoKeepPng = false;
    }

    @Mod.EventBusSubscriber(modid = ManyTweaks.MOD_ID)
    public static final class Sync {

        private Sync() { }

        @SubscribeEvent
        public static void onConfigChanged(ConfigChangedEvent.OnConfigChangedEvent event) {
            if (ManyTweaks.MOD_ID.equals(event.getModID())) {
                ConfigManager.sync(ManyTweaks.MOD_ID, Config.Type.INSTANCE);
                ServerRules.sendToAll();
            }
        }
    }

    private ManyTweaksConfig() { }
}
