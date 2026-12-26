package com.shahisha1.pawcall;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.phys.AABB;

public class Pawcall implements ModInitializer {
    public static final String MOD_ID = "pawcall";

    public static final double BASE_RANGE = 12.0;
    /** Default range while the whistle is held. Keep at or below MAX_WHISTLE_RANGE. */
    public static final double WHISTLE_RANGE = 96.0;
    /** Safety ceiling for future range configuration. */
    public static final double MAX_WHISTLE_RANGE = 128.0;

    private static final int COOLDOWN_TICKS = 20;
    private static final double PET_APPROACH_SPEED = 1.25D;
    // A pet can only plan a short path at a time, so keep re-planning until it arrives.
    private static final int REPATH_TICKS = 10;
    private static final int CALL_DURATION_TICKS = 20 * 30;
    private static final double ARRIVED_DISTANCE_SQ = 3.0 * 3.0;
    private static final Map<UUID, Long> LAST_USED = new HashMap<>();
    private static final Map<TamableAnimal, Call> ACTIVE_CALLS = new HashMap<>();

    private record Call(UUID owner, long expiresAt) {}

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        ModItems.initialize();
        PayloadTypeRegistry.serverboundPlay().register(WhistlePayload.TYPE, WhistlePayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(
            WhistlePayload.TYPE,
            (payload, context) -> callPets(context.player())
        );
        ServerTickEvents.END_SERVER_TICK.register(Pawcall::guidePets);
        // Game time differs between worlds, so nothing may carry over to the next one.
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            LAST_USED.clear();
            ACTIVE_CALLS.clear();
        });
    }

    public static void callPets(ServerPlayer player) {
        // Search only this server level. This neither loads remote chunks nor crosses dimensions.
        ServerLevel level = (ServerLevel) player.level();
        long now = level.getGameTime();
        Long last = LAST_USED.get(player.getUUID());
        if (last != null && now - last < COOLDOWN_TICKS) {
            return;
        }
        LAST_USED.put(player.getUUID(), now);

        double range = hasWhistleInHand(player)
            ? Math.min(WHISTLE_RANGE, MAX_WHISTLE_RANGE)
            : BASE_RANGE;
        double rangeSq = range * range;
        AABB area = player.getBoundingBox().inflate(range);
        List<TamableAnimal> pets = level.getEntitiesOfClass(
            TamableAnimal.class,
            area,
            pet -> pet.isTame()
                && pet.isOwnedBy(player)
                && !pet.isOrderedToSit()
                && pet.distanceToSqr(player) <= rangeSq
        );

        if (pets.isEmpty()) {
            player.sendOverlayMessage(Component.translatable("message.pawcall.none", (int) range));
            return;
        }

        int started = 0;
        for (TamableAnimal pet : pets) {
            ACTIVE_CALLS.put(pet, new Call(player.getUUID(), now + CALL_DURATION_TICKS));
            // Always re-plan: a strolling pet already has a path, but not one to its owner.
            if (pet.getNavigation().moveTo(player, PET_APPROACH_SPEED)) {
                started++;
            }
        }

        level.playSound(
            null,
            player.blockPosition(),
            SoundEvents.EXPERIENCE_ORB_PICKUP,
            SoundSource.PLAYERS,
            0.8f,
            1.35f
        );
        player.sendOverlayMessage(Component.translatable("message.pawcall.called", started, pets.size()));
    }

    private static void guidePets(MinecraftServer server) {
        if (ACTIVE_CALLS.isEmpty() || server.getTickCount() % REPATH_TICKS != 0) {
            return;
        }
        Iterator<Map.Entry<TamableAnimal, Call>> calls = ACTIVE_CALLS.entrySet().iterator();
        while (calls.hasNext()) {
            Map.Entry<TamableAnimal, Call> entry = calls.next();
            TamableAnimal pet = entry.getKey();
            ServerPlayer owner = server.getPlayerList().getPlayer(entry.getValue().owner());
            if (owner == null || !owner.isAlive() || !pet.isAlive() || pet.isRemoved()
                    || pet.level() != owner.level() || pet.isOrderedToSit()
                    || pet.level().getGameTime() >= entry.getValue().expiresAt()
                    || pet.distanceToSqr(owner) <= ARRIVED_DISTANCE_SQ) {
                calls.remove();
                continue;
            }
            pet.getNavigation().moveTo(owner, PET_APPROACH_SPEED);
        }
    }

    private static boolean hasWhistleInHand(ServerPlayer player) {
        return player.getMainHandItem().is(ModItems.WHISTLE)
            || player.getOffhandItem().is(ModItems.WHISTLE);
    }
}
