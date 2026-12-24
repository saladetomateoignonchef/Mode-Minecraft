package fr.modeminecraft.registry;

import fr.modeminecraft.ModeMinecraft;
import fr.modeminecraft.item.gun.AttachmentItem;
import fr.modeminecraft.item.gun.GunItem;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TieredItem;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.Set;

/**
 * Les 8 onglets du mode créatif. Chaque objet du mod est rangé automatiquement selon sa nature : armes et munitions,
 * véhicules terrestres, aviation et espace, naval et grues, laboratoire et objets 3D, architecture, équipement et soins,
 * PNJ et entités. Aucun objet n'est oublié (ce qui n'entre nulle part va dans l'équipement), la recherche les trouve tous.
 */
public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ModeMinecraft.MODID);

    public enum Tab { ARMS, GROUND, AIR, NAVAL, LAB, ARCHITECTURE, GEAR, NPC }

    /** Munitions et charges sans classe dédiée. */
    private static final Set<String> AMMO_IDS = Set.of("pzf3_warhead", "stinger_missile", "javelin_missile", "plasma_ball", "grenade_40mm",
            "rpg_rocket", "mortar_shell", "ap_i_belt", "he_i_belt", "apfsds_shell", "he_shell", "heat_shell", "cannon_atgm_missile",
            "grad_rocket", "rocket_107", "mlrs_rocket", "atacms_missile", "s8_rocket", "hydra_rocket", "atgm_missile", "missile_48n6e3",
            "missile_9m96e2", "missile_77n6n", "missile_40n6m", "iskander_he", "iskander_cluster", "iskander_emp", "aam_ir_missile",
            "aam_radar_missile", "agm_missile", "arm_missile", "cruise_missile", "naval_shell", "ciws_belt", "ashm_missile",
            "hypersonic_missile", "naval_sam_missile", "torpedo", "asw_rocket", "spare_barrel", "emp_jammer_rifle", "claymore_mine");
    private static final Set<String> GROUND_IDS = Set.of("wrench", "jerrycan", "vehicle_engine", "gas_turbine", "track_set", "wheel_set",
            "cannon_barrel", "autocannon_mount", "fire_control_module", "launcher_module", "iron_pipe", "supercar_keyfob",
            "mesa_train_ticket", "forklift_truck");
    private static final Set<String> AIR_IDS = Set.of("rotor_assembly", "aircraft_engine", "pressurized_cockpit", "jet_engine",
            "avionics_suite", "radar_absorbent_panel", "lunar_rocket_us", "lunar_rocket_urss", "rocket_fuel_cell", "light_civil_plane",
            "survey_beacon", "weather_balloon", "helium3_sample", "lunar_drill", "lunar_beacon", "lunar_flag_us", "lunar_flag_urss",
            "eva_station", "launch_truss", "launch_grating", "launch_clamp", "cryo_pipe", "cryo_sphere");
    private static final Set<String> NAVAL_IDS = Set.of("ship_hull_section", "sonar_array", "naval_reactor", "cargo_pallet",
            "cargo_container_20", "cargo_container_40", "port_gantry", "bridge_crane", "item_offshore_crane", "buoy", "bollard_rope",
            "fishing_net", "beached_buoy", "ship_wheel");
    /** Blocs de construction rangés avec l'architecture bien qu'ils viennent des décors. */
    private static final Set<String> STRUCTURE_IDS = Set.of("razor_wire", "barbed_coil", "barbed_fence_j", "crenel_wall",
            "cracked_wall_section", "chain_wall", "timber_barricade", "plank_barricade", "sandbag_corner", "desert_sandbag_wall",
            "portcullis_gate", "lab_epoxy_floor", "lab_wall_panel", "lab_window", "lab_ceiling_panel", "lab_ceiling_light",
            "lab_hepa_vent", "lab_pipes", "lab_airlock_door");
    private static final Set<String> GEAR_IDS = Set.of("lab_coat", "morphine", "sample_syringe", "adrenaline_syringe", "bandage",
            "splint", "geiger_counter", "gas_mask", "nbc_filter", "hazmat_kit", "general_access_card", "military_crypto_chip");

    public static Tab tabOf(Item item) {
        String path = BuiltInRegistries.ITEM.getKey(item).getPath();
        String cls = item.getClass().getSimpleName();
        if (item instanceof SpawnEggItem || item instanceof fr.modeminecraft.item.BotSpawnEggItem || item instanceof fr.modeminecraft.item.WildEggItem) {
            return Tab.NPC;
        }
        if (GEAR_IDS.contains(path) || item instanceof ArmorItem) {
            return Tab.GEAR;
        }
        if (item instanceof fr.modeminecraft.item.military.MilVehicleItem mv) {
            return mv.type.naval() ? Tab.NAVAL : mv.type.heli() || mv.type.plane() ? Tab.AIR : Tab.GROUND;
        }
        if (NAVAL_IDS.contains(path) || item instanceof fr.modeminecraft.item.CraneItem) {
            return Tab.NAVAL;
        }
        if (AIR_IDS.contains(path) || item instanceof fr.modeminecraft.entity.drone.DroneItem
                || item instanceof fr.modeminecraft.entity.drone.DroneControllerItem || item instanceof fr.modeminecraft.entity.drone.DroneModuleItem
                || fr.modeminecraft.registry.ModItems.QUEST_ITEMS.values().stream().anyMatch(h -> h.get() == item)) {
            return Tab.AIR;
        }
        if (GROUND_IDS.contains(path) || item instanceof fr.modeminecraft.item.VehicleItem || item instanceof fr.modeminecraft.supercar.SupercarItem
                || path.contains("train") && !(item instanceof BlockItem)) {
            return Tab.GROUND;
        }
        if (item instanceof BlockItem block) {
            if (STRUCTURE_IDS.contains(path)) {
                return Tab.ARCHITECTURE;
            }
            boolean interactive = fr.modeminecraft.registry.ModBlocks.REALISM.containsKey(path)
                    || block.getBlock() instanceof net.minecraft.world.level.block.EntityBlock
                    || block.getBlock() instanceof net.minecraft.world.level.block.HorizontalDirectionalBlock
                    || path.startsWith("block_lab_") || path.startsWith("lab_") || path.contains("charger") || path.contains("locker");
            return interactive ? Tab.LAB : Tab.ARCHITECTURE;
        }
        if (item instanceof GunItem || item instanceof AttachmentItem || item instanceof SwordItem || item instanceof ShieldItem
                || item instanceof BowItem || item instanceof fr.modeminecraft.item.melee.MeleeWeaponItem
                || cls.endsWith("SwordItem") || cls.endsWith("HammerItem") || cls.endsWith("BladeItem") || cls.endsWith("StaffItem")
                || item instanceof fr.modeminecraft.item.DragonslayerItem || item instanceof fr.modeminecraft.item.military.RocketLauncherItem
                || item instanceof fr.modeminecraft.item.MountedGunItem || AMMO_IDS.contains(path)
                || item instanceof fr.modeminecraft.item.AmmoItem || item instanceof fr.modeminecraft.item.TurretAmmoItem
                || item instanceof fr.modeminecraft.item.explosive.GrenadeItem || item instanceof fr.modeminecraft.item.explosive.PlaceableExplosiveItem
                || item instanceof fr.modeminecraft.item.explosive.DetonatorItem || item instanceof fr.modeminecraft.nuclear.BombItem) {
            return Tab.ARMS;
        }
        return Tab.GEAR;
    }

    /** Tous les objets du mod (les deux registres). */
    public static java.util.stream.Stream<Item> allItems() {
        return java.util.stream.Stream.concat(ModItems.ITEMS.getEntries().stream(), fr.modeminecraft.lab.LabRegistry.ITEMS.getEntries().stream())
                .map(h -> (Item) h.get());
    }

    private static DeferredHolder<CreativeModeTab, CreativeModeTab> tab(Tab tab, String name, String icon, String before) {
        return CREATIVE_TABS.register(name, () -> {
            CreativeModeTab.Builder b = CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup." + ModeMinecraft.MODID + "." + name))
                    .icon(() -> stack(icon))
                    .displayItems((params, output) -> {
                        allItems().filter(i -> tabOf(i) == tab)
                                .sorted(java.util.Comparator.comparingInt(ModCreativeTabs::rank))
                                .forEach(output::accept);
                        if (tab == Tab.NPC) {
                            output.accept(net.minecraft.world.item.Items.WOLF_SPAWN_EGG);          // le loup
                        }
                    });
            if (before != null) {
                b.withTabsBefore(ModeMinecraft.id(before));
            }
            return b.build();
        });
    }

    /** Ordre à l'intérieur d'un onglet : les pièces maîtresses d'abord (le tri est stable pour le reste). */
    private static int rank(Item item) {
        String path = BuiltInRegistries.ITEM.getKey(item).getPath();
        String cls = item.getClass().getSimpleName();
        if (item instanceof fr.modeminecraft.supercar.SupercarItem || item instanceof GunItem
                || path.startsWith("block_lab_") || path.startsWith("cargo_") || path.startsWith("npc_egg_")
                || path.startsWith("lunar_rocket") || path.startsWith("eva_")) {
            return 0;
        }
        if (path.equals("supercar_keyfob") || item instanceof fr.modeminecraft.item.military.MilVehicleItem
                || cls.endsWith("SwordItem") || item instanceof fr.modeminecraft.item.melee.MeleeWeaponItem
                || path.startsWith("lab_") || path.endsWith("_crane") || path.endsWith("_gantry")) {
            return 1;
        }
        if (item instanceof AttachmentItem || path.startsWith("wild_egg_")) {
            return 3;
        }
        return 2;
    }

    private static ItemStack stack(String id) {
        Item item = BuiltInRegistries.ITEM.get(ModeMinecraft.id(id));
        return new ItemStack(item);
    }

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> ARMS = tab(Tab.ARMS, "weapons", "ak47", null);
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> GROUND = tab(Tab.GROUND, "ground_vehicles", "cyber_roadster_ev", "weapons");
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> AIR = tab(Tab.AIR, "aviation_space", "lunar_rocket_us", "ground_vehicles");
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> NAVAL = tab(Tab.NAVAL, "naval_cranes", "cargo_container_20", "aviation_space");
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> LAB = tab(Tab.LAB, "lab_objects", "block_lab_microscope", "naval_cranes");
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> ARCHITECTURE =
            tab(Tab.ARCHITECTURE, "architecture", "security_fence", "lab_objects");
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> GEAR = tab(Tab.GEAR, "gear_medical", "eva_helmet_us", "architecture");
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> NPC = tab(Tab.NPC, "npc_entities", "npc_egg_science_director", "gear_medical");

    private ModCreativeTabs() {}
}
