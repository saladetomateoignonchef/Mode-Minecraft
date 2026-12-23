package fr.modeminecraft.world.city;

import fr.modeminecraft.registry.ModBlocks;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * Mobilier « habité » (cahier des charges mobilier et objets de vie) : appartements civils tous différents (canapé, console,
 * télévision, poste de jeu, bijoux dans les penthouses) et quartiers militaires strictement utilitaires. Un meuble n'est posé
 * que dans une case libre, sur un sol : les mêmes plans s'adaptent donc aux pièces de formes différentes.
 */
final class HomeInteriors {
    private HomeInteriors() {}

    /** Pose un meuble au sol, face visible tournée vers « facing ». */
    static void floor(B b, String id, int x, int y, int z, Direction facing) {
        if (b.get(x, y, z).isAir() && !b.get(x, y - 1, z).isAir()) {
            b.set(x, y, z, B.facing(ModBlocks.realism(id), facing));
        }
    }

    /** Objet accroché au mur ou posé sur un meuble. */
    static void hang(B b, String id, int x, int y, int z, Direction facing) {
        if (b.get(x, y, z).isAir()) {
            b.set(x, y, z, B.facing(ModBlocks.realism(id), facing));
        }
    }

    private static String pick(B b, String... ids) {
        return ids[b.nextInt(ids.length)];
    }

    private static Block bedColour(B b) {
        Block[] beds = {Blocks.WHITE_BED, Blocks.LIGHT_GRAY_BED, Blocks.BLUE_BED, Blocks.CYAN_BED, Blocks.GREEN_BED, Blocks.RED_BED, Blocks.ORANGE_BED};
        return beds[b.nextInt(beds.length)];
    }

    private static void bed(B b, int x, int y, int z, Direction head, Block colour) {
        if (b.get(x, y, z).isAir() && b.get(x + head.getStepX(), y, z + head.getStepZ()).isAir() && !b.get(x, y - 1, z).isAir()) {
            Deco.bed(b, x, y, z, head, colour);
        }
    }

    /** Lumière invisible : aucune pièce assez sombre pour laisser apparaître un monstre. */
    static void glow(B b, int x, int y, int z) {
        if (b.get(x, y, z).isAir()) {
            b.set(x, y, z, Blocks.LIGHT.defaultBlockState());
        }
    }

    /** Salon le long du mur nord : télévision, console, canapé et table basse. */
    static void living(B b, int x0, int y, int z0, boolean lux) {
        floor(b, pick(b, "monstera_pot", "ficus_tree", "floor_plant"), x0, y, z0, Direction.SOUTH);
        floor(b, pick(b, "console_white", "console_tower_black", "console_dock"), x0 + 1, y, z0, Direction.SOUTH);
        floor(b, "tv_stand_soundbar", x0 + 2, y, z0, Direction.SOUTH);
        hang(b, lux ? "wall_tv_game" : pick(b, "wall_tv_off", "wall_tv_news", "wall_tv_game"), x0 + 2, y + 1, z0, Direction.SOUTH);
        floor(b, pick(b, "geometric_rug_blue", "geometric_rug_terra", "round_rug"), x0 + 1, y, z0 + 2, Direction.SOUTH);
        floor(b, pick(b, "glass_coffee_table", "coffee_table"), x0 + 2, y, z0 + 2, Direction.SOUTH);
        floor(b, pick(b, "corner_sofa_grey", "corner_sofa_navy", "corner_sofa_beige"), x0 + 2, y, z0 + 3, Direction.NORTH);
        floor(b, lux ? "aquarium" : pick(b, "arc_floor_lamp", "standing_lamp", "books_magazines"), x0, y, z0 + 3, Direction.EAST);
        if (b.chance(0.5f)) {
            floor(b, pick(b, "bluetooth_speaker", "vinyl_player", "headphone_stand", "vr_headset"), x0, y, z0 + 2, Direction.EAST);
        }
        if (lux) {
            floor(b, "upright_piano", x0 + 4, y, z0, Direction.SOUTH);
        }
        hang(b, pick(b, "abstract_art", "design_wall_clock", "photo_frames"), x0 + 4, y + 1, z0, Direction.SOUTH);
    }

    /** Cuisine et salle à manger contre le mur est. */
    static void kitchen(B b, int x1, int y, int z0) {
        floor(b, "american_fridge", x1, y, z0, Direction.SOUTH);
        floor(b, "oven_induction", x1 - 1, y, z0, Direction.SOUTH);
        floor(b, "dishes_counter", x1 - 2, y, z0, Direction.SOUTH);
        if (b.chance(0.7f)) {
            floor(b, pick(b, "toaster_kettle", "coffee_machine"), x1 - 3, y, z0, Direction.SOUTH);
        }
        floor(b, "dining_table", x1 - 1, y, z0 + 2, Direction.NORTH);
        floor(b, "dining_chair", x1 - 2, y, z0 + 2, Direction.EAST);
        floor(b, "dining_chair", x1, y, z0 + 2 + b.nextInt(2), Direction.WEST);        // chaise un peu écartée
    }

