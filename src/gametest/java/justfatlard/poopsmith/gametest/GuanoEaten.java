package justfatlard.poopsmith.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.renderer.item.ConditionalItemModel;
import net.minecraft.resources.Identifier;

/** The guano goes down a bite at a time: its definition switches while it is eaten, and each picture is there. */
public final class GuanoEaten implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		context.runOnClient(client -> {
			if (!(client.getModelManager().getItemModel(Identifier.parse("poopsmith:guano")) instanceof ConditionalItemModel)) {
				throw new AssertionError("the guano looks the same all the way through being eaten");
			}
			for (int stage = 0; stage < 3; stage++) {
				for (String file : new String[] {"models/item/eating/guano_" + stage + ".json", "textures/item/eating/guano_" + stage + ".png"}) {
					if (client.getResourceManager().getResource(Identifier.parse("poopsmith:" + file)).isEmpty()) throw new AssertionError(file + " is missing");
				}
			}
		});
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamemode survival @a");
			world.getServer().runOnServer(s -> {
				var player = world.getConnection().getServerPlayer();
				player.getInventory().clearContent();
				player.getInventory().setSelectedSlot(0);
				player.getFoodData().setFoodLevel(10);
			});
			world.getServer().runCommand("give @a poopsmith:guano");
			context.waitTicks(5);
			context.getInput().holdKey(options -> options.keyUse);
			int held = 0;
			for (int at : new int[] {4, 14, 23, 29}) {
				context.waitTicks(at - held);
				held = at;
				context.takeScreenshot(TestScreenshotOptions.of("eating_guano_" + at).disableCounterPrefix());
			}
			context.getInput().releaseKey(options -> options.keyUse);
		}
		System.out.println("[poopsmith test] PASSED GuanoEaten");
	}
}
