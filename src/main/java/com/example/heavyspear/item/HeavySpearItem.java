package com.example.heavyspear.item;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.function.Consumer;

/**
 * 重矛 (Heavy Spear) — combines the Mace (重锤) and Spear (矛).
 *
 * <ul>
 *   <li>Compatible with all Mace enchantments (Density, Breach, Wind Burst) via
 *       {@code #minecraft:enchantable/mace}.</li>
 *   <li>Compatible with all Spear enchantments (Lunge, Sharpness, Smite, Bane,
 *       Fire Aspect, Knockback, Looting, Unbreaking, Mending, Vanishing) via
 *       {@code #minecraft:enchantable/lunge} and {@code #minecraft:enchantable/melee_weapon}.</li>
 *   <li>Triggers a Wind Burst (风爆) shockwave when attacking after falling
 *       {@code >= 3.0} blocks, OR while diving downward with an Elytra.</li>
 * </ul>
 */
public class HeavySpearItem extends Item {
    public static final double MIN_FALL_DISTANCE_FOR_WIND_BURST = 3.0;
    public static final double MIN_ELYTRA_DIVE_SPEED_Y = -0.35;
    private static final float BASE_WIND_RADIUS = 3.5F;
    private static final double BASE_KNOCKBACK_STRENGTH = 1.65;
    private static final double BASE_REBOUND_Y = 0.82;

    public HeavySpearItem(Properties properties) {
        super(properties);
    }

    public static Tool createToolProperties() {
        return new Tool(List.of(), 1.0F, 2, false);
    }

    /**
     * Checks whether the attacker satisfies either Wind Burst trigger condition:
     * <ol>
     *   <li>Falling distance {@code >= 3.0} blocks (works normally or out of water), OR</li>
     *   <li>Currently gliding with an Elytra and moving downward (dive attack).</li>
     * </ol>
     */
    public static boolean shouldTriggerWindBurst(LivingEntity attacker) {
        boolean fallTrigger = attacker.fallDistance >= MIN_FALL_DISTANCE_FOR_WIND_BURST;
        boolean elytraDiveTrigger = attacker.isFallFlying() && attacker.getDeltaMovement().y < MIN_ELYTRA_DIVE_SPEED_Y;
        return fallTrigger || elytraDiveTrigger;
    }

    @Override
    public float getAttackDamageBonus(Entity target, float baseAttackDamage, DamageSource damageSource) {
        if (!(damageSource.getDirectEntity() instanceof LivingEntity attacker)) {
            return 0.0F;
        }
        if (!shouldTriggerWindBurst(attacker)) {
            return 0.0F;
        }

        // Mace-inspired fall damage scaling (capped smoothly for Elytra dives)
        double effectiveFall = attacker.fallDistance;
        if (attacker.isFallFlying() && attacker.getDeltaMovement().y < MIN_ELYTRA_DIVE_SPEED_Y) {
            effectiveFall = Math.max(effectiveFall, Math.abs(attacker.getDeltaMovement().y) * 10.0);
        }

        float bonus;
        if (effectiveFall <= 3.0) {
            bonus = (float) (4.0 * effectiveFall);
        } else if (effectiveFall <= 8.0) {
            bonus = (float) (12.0 + 2.0 * (effectiveFall - 3.0));
        } else {
            bonus = (float) (22.0 + (effectiveFall - 8.0));
        }

        // Apply Density bonus scaling if enchanted on top of vanilla handling
        if (attacker.level() instanceof ServerLevel serverLevel) {
            ItemStack weapon = attacker.getWeaponItem();
            float densityLevel = getEnchantmentLevel(serverLevel, weapon, Enchantments.DENSITY);
            if (densityLevel > 0) {
                bonus += (float) (0.5 * densityLevel * effectiveFall);
            }
        }
        return bonus;
    }

    @Override
    public void postHurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        super.postHurtEnemy(stack, target, attacker);

