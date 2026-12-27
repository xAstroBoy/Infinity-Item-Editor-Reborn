package infinityitemeditor.tabs;

import infinityitemeditor.InfinityItemEditor;
import infinityitemeditor.config.Config;
import infinityitemeditor.core.ItemData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.item.equipment.trim.ArmorTrim;
import net.minecraft.world.item.equipment.trim.TrimMaterial;
import net.minecraft.world.item.equipment.trim.TrimPattern;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.storage.TagValueOutput;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** What each tab shows. Every method checks for a missing world and catches per item. */
final class TabContents {
    private static final int MAX_BLOCK_ENTITIES = 1024;

    private TabContents() {
    }

    // ---------------------------------------------------------------- hidden items

    /** Every item that no other creative tab shows, plus invisible/fixed item frames, all light levels, and no-item blocks. */
    static void hidden(CreativeModeTab.ItemDisplayParameters params, SafeOutput out) {
        Set<Item> shown = new HashSet<>();
        for (CreativeModeTab tab : CreativeModeTabs.allTabs()) {
            if (tab.getType() != CreativeModeTab.Type.CATEGORY || ModTabs.isDynamic(tab)) continue;
            for (ItemStack stack : tab.getDisplayItems()) shown.add(stack.getItem());
        }
        for (Item item : BuiltInRegistries.ITEM) {
            if (item == Items.AIR || shown.contains(item)) continue;
            out.accept(new ItemStack(item));
        }
        addItemFrameVariants(params, out);
        addLightLevels(out);
        addNoSpawnEggEntities(params, out);
        addNoItemBlockEggs(params, out);
    }

    /** Every EntityType in the registry that does not have its own spawn egg item (excluding player and fishing_bobber). */
    private static void addNoSpawnEggEntities(CreativeModeTab.ItemDisplayParameters params, SafeOutput out) {
        Set<String> hasEgg = new HashSet<>();
        for (Item item : BuiltInRegistries.ITEM) {
            if (!(item instanceof net.minecraft.world.item.SpawnEggItem)) continue;
            try {
                hasEgg.add(ItemData.entityTypeId(ItemData.entityType(new ItemStack(item), EntityTypes.PIG)));
            } catch (RuntimeException ignored) {
                // skip
            }
        }
        for (net.minecraft.world.entity.EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
            String id = BuiltInRegistries.ENTITY_TYPE.getKey(type).toString();
            if (hasEgg.contains(id) || id.equals("minecraft:player") || id.equals("minecraft:fishing_bobber")) continue;
            ItemStack egg = preset(params, "allay_spawn_egg", "{\"minecraft:entity_data\":{id:\"" + id + "\"}}");
            if (egg.isEmpty()) continue;
            egg.set(DataComponents.CUSTOM_NAME, Component.empty().withStyle(s -> s.withItalic(false))
                    .append(Component.translatable(type.getDescriptionId()))
                    .append(Component.literal(" Spawn Egg").withStyle(net.minecraft.ChatFormatting.GRAY)));
            out.accept(egg);
        }
    }

    private static void addItemFrameVariants(CreativeModeTab.ItemDisplayParameters params, SafeOutput out) {
        String[][] variants = {
                {"Invisible:1b", "item.tag.invisible", ""},
                {"Fixed:1b", null, "Fixed "},
                {"Invisible:1b,Fixed:1b", "item.tag.invisible", "Fixed "},
        };
        for (String frameId : new String[]{"item_frame", "glow_item_frame"}) {
            for (String[] v : variants) {
                ItemStack frame = preset(params, frameId, "{\"minecraft:entity_data\":{id:\"minecraft:" + frameId + "\"," + v[0] + "}}");
                if (frame.isEmpty()) continue;
                var label = Component.empty().withStyle(s -> s.withItalic(false));
                if (v[1] != null) label.append(Component.translatable(v[1])).append(" ");
                if (!v[2].isEmpty()) label.append(v[2]);
                label.append(Component.translatable("item.minecraft." + frameId));
                frame.set(DataComponents.CUSTOM_NAME, label);
                out.accept(frame);
            }
        }
    }

    private static void addLightLevels(SafeOutput out) {
        for (int level = 0; level <= 15; level++) {
            ItemStack light = new ItemStack(Items.LIGHT);
            light.set(DataComponents.BLOCK_STATE, new net.minecraft.world.item.component.BlockItemStateProperties(Map.of("level", String.valueOf(level))));
            light.set(DataComponents.LORE, new net.minecraft.world.item.component.ItemLore(List.of(
                    Component.literal("level: " + level).withStyle(s -> s.withItalic(false).withColor(net.minecraft.ChatFormatting.GRAY)))));
            out.accept(light);
        }
    }

    /** Every block in the registry that has no item form (water, lava, portals, fire, potted plants, etc.) as a falling-block egg. */
    private static void addNoItemBlockEggs(CreativeModeTab.ItemDisplayParameters params, SafeOutput out) {
        for (net.minecraft.world.level.block.Block block : BuiltInRegistries.BLOCK) {
            if (block.asItem() != Items.AIR) continue;
            var key = BuiltInRegistries.BLOCK.getKey(block);
            String id = key.toString();
            if (id.equals("minecraft:air") || id.equals("minecraft:cave_air") || id.equals("minecraft:void_air")) continue;
            ItemStack egg = preset(params, "ghast_spawn_egg",
                    "{\"minecraft:entity_data\":{id:\"minecraft:falling_block\",Time:1,DropItem:0b,HurtEntities:0b,BlockState:" + state(id, "{}") + "}}");
            if (egg.isEmpty()) continue;
            egg.set(DataComponents.CUSTOM_NAME, Component.empty().withStyle(s -> s.withItalic(false))
                    .append(block.getName())
                    .append(Component.literal(" (Block)").withStyle(net.minecraft.ChatFormatting.GRAY)));
            out.accept(egg);
        }
    }

    // ---------------------------------------------------------------- survival-unobtainable

    /** Items survival never gives you (only creative, commands or world generation). */
    private static final String[] UNOBTAINABLE_ITEMS = {
            "bedrock", "end_portal_frame", "reinforced_deepslate", "budding_amethyst", "farmland", "dirt_path", "frogspawn",
            "chorus_plant", "spawner", "trial_spawner", "vault", "suspicious_sand", "suspicious_gravel", "petrified_oak_slab",
            "infested_stone", "infested_cobblestone", "infested_stone_bricks", "infested_mossy_stone_bricks",
            "infested_cracked_stone_bricks", "infested_chiseled_stone_bricks", "infested_deepslate",
            "command_block", "chain_command_block", "repeating_command_block", "command_block_minecart",
            "barrier", "light", "structure_block", "structure_void", "jigsaw", "test_block", "test_instance_block",
            "debug_stick", "knowledge_book", "player_head", "dragon_egg"
    };

