package com.samuel.mca_arcane_combat.magic;

import com.samuel.mca_arcane_combat.McaArcaneCombat;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.common.capabilities.*;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.eventbus.api.IEventBus;

@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid = McaArcaneCombat.MOD_ID)
public final class SpellcasterCapability {
    public static final Capability<SpellcasterData> DATA = CapabilityManager.get(new CapabilityToken<>() {});
    private static final ResourceLocation KEY = new ResourceLocation(McaArcaneCombat.MOD_ID, "spellcaster");
    private SpellcasterCapability() {}

    public static void register(IEventBus modBus) { modBus.addListener(SpellcasterCapability::registerCapabilities); }
    private static void registerCapabilities(RegisterCapabilitiesEvent event) { event.register(SpellcasterData.class); }

    @SubscribeEvent
    public static void attach(AttachCapabilitiesEvent<Entity> event) {
        Entity entity = event.getObject();
        if (!isMcaResident(entity)) return;
        Provider provider = new Provider();
        event.addCapability(KEY, provider);
        event.addListener(provider::invalidate);
    }

    @SubscribeEvent
    public static void tick(LivingEvent.LivingTickEvent event) {
        if (event.getEntity().level().isClientSide) return;
        event.getEntity().getCapability(DATA).ifPresent(SpellcasterData::tick);
    }

    public static boolean isMcaResident(Entity entity) {
        if (entity == null) return false;
        ResourceLocation id = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
        if (id != null && "mca".equals(id.getNamespace())
                && ("male_villager".equals(id.getPath()) || "female_villager".equals(id.getPath()))) {
            return true;
        }

        // Heartstead can provide its own entity type while extending MCA's resident class.
        // Walk the Java hierarchy rather than accepting every entity in the heartstead
        // namespace, so unrelated Heartstead creatures never receive villager AI.
        for (Class<?> type = entity.getClass(); type != null; type = type.getSuperclass()) {
            String name = type.getName();
            if ("net.conczin.mca.entity.VillagerEntityMCA".equals(name)
                    || "forge.net.conczin.mca.entity.VillagerEntityMCA".equals(name)
                    || name.endsWith(".VillagerEntityMCA")) {
                return true;
            }
        }
        return false;
    }

    private static final class Provider implements ICapabilitySerializable<CompoundTag> {
        private final SpellcasterData data = new SpellcasterData();
        private final LazyOptional<SpellcasterData> optional = LazyOptional.of(() -> data);
        @Override public <T> LazyOptional<T> getCapability(Capability<T> cap, Direction side) { return DATA.orEmpty(cap, optional); }
        @Override public CompoundTag serializeNBT() { CompoundTag tag = new CompoundTag(); data.save(tag); return tag; }
        @Override public void deserializeNBT(CompoundTag tag) { data.load(tag); }
        private void invalidate() { optional.invalidate(); }
    }
}
