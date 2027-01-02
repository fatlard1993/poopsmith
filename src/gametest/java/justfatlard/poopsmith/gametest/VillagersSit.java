package justfatlard.poopsmith.gametest;

import java.util.ArrayList;
import java.util.List;
import justfatlard.pandorical.gametest.Smoke;
import justfatlard.poopsmith.LatrineSeat;
import justfatlard.poopsmith.Main;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.decoration.Cushion;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A villager with business to do sits down on the seat over the latrine, a cushion or a miniature
 * toilet, goes into the pit under it and gets up again; two of them take turns; with no seat they go
 * at the edge; and one saved while sitting is got up when it is back.
 */
public final class VillagersSit implements FabricClientGameTest {
	private static final int DEEP = 3;
	/** The walk, the sitting, and a second one's turn after it. */
	private static final int LONG_ENOUGH = 480;

	private ClientGameTestContext context;
	private TestServerContext server;
	private BlockPos seat;

	@Override
	public void runTest(ClientGameTestContext context) {
		if (!Smoke.full()) return;
		this.context = context;
		boolean miniatures = FabricLoader.getInstance().isModLoaded("minicraft-justfatlard");
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			server = world.getServer();
			TestServerConnection connection = world.getConnection();
			connection.waitForChunksRender();
			server.runCommand("gamerule advance_time false");
			server.runCommand("gamerule spawn_mobs false");
			seat = server.computeOnServer(s -> connection.getServerPlayer().blockPosition().above(12));
			server.runCommand("tp @a %d %d %d".formatted(seat.getX(), seat.getY() + 5, seat.getZ()));
			visit("a cushion", 1);
			visit("a cushion", 2);
			if (miniatures) visit("a miniature toilet", 1);
			visit("no seat", 1);

			// Saved while sitting: back, there is no trip left to end it.
			Villager sat = build("a cushion", 1).getFirst();
			context.waitTicks(5);
			server.runOnServer(s -> check(LatrineSeat.over(s.overworld(), seat.below(DEEP)).orElseThrow().sit(s.overworld(), sat) && sat.isPassenger(), "the villager could not sit: the scene is wrong"));
			context.waitTicks(5);
			check(server.computeOnServer(s -> !sat.isPassenger()), "a villager sitting with no trip to end it stays sitting");
		}
		System.out.println("[poopsmith test] PASSED VillagersSit" + (miniatures ? " on miniatures too" : ", NOT TRIED on a miniature"));
	}

	private void visit(String on, int villagers) {
		List<Villager> all = build(on, villagers);
		context.waitTicks(10);
		server.runOnServer(s -> all.forEach(VillagersSit::needsTo));
		boolean[] sat = new boolean[villagers];
		for (int ticks = 0; ticks < LONG_ENOUGH; ticks += 5) {
			server.runOnServer(s -> {
				for (int i = 0; i < villagers; i++) sat[i] |= all.get(i).isPassenger();
				check(all.stream().filter(Villager::isPassenger).count() < 2, "two sit at once on " + on);
			});
			context.waitTicks(5);
		}
		server.runOnServer(s -> {
			String who = villagers + " villagers, " + on + ": ";
			int layers = 0;
			List<String> elsewhere = new ArrayList<>();
			for (BlockPos at : BlockPos.betweenClosed(seat.offset(-4, -DEEP, -4), seat.offset(4, 3, 4))) {
				BlockState state = s.overworld().getBlockState(at);
				if (!state.is(Main.POOP_LAYER_BLOCK)) continue;
				if (at.equals(seat.below(DEEP))) layers = state.getValue(justfatlard.poopsmith.PoopLayerBlock.LAYERS);
				else elsewhere.add(at.subtract(seat).toShortString());
			}
			for (int i = 0; i < villagers; i++) {
				check(sat[i] != on.equals("no seat"), who + (sat[i] ? "one sat on nothing" : "one never sat down"));
				check(!all.get(i).isPassenger(), who + "one never got up");
				check(all.get(i).getY() >= seat.getY() - 0.1, who + "one got up into the pit");
			}
			check(elsewhere.isEmpty(), who + "piles lie outside the pit at " + elsewhere);
			check(layers == villagers, who + layers + " layers lie in the pit");
		});
	}

	/** A walled yard over a pit with a poop block at its bottom, the seat over the pit, the villagers across the yard. */
	private List<Villager> build(String on, int villagers) {
		List<Villager> made = new ArrayList<>();
		server.runOnServer(s -> {
			ServerLevel land = s.overworld();
			AABB yard = new AABB(seat).inflate(8);
			land.getEntitiesOfClass(Villager.class, yard).forEach(Villager::discard);
			land.getEntitiesOfClass(Cushion.class, yard).forEach(Cushion::discard);
			for (int pass = 0; pass < 2; pass++) for (BlockPos at : BlockPos.betweenClosed(seat.offset(-4, -DEEP - 2, -4), seat.offset(4, 3, 4))) {
				boolean pit = at.getX() == seat.getX() && at.getZ() == seat.getZ() && at.getY() < seat.getY() && at.getY() >= seat.getY() - DEEP;
				boolean wall = Math.abs(at.getX() - seat.getX()) == 4 || Math.abs(at.getZ() - seat.getZ()) == 4;
				boolean solid = at.getY() < seat.getY() ? !pit : wall;
				land.setBlock(at, (solid ? Blocks.STONE : Blocks.AIR).defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
			}
			land.setBlock(seat.below(DEEP + 1), Main.POOP_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS);
			if (on.equals("a cushion")) {
				land.setBlock(seat, Blocks.HOPPER.defaultBlockState(), Block.UPDATE_CLIENTS);
				Cushion cushion = EntityTypes.CUSHION.create(land, EntitySpawnReason.COMMAND);
				cushion.setPos(seat.getX() + 0.5, seat.getY() + 1, seat.getZ() + 0.5);
				land.addFreshEntity(cushion);
			}
			for (int i = 0; i < villagers; i++) {
				Villager villager = EntityTypes.VILLAGER.create(land, EntitySpawnReason.COMMAND);
				villager.snapTo(Vec3.atBottomCenterOf(seat.offset(-3 + 2 * i, 0, 3)));
				land.addFreshEntity(villager);
				made.add(villager);
			}
		});
		if (on.equals("a miniature toilet")) server.runCommand("setblock %d %d %d %s".formatted(seat.getX(), seat.getY(), seat.getZ(), GoneSitting.TOILET));
		return made;
	}

	/** Its once-a-day clock, run down. */
	private static void needsTo(Villager villager) {
		try {
			var clock = Villager.class.getDeclaredField("poopsmith$poopTimer");
			clock.setAccessible(true);
			clock.setInt(villager, 1);
		} catch (ReflectiveOperationException e) {
			throw new AssertionError(e);
		}
	}

	private static void check(boolean holds, String otherwise) {
		if (!holds) throw new AssertionError(otherwise);
	}
}