    /** {egg, entity_data, name}: every special mob, boss, jockey, baby/age-locked, passive, and technical entity state. */
    private static final String[][] SPECIAL_MOBS = {
            // Unspawnable / boss / combat states
            {"zombie_spawn_egg", "{id:\"minecraft:giant\"}", "&fGiant"},
            {"pillager_spawn_egg", "{id:\"minecraft:illusioner\"}", "&fIllusioner"},
            {"pillager_spawn_egg", "{id:\"minecraft:pillager\",PatrolLeader:1b}", "&8Raid Captain Pillager"},
            {"creeper_spawn_egg", "{id:\"minecraft:creeper\",powered:1b}", "&bCharged Creeper"},
            {"creeper_spawn_egg", "{id:\"minecraft:creeper\",ignited:1b}", "&cLit Creeper"},
            {"creeper_spawn_egg", "{id:\"minecraft:creeper\",powered:1b,ExplosionRadius:10b}", "&4Supercharged Creeper"},
            {"wither_spawn_egg", "{id:\"minecraft:wither\",Invul:880}", "&bShielded Invulnerable Wither"},
            {"wither_spawn_egg", "{id:\"minecraft:wither_skull\",dangerous:1b}", "&9Blue Wither Skull"},
            {"ender_dragon_spawn_egg", "{id:\"minecraft:ender_dragon\",DragonPhase:10}", "&5Hovering Ender Dragon"},
            {"ender_dragon_spawn_egg", "{id:\"minecraft:ender_dragon\",DragonPhase:5}", "&5Sitting Ender Dragon"},
            {"ender_dragon_spawn_egg", "{id:\"minecraft:ender_dragon\",DragonPhase:9}", "&dDying Ender Dragon"},
            {"slime_spawn_egg", "{id:\"minecraft:slime\",Size:0}", "&aTiny Slime"},
            {"slime_spawn_egg", "{id:\"minecraft:slime\",Size:10}", "&aGiant Slime"},
            {"magma_cube_spawn_egg", "{id:\"minecraft:magma_cube\",Size:0}", "&cTiny Magma Cube"},
            {"magma_cube_spawn_egg", "{id:\"minecraft:magma_cube\",Size:10}", "&cGiant Magma Cube"},
            {"phantom_spawn_egg", "{id:\"minecraft:phantom\",size:10}", "&9Giant Phantom"},
            {"vindicator_spawn_egg", "{id:\"minecraft:vindicator\",Johnny:1b}", "&cJohnny"},
            {"bogged_spawn_egg", "{id:\"minecraft:bogged\",sheared:1b}", "&2Sheared Bogged"},
            {"shulker_spawn_egg", "{id:\"minecraft:shulker\",Peek:100b}", "&dPeeking Shulker"},
            {"shulker_spawn_egg", "{id:\"minecraft:shulker\",AttachFace:1b}", "&dCeiling Shulker"},
            {"ravager_spawn_egg", "{id:\"minecraft:ravager\",RoarTick:10}", "&8Roaring Ravager"},
            {"ravager_spawn_egg", "{id:\"minecraft:ravager\",StunTick:40}", "&8Stunned Ravager"},
            {"vex_spawn_egg", "{id:\"minecraft:vex\",life_ticks:12000}", "&bLong-Lived Vex"},
            {"piglin_spawn_egg", "{id:\"minecraft:piglin\",IsImmuneToZombification:1b}", "&6Overworld-Safe Piglin"},
            {"piglin_brute_spawn_egg", "{id:\"minecraft:piglin_brute\",IsImmuneToZombification:1b}", "&6Overworld-Safe Piglin Brute"},
            {"hoglin_spawn_egg", "{id:\"minecraft:hoglin\",IsImmuneToZombification:1b}", "&cOverworld-Safe Hoglin"},
            // Endermen holding unobtainable/iconic blocks
            {"enderman_spawn_egg", enderman("bedrock", "{}"), "&5Enderman (Bedrock)"},
            {"enderman_spawn_egg", enderman("command_block", "{}"), "&5Enderman (Command Block)"},
            {"enderman_spawn_egg", enderman("spawner", "{}"), "&5Enderman (Spawner)"},
            {"enderman_spawn_egg", enderman("tnt", "{}"), "&5Enderman (TNT)"},
            {"enderman_spawn_egg", enderman("dragon_egg", "{}"), "&5Enderman (Dragon Egg)"},
            {"enderman_spawn_egg", enderman("end_portal_frame", "{eye:\"true\"}"), "&5Enderman (End Portal Frame)"},
            // Jockeys & mounts
            {"skeleton_horse_spawn_egg", "{id:\"minecraft:skeleton_horse\",SkeletonTrap:1b}", "&7Skeleton Trap Horse"},
            {"skeleton_horse_spawn_egg", "{id:\"minecraft:skeleton_horse\",Tame:1b}", "&7Tamed Skeleton Horse"},
            {"zombie_horse_spawn_egg", "{id:\"minecraft:zombie_horse\",Tame:1b}", "&2Tamed Zombie Horse"},
            {"skeleton_horse_spawn_egg", "{id:\"minecraft:skeleton_horse\",Passengers:[{id:\"minecraft:skeleton\"}]}", "&7Skeleton Horseman"},
            {"chicken_spawn_egg", "{id:\"minecraft:chicken\",IsChickenJockey:1b,Passengers:[{id:\"minecraft:zombie\",IsBaby:1b}]}", "&2Chicken Jockey"},
            {"spider_spawn_egg", "{id:\"minecraft:spider\",Passengers:[{id:\"minecraft:skeleton\"}]}", "&8Spider Jockey"},
            {"strider_spawn_egg", "{id:\"minecraft:strider\",Passengers:[{id:\"minecraft:zombified_piglin\"}]}", "&6Strider Jockey"},
            {"ravager_spawn_egg", "{id:\"minecraft:ravager\",Passengers:[{id:\"minecraft:pillager\"}]}", "&8Pillager Ravager Jockey"},
            {"ravager_spawn_egg", "{id:\"minecraft:ravager\",Passengers:[{id:\"minecraft:evoker\"}]}", "&5Evoker Ravager Jockey"},
            {"hoglin_spawn_egg", "{id:\"minecraft:hoglin\",IsBaby:1b,Passengers:[{id:\"minecraft:piglin\",IsBaby:1b}]}", "&6Hoglin Jockey"},
            {"zombie_spawn_egg", "{id:\"minecraft:zombie\",IsBaby:1b,Passengers:[{id:\"minecraft:chicken\"}]}", "&2Baby Zombie on a Chicken"},
            {"wolf_spawn_egg", "{id:\"minecraft:wolf\",Passengers:[{id:\"minecraft:zombie\",IsBaby:1b}]}", "&2Baby Zombie on a Wolf"},
            {"cat_spawn_egg", "{id:\"minecraft:cat\",Passengers:[{id:\"minecraft:zombie\",IsBaby:1b}]}", "&2Baby Zombie on a Cat"},
            {"panda_spawn_egg", "{id:\"minecraft:panda\",Passengers:[{id:\"minecraft:zombie\",IsBaby:1b}]}", "&2Baby Zombie on a Panda"},
            {"donkey_spawn_egg", "{id:\"minecraft:donkey\",Tame:1b,ChestedHorse:1b}", "&6Chested Donkey"},
            {"mule_spawn_egg", "{id:\"minecraft:mule\",Tame:1b,ChestedHorse:1b}", "&6Chested Mule"},
            {"llama_spawn_egg", "{id:\"minecraft:llama\",Tame:1b,ChestedHorse:1b}", "&6Chested Llama"},
            // Easter eggs & passive states
            {"rabbit_spawn_egg", "{id:\"minecraft:rabbit\",RabbitType:99}", "&cThe Killer Bunny"},
            {"rabbit_spawn_egg", "{id:\"minecraft:rabbit\",CustomName:\"Toast\"}", "&fToast"},
            {"sheep_spawn_egg", "{id:\"minecraft:sheep\",CustomName:\"jeb_\"}", "&djeb_ Sheep"},
            {"sheep_spawn_egg", "{id:\"minecraft:sheep\",Color:6b}", "&dPink Sheep"},
            {"sheep_spawn_egg", "{id:\"minecraft:sheep\",Sheared:1b}", "&7Sheared Sheep"},
            {"cow_spawn_egg", "{id:\"minecraft:cow\",CustomName:\"Dinnerbone\"}", "&fDinnerbone Cow"},
            {"sheep_spawn_egg", "{id:\"minecraft:sheep\",CustomName:\"Grumm\"}", "&fGrumm Sheep"},
            {"snow_golem_spawn_egg", "{id:\"minecraft:snow_golem\",Pumpkin:0b}", "&fSheared Snow Golem"},
            {"iron_golem_spawn_egg", "{id:\"minecraft:iron_golem\",PlayerCreated:1b}", "&fPlayer-Created Iron Golem"},
            {"bee_spawn_egg", "{id:\"minecraft:bee\",HasNectar:1b}", "&eNectar Bee"},
            {"bee_spawn_egg", "{id:\"minecraft:bee\",HasStung:1b}", "&cStung Bee"},
            {"fox_spawn_egg", "{id:\"minecraft:fox\",Sleeping:1b}", "&6Sleeping Fox"},
            {"fox_spawn_egg", "{id:\"minecraft:fox\",Sitting:1b}", "&6Sitting Fox"},
            {"turtle_spawn_egg", "{id:\"minecraft:turtle\",has_egg:1b}", "&aPregnant Turtle"},
            {"pufferfish_spawn_egg", "{id:\"minecraft:pufferfish\",PuffState:1}", "&eSemi-Puffed Pufferfish"},
            {"pufferfish_spawn_egg", "{id:\"minecraft:pufferfish\",PuffState:2}", "&eFully Puffed Pufferfish"},
            {"armadillo_spawn_egg", "{id:\"minecraft:armadillo\",state:\"scared\"}", "&6Rolled-Up Armadillo"},
            {"panda_spawn_egg", "{id:\"minecraft:panda\",MainGene:\"brown\",HiddenGene:\"brown\"}", "&6Brown Panda"},
            {"panda_spawn_egg", "{id:\"minecraft:panda\",MainGene:\"aggressive\",HiddenGene:\"aggressive\"}", "&cAggressive Panda"},
            {"panda_spawn_egg", "{id:\"minecraft:panda\",MainGene:\"lazy\",HiddenGene:\"lazy\"}", "&7Lazy Panda"},
            {"panda_spawn_egg", "{id:\"minecraft:panda\",MainGene:\"worried\",HiddenGene:\"worried\"}", "&9Worried Panda"},
            {"panda_spawn_egg", "{id:\"minecraft:panda\",MainGene:\"playful\",HiddenGene:\"playful\"}", "&aPlayful Panda"},
            {"panda_spawn_egg", "{id:\"minecraft:panda\",MainGene:\"weak\",HiddenGene:\"weak\"}", "&eWeak Panda"},
            {"goat_spawn_egg", "{id:\"minecraft:goat\",IsScreamingGoat:1b}", "&eScreaming Goat"},
            {"goat_spawn_egg", "{id:\"minecraft:goat\",HasLeftHorn:0b,HasRightHorn:0b}", "&7Hornless Goat"},
            {"villager_spawn_egg", "{id:\"minecraft:villager\",VillagerData:{profession:\"minecraft:nitwit\",type:\"minecraft:plains\",level:1}}", "&aNitwit Villager"},
            // Baby & permanently-baby (AgeLocked) mobs
            {"zombie_spawn_egg", "{id:\"minecraft:zombie\",IsBaby:1b}", "&2Baby Zombie"},
            {"zombie_villager_spawn_egg", "{id:\"minecraft:zombie_villager\",IsBaby:1b}", "&2Baby Zombie Villager"},
            {"husk_spawn_egg", "{id:\"minecraft:husk\",IsBaby:1b}", "&eBaby Husk"},
            {"drowned_spawn_egg", "{id:\"minecraft:drowned\",IsBaby:1b}", "&3Baby Drowned"},
            {"piglin_spawn_egg", "{id:\"minecraft:piglin\",IsBaby:1b}", "&6Baby Piglin"},
            {"zombified_piglin_spawn_egg", "{id:\"minecraft:zombified_piglin\",IsBaby:1b}", "&6Baby Zombified Piglin"},
            {"hoglin_spawn_egg", "{id:\"minecraft:hoglin\",IsBaby:1b}", "&cBaby Hoglin"},
            {"zoglin_spawn_egg", "{id:\"minecraft:zoglin\",IsBaby:1b}", "&cBaby Zoglin"},
            {"villager_spawn_egg", "{id:\"minecraft:villager\",Age:-24000,AgeLocked:1b}", "&ePermanent Baby Villager"},
            {"cow_spawn_egg", "{id:\"minecraft:cow\",Age:-24000,AgeLocked:1b}", "&fPermanent Baby Cow"},
            {"mooshroom_spawn_egg", "{id:\"minecraft:mooshroom\",Age:-24000,AgeLocked:1b}", "&cPermanent Baby Mooshroom"},
            {"pig_spawn_egg", "{id:\"minecraft:pig\",Age:-24000,AgeLocked:1b}", "&dPermanent Baby Pig"},
            {"sheep_spawn_egg", "{id:\"minecraft:sheep\",Age:-24000,AgeLocked:1b}", "&fPermanent Baby Sheep"},
            {"chicken_spawn_egg", "{id:\"minecraft:chicken\",Age:-24000,AgeLocked:1b}", "&fPermanent Baby Chicken"},
            {"wolf_spawn_egg", "{id:\"minecraft:wolf\",Age:-24000,AgeLocked:1b}", "&7Permanent Baby Wolf"},
            {"cat_spawn_egg", "{id:\"minecraft:cat\",Age:-24000,AgeLocked:1b}", "&ePermanent Baby Cat"},
            {"ocelot_spawn_egg", "{id:\"minecraft:ocelot\",Age:-24000,AgeLocked:1b}", "&ePermanent Baby Ocelot"},
            {"fox_spawn_egg", "{id:\"minecraft:fox\",Age:-24000,AgeLocked:1b}", "&6Permanent Baby Fox"},
            {"panda_spawn_egg", "{id:\"minecraft:panda\",Age:-24000,AgeLocked:1b}", "&fPermanent Baby Panda"},
            {"polar_bear_spawn_egg", "{id:\"minecraft:polar_bear\",Age:-24000,AgeLocked:1b}", "&fPermanent Baby Polar Bear"},
            {"goat_spawn_egg", "{id:\"minecraft:goat\",Age:-24000,AgeLocked:1b}", "&fPermanent Baby Goat"},
            {"bee_spawn_egg", "{id:\"minecraft:bee\",Age:-24000,AgeLocked:1b}", "&ePermanent Baby Bee"},
            {"axolotl_spawn_egg", "{id:\"minecraft:axolotl\",Age:-24000,AgeLocked:1b}", "&dPermanent Baby Axolotl"},
            {"dolphin_spawn_egg", "{id:\"minecraft:dolphin\",Age:-24000,AgeLocked:1b}", "&bPermanent Baby Dolphin"},
            {"squid_spawn_egg", "{id:\"minecraft:squid\",Age:-24000,AgeLocked:1b}", "&9Permanent Baby Squid"},
            {"glow_squid_spawn_egg", "{id:\"minecraft:glow_squid\",Age:-24000,AgeLocked:1b}", "&bPermanent Baby Glow Squid"},
            {"nautilus_spawn_egg", "{id:\"minecraft:nautilus\",Age:-24000,AgeLocked:1b}", "&fPermanent Baby Nautilus"},
            {"zombie_nautilus_spawn_egg", "{id:\"minecraft:zombie_nautilus\",Age:-24000,AgeLocked:1b}", "&2Permanent Baby Zombie Nautilus"},
            {"camel_spawn_egg", "{id:\"minecraft:camel\",Age:-24000,AgeLocked:1b}", "&ePermanent Baby Camel"},
            {"camel_husk_spawn_egg", "{id:\"minecraft:camel_husk\",Age:-24000,AgeLocked:1b}", "&ePermanent Baby Camel Husk"},
            {"sniffer_spawn_egg", "{id:\"minecraft:sniffer\",Age:-24000,AgeLocked:1b}", "&2Permanent Baby Sniffer"},
            {"armadillo_spawn_egg", "{id:\"minecraft:armadillo\",Age:-24000,AgeLocked:1b}", "&6Permanent Baby Armadillo"},
            {"strider_spawn_egg", "{id:\"minecraft:strider\",Age:-24000,AgeLocked:1b}", "&cPermanent Baby Strider"},
            {"turtle_spawn_egg", "{id:\"minecraft:turtle\",Age:-24000,AgeLocked:1b}", "&aPermanent Baby Turtle"},
            {"horse_spawn_egg", "{id:\"minecraft:horse\",Age:-24000,AgeLocked:1b}", "&6Permanent Baby Horse"},
            {"donkey_spawn_egg", "{id:\"minecraft:donkey\",Age:-24000,AgeLocked:1b}", "&7Permanent Baby Donkey"},
            {"mule_spawn_egg", "{id:\"minecraft:mule\",Age:-24000,AgeLocked:1b}", "&6Permanent Baby Mule"},
            {"skeleton_horse_spawn_egg", "{id:\"minecraft:skeleton_horse\",Age:-24000,AgeLocked:1b}", "&7Permanent Baby Skeleton Horse"},
            {"zombie_horse_spawn_egg", "{id:\"minecraft:zombie_horse\",Age:-24000,AgeLocked:1b}", "&2Permanent Baby Zombie Horse"},
            {"llama_spawn_egg", "{id:\"minecraft:llama\",Age:-24000,AgeLocked:1b}", "&ePermanent Baby Llama"},
            {"trader_llama_spawn_egg", "{id:\"minecraft:trader_llama\",Age:-24000,AgeLocked:1b}", "&ePermanent Baby Trader Llama"},
            {"rabbit_spawn_egg", "{id:\"minecraft:rabbit\",Age:-24000,AgeLocked:1b}", "&fPermanent Baby Rabbit"},
            {"happy_ghast_spawn_egg", "{id:\"minecraft:happy_ghast\",Age:-24000,AgeLocked:1b}", "&fPermanent Ghastling"},
            // Armor stands, mannequins & crystals
            {"armor_stand", "{id:\"minecraft:armor_stand\",Invisible:1b}", "&7Invisible Armor Stand"},
            {"armor_stand", "{id:\"minecraft:armor_stand\",Small:1b,ShowArms:1b}", "&7Small Armor Stand"},
            {"armor_stand", "{id:\"minecraft:armor_stand\",Small:1b,Invisible:1b}", "&7Small Invisible Armor Stand"},
            {"armor_stand", "{id:\"minecraft:armor_stand\",Marker:1b,Invisible:1b}", "&7Marker Armor Stand"},
            {"armor_stand", "{id:\"minecraft:armor_stand\",ShowArms:1b}", "&7Armor Stand (Arms)"},
            {"armor_stand", "{id:\"minecraft:armor_stand\",NoBasePlate:1b}", "&7Armor Stand (No Base Plate)"},
            {"armor_stand", "{id:\"minecraft:armor_stand\",NoGravity:1b,ShowArms:1b,NoBasePlate:1b}", "&7Floating Armor Stand"},
            {"armor_stand", "{id:\"minecraft:armor_stand\",Invulnerable:1b,ShowArms:1b}", "&7Invulnerable Armor Stand"},
            {"armor_stand", "{id:\"minecraft:armor_stand\",DisabledSlots:4144959,ShowArms:1b}", "&7Locked Armor Stand"},
            {"allay_spawn_egg", "{id:\"minecraft:mannequin\"}", "&fMannequin"},
            {"allay_spawn_egg", "{id:\"minecraft:mannequin\",immovable:1b,hide_description:1b}", "&fImmovable Mannequin"},
            {"allay_spawn_egg", "{id:\"minecraft:mannequin\",pose:\"crouching\",immovable:1b}", "&fCrouching Mannequin"},
            {"allay_spawn_egg", "{id:\"minecraft:mannequin\",pose:\"sleeping\",immovable:1b}", "&fSleeping Mannequin"},
            {"end_crystal", "{id:\"minecraft:end_crystal\",ShowBottom:0b}", "&dEnd Crystal (No Base)"},
            // Technical, explosive, minecart & display entities
            {"tnt_minecart", "{id:\"minecraft:tnt_minecart\",explosion_power:10.0f}", "&cMega TNT Minecart"},
            {"tnt_minecart", "{id:\"minecraft:tnt_minecart\",fuse:80}", "&cLit TNT Minecart"},
            {"furnace_minecart", "{id:\"minecraft:furnace_minecart\",Fuel:32000}", "&6Powered Furnace Minecart"},
            {"hopper_minecart", "{id:\"minecraft:hopper_minecart\",Enabled:0b}", "&7Disabled Hopper Minecart"},
            {"allay_spawn_egg", "{id:\"minecraft:spawner_minecart\"}", "&7Spawner Minecart"},
            {"creeper_spawn_egg", "{id:\"minecraft:tnt\",fuse:0}", "&cInstant Primed TNT"},
            {"creeper_spawn_egg", "{id:\"minecraft:tnt\",fuse:200}", "&cLong-Fuse Primed TNT"},
            {"creeper_spawn_egg", "{id:\"minecraft:tnt\",explosion_power:10.0f}", "&4Mega Primed TNT"},
            {"creeper_spawn_egg", "{id:\"minecraft:tnt\",block_state:" + state("minecraft:diamond_block", "{}") + "}","&bDiamond Block TNT"},
            {"creeper_spawn_egg", "{id:\"minecraft:lightning_bolt\"}", "&eLightning Bolt"},
            {"ghast_spawn_egg", "{id:\"minecraft:fireball\",ExplosionPower:5b}", "&cMega Fireball"},
            {"allay_spawn_egg", "{id:\"minecraft:experience_orb\",Value:1000}", "&aGiant XP Orb (1000)"},
            {"allay_spawn_egg", "{id:\"minecraft:ominous_item_spawner\",item:{id:\"minecraft:diamond\",count:1}}", "&bOminous Item Spawner (Diamond)"},
            {"allay_spawn_egg", "{id:\"minecraft:ominous_item_spawner\",item:{id:\"minecraft:heavy_core\",count:1}}", "&3Ominous Item Spawner (Heavy Core)"},
            {"allay_spawn_egg", "{id:\"minecraft:text_display\",text:\"Text Display\"}", "&bText Display"},
            {"allay_spawn_egg", "{id:\"minecraft:block_display\",block_state:" + state("minecraft:diamond_block", "{}") + "}","&bBlock Display"},
            {"allay_spawn_egg", "{id:\"minecraft:item_display\",item:{id:\"minecraft:diamond_sword\",count:1}}", "&bItem Display"},
            {"allay_spawn_egg", "{id:\"minecraft:interaction\"}", "&bInteraction Entity"},
            {"allay_spawn_egg", "{id:\"minecraft:marker\"}", "&7Marker Entity"},
            {"allay_spawn_egg", "{id:\"minecraft:area_effect_cloud\",Radius:3.0f,Duration:600}", "&dArea Effect Cloud"},
            // Curated portal / fire / bubble-column falling blocks
            {"ghast_spawn_egg", portal("nether_portal", "{axis:\"x\"}"), "&5Nether Portal &7(X axis)"},
            {"ghast_spawn_egg", portal("nether_portal", "{axis:\"z\"}"), "&5Nether Portal &7(Z axis)"},
            {"ender_dragon_spawn_egg", portal("end_portal", "{}"), "&3End Portal"},
            {"ender_dragon_spawn_egg", portal("end_gateway", "{}"), "&3End Gateway"},
            {"blaze_spawn_egg", portal("fire", "{}"), "&6Fire"},
            {"blaze_spawn_egg", portal("soul_fire", "{}"), "&bSoul Fire"},
            {"drowned_spawn_egg", portal("bubble_column", "{drag:\"true\"}"), "&9Bubble Column &7(down)"},
            {"drowned_spawn_egg", portal("bubble_column", "{drag:\"false\"}"), "&9Bubble Column &7(up)"},
    };

