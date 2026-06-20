package com.quiettone.manhunt.ban;

import org.bukkit.Material;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import static com.quiettone.manhunt.QuietManhuntMessages.s;

public enum BanCategory {

    SWORDS("quietmanhunt.category.swords", Material.DIAMOND_SWORD,
            Material.WOODEN_SWORD, Material.STONE_SWORD, Material.IRON_SWORD,
            Material.GOLDEN_SWORD, Material.DIAMOND_SWORD, Material.NETHERITE_SWORD),

    AXES("quietmanhunt.category.axes", Material.DIAMOND_AXE,
            Material.WOODEN_AXE, Material.STONE_AXE, Material.IRON_AXE,
            Material.GOLDEN_AXE, Material.DIAMOND_AXE, Material.NETHERITE_AXE),

    ARMOR("quietmanhunt.category.armor", Material.DIAMOND_CHESTPLATE,
            Material.LEATHER_HELMET, Material.LEATHER_CHESTPLATE,
            Material.LEATHER_LEGGINGS, Material.LEATHER_BOOTS,
            Material.CHAINMAIL_HELMET, Material.CHAINMAIL_CHESTPLATE,
            Material.CHAINMAIL_LEGGINGS, Material.CHAINMAIL_BOOTS,
            Material.IRON_HELMET, Material.IRON_CHESTPLATE,
            Material.IRON_LEGGINGS, Material.IRON_BOOTS,
            Material.GOLDEN_HELMET, Material.GOLDEN_CHESTPLATE,
            Material.GOLDEN_LEGGINGS, Material.GOLDEN_BOOTS,
            Material.DIAMOND_HELMET, Material.DIAMOND_CHESTPLATE,
            Material.DIAMOND_LEGGINGS, Material.DIAMOND_BOOTS,
            Material.NETHERITE_HELMET, Material.NETHERITE_CHESTPLATE,
            Material.NETHERITE_LEGGINGS, Material.NETHERITE_BOOTS,
            Material.TURTLE_HELMET),

    SHIELD("quietmanhunt.category.shield", Material.SHIELD,
            Material.SHIELD),

    TOTEM("quietmanhunt.category.totem", Material.TOTEM_OF_UNDYING,
            Material.TOTEM_OF_UNDYING),

    COOKED_FOOD("quietmanhunt.category.cooked_food", Material.COOKED_BEEF,
            Material.COOKED_PORKCHOP, Material.COOKED_BEEF, Material.COOKED_CHICKEN,
            Material.COOKED_RABBIT, Material.COOKED_MUTTON,
            Material.COOKED_COD, Material.COOKED_SALMON, Material.BAKED_POTATO),

    BOW("quietmanhunt.category.bow", Material.BOW,
            Material.BOW, Material.ARROW, Material.SPECTRAL_ARROW, Material.TIPPED_ARROW),

    CROSSBOW("quietmanhunt.category.crossbow", Material.CROSSBOW,
            Material.CROSSBOW),

    POTIONS("quietmanhunt.category.potions", Material.SPLASH_POTION,
            Material.POTION, Material.SPLASH_POTION, Material.LINGERING_POTION),

    GOLDEN_APPLE("quietmanhunt.category.golden_apple", Material.GOLDEN_APPLE,
            Material.GOLDEN_APPLE, Material.ENCHANTED_GOLDEN_APPLE),

    BEDS("quietmanhunt.category.beds", Material.RED_BED,
            Material.WHITE_BED, Material.ORANGE_BED, Material.MAGENTA_BED,
            Material.LIGHT_BLUE_BED, Material.YELLOW_BED, Material.LIME_BED,
            Material.PINK_BED, Material.GRAY_BED, Material.LIGHT_GRAY_BED,
            Material.CYAN_BED, Material.PURPLE_BED, Material.BLUE_BED,
            Material.BROWN_BED, Material.GREEN_BED, Material.RED_BED,
            Material.BLACK_BED),

    ENCHANTING_TABLE("quietmanhunt.category.enchanting_table", Material.ENCHANTING_TABLE,
            Material.ENCHANTING_TABLE),

    BOAT("quietmanhunt.category.boat", Material.OAK_BOAT,
            Material.OAK_BOAT,          Material.SPRUCE_BOAT,        Material.BIRCH_BOAT,
            Material.JUNGLE_BOAT,       Material.ACACIA_BOAT,        Material.DARK_OAK_BOAT,
            Material.MANGROVE_BOAT,     Material.CHERRY_BOAT,        Material.BAMBOO_RAFT,
            Material.OAK_CHEST_BOAT,    Material.SPRUCE_CHEST_BOAT,  Material.BIRCH_CHEST_BOAT,
            Material.JUNGLE_CHEST_BOAT, Material.ACACIA_CHEST_BOAT,  Material.DARK_OAK_CHEST_BOAT,
            Material.MANGROVE_CHEST_BOAT, Material.CHERRY_CHEST_BOAT, Material.BAMBOO_CHEST_RAFT),

    ELYTRA("quietmanhunt.category.elytra", Material.ELYTRA,
            Material.ELYTRA);

    private final String        messageKey;
    private final Material      icon;
    private final Set<Material> materials;

    BanCategory(String messageKey, Material icon, Material... mats) {
        this.messageKey = messageKey;
        this.icon       = icon;
        this.materials  = new HashSet<>(Arrays.asList(mats));
    }

    public String        getDisplayName() { return s(messageKey); }
    public Material      getIcon()        { return icon; }
    public Set<Material> getMaterials()   { return materials; }
    public boolean       matches(Material mat) { return materials.contains(mat); }
}

