package justfatlard.poopsmith.integration;

import java.util.List;
import justfatlard.poopsmith.Main;
import justfatlard.village_quests.api.DialogueRegistry;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * A farmer who will sell you a box and tell you where to hang it.
 *
 * <p>The bat box is the least likely thing in this mod to be discovered. It is
 * craftable, it looks like a decoration, and its whole value is a slow supply of
 * bonemeal that only appears if it is sited correctly. A player who has never
 * been told simply never builds one.
 *
 * <p>Which makes the siting rules the actual product. The box is eight emeralds;
 * being told it wants sky above, clearance below and water in range is what
 * stops it being eight emeralds thrown at a wall.
 */
public final class BatBoxDialogue {
	private BatBoxDialogue() {}

	private static final String OPTION_ID = "poopsmith:bat_box";

	private static final int MIN_REPUTATION = 25;
	private static final int PRICE = 8;

	public static void register() {
		DialogueRegistry.registerProfessionDialogue("farmer", (villager, player, reputation) ->
			List.of(new DialogueRegistry.DialogueOption(
				OPTION_ID,
				Component.literal("How do you grow so much without running out of bone meal?"),
				MIN_REPUTATION, Integer.MAX_VALUE)));

		// Asking is asking and paying is paying. The old handler took the
		// emeralds the moment the question was clicked, so a player who only
		// wanted to know found eight emeralds gone and a box in their pack.
		DialogueRegistry.registerRichDialogueHandler(OPTION_ID, (villager, player, optionId) ->
			DialogueRegistry.Reply.of("I use bat droppings! Bats live in a bat box, and what they leave behind makes crops "
				+ "grow. I can sell you a bat box for " + PRICE + " emeralds. Would you like one?")
				.option("Pay " + PRICE + " emeralds", BatBoxDialogue::sell)
				.walkAway("Not today, thank you."));
	}

	private static DialogueRegistry.Reply sell(net.minecraft.world.entity.npc.villager.Villager villager,
			ServerPlayer player, String optionId) {
		if (countEmeralds(player) < PRICE) {
			return DialogueRegistry.Reply.of("You don't have enough. It costs " + PRICE + " emeralds. Come back when you have them.")
				.walkAway("I'll come back.");
		}

		takeEmeralds(player);
		ItemStack box = new ItemStack(Main.BAT_BOX_ITEM);
		if (!player.getInventory().add(box)) {
			player.drop(box, false, net.minecraft.util.Prediction.SERVER_ONLY);
		}

		// The rules are the point. A box in the wrong place is indistinguishable
		// from a box that is simply slow, and that is how people give up on them.
		return DialogueRegistry.Reply.of("Here you are! Hang it up outside, with open sky above it, empty space under it, and "
			+ "water nearby. If it's missing any of those, no bats will come.")
			.walkAway("Sky, space and water. Thank you!");
	}

	private static int countEmeralds(ServerPlayer player) {
		int found = 0;
		for (ItemStack stack : player.getInventory().getNonEquipmentItems()) {
			if (stack.is(Items.EMERALD)) found += stack.getCount();
		}
		return found;
	}

	private static void takeEmeralds(ServerPlayer player) {
		int remaining = PRICE;
		for (ItemStack stack : player.getInventory().getNonEquipmentItems()) {
			if (remaining <= 0) return;
			if (!stack.is(Items.EMERALD)) continue;

			int taken = Math.min(remaining, stack.getCount());
			stack.shrink(taken);
			remaining -= taken;
		}
	}
}
