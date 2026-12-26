package com.example.heavyspear;

import com.example.heavyspear.item.HeavySpearItem;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Util;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SmithingTemplateItem;
import net.minecraft.world.item.SwingAnimationType;
import net.minecraft.world.item.component.AttackRange;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.KineticWeapon;
import net.minecraft.world.item.component.PiercingWeapon;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.item.component.UseEffects;
import net.minecraft.world.item.component.Weapon;

import java.util.List;
import java.util.Optional;
import java.util.function.Function;

public final class ModItems {
    private ModItems() {}

    public static final Item HEAVY_SPEAR = register(
            "heavy_spear",
            HeavySpearItem::new,
            createHeavySpearProperties()
    );

    public static final Item HEAVY_UPGRADE_TEMPLATE = register(
            "heavy_upgrade_smithing_template",
            ModItems::createHeavyUpgradeTemplate,
            new Item.Properties().rarity(Rarity.RARE)
    );

    private static Item.Properties createHeavySpearProperties() {
        ItemAttributeModifiers attributes = ItemAttributeModifiers.builder()
                .add(
                        Attributes.ATTACK_DAMAGE,
                        new AttributeModifier(
                                Item.BASE_ATTACK_DAMAGE_ID,
                                8.0, // Base damage 9 (1 player + 8)
                                AttributeModifier.Operation.ADD_VALUE
                        ),
                        EquipmentSlotGroup.MAINHAND
                )
                .add(
                        Attributes.ATTACK_SPEED,
                        new AttributeModifier(
                                Item.BASE_ATTACK_SPEED_ID,
                                -3.1, // Attack speed 0.9/s (heavy polearm rhythm)
                                AttributeModifier.Operation.ADD_VALUE
                        ),
                        EquipmentSlotGroup.MAINHAND
                )
                .build();

        return new Item.Properties()
                .rarity(Rarity.EPIC)
                .durability(2500)
                .fireResistant()
                .enchantable(15)
                .repairable(Items.HEAVY_CORE)
                .attributes(attributes)
                .component(DataComponents.TOOL, HeavySpearItem.createToolProperties())
                .component(DataComponents.WEAPON, new Weapon(1, 0.0F))
                .component(DataComponents.ATTACK_RANGE, new AttackRange(2.0F, 4.5F, 2.0F, 6.5F, 0.125F, 0.5F))
                .component(DataComponents.MINIMUM_ATTACK_CHARGE, 1.0F)
                .component(DataComponents.SWING_ANIMATION, new SwingAnimation(SwingAnimationType.STAB, 6))
                .component(DataComponents.USE_EFFECTS, new UseEffects(true, false, 1.0F))
                .component(DataComponents.PIERCING_WEAPON, new PiercingWeapon(
                        true,
                        false,
                        Optional.of(SoundEvents.SPEAR_ATTACK),
                        Optional.of(SoundEvents.SPEAR_HIT)
                ))
                .component(DataComponents.KINETIC_WEAPON, new KineticWeapon(
                        10, // contact_cooldown_ticks
                        0,  // delay_ticks
                        Optional.of(KineticWeapon.Condition.ofAttackerSpeed(60, 10.0F)),
                        Optional.of(KineticWeapon.Condition.ofAttackerSpeed(90, 5.0F)),
                        Optional.of(KineticWeapon.Condition.ofRelativeSpeed(120, 4.0F)),
                        0.38F, // forward_movement
                        1.2F,  // damage_multiplier (higher than Netherite Spear)
                        Optional.of(SoundEvents.SPEAR_USE),
                        Optional.of(SoundEvents.SPEAR_HIT)
                ));
    }

    private static SmithingTemplateItem createHeavyUpgradeTemplate(Item.Properties properties) {
        Component appliesTo = Component.translatable(
                Util.makeDescriptionId("item", id("smithing_template.heavy_upgrade.applies_to"))
        ).withStyle(ChatFormatting.BLUE);
        Component ingredients = Component.translatable(
                Util.makeDescriptionId("item", id("smithing_template.heavy_upgrade.ingredients"))
        ).withStyle(ChatFormatting.BLUE);
        Component baseSlotDesc = Component.translatable(
                Util.makeDescriptionId("item", id("smithing_template.heavy_upgrade.base_slot_description"))
        );
        Component additionsSlotDesc = Component.translatable(
                Util.makeDescriptionId("item", id("smithing_template.heavy_upgrade.additions_slot_description"))
        );

        return new SmithingTemplateItem(
                appliesTo,
                ingredients,
                baseSlotDesc,
                additionsSlotDesc,
                List.of(Identifier.withDefaultNamespace("container/slot/sword")),
                List.of(Identifier.withDefaultNamespace("container/slot/ingot")),
                properties
        );
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(HeavySpearMod.MOD_ID, path);
    }

    private static Item register(String name, Function<Item.Properties, Item> factory, Item.Properties properties) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id(name));
        Item item = factory.apply(properties.setId(key));
        return Registry.register(BuiltInRegistries.ITEM, key, item);
    }

    public static void initialize() {
        // Trigger static field initialization
    }
}
