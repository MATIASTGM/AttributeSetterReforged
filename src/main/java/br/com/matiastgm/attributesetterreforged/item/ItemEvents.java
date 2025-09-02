package br.com.matiastgm.attributesetterreforged.item;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.ItemAttributeModifierEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = "attributesetterreforged", bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ItemEvents {

    private ItemEvents() {}

    @SubscribeEvent
    public static void onItemAttributes(ItemAttributeModifierEvent event) {
        ItemStack stack = event.getItemStack();
        ResourceLocation itemId = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (itemId == null) return;

        EquipmentSlot slot = event.getSlotType();

        // --- MÃOS: dano e velocidade (override total)
        // Se quiser só MAINHAND, troque a linha abaixo por: (slot == EquipmentSlot.MAINHAND)
        if (slot == EquipmentSlot.MAINHAND || slot == EquipmentSlot.OFFHAND) {
            Double dmg = GearOverrides.baseDamageOf(itemId);
            if (dmg != null) {
                Attribute attr = Attributes.ATTACK_DAMAGE;
                event.removeAttribute(attr);
                event.addModifier(attr, new AttributeModifier(
                        stableUUID(itemId, slot, "dmg"),
                        "ASR_BaseDamage",
                        dmg,
                        AttributeModifier.Operation.ADDITION
                ));
            }

            Double spd = GearOverrides.attackSpeedOf(itemId);
            if (spd != null) {
                Attribute attr = Attributes.ATTACK_SPEED;
                event.removeAttribute(attr);
                event.addModifier(attr, new AttributeModifier(
                        stableUUID(itemId, slot, "spd"),
                        "ASR_AttackSpeed",
                        spd,
                        AttributeModifier.Operation.ADDITION
                ));
            }
        }

        // --- ARMADURAS: aplicar APENAS no slot correspondente da peça ---
        if (stack.getItem() instanceof ArmorItem armor) {
            // 1.20.1: o tipo da peça expõe o slot correto (HEAD/CHEST/LEGS/FEET)
            EquipmentSlot armorSlot = armor.getType().getSlot();

            if (slot == armorSlot) {
                Double armorVal = GearOverrides.armorOf(itemId);
                if (armorVal != null) {
                    Attribute attr = Attributes.ARMOR;
                    event.removeAttribute(attr);
                    event.addModifier(attr, new AttributeModifier(
                            stableUUID(itemId, slot, "armor"),
                            "ASR_Armor",
                            armorVal,
                            AttributeModifier.Operation.ADDITION
                    ));
                }

                Double tough = GearOverrides.armorToughnessOf(itemId);
                if (tough != null) {
                    Attribute attr = Attributes.ARMOR_TOUGHNESS;
                    event.removeAttribute(attr);
                    event.addModifier(attr, new AttributeModifier(
                            stableUUID(itemId, slot, "armortough"),
                            "ASR_ArmorToughness",
                            tough,
                            AttributeModifier.Operation.ADDITION
                    ));
                }
            }
        }
    }

    private static UUID stableUUID(ResourceLocation id, EquipmentSlot slot, String key) {
        String seed = id + "|" + slot.getName() + "|" + key;
        return UUID.nameUUIDFromBytes(seed.getBytes(StandardCharsets.UTF_8));
    }
}
