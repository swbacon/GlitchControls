p
package com.t3pyxl.glitchcontrols.mixin;

import net.minecraft.entity.Entity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.network.packet.c2s.play.PlayerActionC2SPacket;
import net.minecraft.scoreboard.ReadableScoreboardScore;
import net.minecraft.scoreboard.ScoreHolder;
import net.minecraft.scoreboard.ScoreboardObjective;
import net.minecraft.server.network.ServerPlayNetworkHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Mixin(ServerPlayNetworkHandler.class)
public abstract class ServerPlayNetworkHandlerMixin {

    private static final long FREEZE_COOLDOWN_MS = 15_000L;
    private static final long SOUL_SPLIT_COOLDOWN_MS = 30_000L;
    private static final double TARGET_RANGE = 16.0;

    private static final Map<UUID, Long> FREEZE_READY_AT = new HashMap<>();
    private static final Map<UUID, Long> SOUL_SPLIT_READY_AT = new HashMap<>();

    @Shadow
    public ServerPlayerEntity player;

    @Inject(method = "onPlayerAction", at = @At("HEAD"), cancellable = true)
    private void glitchcontrols$handleOffhandKey(
            PlayerActionC2SPacket packet, CallbackInfo ci) {

        if (packet.getAction() != PlayerActionC2SPacket.Action.SWAP_ITEM_WITH_OFFHAND) {
            return;
        }

        // Prevent the normal offhand swap.
        ci.cancel();

        int slot = this.player.isSneaking() ? 2 : 1;
        activateStoredGlitch(this.player, slot);
    }

    private static void activateStoredGlitch(ServerPlayerEntity user, int slot) {

        var server = user.getEntityWorld().getServer();
        if (server == null) return;

        String objectiveName = slot == 1
                ? "glitch_slot1"
                : "glitch_slot2";

        ScoreboardObjective objective =
                server.getScoreboard().getNullableObjective(objectiveName);

        if (objective == null) {
            user.sendMessage(
                    Text.literal("§cGlitch storage scoreboard is missing."),
                    true
            );
            return;
        }

        ReadableScoreboardScore stored = server.getScoreboard().getScore(
                ScoreHolder.fromName(user.getName().getString()),
                objective
        );

        int glitchId = stored == null ? 0 : stored.getScore();

        if (glitchId == 0) {
            user.sendMessage(
                    Text.literal("§7Slot " + slot + " is empty."),
                    true
            );
            return;
        }

        if (glitchId == 2) {
            activateFreeze(user);
        } else if (glitchId == 1) {
            activateSoulSplitter(user);
        } else {
            user.sendMessage(
                    Text.literal("§cUnknown Glitch in Slot " + slot + "."),
                    true
            );
        }
    }

    private static void activateFreeze(ServerPlayerEntity user) {

        long now = System.currentTimeMillis();
        long readyAt = FREEZE_READY_AT.getOrDefault(user.getUuid(), 0L);

        if (readyAt > now) {
            sendCooldown(user, "Freeze", readyAt - now);
            return;
        }

        ServerPlayerEntity target = findLookedAtPlayer(user);

        if (target == null) {
            user.sendMessage(
                    Text.literal("§cNo player in your sights (16 block range)."),
                    true
            );
            return;
        }

        target.addStatusEffect(
                new StatusEffectInstance(
                        StatusEffects.SLOWNESS,
                        60,
                        255,
                        false,
                        false,
                        true
                ),
                user
        );

        target.addStatusEffect(
                new StatusEffectInstance(
                        StatusEffects.BLINDNESS,
                        60,
                        0,
                        false,
                        false,
                        true
                ),
                user
        );

        FREEZE_READY_AT.put(user.getUuid(), now + FREEZE_COOLDOWN_MS);

        user.sendMessage(
                Text.literal("§b❄ Freeze Glitch hit "
                        + target.getName().getString()
                        + "! §7(15s cooldown)"),
                true
        );

        target.sendMessage(
                Text.literal("§bYou were frozen by "
                        + user.getName().getString() + "!"),
                true
        );
    }

    private static void activateSoulSplitter(ServerPlayerEntity user) {

        long now = System.currentTimeMillis();
        long readyAt = SOUL_SPLIT_READY_AT.getOrDefault(user.getUuid(), 0L);

        if (readyAt > now) {
            sendCooldown(user, "Soul Splitter", readyAt - now);
            return;
        }

        ServerPlayerEntity target = findLookedAtPlayer(user);

        if (target == null) {
            user.sendMessage(
                    Text.literal("§cNo player in your sights (16 block range)."),
                    true
            );
            return;
        }

        // Average both players' current health.
        float sharedHealth =
                (user.getHealth() + target.getHealth()) / 2.0F;

        user.setHealth(Math.min(sharedHealth, user.getMaxHealth()));
        target.setHealth(Math.min(sharedHealth, target.getMaxHealth()));

        SOUL_SPLIT_READY_AT.put(
                user.getUuid(),
                now + SOUL_SPLIT_COOLDOWN_MS
        );

        user.sendMessage(
                Text.literal("§d✦ Soul Splitter linked your health with "
                        + target.getName().getString()
                        + "! §7(30s cooldown)"),
                true
        );

        target.sendMessage(
                Text.literal("§dYour soul was split with "
                        + user.getName().getString() + "!"),
                true
        );
    }

    private static ServerPlayerEntity findLookedAtPlayer(
            ServerPlayerEntity user) {

        Vec3d start = user.getEyePos();
        Vec3d direction = user.getRotationVec(1.0F);
        Vec3d end = start.add(direction.multiply(TARGET_RANGE));

        Box searchBox = user.getBoundingBox()
                .stretch(direction.multiply(TARGET_RANGE))
                .expand(1.0);

        ServerPlayerEntity closest = null;
        double closestDistance = Double.MAX_VALUE;

        for (Entity entity : user.getEntityWorld().getOtherEntities(
                user,
                searchBox,
                candidate -> candidate instanceof ServerPlayerEntity
                        && candidate.isAlive()
        )) {

            if (!(entity instanceof ServerPlayerEntity candidate)) {
                continue;
            }

            Optional<Vec3d> hit = candidate.getBoundingBox()
                    .expand(0.3)
                    .raycast(start, end);

            if (hit.isPresent()) {
                double distance = start.squaredDistanceTo(hit.get());

                if (distance < closestDistance) {
                    closestDistance = distance;
                    closest = candidate;
                }
            }
        }

        if (closest == null) return null;

        // Prevent targeting through solid blocks.
        HitResult blockHit = user.raycast(TARGET_RANGE, 1.0F, false);

        if (blockHit.getType() == HitResult.Type.BLOCK) {
            double blockDistance =
                    start.squaredDistanceTo(blockHit.getPos());

            if (blockDistance + 0.01 < closestDistance) {
                return null;
            }
        }

        return closest;
    }

    private static void sendCooldown(
            ServerPlayerEntity user,
            String ability,
            long remainingMs) {

        long seconds = (remainingMs + 999L) / 1000L;

        user.sendMessage(
                Text.literal("§c" + ability
                        + " cooldown: " + seconds + "s remaining."),
                true
        );
    }
}
