package br.com.matiastgm.attributesetterreforged.mixin;

import br.com.matiastgm.attributesetterreforged.item.GearOverrides;
import net.minecraft.world.item.ItemStack;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemStack.class)
public class ItemStackMixin {

    // Assina exatamente ItemStack#getMaxDamage()I
    @Inject(method = "getMaxDamage()I", at = @At("HEAD"), cancellable = true)
    private void asr$overrideMaxDamage(CallbackInfoReturnable<Integer> cir) {
        ItemStack self = (ItemStack) (Object) this;
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(self.getItem());
        if (id == null) return;

        Integer max = GearOverrides.maxDurabilityOf(id);
        if (max != null && max > 0) {
            cir.setReturnValue(max);
        }
    }
}
