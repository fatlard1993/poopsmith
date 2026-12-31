package justfatlard.poopsmith.gametest;

import justfatlard.pandorical.gametest.CreativePlacing;
import justfatlard.pandorical.gametest.Smoke;
import justfatlard.poopsmith.Main;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Items;

/**
 * This mod loads, its mixins bind, and a world comes up with it installed.
 *
 * <p>The showcase used to be the only test here, and so the only thing that ever brought a world up
 * with this mod in it. It builds its scene only for a pictures run now, so this is what an
 * ordinary run reaches a world with. Anything worth watching this mod do with a player in hand
 * belongs in the body of {@link Smoke#run}.
 */
public final class SmokeTest implements FabricClientGameTest {
	private static final String MOD_ID = "poopsmith";

	@Override
	public void runTest(ClientGameTestContext context) {
		Smoke.run(context, "poopsmith", session -> {
			CreativePlacing.check(session, MOD_ID)
				.after(CreativeModeTabs.TOOLS_AND_UTILITIES, Items.BONE_MEAL, Main.POOP_ITEM, Main.GUANO_ITEM)
				.after(CreativeModeTabs.INGREDIENTS, Items.BONE_MEAL, Main.POOP_ITEM, Main.GUANO_ITEM)
				.after(CreativeModeTabs.NATURAL_BLOCKS, Items.SNOW, Main.POOP_BLOCK_ITEM, Main.POOP_LAYER_ITEM, Main.GUANO_BLOCK_ITEM, Main.GUANO_LAYER_ITEM)
				.after(CreativeModeTabs.FUNCTIONAL_BLOCKS, Items.BEEHIVE, Main.BAT_BOX_ITEM)
				.verify();
		});
	}
}
