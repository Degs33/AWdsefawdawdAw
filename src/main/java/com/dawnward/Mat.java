package com.dawnward;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;

/** The five gem materials: each supplies both armor and tool stats. */
public enum Mat implements ArmorMaterial, Tier {
    VERDITE(2, 400, 6.5F, 2.0F, 16, 1.0F),
    SUNSTONE(3, 900, 8.0F, 3.0F, 20, 1.5F),
    MOONSILVER(3, 1200, 9.0F, 3.0F, 25, 2.0F),
    EMBERITE(3, 1600, 8.5F, 4.0F, 12, 2.5F),
    VOIDGLASS(4, 2200, 10.0F, 5.0F, 18, 3.0F);

    private final int level, uses, enchant;
    private final float speed, damage, toughness;

    Mat(int level, int uses, float speed, float damage, int enchant, float toughness) {
        this.level = level;
        this.uses = uses;
        this.speed = speed;
        this.damage = damage;
        this.enchant = enchant;
        this.toughness = toughness;
    }

    public String id() { return name().toLowerCase(java.util.Locale.ROOT); }

    @Override public int getDurabilityForType(ArmorItem.Type type) {
        int base = switch (type) { case HELMET -> 11; case CHESTPLATE -> 16; case LEGGINGS -> 15; case BOOTS -> 13; };
        return base * uses / 40;
    }
    @Override public int getDefenseForType(ArmorItem.Type type) {
        return switch (type) { case HELMET, BOOTS -> level; case CHESTPLATE -> level + 5; case LEGGINGS -> level + 3; };
    }
    @Override public int getEnchantmentValue() { return enchant; }
    @Override public SoundEvent getEquipSound() { return SoundEvents.ARMOR_EQUIP_DIAMOND; }
    @Override public Ingredient getRepairIngredient() { return Ingredient.of(Content.GEMSTONES.get(ordinal()).get()); }
    @Override public String getName() { return Dawnward.ID + ":" + id(); }
    @Override public float getToughness() { return toughness; }
    @Override public float getKnockbackResistance() { return this == VOIDGLASS ? 0.1F : 0; }
    @Override public int getUses() { return uses; }
    @Override public float getSpeed() { return speed; }
    @Override public float getAttackDamageBonus() { return damage; }
    @Override public int getLevel() { return level; }
}
