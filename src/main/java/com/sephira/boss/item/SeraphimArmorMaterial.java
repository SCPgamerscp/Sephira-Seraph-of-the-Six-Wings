package com.sephira.boss.item;

import com.sephira.boss.SephiraBossMod;
import com.sephira.boss.registry.ModItems;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.crafting.Ingredient;

public enum SeraphimArmorMaterial implements ArmorMaterial {
    SEPHIRA;

    @Override
    public int getDurabilityForType(ArmorItem.Type type) {
        return 4096;
    }

    @Override
    public int getDefenseForType(ArmorItem.Type type) {
        return type == ArmorItem.Type.CHESTPLATE ? 12 : 8;
    }

    @Override
    public int getEnchantmentValue() {
        return 25;
    }

    @Override
    public SoundEvent getEquipSound() {
        return SoundEvents.ARMOR_EQUIP_GOLD;
    }

    @Override
    public Ingredient getRepairIngredient() {
        return Ingredient.of(ModItems.GUF_FRAGMENT.get());
    }

    @Override
    public String getName() {
        return SephiraBossMod.MOD_ID + ":sephira";
    }

    @Override
    public float getToughness() {
        return 6.0f;
    }

    @Override
    public float getKnockbackResistance() {
        return 0.35f;
    }
}
