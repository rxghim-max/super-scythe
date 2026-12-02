package com.superscythe;

import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.AttributeModifierSlot;
import net.minecraft.component.type.AttributeModifiersComponent;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.Rarity;

import java.util.List;

public class ModItems {
    public static Item SUPER_SCYTHE;

    private static Text lore(String s, Formatting f) {
        return Text.literal(s).styled(st -> st.withColor(f).withItalic(false));
    }

    public static void register() {
        RegistryKey<Item> key = RegistryKey.of(RegistryKeys.ITEM, Identifier.of(SuperScytheMod.MOD_ID, "super_scythe"));

        Item.Settings settings = new Item.Settings()
                .registryKey(key)
                .maxCount(1)
                .maxDamage(2031)
                .rarity(Rarity.EPIC)
                .fireproof()
                .attributeModifiers(AttributeModifiersComponent.builder()
                        .add(EntityAttributes.ATTACK_DAMAGE,
                                new EntityAttributeModifier(Item.BASE_ATTACK_DAMAGE_MODIFIER_ID, 10.0,
                                        EntityAttributeModifier.Operation.ADD_VALUE),
                                AttributeModifierSlot.MAINHAND)
                        .add(EntityAttributes.ATTACK_SPEED,
                                new EntityAttributeModifier(Item.BASE_ATTACK_SPEED_MODIFIER_ID, -3.0,
                                        EntityAttributeModifier.Operation.ADD_VALUE),
                                AttributeModifierSlot.MAINHAND)
                        .build())
                .component(DataComponentTypes.LORE, new LoreComponent(List.of(
                        lore("Right-click: Chain Pull / Wall Swing", Formatting.DARK_PURPLE),
                        lore("Sneak + Right-click: Dark Tracker", Formatting.DARK_PURPLE),
                        lore("Holding: Strength I", Formatting.GRAY))));

        SUPER_SCYTHE = Registry.register(Registries.ITEM, key, new SuperScytheItem(settings));
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.COMBAT).register(e -> e.add(SUPER_SCYTHE));
    }
}
