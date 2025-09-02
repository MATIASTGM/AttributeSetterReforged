package br.com.matiastgm.attributesetterreforged;

import com.mojang.logging.LogUtils;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;

@Mod(AttributeSetterReforged.MODID)
public final class AttributeSetterReforged {
    public static final String MODID = "attributesetterreforged";
    public static final Logger LOGGER = LogUtils.getLogger();

    public AttributeSetterReforged() {
        // Registra os listeners comuns (eventos de jogo/servidor/comando)
        MinecraftForge.EVENT_BUS.register(new CommonEvents());
    }
}
