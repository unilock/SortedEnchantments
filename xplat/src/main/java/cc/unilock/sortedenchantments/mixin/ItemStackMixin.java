package cc.unilock.sortedenchantments.mixin;

import cc.unilock.sortedenchantments.mixinsupport.ITooltipProvider;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.TooltipProvider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ItemStack.class)
public class ItemStackMixin {
	@WrapOperation(method = "addToTooltip", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/component/TooltipProvider$Getter;get(Ljava/lang/Object;)Lnet/minecraft/world/item/component/TooltipProvider;"))
	private <T> TooltipProvider addToTooltip$get(TooltipProvider.Getter<T> getter, T value, Operation<TooltipProvider> original, @Local(argsOnly = true) DataComponentType<T> component) {
		TooltipProvider provider = original.call(getter, value);
		if (provider instanceof ITooltipProvider i) i.sortedEnchantments$setStoredEnchantments(DataComponents.STORED_ENCHANTMENTS.equals(component));
		return provider;
	}
}