    private static String portal(String block, String properties) {
        return "{id:\"minecraft:falling_block\",Time:1,DropItem:0b,HurtEntities:0b,"
                + "BlockState:" + state("minecraft:" + block, properties) + "}";
    }

    /** A block state in entity data. The keys were Name and Properties before 26.3, and a server may be older than the game. */
    private static String state(String block, String properties) {
        return "{id:\"" + block + "\",Name:\"" + block + "\",properties:" + properties + ",Properties:" + properties + "}";
    }

    private static String enderman(String block, String properties) {
        return "{id:\"minecraft:enderman\",carriedBlockState:" + state("minecraft:" + block, properties) + "}";
    }

    /** {block, loot table}: suspicious blocks as they generate in each structure. */
    private static final String[][] SUSPICIOUS = {
            {"suspicious_sand", "minecraft:archaeology/desert_pyramid"},
            {"suspicious_sand", "minecraft:archaeology/desert_well"},
            {"suspicious_sand", "minecraft:archaeology/ocean_ruin_warm"},
            {"suspicious_gravel", "minecraft:archaeology/ocean_ruin_cold"},
            {"suspicious_gravel", "minecraft:archaeology/trail_ruins_common"},
            {"suspicious_gravel", "minecraft:archaeology/trail_ruins_rare"},
    };

    private static final Item[] POTION_FORMS = {Items.POTION, Items.SPLASH_POTION, Items.LINGERING_POTION, Items.TIPPED_ARROW};
    private static final String[] POTION_FORM_NAMES = {"Potion of ", "Splash Potion of ", "Lingering Potion of ", "Arrow of "};

    /**
     * Everything survival cannot give you: unobtainable blocks, invisible/fixed item frames, all
     * light levels, special mobs/entities, every no-item block as a falling-block egg, uncraftable
     * and unbrewable potions, ominous bottles, extended fireworks, stews of every effect, every
     * painting, a spawner for every entity type, and suspicious blocks with their loot.
     */
    static void unobtainable(CreativeModeTab.ItemDisplayParameters params, SafeOutput out) {
        for (String id : UNOBTAINABLE_ITEMS) out.accept(preset(params, id, "{}"));
        addItemFrameVariants(params, out);
        addLightLevels(out);
        for (String[] mob : SPECIAL_MOBS) {
            // An egg leaves out the riders, and servers may only allow an egg with its own mob.
            boolean caged = mob[1].contains("Passengers:[") || mob[1].contains("minecraft:illusioner");
            ItemStack egg = caged ? preset(params, "spawner", "{" + MobKit.cage(mob[1]) + MobKit.cageModel(mob[0])
                    + ",\"minecraft:lore\":[{text:\"" + MobKit.CAGE_NOTE + "\",color:\"yellow\",italic:0b}]}")
                    : preset(params, mob[0], "{\"minecraft:entity_data\":" + mob[1] + "}");
            if (!egg.isEmpty()) out.accept(name(egg, mob[2]));
        }
        addNoSpawnEggEntities(params, out);
        addNoItemBlockEggs(params, out);

        // Uncraftable potions (empty potion_contents) in every form.
        for (Item form : POTION_FORMS) {
            ItemStack uncraftable = new ItemStack(form);
            uncraftable.set(DataComponents.POTION_CONTENTS, net.minecraft.world.item.alchemy.PotionContents.EMPTY);
            out.accept(uncraftable);
        }

        // Base potions (water, mundane, thick, awkward) in splash, lingering and tipped arrow forms, plus luck in all forms.
        Set<String> extraPotions = Set.of("minecraft:water", "minecraft:mundane", "minecraft:thick", "minecraft:awkward", "minecraft:luck");
        params.holders().lookup(Registries.POTION).ifPresent(potions -> potions.listElements().forEach(p -> {
            String pid = ItemData.holderId(p);
            if (!extraPotions.contains(pid)) return;
            for (Item form : POTION_FORMS) {
                if (form == Items.POTION && !pid.equals("minecraft:luck")) continue;
                ItemStack stack = new ItemStack(form);
                stack.set(DataComponents.POTION_CONTENTS, new net.minecraft.world.item.alchemy.PotionContents(p));
                out.accept(stack);
            }
        }));

        // Potions of effects no brewing gives, in every form, plus suspicious stew of every effect.
        params.holders().lookup(Registries.MOB_EFFECT).ifPresent(effects -> {
            Set<String> brewable = new HashSet<>();
            params.holders().lookup(Registries.POTION).ifPresent(potions -> potions.listElements().forEach(p -> {
                if (ItemData.holderId(p).equals("minecraft:luck")) return;
                for (var e : p.value().getEffects()) brewable.add(ItemData.holderId(e.getEffect()));
            }));
            effects.listElements().forEach(effect -> {
                if (!brewable.contains(ItemData.holderId(effect))) {
                    int duration = effect.value().isInstantaneous() ? 1 : 3600;
                    for (int i = 0; i < POTION_FORMS.length; i++) {
                        ItemStack potion = new ItemStack(POTION_FORMS[i]);
                        potion.set(DataComponents.POTION_CONTENTS, new net.minecraft.world.item.alchemy.PotionContents(Optional.empty(), Optional.empty(),
                                List.of(new net.minecraft.world.effect.MobEffectInstance(effect, duration, 0)), Optional.empty()));
                        potion.set(DataComponents.ITEM_NAME, Component.literal(POTION_FORM_NAMES[i]).append(Component.translatable(effect.value().getDescriptionId())));
                        out.accept(potion);
                    }
                }
                ItemStack stew = new ItemStack(Items.SUSPICIOUS_STEW);
                stew.set(DataComponents.SUSPICIOUS_STEW_EFFECTS, new net.minecraft.world.item.component.SuspiciousStewEffects(
                        List.of(new net.minecraft.world.item.component.SuspiciousStewEffects.Entry(effect, effect.value().isInstantaneous() ? 1 : 200))));
                stew.set(DataComponents.ITEM_NAME, Component.literal("Suspicious Stew of ").append(Component.translatable(effect.value().getDescriptionId())));
                out.accept(stew);
            });
        });

        // Ominous bottles (all levels I-V).
        for (int amp = 0; amp <= 4; amp++) {
            ItemStack bottle = new ItemStack(Items.OMINOUS_BOTTLE);
            bottle.set(DataComponents.OMINOUS_BOTTLE_AMPLIFIER, new net.minecraft.world.item.component.OminousBottleAmplifier(amp));
            out.accept(bottle);
        }

        // Firework rockets with unobtainable flight durations.
        for (int flight : new int[]{0, 4, 10, 127, 255}) {
            ItemStack rocket = new ItemStack(Items.FIREWORK_ROCKET);
            rocket.set(DataComponents.FIREWORKS, new net.minecraft.world.item.component.Fireworks(flight, List.of()));
            rocket.set(DataComponents.ITEM_NAME, Component.literal("Firework Rocket (Flight " + flight + ")"));
            out.accept(rocket);
        }

        // Every painting, including the ones that never hang in the world on their own.
        params.holders().lookup(Registries.PAINTING_VARIANT).ifPresent(variants -> variants.listElements().forEach(v -> {
            ItemStack painting = new ItemStack(Items.PAINTING);
            painting.set(DataComponents.PAINTING_VARIANT, v);
            out.accept(painting);
        }));

        // A spawner for every entity type in the registry (excluding player).
        for (net.minecraft.world.entity.EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
            String entityId = BuiltInRegistries.ENTITY_TYPE.getKey(type).toString();
            if (entityId.equals("minecraft:player")) continue;
            ItemStack spawner = preset(params, "spawner", "{\"minecraft:block_entity_data\":{id:\"minecraft:mob_spawner\",SpawnData:{entity:{id:\"" + entityId + "\"}}}}");
            if (spawner.isEmpty()) continue;
            Component mobName = Component.translatable(type.getDescriptionId());
            spawner.set(DataComponents.ITEM_NAME, Component.empty().append(mobName).append(" Spawner"));
            out.accept(spawner);
        }

        // Suspicious blocks with their structure loot, and one with a diamond waiting inside.
        for (String[] s : SUSPICIOUS) {
            ItemStack block = preset(params, s[0], "{\"minecraft:block_entity_data\":{id:\"minecraft:brushable_block\",LootTable:\"" + s[1] + "\"}}");
            if (block.isEmpty()) continue;
            String where = s[1].substring(s[1].indexOf('/') + 1).replace('_', ' ');
            block.set(DataComponents.LORE, new net.minecraft.world.item.component.ItemLore(List.of(
                    Component.literal("Loot: " + where).withStyle(s2 -> s2.withItalic(false).withColor(net.minecraft.ChatFormatting.GRAY)))));
            out.accept(block);
        }
        for (String id : new String[]{"suspicious_sand", "suspicious_gravel"}) {
            out.accept(name(preset(params, id, "{\"minecraft:block_entity_data\":{id:\"minecraft:brushable_block\",item:{id:\"minecraft:diamond\",count:1}}}"),
                    "&bSuspicious " + (id.endsWith("sand") ? "Sand" : "Gravel") + " (Diamond)"));
        }
    }

