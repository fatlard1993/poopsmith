package justfatlard.poopsmith.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import justfatlard.pandorical.api.PandoricalApi;
import justfatlard.pandorical.gametest.Pictures;
import justfatlard.pandorical.gametest.Smoke;
import justfatlard.poopsmith.Main;
import justfatlard.poopsmith.PoopLayerBlock;
import justfatlard.poopsmith.player.PlayerPoopManager;
import justfatlard.poopsmith.player.PoopLevelData;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Going while sitting goes down through the seat: into the pit or the water under it, or onto the seat
 * where there is a floor under it, and never onto the wall behind. A miniature toilet is the seat it is
 * for, sat on as a player sits on it; tried with Minicraft in the game, and said so without.
 */
public final class GoneSitting implements FabricClientGameTest {
	/** A seat half a block high with a back along its north side, working as a cushion. */
	static final String TOILET = "minicraft-justfatlard:miniature{looks:{miniature:{n:2,palette:[{id:\"minecraft:quartz_block\"}],"
		+ "cells:[B;1b,1b,1b,1b,1b,1b,0b,0b]},function:\"minecraft:white_cushion\"}}";
	private static final int DEEP = 3;

	private final List<String> wrong = new ArrayList<>();
	private ClientGameTestContext context;
	private TestServerContext server;
	private TestServerConnection connection;

