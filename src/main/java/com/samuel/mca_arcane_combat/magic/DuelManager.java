package com.samuel.mca_arcane_combat.magic;

import com.samuel.mca_arcane_combat.McaArcaneCombat;
import com.samuel.mca_arcane_combat.network.ArcaneNetwork;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/** Server-authoritative friendly duels. No MCA hearts, bounty, or guard alert is touched. */
@Mod.EventBusSubscriber(modid = McaArcaneCombat.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class DuelManager {
    private static final Map<UUID, Session> BY_RESIDENT = new HashMap<>();
    private static final Map<UUID, Session> BY_PLAYER = new HashMap<>();
    private static final int MAX_DURATION_TICKS = 20 * 60;

    private DuelManager() {}

    public static boolean isDuelingResident(Entity entity) {
        return entity != null && BY_RESIDENT.containsKey(entity.getUUID());
    }

    /** True only while this player is participating in an active friendly duel. */
    public static boolean isDuelingPlayer(Entity entity) {
        return entity instanceof Player && BY_PLAYER.containsKey(entity.getUUID());
    }

    /** True only for the resident/player pair in the same active duel. */
    public static boolean isDuelOpponent(Entity observer, Entity candidate) {
        if (!(candidate instanceof Player) || observer == null) return false;
        Session session = BY_PLAYER.get(candidate.getUUID());
        return session != null && session.resident.equals(observer.getUUID());
    }

    public static void startFromCommandHandler(Object handler, ServerPlayer player) {
        Mob resident = findResident(handler);
        if (resident == null || !SpellcasterCapability.isMcaResident(resident)) {
            player.sendSystemMessage(Component.literal("No se pudo iniciar el duelo con este residente."));
            return;
        }
        start(player, resident);
    }

    public static void start(ServerPlayer player, Mob resident) {
        if (!SpellcasterCapability.isMcaResident(resident) || player.level().isClientSide || resident.level() != player.level()
                || !resident.isAlive() || !player.isAlive()
                || resident.distanceToSqr(player) > 64.0D
                || (resident instanceof net.minecraft.world.entity.AgeableMob ageable && ageable.isBaby())) {
            player.sendSystemMessage(Component.literal("No se puede iniciar el duelo ahora."));
            return;
        }
        if (BY_RESIDENT.containsKey(resident.getUUID()) || BY_PLAYER.containsKey(player.getUUID())) {
            player.sendSystemMessage(Component.literal("Ya hay un duelo en curso."));
            return;
        }

        Session session = new Session(resident.getUUID(), player.getUUID(), player.getServer().getTickCount());
        BY_RESIDENT.put(resident.getUUID(), session);
        BY_PLAYER.put(player.getUUID(), session);
        resident.setTarget(player);
        resident.getNavigation().stop();
        player.sendSystemMessage(Component.literal("¡Duelo amistoso iniciado! Ninguno de los dos morirá."));
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        Entity victim = event.getEntity();
        Entity attacker = event.getSource().getEntity();

        if (victim instanceof Mob resident) {
            Session session = BY_RESIDENT.get(resident.getUUID());
            if (session != null) {
                if (attacker instanceof ServerPlayer player && session.player.equals(player.getUUID())) {
                    float lethalThreshold = Math.max(0.0F, resident.getHealth() - 1.0F);
                    if (event.getAmount() >= lethalThreshold) {
                        event.setCanceled(true);
                        resident.setHealth(1.0F);
                        finish(session, resident, player, true);
                    }
                } else {
                    // Environmental damage and third-party attacks cannot interfere with the duel.
                    event.setCanceled(true);
                }
            }
        }

        if (victim instanceof ServerPlayer player) {
            Session session = BY_PLAYER.get(player.getUUID());
            if (session != null) {
                if (attacker instanceof Mob resident && session.resident.equals(resident.getUUID())) {
                    float lethalThreshold = Math.max(0.0F, player.getHealth() - 1.0F);
                    if (event.getAmount() >= lethalThreshold) {
                        event.setCanceled(true);
                        player.setHealth(1.0F);
                        finish(session, resident, player, false);
                    }
                } else {
                    // Third parties (especially MCA guards) cannot damage or interrupt
                    // a player participating in a friendly duel.
                    event.setCanceled(true);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || BY_RESIDENT.isEmpty()) return;
        int now = event.getServer().getTickCount();
        Iterator<Session> iterator = BY_RESIDENT.values().iterator();
        while (iterator.hasNext()) {
            Session session = iterator.next();
            Mob resident = findResident(event.getServer(), session.resident);
            ServerPlayer player = event.getServer().getPlayerList().getPlayer(session.player);
            if (resident == null || player == null || !resident.isAlive() || !player.isAlive()
                    || resident.level() != player.level()) {
                iterator.remove();
                BY_PLAYER.remove(session.player);
                if (resident != null) clearTarget(resident);
                continue;
            }
            if (now - session.startedAt > MAX_DURATION_TICKS) {
                iterator.remove();
                BY_PLAYER.remove(session.player);
                clearTarget(resident);
                player.sendSystemMessage(Component.literal("El duelo ha terminado por tiempo."));
                continue;
            }

            resident.setTarget(player);
            setBrainTarget(resident, player);

            // MCA guards must not interpret a friendly duel as a crime or join it.
            // Clear any pre-existing guard target; GuardEnemiesSensor is also
            // filtered by McaDuelGuardMixin while the player remains in the duel.
            for (Mob nearby : player.level().getEntitiesOfClass(
                    Mob.class, player.getBoundingBox().inflate(32.0D))) {
                if (nearby != resident && isMcaGuard(nearby)
                        && (nearby.getTarget() == player
                        || nearby.getBrain().getMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.ATTACK_TARGET)
                                .map(target -> target == player).orElse(false))) {
                    clearTarget(nearby);
                }
            }
            boolean spellGoalRunning = resident.goalSelector.getAvailableGoals().stream()
                    .anyMatch(wrapped -> wrapped.getGoal() instanceof InventorySpellGoal && wrapped.isRunning());
            double distance = resident.distanceToSqr(player);
            if (!spellGoalRunning && distance > 6.25D) {
                resident.getNavigation().moveTo(player, 1.0D);
            } else if (!spellGoalRunning && distance <= 6.25D && now - session.lastMeleeTick >= 20) {
                session.lastMeleeTick = now;
                resident.doHurtTarget(player);
            }
        }
    }

    private static void setBrainTarget(Mob resident, ServerPlayer player) {
        for (String getter : new String[]{"getBrain", "getMCABrain"}) {
            try {
                Object brain = resident.getClass().getMethod(getter).invoke(resident);
                brain.getClass().getMethod("setMemory",
                        net.minecraft.world.entity.ai.memory.MemoryModuleType.class, Object.class)
                        .invoke(brain, net.minecraft.world.entity.ai.memory.MemoryModuleType.ATTACK_TARGET, player);
            } catch (ReflectiveOperationException | LinkageError ignored) { }
        }
    }

    private static Mob findResident(net.minecraft.server.MinecraftServer server, UUID id) {
        for (net.minecraft.server.level.ServerLevel level : server.getAllLevels()) {
            Entity entity = level.getEntity(id);
            if (entity instanceof Mob mob) return mob;
        }
        return null;
    }

    private static void finish(Session session, Mob resident, ServerPlayer player, boolean playerWon) {
        BY_RESIDENT.remove(session.resident);
        clearTarget(resident);
        resident.setHealth(resident.getMaxHealth());
        if (playerWon) {
            player.sendSystemMessage(Component.literal("¡Has ganado el duelo! Elige tu recompensa."));
            ArcaneNetwork.openDuelReward(player);
        } else {
            BY_PLAYER.remove(session.player);
            player.sendSystemMessage(Component.literal("El residente ha ganado el duelo. ¡Buen combate!"));
        }
    }

    public static void claimReward(ServerPlayer player, String itemId) {
        Session session = BY_PLAYER.get(player.getUUID());
        if (session == null || !session.residentWonByPlayer) {
            player.sendSystemMessage(Component.literal("No tienes una recompensa de duelo pendiente."));
            return;
        }
        ResourceLocation id = ResourceLocation.tryParse(itemId);
        if (id == null) return;
        Item item = BuiltInRegistries.ITEM.getOptional(id).orElse(null);
        if (item == null || item == net.minecraft.world.item.Items.AIR) return;
        ItemStack reward = new ItemStack(item);
        if (!player.getInventory().add(reward)) player.drop(reward, false);
        BY_PLAYER.remove(player.getUUID());
        player.sendSystemMessage(Component.literal("Recompensa recibida: ").append(item.getDescription()));
    }

    private static boolean isMcaGuard(Mob mob) {
        for (String method : new String[]{"isGuard"}) {
            try {
                Object value = mob.getClass().getMethod(method).invoke(mob);
                if (Boolean.TRUE.equals(value)) return true;
            } catch (ReflectiveOperationException | LinkageError ignored) { }
        }
        return false;
    }

    private static void clearTarget(Mob resident) {
        resident.setTarget(null);
        resident.getNavigation().stop();
        for (String getter : new String[]{"getBrain", "getMCABrain"}) {
            try {
                Object brain = resident.getClass().getMethod(getter).invoke(resident);
                brain.getClass().getMethod("eraseMemory", net.minecraft.world.entity.ai.memory.MemoryModuleType.class)
                        .invoke(brain, net.minecraft.world.entity.ai.memory.MemoryModuleType.ATTACK_TARGET);
            } catch (ReflectiveOperationException | LinkageError ignored) { }
        }
    }

    private static Mob findResident(Object handler) {
        for (Class<?> type = handler.getClass(); type != null; type = type.getSuperclass()) {
            try {
                Field field = type.getDeclaredField("entity");
                field.setAccessible(true);
                Object value = field.get(handler);
                return value instanceof Mob mob ? mob : null;
            } catch (ReflectiveOperationException ignored) { }
        }
        return null;
    }

    private static final class Session {
        private final UUID resident;
        private final UUID player;
        private final int startedAt;
        private boolean residentWonByPlayer = true;
        private int lastMeleeTick = Integer.MIN_VALUE / 2;
        private Session(UUID resident, UUID player, int startedAt) {
            this.resident = resident;
            this.player = player;
            this.startedAt = startedAt;
        }
    }
}