    // ---------------------------------------------------------------- block states

    /** Combinations the per-property scan below cannot make: several properties at once. */
    private static final String[][] STATE_COMBOS = {
            {"minecraft:candle", "lit=true,candles=4"},
            {"minecraft:candle", "lit=true,candles=4,waterlogged=true"},
            {"minecraft:campfire", "lit=true,waterlogged=true"},
            {"minecraft:soul_campfire", "lit=true,waterlogged=true"},
            {"minecraft:sea_pickle", "pickles=4,waterlogged=false"},
            {"minecraft:brown_mushroom_block", "north=false,south=false,east=false,west=false,up=false,down=false"},
            {"minecraft:red_mushroom_block", "north=false,south=false,east=false,west=false,up=false,down=false"},
            {"minecraft:mushroom_stem", "north=false,south=false,east=false,west=false,up=false,down=false"},
            {"minecraft:chiseled_bookshelf", "slot_0_occupied=true,slot_1_occupied=true,slot_2_occupied=true,slot_3_occupied=true,slot_4_occupied=true,slot_5_occupied=true"},
            {"minecraft:brewing_stand", "has_bottle_0=true,has_bottle_1=true,has_bottle_2=true"},
            {"minecraft:creaking_heart", "creaking_heart_state=awake,natural=true"},
            {"minecraft:glow_berries", "berries=true,age=25"},
            {"minecraft:mangrove_propagule", "hanging=true,age=4"},
            {"minecraft:pointed_dripstone", "thickness=tip_merge,vertical_direction=down"},
    };

    /** Pure placement-direction / rotation properties that create dozens of identical directional copies. */
    private static final Set<String> ORIENTATION_PROPS = Set.of(
            "facing", "axis", "rotation", "hinge", "face", "orientation",
            "north", "south", "east", "west", "up", "down",
            "distance"
    );

    /**
     * Every meaningful BlockState combination of every BlockItem (waterlogged, lit, open, powered,
     * double slabs, halves, shapes, ages, candles, pickles, layers, modes, ominous, note/instrument,
     * etc.) without directional/rotation spam. Each item's name includes its state summary.
     */
    static void blockStates(CreativeModeTab.ItemDisplayParameters params, SafeOutput out) {
        Set<String> done = new HashSet<>();
        for (String[] combo : STATE_COMBOS) {
            if (done.add(combo[0] + "|" + combo[1])) variant(params, out, combo[0], combo[1]);
        }
        for (net.minecraft.world.level.block.Block block : BuiltInRegistries.BLOCK) {
            if (!(block.asItem() instanceof net.minecraft.world.item.BlockItem blockItem) || blockItem.getBlock() != block) continue;
            String id = BuiltInRegistries.ITEM.getKey(blockItem).toString();
            BlockState def = block.defaultBlockState();
            List<net.minecraft.world.level.block.state.properties.Property<?>> properties = new ArrayList<>();
            for (net.minecraft.world.level.block.state.properties.Property<?> p : block.getStateDefinition().getProperties()) {
                if (!ORIENTATION_PROPS.contains(p.getName())) properties.add(p);
            }
            if (properties.isEmpty()) continue;
            Component baseName = new ItemStack(blockItem).getHoverName();
            for (BlockState bs : block.getStateDefinition().getPossibleStates()) {
                if (bs == def) continue;
                Map<String, String> diff = new LinkedHashMap<>();
                StringBuilder key = new StringBuilder();
                StringBuilder lore = new StringBuilder();
                for (net.minecraft.world.level.block.state.properties.Property<?> p : properties) {
                    String val = nonDefaultValue(def, bs, p);
                    if (val == null) continue;
                    diff.put(p.getName(), val);
                    if (key.length() > 0) {
                        key.append(',');
                        lore.append(", ");
                    }
                    key.append(p.getName()).append('=').append(val);
                    lore.append(p.getName()).append(": ").append(val);
                }
                if (diff.isEmpty() || !done.add(id + "|" + key)) continue;
                ItemStack stack = new ItemStack(blockItem);
                stack.set(DataComponents.BLOCK_STATE, new net.minecraft.world.item.component.BlockItemStateProperties(diff));
                stack.set(DataComponents.ITEM_NAME, Component.empty().append(baseName)
                        .append(Component.literal(" (" + formatStateSummary(diff) + ")").withStyle(net.minecraft.ChatFormatting.GRAY)));
                stack.set(DataComponents.LORE, new net.minecraft.world.item.component.ItemLore(List.of(
                        Component.literal(lore.toString())
                                .withStyle(s -> s.withItalic(false).withColor(net.minecraft.ChatFormatting.GRAY)))));
                out.accept(stack);
            }
        }
    }