	@Override
	public void runTest(ClientGameTestContext context) {
		if (!Smoke.full()) return;
		this.context = context;
		boolean miniatures = FabricLoader.getInstance().isModLoaded("minicraft-justfatlard");
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			server = world.getServer();
			connection = world.getConnection();
			connection.waitForChunksRender();
			server.waitFor(s -> PandoricalApi.isAvailable(connection.getServerPlayer()));
			server.runCommand("gamerule advance_time false");
			BlockPos home = server.computeOnServer(s -> connection.getServerPlayer().blockPosition().above(12));
			for (String under : new String[] {"a pit", "water", "a floor"}) {
				for (int level : new int[] {50, 95}) {
					if (miniatures) gone(home, "a miniature toilet", under, level);
					gone(home, "a hopper", under, level);
				}
			}
			gone(home, "a whole block", "a pit", 50);
			if (!miniatures) System.out.println("[poopsmith test] NOT TRIED on a miniature: Minicraft is not in this game");
		}
		if (!wrong.isEmpty()) throw new AssertionError(String.join("; ", wrong));
		System.out.println("[poopsmith test] PASSED GoneSitting" + (miniatures ? " on miniatures too" : ""));
	}

	/** Sits down on the seat, its back and a wall to the north, and goes; 95 is enough for two. */
	private void gone(BlockPos seat, String on, String under, int level) {
		String name = (level > 80 ? "twice" : "once") + " on " + on + " over " + under;
		boolean miniature = on.equals("a miniature toilet");
		server.runOnServer(s -> {
			ServerLevel land = s.overworld();
			connection.getServerPlayer().stopRiding();
			for (int pass = 0; pass < 2; pass++) for (BlockPos at : BlockPos.betweenClosed(seat.offset(-4, -DEEP - 2, -4), seat.offset(4, 4, 4))) {
				BlockState state = at.getY() < seat.getY() ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState();
				// The wall behind: as high as the seat, which is where it used to end up.
				if (at.getY() == seat.getY() && at.getZ() == seat.getZ() - 1) state = Blocks.STONE.defaultBlockState();
				if (!under.equals("a floor") && at.getX() == seat.getX() && at.getZ() == seat.getZ() && at.getY() < seat.getY() && at.getY() >= seat.getY() - DEEP) {
					state = under.equals("water") ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState();
				}
				land.setBlock(at, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
			}
			if (on.equals("a hopper")) land.setBlock(seat, Blocks.HOPPER.defaultBlockState(), Block.UPDATE_CLIENTS);
			if (on.equals("a whole block")) land.setBlock(seat, Blocks.QUARTZ_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS);
			connection.getServerPlayer().teleportTo(land, seat.getX() + 0.5, seat.getY(), seat.getZ() + 2.5, Set.of(), 180, 20, true);
			PoopLevelData.get(s).setLevel(connection.getServerPlayer().getUUID(), level);
		});
		if (miniature) server.runCommand("setblock %d %d %d %s".formatted(seat.getX(), seat.getY(), seat.getZ(), TOILET));
		context.waitTicks(5);
		server.runOnServer(s -> {
			ServerLevel land = s.overworld();
			ServerPlayer player = connection.getServerPlayer();
			if (miniature) {
				check(land.getBlockState(seat).getCollisionShape(land, seat).max(Direction.Axis.Y, 0.5, 0.5) == 0.5, "the toilet was not built: the scene is wrong");
				player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
				player.gameMode.useItemOn(player, land, ItemStack.EMPTY, InteractionHand.MAIN_HAND,
					new BlockHitResult(Vec3.atCenterOf(seat), Direction.SOUTH, seat, false));
			} else {
				Display.BlockDisplay cushion = new Display.BlockDisplay(EntityTypes.BLOCK_DISPLAY, land);
				cushion.setPos(seat.getX() + 0.5, seat.getY() + 1, seat.getZ() + 0.5);
				land.addFreshEntity(cushion);
				player.startRiding(cushion);
			}
		});
		context.waitTicks(5);
		server.runOnServer(s -> {
			check(connection.getServerPlayer().isPassenger(), "nobody sat down " + name + ": the scene is wrong");
			PlayerPoopManager.tryManualPoop(connection.getServerPlayer(), false);
			check(PoopLevelData.get(s).getLevel(connection.getServerPlayer().getUUID()) < PlayerPoopManager.MANUAL_POOP_THRESHOLD, "nothing was done " + name);
		});
		context.waitTicks(5);
		if (Pictures.wanted() && miniature && under.equals("a floor")) {
			server.runOnServer(s -> connection.getServerPlayer().stopRiding());
			Pictures.look(server, Vec3.atCenterOf(seat).add(1.6, 1.6, 1.9), Vec3.atCenterOf(seat).add(0, 0.1, 0));
			context.waitTicks(10);
			context.takeScreenshot("toilet-used-" + (level > 80 ? "twice" : "once"));
		}
		server.runOnServer(s -> {
			ServerLevel land = s.overworld();
			List<String> piles = new ArrayList<>();
			for (BlockPos at : BlockPos.betweenClosed(seat.offset(-4, -DEEP - 2, -4), seat.offset(4, 4, 4))) {
				BlockState state = land.getBlockState(at);
				if (state.is(Main.POOP_LAYER_BLOCK)) piles.add(at.subtract(seat).toShortString() + " x" + state.getValue(PoopLayerBlock.LAYERS)
					+ (state.getValue(PoopLayerBlock.ON_BED) ? " low" : ""));
			}
			int layers = level > 80 ? 2 : 1;
			String should = on.equals("a whole block") ? "[0, 1, 0 x" + layers + "]" : switch (under) {
				case "a pit" -> "[0, " + -DEEP + ", 0 x" + layers + "]";
				case "water" -> "[]";
				default -> miniature ? "[0, 1, 0 x" + layers + " low]" : null;
			};
			// A hopper holds no pile, so over a floor it still slides off to somewhere beside.
			if (should != null && !piles.toString().equals(should)) wrong.add(name + " it lies at " + piles + " from the seat, not " + should);
			var vehicle = connection.getServerPlayer().getVehicle();
			connection.getServerPlayer().stopRiding();
			if (vehicle != null) vehicle.discard();
		});
		context.waitTicks(5);
	}

	private static void check(boolean holds, String otherwise) {
		if (!holds) throw new AssertionError(otherwise);
	}
}