        if (!(attacker.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        boolean fallTrigger = attacker.fallDistance >= MIN_FALL_DISTANCE_FOR_WIND_BURST;
        boolean elytraDive = attacker.isFallFlying() && attacker.getDeltaMovement().y < MIN_ELYTRA_DIVE_SPEED_Y;

        if (!fallTrigger && !elytraDive) {
            return;
        }

        int windBurstLevel = getEnchantmentLevel(serverLevel, stack, Enchantments.WIND_BURST);
        triggerWindBurst(serverLevel, attacker, target, windBurstLevel, elytraDive);

        // Reset fall distance after landing a Wind Burst strike
        attacker.resetFallDistance();
    }

    /**
     * Spawns Wind Burst particles, sound, radial knockback to nearby enemies,
     * and bounces the attacker upward (scales with Wind Burst enchantment level).
     */
    public static void triggerWindBurst(
            ServerLevel level,
            LivingEntity attacker,
            LivingEntity primaryTarget,
            int windBurstLevel,
            boolean wasElytraDive
    ) {
        Vec3 impactPos = primaryTarget.position().add(0.0, primaryTarget.getBbHeight() * 0.5, 0.0);
        float radius = BASE_WIND_RADIUS + (windBurstLevel * 0.85F);
        double knockbackPower = BASE_KNOCKBACK_STRENGTH + (windBurstLevel * 0.45);
        double reboundY = BASE_REBOUND_Y + (windBurstLevel * 0.24) + (wasElytraDive ? 0.20 : 0.0);

        // Visuals & audio matching vanilla Wind Charge / Mace Wind Burst
        level.sendParticles(ParticleTypes.GUST_EMITTER_LARGE, impactPos.x, impactPos.y, impactPos.z, 1, 0.0, 0.0, 0.0, 0.0);
        level.sendParticles(ParticleTypes.GUST_EMITTER_SMALL, impactPos.x, impactPos.y, impactPos.z, 6, 0.4, 0.2, 0.4, 0.05);
        level.sendParticles(ParticleTypes.CLOUD, impactPos.x, impactPos.y, impactPos.z, 16, 0.8, 0.3, 0.8, 0.12);

        level.playSound(
                null,
                impactPos.x,
                impactPos.y,
                impactPos.z,
                SoundEvents.WIND_CHARGE_BURST.value(),
                SoundSource.PLAYERS,
                1.2F,
                0.85F + level.random.nextFloat() * 0.3F
        );
        level.playSound(
                null,
                impactPos.x,
                impactPos.y,
                impactPos.z,
                wasElytraDive ? SoundEvents.MACE_SMASH_AIR : SoundEvents.MACE_SMASH_GROUND_HEAVY,
                SoundSource.PLAYERS,
                1.0F,
                1.0F
        );

        // Non-destructive radial wind shockwave knocking back nearby entities
        AABB box = primaryTarget.getBoundingBox().inflate(radius, 2.5, radius);
        List<LivingEntity> nearby = level.getEntitiesOfClass(LivingEntity.class, box, entity ->
                entity != attacker
                        && entity.isAlive()
                        && !(entity instanceof ArmorStand armorStand && armorStand.isMarker())
                        && !(entity instanceof TamableAnimal pet && pet.isOwnedBy(attacker))
                        && !attacker.isAlliedTo(entity)
        );

        for (LivingEntity entity : nearby) {
            Vec3 delta = entity.position().subtract(impactPos);
            double dist = Math.max(0.1, delta.horizontalDistance());
            double falloff = Math.max(0.2, 1.0 - (dist / (radius + 0.5)));
            Vec3 dir = new Vec3(delta.x / dist, 0.0, delta.z / dist);
            Vec3 push = dir.scale(knockbackPower * falloff).add(0.0, 0.48 * falloff, 0.0);
            entity.push(push.x, push.y, push.z);
            entity.hurtMarked = true;
        }

        // Launch the attacker upward (Wind Burst rebound)
        Vec3 currentVel = attacker.getDeltaMovement();
        double newY = Math.max(currentVel.y * 0.25, 0.0) + reboundY;
        attacker.setDeltaMovement(currentVel.x, newY, currentVel.z);
        attacker.hurtMarked = true;

        if (attacker instanceof ServerPlayer player) {
            player.currentImpulseImpactPos = impactPos;
            player.setIgnoreFallDamageFromCurrentImpulse(true);
        }
    }

    private static int getEnchantmentLevel(ServerLevel level, ItemStack stack, net.minecraft.resources.ResourceKey<Enchantment> key) {
        Holder<Enchantment> holder = level.registryAccess()
                .lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(key);
        return EnchantmentHelper.getItemEnchantmentLevel(holder, stack);
    }

    @Override
    public void appendHoverText(
            ItemStack stack,
            Item.TooltipContext context,
            TooltipDisplay tooltipDisplay,
            Consumer<Component> tooltipAdder,
            TooltipFlag flag
    ) {
        tooltipAdder.accept(Component.translatable("item.heavyspear.heavy_spear.desc.1").withStyle(ChatFormatting.GRAY));
        tooltipAdder.accept(Component.translatable("item.heavyspear.heavy_spear.desc.2").withStyle(ChatFormatting.AQUA));
        super.appendHoverText(stack, context, tooltipDisplay, tooltipAdder, flag);
    }

    @Override
    public boolean isValidRepairItem(ItemStack toRepair, ItemStack repair) {
        return super.isValidRepairItem(toRepair, repair);
    }
}