    /** Salle de bain dans un coin, contre le mur est. */
    static void bathroom(B b, int x1, int y, int z) {
        floor(b, "vanity_led_mirror", x1, y, z, Direction.WEST);
        floor(b, "walk_in_shower", x1, y, z + 1, Direction.WEST);
        hang(b, "towel_rack", x1 - 1, y + 1, z, Direction.WEST);
        floor(b, pick(b, "toilet", "washing_machine", "perfume_bottles"), x1, y, z - 1, Direction.WEST);
    }

    /** Chambre le long du mur sud : lit, penderie, objets personnels ; poste de jeu une fois sur deux. */
    static void bedroom(B b, int x0, int x1, int y, int z1, boolean lux) {
        bed(b, x0, y, z1 - 1, Direction.SOUTH, bedColour(b));
        floor(b, "digital_alarm_clock", x0 + 1, y, z1, Direction.NORTH);
        floor(b, lux ? "jewelry_box" : pick(b, "smartphone_charging", "sunglasses_tray", "perfume_bottles"), x0 + 2, y, z1, Direction.NORTH);
        floor(b, lux ? "luxury_watch_case" : pick(b, "books_magazines", "smart_watch_dock", "floor_plant"), x0 + 3, y, z1, Direction.NORTH);
        floor(b, "open_wardrobe", x1, y, z1, Direction.NORTH);
        floor(b, "standing_mirror", x1 - 1, y, z1, Direction.NORTH);
        floor(b, "laundry_basket", x0, y, z1 - 3, Direction.EAST);
        hang(b, "photo_frames", x0 + 1, y + 1, z1, Direction.NORTH);
        if (lux) {
            floor(b, "necklace_bust", x1 - 2, y, z1, Direction.NORTH);
        }
        if (b.chance(0.55f)) {                                                          // poste de jeu
            floor(b, "gaming_pc_desk", x1, y, z1 - 2, Direction.WEST);
            floor(b, "gaming_chair", x1 - 1, y, z1 - 2, Direction.EAST);
        } else {
            floor(b, "office_desk", x1, y, z1 - 2, Direction.WEST);
            floor(b, "office_chair", x1 - 1, y, z1 - 2, Direction.EAST);
        }
    }

    /** Logement dans le rectangle intérieur [x0, x1] x [z0, z1], sol sous la hauteur y : complet dès 7 x 6, sinon salon. */
    static void apartment(B b, int x0, int x1, int y, int z0, int z1, boolean lux) {
        living(b, x0, y, z0, lux);
        if (x1 - x0 < 6 || z1 - z0 < 5) {
            glow(b, x0 + 1, y + 2, z0 + 1);
            return;
        }
        kitchen(b, x1, y, z0);
        bedroom(b, x0, x1, y, z1, lux);
        if (z1 - z0 >= 9) {
            bathroom(b, x1, y, z0 + 5);
        }
        floor(b, "keys_wallet", x1 - 3, y, z1, Direction.NORTH);
        if (b.chance(0.6f)) {
            floor(b, "shoes_by_door", x0 + 4, y, z1 - 1 - b.nextInt(2), Direction.NORTH);
        }
        hang(b, "wall_air_conditioner", x0, y + 2, z0 + 1, Direction.EAST);
        glow(b, x0 + 1, y + 2, z0 + 1);
        glow(b, x1 - 1, y + 2, z0 + 1);
        glow(b, x0 + 1, y + 2, z1 - 1);
        glow(b, x1 - 1, y + 2, z1 - 1);
    }

    // ------------------------------------------------------------------ bases militaires (aucun objet civil)
    /** Armoire métallique réglementaire, parfois ouverte sur son paquetage. */
    static void locker(B b, int x, int y, int z, Direction facing, boolean soviet) {
        String id = soviet ? "locker_su_metal" : "locker_us_metal";
        floor(b, b.chance(0.3f) ? id + "_open" : id, x, y, z, facing);
    }

    /** Chambrée : table pliante, paquetage, rangers, fanion et extincteur. */
    static void squadCorner(B b, int x, int y, int z, Direction facing, boolean soviet) {
        floor(b, "barracks_table_set", x, y, z, facing);
        floor(b, pick(b, "military_rucksack", "combat_boots_pair", "boots_row"), x + 1, y, z, facing);
        hang(b, soviet ? "unit_pennant_su" : "unit_pennant_us", x, y + 1, z, facing);
    }

    /** Chambre d'officier : lit simple, bureau avec lampe, radio et carte, manuels. */
    static void officerCorner(B b, int x, int y, int z, boolean soviet) {
        floor(b, "officer_field_desk", x, y, z, Direction.WEST);
        hang(b, soviet ? "unit_pennant_su" : "unit_pennant_us", x, y + 1, z, Direction.WEST);
        floor(b, "field_manual_shelf", x, y, z + 2, Direction.WEST);
        bed(b, x, y, z + 4, Direction.SOUTH, soviet ? Blocks.GRAY_BED : Blocks.BLUE_BED);
    }
}
