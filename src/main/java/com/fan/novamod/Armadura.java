package com.fan.novamod;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.*;

public class Armadura extends ArmorItem {
    public Armadura(ArmorItem.Type tipo) {
        super(ArmorMaterials.DIAMOND, tipo, new Item.Properties().fireResistant());
    }

    // usa sua textura se o arquivo existir; senão, a de diamante
    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
        String arquivo = "textures/models/armor/nova_layer_" + (slot == EquipmentSlot.LEGS ? 2 : 1) + ".png";
        return Armadura.class.getResource("/assets/novamod/" + arquivo) != null ? "novamod:" + arquivo : null;
    }
}
