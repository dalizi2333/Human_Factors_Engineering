package dev.goblincoders.humanfactors.client;

import dev.goblincoders.humanfactors.ApproachMotion;
import dev.goblincoders.humanfactors.ApproachNetwork;
import dev.goblincoders.humanfactors.HumanFactorsEngineering;
import dev.goblincoders.humanfactors.UpperInteraction;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = HumanFactorsEngineering.MOD_ID, value = Dist.CLIENT)
public final class MachineApproachClient {
    private static LocalPlayer subject;
    private static ApproachMotion motion;
    private static int id;
    private static int tick;
    private static boolean pinned;
    private static Pose originalForcedPose;

    public static void begin(int sequence, ApproachMotion plan) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && player.isAlive()) {
            clear();
            subject = player;
            originalForcedPose = player.getForcedPose();
            id = sequence;
            motion = plan;
            tick = 0;
            pinned = false;
        }
    }

    public static void hold(int sequence) {
        if (motion != null && id == sequence) {
            pinned = true;
        }
    }

    public static boolean isPinned(Entity entity) {
        return pinned && controls(entity);
    }

    public static void end(int sequence) {
        if (motion != null && id == sequence) {
            clear();
        }
    }

    public static boolean controls(Entity entity) {
        return entity == subject && motion != null;
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || motion == null) {
            return;
        }
        Minecraft game = Minecraft.getInstance();
        if (subject != game.player || !subject.isAlive()) {
            clear();
            return;
        }

        if (game.isPaused()) {
            return;
        }

        if (pinned) {
            motion.apply(subject, motion.duration());
            return;
        }

        tick++;
        motion.apply(subject, tick);
        if (tick == Math.max(1, motion.duration())) {
            ApproachNetwork.arrive(id);
        } else if (tick > motion.duration() + 100) {
            clear();
        }
    }

    @SubscribeEvent
    public static void movementInput(MovementInputUpdateEvent event) {
        if (!controls(event.getEntity())) {
            return;
        }

        var input = event.getInput();
        input.up = input.down = input.left = input.right = false;
        input.forwardImpulse = input.leftImpulse = 0;
        input.jumping = false;
        input.shiftKeyDown = false;
        subject.setDeltaMovement(Vec3.ZERO);
        subject.setSprinting(false);
    }

    @SubscribeEvent
    public static void interact(InputEvent.InteractionKeyMappingTriggered event) {
        if (motion != null) {
            event.setSwingHand(false);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void forwardUpperUse(InputEvent.InteractionKeyMappingTriggered event) {
        if (!event.isUseItem() || event.getHand() != InteractionHand.MAIN_HAND) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.gameMode == null || mc.getCameraEntity() != player
                || !player.getMainHandItem().isEmpty() || player.isSpectator() || player.isUsingItem()
                || player.isSecondaryUseActive() && !player.getOffhandItem().isEmpty()) return;
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().scale(player.getBlockReach()));
        var hit = UpperInteraction.find(player.level(), eye, end, mc.hitResult);
        if (hit == null || !player.canReach(hit.getBlockPos(), 0)) return;
        var result = mc.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, hit);
        event.setSwingHand(result.shouldSwing());
        event.setCanceled(true);
    }

    private static void clear() {
        if (subject != null) {
            subject.setForcedPose(originalForcedPose);
        }
        originalForcedPose = null;
        motion = null;
        subject = null;
        pinned = false;
    }
}
