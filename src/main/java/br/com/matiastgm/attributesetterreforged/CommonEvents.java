package br.com.matiastgm.attributesetterreforged;

import br.com.matiastgm.attributesetterreforged.entity.AttributeOverrides;
import br.com.matiastgm.attributesetterreforged.entity.command.AtributoCommands;
import br.com.matiastgm.attributesetterreforged.item.GearOverrides;
import br.com.matiastgm.attributesetterreforged.item.command.GearCommands;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingExperienceDropEvent;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class CommonEvents {

    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent evt) {
        AttributeOverrides.loadAll(evt.getServer()); // entidades
        GearOverrides.saveAll(evt.getServer()); // items
        AttributeSetterReforged.LOGGER.info("[{}] Overrides carregados do disco.",
                AttributeSetterReforged.MODID);
    }

    @SubscribeEvent
    public void onRegisterCommands(RegisterCommandsEvent evt) {
        AtributoCommands.register(evt.getDispatcher());
        GearCommands.register(evt.getDispatcher());
    }

    @SubscribeEvent
    public void onEntityJoin(EntityJoinLevelEvent evt) {
        if (evt.getLevel().isClientSide()) return;
        if (evt.getEntity() instanceof LivingEntity living) {
            AttributeOverrides.applyTo(living);
        }
    }

    @SubscribeEvent
    public void onLivingXpDrop(LivingExperienceDropEvent evt) {
        if (evt.getEntity().level().isClientSide()) return;

        ResourceLocation entId = net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES
                .getKey(evt.getEntity().getType());
        if (entId == null) return;

        Integer xp = AttributeOverrides.xpOf(entId);
        if (xp != null) {
            evt.setDroppedExperience(Math.max(0, xp));
        }
    }
}
