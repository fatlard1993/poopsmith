package justfatlard.poopsmith.gametest;

import justfatlard.pandorical.api.PandoricalApi;
import justfatlard.pandorical.client.actions.ActionMenus;
import justfatlard.pandorical.gametest.Smoke;
import justfatlard.poopsmith.Main;
import justfatlard.poopsmith.player.PoopLevelData;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;

/**
 * Aiming behind is sneak and the poop key together, which on a pad are both under the left thumb.
 * The server's menu carries a Poop behind button, and pressing it, standing up, puts the pile one
 * block behind rather than at the feet.
 */
public final class AimedFromMenu implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		if (!Smoke.full()) return;
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			TestServerConnection connection = world.getConnection();
			connection.waitForChunksRender();
			server.waitFor(s -> PandoricalApi.isAvailable(connection.getServerPlayer()));
			context.waitTicks(10);

			ActionMenus.Entry button = context.computeOnClient(client -> {
				ActionMenus.Menu menu = ActionMenus.menuById("pandorical:server");
				if (menu == null) throw new AssertionError("the server's menu did not arrive");
				return menu.buttons.stream().filter(entry -> "Poop behind".equals(entry.label)).findFirst()
					.orElseThrow(() -> new AssertionError("the server's menu has no Poop behind button: "
						+ menu.buttons.stream().map(entry -> entry.label).toList()));
			});

			// A floor of stone with room above, the player on it facing north and standing up.
			BlockPos feet = server.computeOnServer(s -> {
				ServerPlayer player = connection.getServerPlayer();
				BlockPos here = player.blockPosition();
				for (BlockPos pos : BlockPos.betweenClosed(here.offset(-3, -1, -3), here.offset(3, 3, 3))) {
					s.overworld().setBlockAndUpdate(pos, pos.getY() == here.getY() - 1
						? net.minecraft.world.level.block.Blocks.STONE.defaultBlockState()
						: net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
				}
				player.teleportTo(s.overworld(), here.getX() + 0.5, here.getY(), here.getZ() + 0.5,
					java.util.Set.of(), 180, 0, true);
				PoopLevelData.get(s).setLevel(player.getUUID(), 50);
				return here;
			});
			context.waitTicks(5);
			check(!server.computeOnServer(s -> connection.getServerPlayer().isShiftKeyDown()),
				"the player is sneaking, which would aim it without the button");

			context.runOnClient(client -> ActionMenus.run(button));
			context.waitTicks(10);

			BlockPos behind = feet.south();
			String outcome = server.computeOnServer(s -> {
				var level = s.overworld();
				return "behind " + level.getBlockState(behind).is(Main.POOP_LAYER_BLOCK)
					+ ", feet " + level.getBlockState(feet).is(Main.POOP_LAYER_BLOCK)
					+ ", bar " + PoopLevelData.get(s).getLevel(connection.getServerPlayer().getUUID());
			});
			check(outcome.startsWith("behind true, feet false"),
				"the Poop behind button did not put it behind the player: " + outcome);
		}
		context.waitTicks(10);
		System.out.println("[poopsmith test] PASSED AimedFromMenu");
	}

	private static void check(boolean holds, String otherwise) {
		if (!holds) throw new AssertionError(otherwise);
	}
}
