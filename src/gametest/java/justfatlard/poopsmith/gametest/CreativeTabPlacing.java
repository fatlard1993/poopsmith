package justfatlard.poopsmith.gametest;

import justfatlard.pandorical.gametest.CreativePlacing;
import justfatlard.pandorical.gametest.Smoke;
import justfatlard.poopsmith.Main;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Items;

/**
 * Every poopsmith item sits beside its vanilla kin, not in a tab of its own: poop and guano after
 * bone meal in Tools and Utilities and in Ingredients, the blocks and layers after snow in Natural
 * Blocks, and the bat box after the beehive in Functional Blocks.
 */
public final class CreativeTabPlacing implements FabricClientGameTest {
	private static final String MOD_ID = "poopsmith";

	@Override
	public void runTest(ClientGameTestContext context) {
		Smoke.run(context, MOD_ID, session -> CreativePlacing.check(session, MOD_ID)
			.after(CreativeModeTabs.TOOLS_AND_UTILITIES, Items.BONE_MEAL, Main.POOP_ITEM, Main.GUANO_ITEM)
			.after(CreativeModeTabs.INGREDIENTS, Items.BONE_MEAL, Main.POOP_ITEM, Main.GUANO_ITEM)
			.after(CreativeModeTabs.NATURAL_BLOCKS, Items.SNOW, Main.POOP_BLOCK_ITEM, Main.POOP_LAYER_ITEM, Main.GUANO_BLOCK_ITEM, Main.GUANO_LAYER_ITEM)
			.after(CreativeModeTabs.FUNCTIONAL_BLOCKS, Items.BEEHIVE, Main.BAT_BOX_ITEM)
			.verify());
		System.out.println("[poopsmith test] PASSED CreativeTabPlacing");
	}
}
