package justfatlard.poopsmith.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import justfatlard.pandorical.api.PandoricalApi;
import justfatlard.pandorical.client.keybind.KeybindManager;
import justfatlard.pandorical.gametest.Smoke;
import justfatlard.poopsmith.Main;
import justfatlard.poopsmith.player.PoopLevelData;
import justfatlard.poopsmith.player.PlayerPoopManager;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.KeyMapping;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Crouching and pressing the key goes one block behind, and off a cliff behind it goes all the way
 * down: through a treetop to the ground, and never back onto the ledge, whether what is down there
 * holds a pile or not, or there is nothing down there at all.
 */
public final class CrouchedOffACliff implements FabricClientGameTest {
	private static final int HIGH = 20;

	@Override
	public void runTest(ClientGameTestContext context) {
		if (!Smoke.full()) return;
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			TestServerConnection connection = world.getConnection();
			connection.waitForChunksRender();
			server.waitFor(s -> PandoricalApi.isAvailable(connection.getServerPlayer()));
			context.waitTicks(20);
			KeyMapping key = context.computeOnClient(client -> KeybindManager.claimedSlots().stream().map(KeybindManager::poolMapping)
				.filter(mapping -> "G".equals(mapping.getTranslatedKeyMessage().getString())).findFirst()
				.orElseThrow(() -> new AssertionError("no key of the server's is bound to G")));
			BlockPos home = server.computeOnServer(s -> connection.getServerPlayer().blockPosition());
			List<String> wrong = new ArrayList<>();
			BlockState leaves = Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
			String[] names = {"flat ground", "stone", "a treetop", "slabs", "the void"};
			context.getInput().holdKey(options -> options.keyShift);
			for (int i = 0; i < names.length; i++) {
				String name = names[i];
				BlockPos feet = home.offset(12 * i, HIGH, 0);
				BlockPos ground = feet.below(HIGH);
				boolean flat = i == 0;
				server.runOnServer(s -> {
					ServerLevel level = s.overworld();
					for (int x = -3; x <= 3; x++) for (int z = 0; z <= 6; z++) for (int y = level.getMinY(); y <= feet.getY() + 3; y++) {
						BlockPos at = new BlockPos(feet.getX() + x, y, feet.getZ() + z);
						BlockState state = Blocks.AIR.defaultBlockState();
						if (y == feet.getY() - 1 && (flat || z == 0)) state = Blocks.STONE.defaultBlockState();
						else if (y < ground.getY() && !name.equals("the void")) state = Blocks.STONE.defaultBlockState();
						else if (name.equals("slabs") && y == ground.getY()) state = Blocks.STONE_SLAB.defaultBlockState();
						else if (name.equals("a treetop") && (y == ground.getY() + 5 || y == ground.getY() + 6)) state = leaves;
						level.setBlock(at, state, Block.UPDATE_CLIENTS);
					}
					connection.getServerPlayer().teleportTo(level, feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, Set.of(), 180, 0, true);
					PoopLevelData.get(s).setLevel(connection.getServerPlayer().getUUID(), 95);
				});
				context.waitTicks(10);
				check(server.computeOnServer(s -> connection.getServerPlayer().isShiftKeyDown()), "the crouch did not reach the server");
				context.getInput().pressKey(options -> key);
				context.waitTicks(10);
				server.runOnServer(s -> {
					ServerLevel level = s.overworld();
					// Going costs a hunger point, which starts the next one off.
					check(PoopLevelData.get(s).getLevel(connection.getServerPlayer().getUUID()) < PlayerPoopManager.MANUAL_POOP_THRESHOLD, "the key did nothing over " + name);
					List<BlockPos> piles = new ArrayList<>();
					for (BlockPos at : BlockPos.betweenClosed(feet.offset(-3, -HIGH - 3, -3), feet.offset(3, 3, 6))) {
						if (level.getBlockState(at).is(Main.POOP_LAYER_BLOCK)) piles.add(at.subtract(feet));
					}
					List<BlockPos> should = switch (name) {
						case "flat ground" -> List.of(new BlockPos(0, 0, 1));
						case "stone", "a treetop" -> List.of(new BlockPos(0, -HIGH, 1));
						default -> List.of();
					};
					if (!piles.equals(should)) wrong.add("over " + name + " it lies at " + piles + " from the feet, not " + should);
				});
			}
			context.getInput().releaseKey(options -> options.keyShift);
			check(wrong.isEmpty(), String.join("; ", wrong));
		}
		context.waitTicks(10);
		System.out.println("[poopsmith test] PASSED CrouchedOffACliff");
	}

	private static void check(boolean holds, String otherwise) {
		if (!holds) throw new AssertionError(otherwise);
	}
}
