package justfatlard.poopsmith.integration;

import justfatlard.poopsmith.PoopPlacement;
import justfatlard.village_quests.quest.VillagerQuest;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * "Clean up the town": too many open-air poop and guano piles in the
 * village. World-state completion: at dialogue time the open-air stack count
 * near the player is at or near zero. No material reward: shoveling the
 * streets is civic duty, and the reputation is the point. The llamas will
 * re-foul everything on schedule; that is the loop, not a bug.
 */
public class CleanupTownQuest extends VillagerQuest {
	/** At or below this many remaining open-air stacks counts as clean. */
	private static final int CLEAN_THRESHOLD = 1;

	public CleanupTownQuest(String requesterName, UUID villagerUuid) {
		super(QuestType.VILLAGE_DEVELOPMENT, requesterName, villagerUuid, 10);
	}

	@Override
	public String getDescription() {
		String[] descriptions = {
			requesterName + ": \"The streets are full of poop! Would you clean up all of it, and the bat droppings too? A "
				+ "shovel works best.\"",
			requesterName + ": \"I keep stepping in poop when I walk through the village! Would you take a shovel and clear "
				+ "all of it off the streets?\"",
			requesterName + ": \"The village smells awful. Would you clear all the poop off the streets? If you use a shovel "
				+ "you can keep it, and it helps crops grow.\"",
		};
		return descriptions[ThreadLocalRandom.current().nextInt(descriptions.length)];
	}

	@Override
	public String getObjective() {
		return "Shovel up all the poop and guano lying around the village";
	}

	@Override
	public boolean checkCompletion(ServerPlayer player) {
		if (!(player.level() instanceof ServerLevel world)) return false;
		return PoopPlacement.countOpenAirStacks(world, player.blockPosition()) <= CLEAN_THRESHOLD;
	}

	@Override
	public void onComplete(ServerPlayer player) {
		String[] responses = {
			"It smells so much better! Thank you!",
			"The streets are clean again! Everybody's happy about it. Thank you!",
			"It's all gone! Now I can walk to work without looking at my feet. Thank you!",
		};
		justfatlard.village_quests.util.VillagerVoice.queue(player, this.getVillagerUuid(), requesterName,
			responses[ThreadLocalRandom.current().nextInt(responses.length)]);
		this.completed = true;
	}
}