    /** Formats a block state diff into a readable name suffix, e.g. "Double, Waterlogged" or "Harp, Note 12". */
    private static String formatStateSummary(Map<String, String> props) {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> e : props.entrySet()) {
            if (sb.length() > 0) sb.append(", ");
            String k = e.getKey();
            String v = e.getValue();
            if ("true".equals(v)) {
                sb.append(pretty(k));
            } else if ("false".equals(v)) {
                if ("waterlogged".equals(k)) sb.append("Dry");
                else if ("lit".equals(k)) sb.append("Unlit");
                else if ("open".equals(k)) sb.append("Closed");
                else sb.append("No ").append(pretty(k));
            } else if (isNumber(v)) {
                sb.append(pretty(k)).append(' ').append(v);
            } else {
                sb.append(pretty(v));
            }
        }
        return sb.toString();
    }

    private static boolean isNumber(String s) {
        if (s.isEmpty()) return false;
        for (int i = 0; i < s.length(); i++) {
            if (!Character.isDigit(s.charAt(i))) return false;
        }
        return true;
    }

    private static <T extends Comparable<T>> String nonDefaultValue(BlockState def, BlockState state,
                                                                    net.minecraft.world.level.block.state.properties.Property<T> p) {
        T val = state.getValue(p);
        return val.equals(def.getValue(p)) ? null : p.getName(val);
    }

    /** The block item with a block_state, a descriptive name, and a gray lore line naming the state. */
    private static void variant(CreativeModeTab.ItemDisplayParameters params, SafeOutput out, String id, String state) {
        String fullId = id.contains(":") ? id : "minecraft:" + id;
        Item item = ItemData.itemById(fullId).orElse(Items.AIR);
        if (item == Items.AIR) return;
        Map<String, String> props = new LinkedHashMap<>();
        for (String pair : state.split(",")) {
            int eq = pair.indexOf('=');
            props.put(pair.substring(0, eq), pair.substring(eq + 1));
        }
        ItemStack stack = new ItemStack(item);
        Component baseName = stack.getHoverName();
        stack.set(DataComponents.BLOCK_STATE, new net.minecraft.world.item.component.BlockItemStateProperties(props));
        stack.set(DataComponents.ITEM_NAME, Component.empty().append(baseName)
                .append(Component.literal(" (" + formatStateSummary(props) + ")").withStyle(net.minecraft.ChatFormatting.GRAY)));
        stack.set(DataComponents.LORE, new net.minecraft.world.item.component.ItemLore(List.of(
                Component.literal(state.replace(",", ", ").replace("=", ": "))
                        .withStyle(s -> s.withItalic(false).withColor(net.minecraft.ChatFormatting.GRAY)))));
        out.accept(stack);
    }

    // ---------------------------------------------------------------- nearby blocks

    static void nearbyBlocks(CreativeModeTab.ItemDisplayParameters params, SafeOutput out) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        LocalPlayer player = mc.player;
        if (level == null || player == null) return;
        int r = Config.get().nearbyBlocksTabRadius;
        HolderLookup.Provider registries = level.registryAccess();
        BlockPos center = player.blockPosition();
        // As in the original: each block counted, fluid sources as buckets, block entities with
        // their data, bedrock skipped, rarest first. The count is the stack size.
        Map<Item, Integer> counts = new LinkedHashMap<>();
        Set<ItemStack> withData = net.minecraft.world.item.ItemStackLinkedSet.createTypeAndComponentsSet();
        List<ItemStack> dataStacks = new ArrayList<>();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int dx = -r; dx < r; dx++) {
            for (int dy = -r; dy < r; dy++) {
                for (int dz = -r; dz < r; dz++) {
                    pos.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                    if (level.isOutsideBuildHeight(pos) || !level.isLoaded(pos)) continue;
                    BlockState state = level.getBlockState(pos);
                    if (state.isAir() || state.is(net.minecraft.world.level.block.Blocks.BEDROCK)) continue;
                    Item item = state.getBlock().asItem();
                    if (state.getBlock() instanceof net.minecraft.world.level.block.LiquidBlock) {
                        if (!state.getFluidState().isSource()) continue;
                        item = infinityitemeditor.compat.McCompat.bucket(state.getFluidState().getType());
                    }
                    if (item == Items.AIR) continue;
                    if (state.hasBlockEntity()) {
                        BlockEntity be = level.getBlockEntity(pos);
                        if (be != null) {
                            try {
                                ItemStack stack = blockEntityStack(be, registries);
                                if (!stack.isEmpty()) {
                                    if (withData.add(stack)) {
                                        dataStacks.add(stack);
                                    } else {
                                        for (ItemStack ex : dataStacks) {
                                            if (ItemStack.isSameItemSameComponents(ex, stack)) {
                                                ex.setCount(Math.min(ex.getMaxStackSize(), ex.getCount() + 1));
                                                break;
                                            }
                                        }
                                    }
                                    continue;
                                }
                            } catch (RuntimeException e) {
                                // Fall back to the plain item below.
                            }
                        }
                    }
                    counts.merge(item, 1, Integer::sum);
                }
            }
        }
        for (ItemStack stack : dataStacks) out.accept(stack, stack.getCount());
        // Plain vanilla items (no marker data), rarest first, each as a stack of how many were
        // found nearby (up to the item's max stack size).
        counts.entrySet().stream()
                .sorted(Map.Entry.comparingByValue())
                .forEach(e -> out.accept(new ItemStack(e.getKey()), e.getValue()));
    }

    // ---------------------------------------------------------------- mob variants

    /**
     * Every variant the game has, ready to take: an axolotl bucket per color, the 22 named
     * tropical fish, salmon sizes, and a spawn egg per variant of every mob that has them (wolves,
     * cats, frogs, pigs, cows, chickens, villager types, foxes, parrots, rabbits, horses, llamas,
     * mooshrooms, sheep and shulker colors...). Each is named after its variant.
     */
    static void variants(CreativeModeTab.ItemDisplayParameters params, SafeOutput out) {
        for (var v : net.minecraft.world.entity.animal.axolotl.Axolotl.Variant.values()) {
            variant(out, "axolotl_bucket", DataComponents.AXOLOTL_VARIANT, v, v.getSerializedName());
        }
        for (var v : net.minecraft.world.entity.animal.axolotl.Axolotl.Variant.values()) {
            variant(out, "axolotl_spawn_egg", DataComponents.AXOLOTL_VARIANT, v, v.getSerializedName());
        }
        List<net.minecraft.world.entity.animal.fish.TropicalFish.Variant> fish = net.minecraft.world.entity.animal.fish.TropicalFish.COMMON_VARIANTS;
        for (int i = 0; i < fish.size(); i++) {
            var v = fish.get(i);
            for (String fishItem : new String[]{"tropical_fish_bucket", "tropical_fish_spawn_egg"}) {
                ItemStack stack = itemOf(fishItem);
                if (stack.isEmpty()) continue;
                stack.set(DataComponents.TROPICAL_FISH_PATTERN, v.pattern());
                stack.set(DataComponents.TROPICAL_FISH_BASE_COLOR, v.baseColor());
                stack.set(DataComponents.TROPICAL_FISH_PATTERN_COLOR, v.patternColor());
                stack.set(DataComponents.ITEM_NAME, Component.translatable(net.minecraft.world.entity.animal.fish.TropicalFish.getPredefinedName(i))
                        .append(" ").append(stack.getHoverName()));
                out.accept(stack);
            }
        }
        for (var pat : net.minecraft.world.entity.animal.fish.TropicalFish.Pattern.values()) {
            variant(out, "tropical_fish_spawn_egg", DataComponents.TROPICAL_FISH_PATTERN, pat, pat.getSerializedName());
        }
        for (var v : net.minecraft.world.entity.animal.fish.Salmon.Variant.values()) {
            variant(out, "salmon_bucket", DataComponents.SALMON_SIZE, v, v.getSerializedName());
            variant(out, "salmon_spawn_egg", DataComponents.SALMON_SIZE, v, v.getSerializedName());
        }
        holders(out, "wolf_spawn_egg", DataComponents.WOLF_VARIANT, Registries.WOLF_VARIANT);
        holders(out, "wolf_spawn_egg", DataComponents.WOLF_SOUND_VARIANT, Registries.WOLF_SOUND_VARIANT);
        for (var c : net.minecraft.world.item.DyeColor.values()) variant(out, "wolf_spawn_egg", DataComponents.WOLF_COLLAR, c, c.getSerializedName() + "_collar");
        holders(out, "cat_spawn_egg", DataComponents.CAT_VARIANT, Registries.CAT_VARIANT);
        holders(out, "cat_spawn_egg", DataComponents.CAT_SOUND_VARIANT, Registries.CAT_SOUND_VARIANT);
        for (var c : net.minecraft.world.item.DyeColor.values()) variant(out, "cat_spawn_egg", DataComponents.CAT_COLLAR, c, c.getSerializedName() + "_collar");
        holders(out, "frog_spawn_egg", DataComponents.FROG_VARIANT, Registries.FROG_VARIANT);
        holders(out, "pig_spawn_egg", DataComponents.PIG_VARIANT, Registries.PIG_VARIANT);
        holders(out, "pig_spawn_egg", DataComponents.PIG_SOUND_VARIANT, Registries.PIG_SOUND_VARIANT);
        holders(out, "cow_spawn_egg", DataComponents.COW_VARIANT, Registries.COW_VARIANT);
        holders(out, "cow_spawn_egg", DataComponents.COW_SOUND_VARIANT, Registries.COW_SOUND_VARIANT);
        holders(out, "chicken_spawn_egg", DataComponents.CHICKEN_VARIANT, Registries.CHICKEN_VARIANT);
        holders(out, "chicken_spawn_egg", DataComponents.CHICKEN_SOUND_VARIANT, Registries.CHICKEN_SOUND_VARIANT);
        holders(out, "zombie_nautilus_spawn_egg", DataComponents.ZOMBIE_NAUTILUS_VARIANT, Registries.ZOMBIE_NAUTILUS_VARIANT);
        holders(out, "villager_spawn_egg", DataComponents.VILLAGER_VARIANT, Registries.VILLAGER_TYPE);
        holders(out, "zombie_villager_spawn_egg", DataComponents.VILLAGER_VARIANT, Registries.VILLAGER_TYPE);
        // Every villager profession (Novice & Master) for both Villager and Zombie Villager.
        for (var prof : BuiltInRegistries.VILLAGER_PROFESSION) {
            String profId = BuiltInRegistries.VILLAGER_PROFESSION.getKey(prof).toString();
            String label = pretty(profId.substring(profId.indexOf(':') + 1));
            for (String[] pair : new String[][]{{"villager_spawn_egg", "minecraft:villager", "Villager"}, {"zombie_villager_spawn_egg", "minecraft:zombie_villager", "Zombie Villager"}}) {
                ItemStack master = preset(params, pair[0], "{\"minecraft:entity_data\":{id:\"" + pair[1] + "\",VillagerData:{profession:\"" + profId + "\",type:\"minecraft:plains\",level:5}}}");
                if (!master.isEmpty()) out.accept(name(master, "&eMaster " + label + " " + pair[2]));
            }
        }
        // Copper golem weather states.
        for (String weather : new String[]{"unaffected", "exposed", "weathered", "oxidized"}) {
            ItemStack golem = preset(params, "copper_golem_spawn_egg", "{\"minecraft:entity_data\":{id:\"minecraft:copper_golem\",weather_state:\"" + weather + "\"}}");
            if (!golem.isEmpty()) out.accept(name(golem, "&6" + pretty(weather) + " Copper Golem"));
        }
        // All panda genes.
        for (String gene : new String[]{"normal", "lazy", "worried", "playful", "brown", "weak", "aggressive"}) {
            ItemStack panda = preset(params, "panda_spawn_egg", "{\"minecraft:entity_data\":{id:\"minecraft:panda\",MainGene:\"" + gene + "\",HiddenGene:\"" + gene + "\"}}");
            if (!panda.isEmpty()) out.accept(name(panda, "&f" + pretty(gene) + " Panda"));
        }
        // All armadillo states.
        for (String st : new String[]{"idle", "rolling", "scared", "unrolling"}) {
            ItemStack arm = preset(params, "armadillo_spawn_egg", "{\"minecraft:entity_data\":{id:\"minecraft:armadillo\",state:\"" + st + "\"}}");
            if (!arm.isEmpty()) out.accept(name(arm, "&6" + pretty(st) + " Armadillo"));
        }
        // All pufferfish puff states.
        for (int puff = 0; puff <= 2; puff++) {
            ItemStack pf = preset(params, "pufferfish_spawn_egg", "{\"minecraft:entity_data\":{id:\"minecraft:pufferfish\",PuffState:" + puff + "}}");
            if (!pf.isEmpty()) out.accept(name(pf, "&ePufferfish (Puff " + puff + ")"));
        }
        // All cushion colors.
        for (var c : net.minecraft.world.item.DyeColor.values()) {
            ItemStack cushion = preset(params, "allay_spawn_egg", "{\"minecraft:entity_data\":{id:\"minecraft:cushion\",color:\"" + c.getSerializedName() + "\"}}");
            if (!cushion.isEmpty()) out.accept(name(cushion, "&f" + pretty(c.getSerializedName()) + " Cushion"));
        }
        // All goat horn instruments.
        params.holders().lookup(Registries.INSTRUMENT).ifPresent(instruments -> instruments.listElements().forEach(inst -> {
            ItemStack horn = new ItemStack(Items.GOAT_HORN);
            horn.set(DataComponents.INSTRUMENT, new net.minecraft.world.item.component.InstrumentComponent(inst));
            out.accept(horn);
        }));
        for (var v : net.minecraft.world.entity.animal.fox.Fox.Variant.values()) variant(out, "fox_spawn_egg", DataComponents.FOX_VARIANT, v, v.getSerializedName());
        for (var v : net.minecraft.world.entity.animal.parrot.Parrot.Variant.values()) variant(out, "parrot_spawn_egg", DataComponents.PARROT_VARIANT, v, v.getSerializedName());
        for (var v : net.minecraft.world.entity.animal.rabbit.Rabbit.Variant.values()) variant(out, "rabbit_spawn_egg", DataComponents.RABBIT_VARIANT, v, v.getSerializedName());
        for (var v : net.minecraft.world.entity.animal.equine.Variant.values()) {
            variant(out, "horse_spawn_egg", DataComponents.HORSE_VARIANT, v, v.getSerializedName());
            for (var m : net.minecraft.world.entity.animal.equine.Markings.values()) {
                if (m == net.minecraft.world.entity.animal.equine.Markings.NONE) continue;
                int packed = (v.getId() & 0xFF) | ((m.getId() & 0xFF) << 8);
                ItemStack horse = preset(params, "horse_spawn_egg", "{\"minecraft:entity_data\":{id:\"minecraft:horse\",Variant:" + packed + "}}");
                if (!horse.isEmpty()) out.accept(name(horse, "&f" + pretty(v.getSerializedName()) + " Horse (" + pretty(m.name().toLowerCase(java.util.Locale.ROOT)) + ")"));
            }
        }
        for (var v : net.minecraft.world.entity.animal.equine.Llama.Variant.values()) {
            variant(out, "llama_spawn_egg", DataComponents.LLAMA_VARIANT, v, v.getSerializedName());
            variant(out, "trader_llama_spawn_egg", DataComponents.LLAMA_VARIANT, v, v.getSerializedName());
        }
        for (var v : net.minecraft.world.entity.animal.cow.MushroomCow.Variant.values()) variant(out, "mooshroom_spawn_egg", DataComponents.MOOSHROOM_VARIANT, v, v.getSerializedName());
        for (var c : net.minecraft.world.item.DyeColor.values()) variant(out, "sheep_spawn_egg", DataComponents.SHEEP_COLOR, c, c.getSerializedName());
        for (var c : net.minecraft.world.item.DyeColor.values()) variant(out, "shulker_spawn_egg", DataComponents.SHULKER_COLOR, c, c.getSerializedName());
    }

    private static ItemStack itemOf(String id) {
        return ItemData.itemById("minecraft:" + id).map(ItemStack::new).orElse(ItemStack.EMPTY);
    }

    /** The item with one variant set and named after it: "Blue Axolotl Bucket". */
    private static <T> void variant(SafeOutput out, String itemId, net.minecraft.core.component.DataComponentType<T> type, T value, String label) {
        ItemStack stack = itemOf(itemId);
        if (stack.isEmpty()) return;
        try {
            Component base = stack.getHoverName();
            stack.set(type, value);
            stack.set(DataComponents.ITEM_NAME, Component.literal(pretty(label) + " ").append(base));
            out.accept(stack);
        } catch (RuntimeException e) {
            // A variant this version does not have.
        }
    }

    private static <T> void holders(SafeOutput out, String itemId, net.minecraft.core.component.DataComponentType<Holder<T>> type,
                                    net.minecraft.resources.ResourceKey<? extends net.minecraft.core.Registry<? extends T>> registry) {
        List<Holder<T>> all = new ArrayList<>(ItemData.<T>holders(registry));
        all.sort((a, b) -> ItemData.holderId(a).compareTo(ItemData.holderId(b)));
        for (Holder<T> h : all) {
            String id = ItemData.holderId(h);
            variant(out, itemId, type, h, id.substring(id.indexOf(':') + 1));
        }
    }

    /** "red_blue" -> "Red Blue". */
    private static String pretty(String id) {
        StringBuilder b = new StringBuilder();
        for (String part : id.split("[_/]")) {
            if (part.isEmpty()) continue;
            if (b.length() > 0) b.append(' ');
            b.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        }
        return b.toString();
    }

    // ---------------------------------------------------------------- sulfur cubes

    private static final String[] SULFUR_ITEMS = {
            "sulfur", "potent_sulfur", "sulfur_spike", "sulfur_slab", "sulfur_stairs", "sulfur_wall",
            "polished_sulfur", "polished_sulfur_slab", "polished_sulfur_stairs", "polished_sulfur_wall",
            "sulfur_bricks", "sulfur_brick_slab", "sulfur_brick_stairs", "sulfur_brick_wall",
            "chiseled_sulfur", "sulfur_cube_bucket", "sulfur_cube_spawn_egg"
    };

    private static final String[] SULFUR_SPECIAL_BLOCKS = {
            "bedrock", "command_block", "spawner", "dragon_egg", "barrier",
            "beacon", "netherite_block", "diamond_block", "end_portal_frame", "tnt"
    };

    /**
     * Dedicated Sulfur Cubes tab: every sulfur block/item, special Sulfur Cube states (baby,
     * age-locked, giant, primed), every item in every SulfurCubeArchetype as both a Sulfur Cube
     * Bucket and Spawn Egg, plus iconic unobtainable blocks absorbed into Sulfur Cubes.
     */
    static void sulfurCubes(CreativeModeTab.ItemDisplayParameters params, SafeOutput out) {
        for (String id : SULFUR_ITEMS) {
            ItemStack s = itemOf(id);
            if (!s.isEmpty()) out.accept(s);
        }
        // Special Sulfur Cube NBT states
        String[][] states = {
                {"sulfur_cube_spawn_egg", "{id:\"minecraft:sulfur_cube\",Size:1,age:-24000,age_locked:1b}", "&ePermanent Baby Sulfur Cube"},
                {"sulfur_cube_spawn_egg", "{id:\"minecraft:sulfur_cube\",Size:2}", "&eAdult Sulfur Cube"},
                {"sulfur_cube_spawn_egg", "{id:\"minecraft:sulfur_cube\",Size:10}", "&eGiant Sulfur Cube"},
                {"sulfur_cube_spawn_egg", "{id:\"minecraft:sulfur_cube\",fuse:80}", "&cPrimed Sulfur Cube"},
        };
        for (String[] st : states) {
            ItemStack egg = preset(params, st[0], "{\"minecraft:entity_data\":" + st[1] + "}");
            if (!egg.isEmpty()) out.accept(name(egg, st[2]));
        }
        // Permanent baby Sulfur Cube Bucket
        ItemStack babyBucket = preset(params, "sulfur_cube_bucket", "{\"minecraft:bucket_entity_data\":{age:-24000,age_locked:1b}}");
        if (!babyBucket.isEmpty()) out.accept(name(babyBucket, "&ePermanent Baby Sulfur Cube Bucket"));

        // Every SulfurCubeArchetype and every item it accepts, as a Sulfur Cube Bucket.
        params.holders().lookup(Registries.SULFUR_CUBE_ARCHETYPE).ifPresent(archetypes -> {
            List<Holder.Reference<net.minecraft.world.entity.SulfurCubeArchetype>> sorted = new ArrayList<>();
            archetypes.listElements().forEach(sorted::add);
            sorted.sort((a, b) -> ItemData.holderId(a).compareTo(ItemData.holderId(b)));
            for (var arch : sorted) {
                String archId = ItemData.holderId(arch);
                String archLabel = pretty(archId.substring(archId.indexOf(':') + 1));
                for (Holder<Item> itemHolder : arch.value().items()) {
                    Item absorbed = itemHolder.value();
                    if (absorbed == Items.AIR) continue;
                    addSulfurBucket(out, absorbed, archLabel);
                }
            }
        });

        // Iconic / unobtainable blocks absorbed into Sulfur Cube Buckets.
        for (String blockId : SULFUR_SPECIAL_BLOCKS) {
            Item absorbed = ItemData.itemById("minecraft:" + blockId).orElse(Items.AIR);
            if (absorbed != Items.AIR) addSulfurBucket(out, absorbed, "Custom");
        }
    }

    private static void addSulfurBucket(SafeOutput out, Item absorbed, String archetypeLabel) {
        ItemStack contentStack = new ItemStack(absorbed);
        if (contentStack.isEmpty()) return;
        ItemStack stack = itemOf("sulfur_cube_bucket");
        if (stack.isEmpty()) return;
        stack.set(DataComponents.SULFUR_CUBE_CONTENT, net.minecraft.world.item.component.SulfurCubeContent.ofNonEmpty(contentStack));
        stack.set(DataComponents.ITEM_NAME, Component.literal(archetypeLabel + " Sulfur Cube Bucket (")
                .append(contentStack.getHoverName()).append(")"));
        out.accept(stack);
    }

    // ---------------------------------------------------------------- nearby players

    /**
     * Each nearby player's head (named), then their items: what they hold and wear, or with op
     * their whole inventory and ender chest, fetched from the server when the tab opens.
     */
    static void nearbyPlayers(CreativeModeTab.ItemDisplayParameters params, SafeOutput out) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        LocalPlayer self = mc.player;
        if (level == null || self == null) return;
        List<net.minecraft.world.entity.player.Player> players = new ArrayList<>();
        for (net.minecraft.world.entity.player.Player p : level.players()) {
            if (p != self && p.distanceToSqr(self) <= 128 * 128) players.add(p);
        }
        players.sort((a, b) -> Double.compare(a.distanceToSqr(self), b.distanceToSqr(self)));
        for (net.minecraft.world.entity.player.Player p : players) {
            try {
                ItemStack head = new ItemStack(Items.PLAYER_HEAD);
                head.set(DataComponents.PROFILE, p.getProfile());
                head.set(DataComponents.CUSTOM_NAME, Component.literal(p.getName().getString())
                        .withStyle(s -> s.withItalic(false).withColor(net.minecraft.ChatFormatting.YELLOW)));
                out.accept(head);
                infinityitemeditor.core.InventoryCopy.Snapshot full = infinityitemeditor.core.InventoryCopy.fetched(p.getUUID());
                if (full != null) {
                    for (ItemStack s : full.inventory()) out.accept(s, s.getCount());
                    for (ItemStack s : full.ender()) out.accept(s, s.getCount());
                } else {
                    for (net.minecraft.world.entity.EquipmentSlot slot : net.minecraft.world.entity.EquipmentSlot.values()) {
                        ItemStack s = p.getItemBySlot(slot);
                        out.accept(s, s.getCount());
                    }
                }
            } catch (RuntimeException e) {
                // One odd player must not hide the others.
            }
        }
        if (!players.isEmpty()) {
            infinityitemeditor.core.InventoryCopy.fetchAll(mc, players, ModTabs::refreshNearbyPlayers);
        }
    }

    // ---------------------------------------------------------------- loaded block entities

    static void loadedBlockEntities(CreativeModeTab.ItemDisplayParameters params, SafeOutput out) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        LocalPlayer player = mc.player;
        if (level == null || player == null) return;
        HolderLookup.Provider registries = level.registryAccess();
        int radius = mc.options.getEffectiveRenderDistance();
        int pcx = player.blockPosition().getX() >> 4, pcz = player.blockPosition().getZ() >> 4;
        int count = 0;
        for (int cx = pcx - radius; cx <= pcx + radius && count < MAX_BLOCK_ENTITIES; cx++) {
            for (int cz = pcz - radius; cz <= pcz + radius && count < MAX_BLOCK_ENTITIES; cz++) {
                LevelChunk chunk = level.getChunkSource().getChunk(cx, cz, ChunkStatus.FULL, false);
                if (chunk == null) continue;
                for (BlockEntity be : new ArrayList<>(chunk.getBlockEntities().values())) {
                    try {
                        ItemStack stack = blockEntityStack(be, registries);
                        if (!stack.isEmpty()) {
                            out.accept(stack);
                            count++;
                        }
                    } catch (RuntimeException e) {
                        // One odd block entity must not hide the others.
                    }
                }
            }
        }
        // Armor stands: identical ones stack, as in the original tab.
        List<ItemStack> stands = new ArrayList<>();
        for (Entity entity : level.entitiesForRendering()) {
            if (!(entity instanceof ArmorStand stand) || entity.distanceToSqr(player) > 128 * 128) continue;
            try {
                TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registries);
                stand.saveWithoutId(output);
                CompoundTag tag = output.buildResult();
                for (String key : new String[]{"Pos", "Motion", "UUID", "Rotation", "FallDistance", "Fire", "Air", "OnGround", "PortalCooldown", "fall_distance"}) {
                    tag.remove(key);
                }
                ItemStack stack = new ItemStack(Items.ARMOR_STAND);
                stack.set(DataComponents.ENTITY_DATA, TypedEntityData.of(EntityTypes.ARMOR_STAND, tag));
                if (stand.hasCustomName()) stack.set(DataComponents.CUSTOM_NAME, stand.getCustomName());
                boolean found = false;
                for (ItemStack ex : stands) {
                    if (ItemStack.isSameItemSameComponents(ex, stack)) {
                        ex.setCount(Math.min(ex.getMaxStackSize(), ex.getCount() + 1));
                        found = true;
                        break;
                    }
                }
                if (!found) stands.add(stack);
            } catch (RuntimeException e) {
                // skip
            }
        }
        for (ItemStack stack : stands) out.accept(stack, stack.getCount());
    }

    private static ItemStack blockEntityStack(BlockEntity be, HolderLookup.Provider registries) {
        // Exactly what vanilla's Ctrl + pick block builds (ServerGamePacketListenerImpl.addBlockDataToItem):
        // the block's own clone item, the block entity data without the parts that are already
        // item components, then those components. Keeping both copies made the item differ from a
        // vanilla one, and servers such as TotalFreedom deleted it as cursed.
        BlockState state = be.getBlockState();
        Item item = state.getBlock().asItem();
        if (item == Items.AIR) return ItemStack.EMPTY;
        ItemStack stack = be.getLevel() != null ? state.getCloneItemStack(be.getLevel(), be.getBlockPos(), true) : new ItemStack(item);
        if (stack.isEmpty()) stack = new ItemStack(item);
        try (ProblemReporter.ScopedCollector reporter = new ProblemReporter.ScopedCollector(be.problemPath(), InfinityItemEditor.LOGGER)) {
            TagValueOutput output = TagValueOutput.createWithContext(reporter, registries);
            be.saveCustomOnly(output);
            be.removeComponentsFromTag(output);
            net.minecraft.world.item.BlockItem.setBlockEntityData(stack, be.getType(), output);
            stack.applyComponents(be.collectComponents());
        }
        stack.setCount(1);
        return ItemStack.validateStrict(stack).result().orElse(new ItemStack(item));
    }

    // ---------------------------------------------------------------- armor trims

    static void trims(CreativeModeTab.ItemDisplayParameters params, SafeOutput out) {
        Optional<? extends HolderLookup.RegistryLookup<TrimPattern>> patterns = params.holders().lookup(Registries.TRIM_PATTERN);
        Optional<? extends HolderLookup.RegistryLookup<TrimMaterial>> materials = params.holders().lookup(Registries.TRIM_MATERIAL);
        if (patterns.isEmpty() || materials.isEmpty()) return;
        List<Holder<TrimMaterial>> materialList = new ArrayList<>();
        materials.get().listElements().forEach(materialList::add);
        materialList.sort((a, b) -> ItemData.holderId(a).compareTo(ItemData.holderId(b)));
        List<Holder<TrimPattern>> patternList = new ArrayList<>();
        patterns.get().listElements().forEach(patternList::add);
        patternList.sort((a, b) -> ItemData.holderId(a).compareTo(ItemData.holderId(b)));
        Item[] pieces = {Items.NETHERITE_HELMET, Items.NETHERITE_CHESTPLATE, Items.NETHERITE_LEGGINGS, Items.NETHERITE_BOOTS};
        for (Holder<TrimPattern> pattern : patternList) {
            for (Holder<TrimMaterial> material : materialList) {
                for (Item piece : pieces) {
                    ItemStack stack = new ItemStack(piece);
                    stack.set(DataComponents.TRIM, new ArmorTrim(material, pattern));
                    out.accept(stack);
                }
            }
        }
    }

    // ---------------------------------------------------------------- Update Aquatic / Village & Pillage

    private static final String[] AQUATIC = {
            "blue_ice", "birch_button", "spruce_button", "jungle_button", "acacia_button", "dark_oak_button",
            "birch_pressure_plate", "spruce_pressure_plate", "jungle_pressure_plate", "acacia_pressure_plate", "dark_oak_pressure_plate",
            "birch_trapdoor", "spruce_trapdoor", "jungle_trapdoor", "acacia_trapdoor", "dark_oak_trapdoor",
            "carved_pumpkin", "conduit",
            "tube_coral", "brain_coral", "bubble_coral", "fire_coral", "horn_coral",
            "dead_tube_coral", "dead_brain_coral", "dead_bubble_coral", "dead_fire_coral", "dead_horn_coral",
            "tube_coral_block", "brain_coral_block", "bubble_coral_block", "fire_coral_block", "horn_coral_block",
            "dead_tube_coral_block", "dead_brain_coral_block", "dead_bubble_coral_block", "dead_fire_coral_block", "dead_horn_coral_block",
            "tube_coral_fan", "brain_coral_fan", "bubble_coral_fan", "fire_coral_fan", "horn_coral_fan",
            "dead_tube_coral_fan", "dead_brain_coral_fan", "dead_bubble_coral_fan", "dead_fire_coral_fan", "dead_horn_coral_fan",
            "dried_kelp_block", "kelp", "dried_kelp",
            "prismarine_stairs", "prismarine_slab", "dark_prismarine_stairs", "dark_prismarine_slab", "prismarine_brick_stairs", "prismarine_brick_slab",
            "seagrass", "sea_pickle", "purple_shulker_box",
            "stripped_oak_log", "stripped_spruce_log", "stripped_birch_log", "stripped_jungle_log", "stripped_acacia_log", "stripped_dark_oak_log",
            "stripped_oak_wood", "stripped_spruce_wood", "stripped_birch_wood", "stripped_jungle_wood", "stripped_acacia_wood", "stripped_dark_oak_wood",
            "oak_wood", "spruce_wood", "birch_wood", "jungle_wood", "acacia_wood", "dark_oak_wood",
            "turtle_egg",
            "potion|{\"minecraft:potion_contents\":{potion:\"minecraft:long_slow_falling\"}}",
            "potion|{\"minecraft:potion_contents\":{potion:\"minecraft:long_turtle_master\"}}",
            "tipped_arrow|{\"minecraft:potion_contents\":{potion:\"minecraft:long_slow_falling\"}}",
            "tipped_arrow|{\"minecraft:potion_contents\":{potion:\"minecraft:long_turtle_master\"}}",
            "cod_bucket", "salmon_bucket", "pufferfish_bucket", "tropical_fish_bucket", "heart_of_the_sea",
            "brown_mushroom_block", "red_mushroom_block", "mushroom_stem", "nautilus_shell", "petrified_oak_slab", "phantom_membrane",
            "turtle_scute",
            "smooth_stone", "smooth_quartz", "smooth_sandstone", "smooth_red_sandstone", "smooth_stone_slab",
            "drowned_spawn_egg", "phantom_spawn_egg", "dolphin_spawn_egg", "turtle_spawn_egg", "cod_spawn_egg", "salmon_spawn_egg",
            "pufferfish_spawn_egg", "tropical_fish_spawn_egg",
            "trident", "turtle_helmet",
            "enchanted_book|{\"minecraft:stored_enchantments\":{\"minecraft:channeling\":1}}",
            "enchanted_book|{\"minecraft:stored_enchantments\":{\"minecraft:impaling\":5}}",
            "enchanted_book|{\"minecraft:stored_enchantments\":{\"minecraft:loyalty\":3}}",
            "enchanted_book|{\"minecraft:stored_enchantments\":{\"minecraft:riptide\":3}}",
    };

    private static final String[] VILLAGE_AND_PILLAGE = {
            "bamboo", "barrel", "bell", "blast_furnace", "campfire", "cartography_table", "fletching_table",
            "cornflower", "lily_of_the_valley", "wither_rose", "grindstone", "jigsaw", "lantern", "lectern", "loom", "scaffolding",
            "spruce_sign", "birch_sign", "jungle_sign", "acacia_sign", "dark_oak_sign",
            "andesite_slab", "polished_andesite_slab", "diorite_slab", "polished_diorite_slab", "granite_slab", "polished_granite_slab",
            "mossy_stone_brick_slab", "mossy_cobblestone_slab", "smooth_sandstone_slab", "smooth_red_sandstone_slab", "smooth_quartz_slab",
            "red_nether_brick_slab", "end_stone_brick_slab",
            "andesite_stairs", "polished_andesite_stairs", "diorite_stairs", "polished_diorite_stairs", "granite_stairs", "polished_granite_stairs",
            "mossy_stone_brick_stairs", "mossy_cobblestone_stairs", "smooth_sandstone_stairs", "smooth_red_sandstone_stairs", "smooth_quartz_stairs",
            "red_nether_brick_stairs", "end_stone_brick_stairs",
            "smithing_table", "smoker", "sweet_berries",
            "brick_wall", "andesite_wall", "diorite_wall", "granite_wall", "prismarine_wall", "stone_brick_wall", "mossy_stone_brick_wall",
            "sandstone_wall", "red_sandstone_wall", "nether_brick_wall", "red_nether_brick_wall", "end_stone_brick_wall",
            // The original meant this to carry the globe pattern (left commented out there).
            "blue_banner|{\"minecraft:banner_patterns\":[{pattern:\"minecraft:globe\",color:\"lime\"}]}",
            "crossbow", "blue_dye", "brown_dye", "black_dye", "white_dye", "leather_horse_armor",
            "cat_spawn_egg", "fox_spawn_egg", "panda_spawn_egg", "pillager_spawn_egg", "ravager_spawn_egg",
            "trader_llama_spawn_egg", "wandering_trader_spawn_egg", "suspicious_stew",
    };

    static void aquatic(CreativeModeTab.ItemDisplayParameters params, SafeOutput out) {
        itemList(params, out, AQUATIC);
    }

    static void villageAndPillage(CreativeModeTab.ItemDisplayParameters params, SafeOutput out) {
        itemList(params, out, VILLAGE_AND_PILLAGE);
    }

    /** Entries are "id" or "id|{components}". Unknown ids are skipped. */
    private static void itemList(CreativeModeTab.ItemDisplayParameters params, SafeOutput out, String[] entries) {
        for (String entry : entries) {
            int bar = entry.indexOf('|');
            String id = bar < 0 ? entry : entry.substring(0, bar);
            String components = bar < 0 ? "{}" : entry.substring(bar + 1);
            out.accept(preset(params, id, components));
        }
    }

    // ---------------------------------------------------------------- banners & fireworks

    static void banners(CreativeModeTab.ItemDisplayParameters params, SafeOutput out) {
        // Ominous (Illager Raid Captain) banner
        out.accept(name(preset(params, "white_banner", "{\"minecraft:banner_patterns\":["
                + "{pattern:\"minecraft:rhombus\",color:\"cyan\"},"
                + "{pattern:\"minecraft:stripe_bottom\",color:\"light_gray\"},"
                + "{pattern:\"minecraft:stripe_center\",color:\"gray\"},"
                + "{pattern:\"minecraft:border\",color:\"light_gray\"},"
                + "{pattern:\"minecraft:stripe_middle\",color:\"black\"},"
                + "{pattern:\"minecraft:half_horizontal\",color:\"light_gray\"},"
                + "{pattern:\"minecraft:circle\",color:\"light_gray\"},"
                + "{pattern:\"minecraft:border\",color:\"black\"}]}"), "&6Ominous Banner"));

        // Every registered banner pattern on a contrasting banner and shield
        params.holders().lookup(Registries.BANNER_PATTERN).ifPresent(patterns -> {
            List<Holder.Reference<net.minecraft.world.level.block.entity.BannerPattern>> list = new ArrayList<>();
            patterns.listElements().forEach(list::add);
            list.sort((a, b) -> ItemData.holderId(a).compareTo(ItemData.holderId(b)));
            for (var pat : list) {
                String patId = ItemData.holderId(pat);
                String label = pretty(patId.substring(patId.indexOf(':') + 1));
                ItemStack banner = itemOf("black_banner");
                if (!banner.isEmpty()) {
                    banner.set(DataComponents.BANNER_PATTERNS, new net.minecraft.world.level.block.entity.BannerPatternLayers(
                            List.of(new net.minecraft.world.level.block.entity.BannerPatternLayers.Layer(pat, net.minecraft.world.item.DyeColor.YELLOW))));
                    banner.set(DataComponents.ITEM_NAME, Component.literal(label + " Banner"));
                    out.accept(banner);
                }

                ItemStack shield = new ItemStack(Items.SHIELD);
                shield.set(DataComponents.BASE_COLOR, net.minecraft.world.item.DyeColor.BLACK);
                shield.set(DataComponents.BANNER_PATTERNS, new net.minecraft.world.level.block.entity.BannerPatternLayers(
                        List.of(new net.minecraft.world.level.block.entity.BannerPatternLayers.Layer(pat, net.minecraft.world.item.DyeColor.YELLOW))));
                shield.set(DataComponents.ITEM_NAME, Component.literal(label + " Shield"));
                out.accept(shield);
            }
        });

        // All 16 solid colored shields
        for (var color : net.minecraft.world.item.DyeColor.values()) {
            ItemStack shield = new ItemStack(Items.SHIELD);
            shield.set(DataComponents.BASE_COLOR, color);
            shield.set(DataComponents.ITEM_NAME, Component.literal(pretty(color.getSerializedName()) + " Shield"));
            out.accept(shield);
        }
    }

    static void fireworks(CreativeModeTab.ItemDisplayParameters params, SafeOutput out) {
        int[][] palettes = {
                {0xFF0000, 0xFF8800, 0xFFFF00},
                {0x00FF00, 0x00FFFF, 0x0055FF},
                {0xFF00FF, 0xAA00FF, 0xFFFFFF},
                {0xFF2222, 0x22FF22, 0x2288FF, 0xFFFF22, 0xFF22FF},
        };
        String[] paletteNames = {"Solar", "Ocean", "Neon", "Rainbow"};
        for (var shape : net.minecraft.world.item.component.FireworkExplosion.Shape.values()) {
            String shapeName = pretty(shape.getSerializedName());
            for (int p = 0; p < palettes.length; p++) {
                it.unimi.dsi.fastutil.ints.IntList colors = new it.unimi.dsi.fastutil.ints.IntArrayList(palettes[p]);
                it.unimi.dsi.fastutil.ints.IntList fade = new it.unimi.dsi.fastutil.ints.IntArrayList(new int[]{0xFFFFFF});
                var exp = new net.minecraft.world.item.component.FireworkExplosion(shape, colors, fade, true, true);
                ItemStack star = new ItemStack(Items.FIREWORK_STAR);
                star.set(DataComponents.FIREWORK_EXPLOSION, exp);
                star.set(DataComponents.ITEM_NAME, Component.literal(paletteNames[p] + " " + shapeName + " Star"));
                out.accept(star);

                ItemStack rocket = new ItemStack(Items.FIREWORK_ROCKET);
                rocket.set(DataComponents.FIREWORKS, new net.minecraft.world.item.component.Fireworks(2, List.of(exp)));
                rocket.set(DataComponents.ITEM_NAME, Component.literal(paletteNames[p] + " " + shapeName + " Firework"));
                out.accept(rocket);
            }
        }
        // Grand Finale: 5 layered explosions
        List<net.minecraft.world.item.component.FireworkExplosion> finale = new ArrayList<>();
        for (var shape : net.minecraft.world.item.component.FireworkExplosion.Shape.values()) {
            finale.add(new net.minecraft.world.item.component.FireworkExplosion(shape,
                    new it.unimi.dsi.fastutil.ints.IntArrayList(palettes[3]),
                    new it.unimi.dsi.fastutil.ints.IntArrayList(new int[]{0xFFFFFF, 0xFFAA00}), true, true));
        }
        ItemStack grand = new ItemStack(Items.FIREWORK_ROCKET);
        grand.set(DataComponents.FIREWORKS, new net.minecraft.world.item.component.Fireworks(3, finale));
        out.accept(name(grand, "&dGrand Finale Firework"));
    }

    private static final String[] MHF_HEADS = {
            "MHF_Alex", "MHF_Blaze", "MHF_CaveSpider", "MHF_Chicken", "MHF_Cow", "MHF_Creeper",
            "MHF_Enderman", "MHF_Ghast", "MHF_Golem", "MHF_Herobrine", "MHF_LavaSlime", "MHF_MushroomCow",
            "MHF_Ocelot", "MHF_Pig", "MHF_PigZombie", "MHF_Sheep", "MHF_Skeleton", "MHF_Slime",
            "MHF_Spider", "MHF_Squid", "MHF_Steve", "MHF_Villager", "MHF_WSkeleton", "MHF_Zombie",
            "MHF_Cactus", "MHF_Cake", "MHF_Chest", "MHF_CoconutB", "MHF_CoconutG", "MHF_Melon",
            "MHF_OakLog", "MHF_Present1", "MHF_Present2", "MHF_Pumpkin", "MHF_TNT", "MHF_TNT2",
            "MHF_ArrowUp", "MHF_ArrowDown", "MHF_ArrowLeft", "MHF_ArrowRight", "MHF_Exclamation", "MHF_Question"
    };

    // ---------------------------------------------------------------- presets

    static void presets(CreativeModeTab.ItemDisplayParameters params, SafeOutput out) {
        out.accept(name(preset(params, "netherite_sword", "{\"minecraft:unbreakable\":{},"
                + "\"minecraft:attribute_modifiers\":[{type:\"minecraft:attack_damage\",id:\"infinityitemeditor:preset_damage\",amount:1000.0d,operation:\"add_value\",slot:\"mainhand\"},"
                + "{type:\"minecraft:attack_speed\",id:\"infinityitemeditor:preset_speed\",amount:100.0d,operation:\"add_value\",slot:\"mainhand\"}]}"), "&cSword of Infinity"));
        out.accept(name(preset(params, "netherite_pickaxe", "{\"minecraft:unbreakable\":{},"
                + "\"minecraft:tool\":{rules:[{blocks:\"#minecraft:mineable/pickaxe\",speed:200.0f,correct_for_drops:true},"
                + "{blocks:\"#minecraft:mineable/shovel\",speed:200.0f,correct_for_drops:true},{blocks:\"#minecraft:mineable/axe\",speed:200.0f,correct_for_drops:true}]}}"), "&bInstant Mining Pickaxe"));
        out.accept(name(preset(params, "diamond_chestplate", "{\"minecraft:glider\":{},\"minecraft:unbreakable\":{}}"), "&eGlider Chestplate"));
        out.accept(name(preset(params, "elytra", "{\"minecraft:unbreakable\":{}}"), "&dUnbreakable Elytra"));
        out.accept(name(preset(params, "diamond", "{\"minecraft:food\":{nutrition:6,saturation:10.0f,can_always_eat:true},\"minecraft:consumable\":{}}"), "&bEdible Diamond"));
        out.accept(name(preset(params, "glass", "{\"minecraft:equippable\":{slot:\"head\"}}"), "&fGlass Helmet"));
        out.accept(name(preset(params, "stick", "{\"minecraft:enchantment_glint_override\":true}"), "&6Shiny Stick"));
        out.accept(name(preset(params, "totem_of_undying", "{\"minecraft:max_stack_size\":64}"), "&eStackable Totem"));
        out.accept(name(preset(params, "ender_pearl", "{\"minecraft:max_stack_size\":99,\"minecraft:use_cooldown\":{seconds:0.0001f}}"), "&5No-Cooldown Pearls"));
        out.accept(name(preset(params, "netherite_sword", "{\"minecraft:death_protection\":{}}"), "&6Totem Sword"));
        out.accept(name(preset(params, "firework_rocket", "{\"minecraft:fireworks\":{flight_duration:3b,explosions:[{shape:\"large_ball\",colors:[I;16711680,65280,255],has_trail:true,has_twinkle:true}]}}"), "&cBig Firework"));
        out.accept(preset(params, "debug_stick", "{}"));
        out.accept(preset(params, "knowledge_book", "{}"));
        out.accept(preset(params, "command_block", "{}"));
        out.accept(preset(params, "chain_command_block", "{}"));
        out.accept(preset(params, "repeating_command_block", "{}"));
        out.accept(preset(params, "command_block_minecart", "{}"));
        out.accept(preset(params, "structure_block", "{}"));
        out.accept(preset(params, "structure_void", "{}"));
        out.accept(preset(params, "jigsaw", "{}"));
        out.accept(preset(params, "barrier", "{}"));
        out.accept(preset(params, "spawner", "{}"));
        out.accept(preset(params, "dragon_egg", "{}"));
        out.accept(preset(params, "petrified_oak_slab", "{}"));
        // Every enchantment at its maximum level, on one book.
        params.holders().lookup(Registries.ENCHANTMENT).ifPresent(lookup -> {
            ItemEnchantments.Mutable all = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
            lookup.listElements().forEach(e -> all.set(e, e.value().getMaxLevel()));
            ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
            book.set(DataComponents.STORED_ENCHANTMENTS, all.toImmutable());
            out.accept(name(book, "&dEvery Enchantment"));
            ItemEnchantments.Mutable max = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
            lookup.listElements().forEach(e -> max.set(e, 255));
            ItemStack maxBook = new ItemStack(Items.ENCHANTED_BOOK);
            maxBook.set(DataComponents.STORED_ENCHANTMENTS, max.toImmutable());
            out.accept(name(maxBook, "&cEvery Enchantment 255"));
        });
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            out.accept(infinityitemeditor.collection.Heads.playerHead(mc.player.getGameProfile().name()));
        }
        for (String mhf : MHF_HEADS) {
            out.accept(infinityitemeditor.collection.Heads.playerHead(mhf));
        }
    }

    /** Dedicated TF Admin Toolkit tab (works with TFM Admin Panel Ban Hammer / Whack-to-Command; editable in NBT Editor). */
    static void tfAdminToolkit(CreativeModeTab.ItemDisplayParameters params, SafeOutput out) {
        List<ItemStack> tools = List.of(
                tfTool(Items.MACE, "&c&lTF Ban Hammer", "gtfo {player}", "run", "attack",
                        "Whack player: /gtfo <player> (public ban + rollback)",
                        "Shift+Whack: prefill in chat | Drop: deletes bind"),
                tfTool(Items.MACE, "&4&lTF Silent Ban Hammer", "gtfo -s {player}", "run", "attack",
                        "Whack player: /gtfo -s <player> (silent/shadow ban)",
                        "Shift+Whack: prefill in chat | Drop: deletes bind"),
                tfTool(Items.MACE, "&6&lTF No-RB Ban Hammer", "gtfo -nrb {player}", "run", "attack",
                        "Whack player: /gtfo -nrb <player> (ban, no rollback)",
                        "Shift+Whack: prefill in chat | Drop: deletes bind"),
                tfTool(Items.NETHERITE_AXE, "&c&lTF BanIP Axe", "banip {player}", "run", "attack",
                        "Whack player: /banip <player> (24h IP ban)",
                        "Shift+Whack: prefill in chat | Drop: deletes bind"),
                tfTool(Items.DIAMOND_AXE, "&c&lTF BanIP /24 Range Axe", "banip {range24}", "run", "attack",
                        "Whack player: /banip <range24> (24h /24 range IP ban)",
                        "Shift+Whack: prefill in chat | Drop: deletes bind"),
                tfTool(Items.BEDROCK, "&4&lTF PermBan IP Hammer", "permban ip {ip}", "run", "attack",
                        "Whack player: /permban ip <ip> (permanent IP ban)",
                        "Shift+Whack: prefill in chat | Drop: deletes bind"),
                tfTool(Items.BLAZE_ROD, "&6TF Noob Stick (Default Banish)", "noob -rb {player}", "run", "attack",
                        "Whack player: /noob -rb <player> (default banish + rollback)",
                        "Shift+Whack: prefill in chat | Drop: deletes bind"),
                tfTool(Items.BLAZE_ROD, "&6TF Noob Stick (1h Banish)", "noob -rb {player} 1h", "run", "attack",
                        "Whack player: /noob -rb <player> 1h (banish + rollback)",
                        "Shift+Whack: prefill in chat | Drop: deletes bind"),
                tfTool(Items.BREEZE_ROD, "&cTF KickBan Stick (Default)", "noob -rb -b {player}", "run", "attack",
                        "Whack player: /noob -rb -b <player> (kick-ban without banish + rollback)",
                        "Shift+Whack: prefill in chat | Drop: deletes bind"),
                tfTool(Items.BREEZE_ROD, "&cTF KickBan Stick (1h)", "noob -rb -b {player} 1h", "run", "attack",
                        "Whack player: /noob -rb -b <player> 1h (kick-ban without banish + rollback)",
                        "Shift+Whack: prefill in chat | Drop: deletes bind"),
                tfTool(Items.STONE_SWORD, "&cTF KickBan Stick (No RB)", "noob -b {player}", "run", "attack",
                        "Whack player: /noob -b <player> (kick-ban without banish, no rollback)",
                        "Shift+Whack: prefill in chat | Drop: deletes bind"),
                tfTool(Items.LEATHER_BOOTS, "&eTF Kick Boot", "kick {player}", "run", "attack",
                        "Whack player: /kick <player>",
                        "Shift+Whack: prefill in chat | Drop: deletes bind"),
                tfTool(Items.TRIDENT, "&eTF Smite Trident", "smite {player}", "run", "attack",
                        "Whack player: /smite <player>",
                        "Shift+Whack: prefill in chat | Drop: deletes bind"),
                tfTool(Items.PACKED_ICE, "&bTF Freeze Wand", "freeze {player}", "run", "attack",
                        "Whack player: /freeze <player>",
                        "Shift+Whack: prefill in chat | Drop: deletes bind"),
                tfTool(Items.IRON_BARS, "&7TF Cage Wand", "cage {player}", "run", "attack",
                        "Whack player: /cage <player>",
                        "Shift+Whack: prefill in chat | Drop: deletes bind"),
                tfTool(Items.SCULK_SENSOR, "&5TF Mute Wand (/stfu)", "stfu {player}", "run", "attack",
                        "Whack player: /stfu <player>",
                        "Shift+Whack: prefill in chat | Drop: deletes bind"),
                tfTool(Items.TRIPWIRE_HOOK, "&4TF Lockup Wand (24h)", "lockup {player}", "run", "attack",
                        "Whack player: /lockup <player>",
                        "Shift+Whack: prefill in chat | Drop: deletes bind"),
                tfTool(Items.EMERALD, "&aTF Unban Wand", "unban {player}", "run", "attack",
                        "Whack player: /unban <player>",
                        "Shift+Whack: prefill in chat | Drop: deletes bind"),
                tfTool(Items.EMERALD_BLOCK, "&aTF Unban -r Wand", "unban -r {player}", "run", "attack",
                        "Whack player: /unban -r <player> (unban + restore builds)",
                        "Shift+Whack: prefill in chat | Drop: deletes bind"),
                tfTool(Items.ENCHANTED_BOOK, "&bTF Smart PH Book", "@smartph", "run", "both",
                        "Whack / Right-click player: Smart PH (User + All IPs)",
                        "Drop: deletes bind"),
                tfTool(Items.PLAYER_HEAD, "&bTF Smart Alts Head", "@smartalts", "run", "both",
                        "Whack / Right-click player: Smart Alts (User + All IPs)",
                        "Drop: deletes bind"),
                tfTool(Items.ENDER_EYE, "&bTF IP Lookup Eye", "@iplookup", "run", "both",
                        "Whack / Right-click player: IP Lookup (ISP/Org/VPN)",
                        "Drop: deletes bind"),
                tfTool(Items.GOLDEN_SWORD, "&6TF Creative Kill Sword", "@ck", "run", "both",
                        "Whack / Right-click player: Check Creative Kill (/whois)",
                        "Drop: deletes bind"),
                tfTool(Items.CHEST, "&aTF InvSee Chest", "openinv {player}", "run", "both",
                        "Whack / Right-click player: /openinv <player>",
                        "Drop: deletes bind"),
                tfTool(Items.ENDER_CHEST, "&5TF EnderSee Chest", "openender {player}", "run", "both",
                        "Whack / Right-click player: /openender <player>",
                        "Drop: deletes bind")
        );

        // Full toolkit shulker box (25 tools fit cleanly in a 27-slot shulker!)
        ItemStack kit = new ItemStack(ItemData.itemById("minecraft:red_shulker_box").orElse(Items.SHULKER_BOX));
        name(kit, "&c&lTF Admin Toolkit");
        kit.set(DataComponents.LORE, new net.minecraft.world.item.component.ItemLore(List.of(
                Component.literal("Contains 25 TFM Ban Hammers, BanIP Axes & Admin Wands").withStyle(s -> s.withItalic(false).withColor(net.minecraft.ChatFormatting.GRAY)),
                Component.literal("Change what a tool does with Bind Command in the item editor").withStyle(s -> s.withItalic(false).withColor(net.minecraft.ChatFormatting.DARK_GRAY)),
                Component.literal("Dropping any bound tool deletes its bind").withStyle(s -> s.withItalic(false).withColor(net.minecraft.ChatFormatting.RED))
        )));
        kit.set(DataComponents.CONTAINER, net.minecraft.world.item.component.ItemContainerContents.fromItems(tools));
        out.accept(kit);

        for (ItemStack tool : tools) {
            out.accept(tool.copy());
        }
    }

    private static ItemStack tfTool(Item item, String legacyName, String cmd, String mode, String trigger, String... loreLines) {
        ItemStack stack = new ItemStack(item);
        name(stack, legacyName);
        stack.set(DataComponents.UNBREAKABLE, net.minecraft.util.Unit.INSTANCE);
        stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);

        CompoundTag root = new CompoundTag();
        CompoundTag tool = new CompoundTag();
        tool.putString("cmd", cmd);
        tool.putString("mode", mode);
        tool.putString("trigger", trigger);
        tool.putString("label", stack.getHoverName().getString());
        root.put("tfm_tool", tool);
        stack.set(DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.of(root));

        List<Component> lore = new ArrayList<>();
        for (String line : loreLines) {
            lore.add(Component.literal(line).withStyle(s -> s.withItalic(false).withColor(net.minecraft.ChatFormatting.GRAY)));
        }
        lore.add(Component.literal("NBT: custom_data.tfm_tool.cmd = \"" + cmd + "\"").withStyle(s -> s.withItalic(false).withColor(net.minecraft.ChatFormatting.DARK_GRAY)));
        stack.set(DataComponents.LORE, new net.minecraft.world.item.component.ItemLore(lore));
        return stack;
    }

    /** An item from its id and an SNBT compound of components. Empty if either is invalid. */
    static ItemStack preset(CreativeModeTab.ItemDisplayParameters params, String id, String components) {
        return presetFull(params, "minecraft:" + id, components);
    }

    /** As {@link #preset}, with a namespaced id. */
    static ItemStack presetFull(CreativeModeTab.ItemDisplayParameters params, String id, String components) {
        String snbt = "{id:\"" + id + "\",count:1,components:" + components + "}";
        try {
            var tag = ItemData.parseSnbt(snbt).result();
            if (tag.isEmpty()) return ItemStack.EMPTY;
            var ops = params.holders().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE);
            return ItemStack.CODEC.parse(ops, tag.get()).flatMap(ItemStack::validateStrict)
                    .resultOrPartial(err -> InfinityItemEditor.LOGGER.debug("Preset {} is invalid: {}", id, err))
                    .orElse(ItemStack.EMPTY);
        } catch (RuntimeException e) {
            return ItemStack.EMPTY;
        }
    }

    static ItemStack name(ItemStack stack, String legacyName) {
        if (!stack.isEmpty()) {
            stack.set(DataComponents.CUSTOM_NAME, Component.empty().withStyle(s -> s.withItalic(false)).append(infinityitemeditor.core.TextFormat.parse(legacyName)));
        }
        return stack;
    }

    @SuppressWarnings("unused")
    private static String enchantmentId(Holder<Enchantment> holder) {
        return ItemData.holderId(holder);
    }
}
