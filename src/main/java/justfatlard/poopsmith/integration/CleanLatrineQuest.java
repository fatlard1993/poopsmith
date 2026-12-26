package justfatlard.poopsmith.integration;

import justfatlard.poopsmith.Main;
import justfatlard.village_quests.quest.FetchItemQuest;
import justfatlard.village_quests.util.InventoryHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * "Clean out the latrine": the village privy has accumulated converted poop
 * blocks above its seed and somebody has to deal with it. A fetch-shaped
 * quest (the turn-in proof is N mined poop blocks) so the standard fetch
 * lifecycle, submission item icon, and click-time validation all apply.
 * The requested count is satisfiable without touching the seed block, so a
 * cleaned pit keeps working.
 */
public class CleanLatrineQuest extends FetchItemQuest {
	public CleanLatrineQuest(String requesterName, UUID villagerUuid, int amount) {
		super(requesterName, villagerUuid, Main.POOP_BLOCK_ITEM, amount, 8);
	}

	@Override
	public String getDescription() {
		int amount = getSubmissionAmount();
		String[] descriptions = {
			requesterName + ": \"Our toilet pit is full, and nobody wants to empty it! Would you dig " + amount + " poop blocks out of it and bring them "
				+ "to me?\"",
			requesterName + ": \"You know our toilet? It's full to the top. Would you dig out " + amount + " of the poop blocks and bring them to "
				+ "me?\"",
			requesterName + ": \"Somebody has to clean out the toilet, and everybody else said no. Would you dig " + amount + " poop blocks out of the pit and bring "
				+ "them to me?\"",
		};
		return descriptions[ThreadLocalRandom.current().nextInt(descriptions.length)];
	}

	@Override
	public String getObjective() {
		return "Dig " + getSubmissionAmount() + " poop blocks out of the village toilet pit and bring them back";
	}

	@Override
	public void onComplete(ServerPlayer player) {
		InventoryHelper.removeItem(player.getInventory(), getSubmissionItem(), getSubmissionAmount());
		String[] responses = {
			"Eww! Thank you, though. Now we can use it again.",
			"You did it! It smells terrible, but it's empty. Thank you!",
			"Thank you so much! Nobody else would do it. You should wash your hands now!",
		};
		justfatlard.village_quests.util.VillagerVoice.queue(player, this.getVillagerUuid(), requesterName,
			responses[ThreadLocalRandom.current().nextInt(responses.length)]);
		this.completed = true;
	}
}
