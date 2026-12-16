package cc.unilock.sortedenchantments;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;

import java.nio.file.Path;
import java.util.List;

public class SortedEnchantmentsClientTest implements FabricClientGameTest {
	private static final List<String> SORTED = List.of("Bane of Arthropods I", "Sharpness I", "Unbreaking I", "Curse of Vanishing");
	private static final List<String> VANILLA = List.of("Curse of Vanishing", "Sharpness I", "Bane of Arthropods I", "Unbreaking I");

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext sp = context.worldBuilder().create()) {
			sp.getConnection().waitForChunksRender();
			context.runOnClient(client -> {
				SortedEnchantments.CONFIG.enable.setValue(true, false);
				SortedEnchantments.CONFIG.enableBooks.setValue(false, false);
				SortedEnchantments.CONFIG.sortCursesBelow.setValue(true, false);
				ItemEnchantments.Mutable enchantments = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
				var registry = client.level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
				// Deliberately neither alphabetic nor vanilla tooltip order.
				enchantments.set(registry.getOrThrow(Enchantments.UNBREAKING), 1);
				enchantments.set(registry.getOrThrow(Enchantments.VANISHING_CURSE), 1);
				enchantments.set(registry.getOrThrow(Enchantments.SHARPNESS), 1);
				enchantments.set(registry.getOrThrow(Enchantments.BANE_OF_ARTHROPODS), 1);
				ItemStack item = new ItemStack(Items.DIAMOND_SWORD);
				item.set(DataComponents.ENCHANTMENTS, enchantments.toImmutable());
				ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
				book.set(DataComponents.STORED_ENCHANTMENTS, enchantments.toImmutable());
				check(client, item, SORTED, "items sorted with curses last");
				check(client, book, VANILLA, "books unchanged by default");
				SortedEnchantments.CONFIG.enableBooks.setValue(true, false);
				check(client, book, SORTED, "book sorting enabled");
				SortedEnchantments.CONFIG.enable.setValue(false, false);
				check(client, item, VANILLA, "item sorting disabled");
				check(client, book, SORTED, "book setting independent of item setting");
				SortedEnchantments.CONFIG.enable.setValue(true, false);
				SortedEnchantments.CONFIG.sortCursesBelow.setValue(false, false);
				SortedEnchantments.reload(client.level.registryAccess());
				check(client, item, List.of("Bane of Arthropods I", "Curse of Vanishing", "Sharpness I", "Unbreaking I"), "curses sort alphabetically when configured");
				SortedEnchantments.CONFIG.sortCursesBelow.setValue(true, false);
				SortedEnchantments.CONFIG.enableBooks.setValue(false, false);
				SortedEnchantments.reload(client.level.registryAccess());
				client.gui.setScreen(new TooltipScreen(item));

			});
			context.waitTicks(5);
			System.out.println("SortedEnchantments screenshot: " + context.takeScreenshot(TestScreenshotOptions.of("sorted-tooltip").disableCounterPrefix().withDestinationDir(Path.of("screenshots"))));
			context.runOnClient(client -> client.gui.setScreen(null));
		} finally {
			context.runOnClient(client -> {
				SortedEnchantments.CONFIG.enable.setValue(true, false);
				SortedEnchantments.CONFIG.enableBooks.setValue(false, false);
				SortedEnchantments.CONFIG.sortCursesBelow.setValue(true, false);
			});
		}
	}

	private static void check(Minecraft client, ItemStack stack, List<String> expected, String name) {
		List<String> actual = stack.getTooltipLines(Item.TooltipContext.of(client.level), client.player, TooltipFlag.NORMAL)
				.stream().map(Component::getString)
				.filter(line -> SORTED.contains(line)).toList();
		if (!actual.equals(expected)) throw new AssertionError(name + ": expected " + expected + ", got " + actual);
		System.out.println("SortedEnchantments PASS: " + name + " " + actual);
	}

	private static final class TooltipScreen extends Screen {
		private final ItemStack stack;
		private TooltipScreen(ItemStack stack) {
			super(Component.literal("Sorted enchantments test"));
			this.stack = stack;
		}
		@Override
		public void extractRenderState(GuiGraphicsExtractor graphics) {
			super.extractRenderState(graphics);
			graphics.setTooltipForNextFrame(this.font, this.stack, this.width / 2, this.height / 2);
		}
	}
}
