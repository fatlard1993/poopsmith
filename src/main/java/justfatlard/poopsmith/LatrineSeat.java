package justfatlard.poopsmith;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.Optional;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.Cushion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/**
 * A seat somebody has put over a latrine pit: a cushion on whatever bridges it, or a Minicraft
 * miniature built as a seat.
 *
 * @param on the block over the pit that is sat on, or that the cushion lies on
 * @param cushion null for a miniature
 */
public record LatrineSeat(BlockPos on, @Nullable Cushion cushion) {
	/** How far over where a pit is filled to somebody would still build its seat. */
	private static final int HIGHEST = 8;
	/** Saved with whoever sits: loaded again they have no trip left to get them up. */
	private static final String SITTING = "poopsmith_sitting";

	/** The seat over this spot in a pit, nothing but room between them. */
	public static Optional<LatrineSeat> over(ServerLevel world, BlockPos pit) {
		BlockPos on = pit;
		for (int up = 0; PoopPlacement.isRoom(world.getBlockState(on)); up++) {
			if (up == HIGHEST) return Optional.empty();
			on = on.above();
		}
		BlockState over = world.getBlockState(on);
		if (on.equals(pit) || Block.isFaceFull(over.getBlockSupportShape(world, on), Direction.UP)) return Optional.empty();
		if (Miniatures.isSeat(world, on)) return Optional.of(new LatrineSeat(on, null));
		for (Cushion cushion : world.getEntitiesOfClass(Cushion.class, new AABB(on).expandTowards(0, 0.5, 0))) {
			if (BlockPos.containing(cushion.getX(), cushion.getY() - 0.01, cushion.getZ()).equals(on)) return Optional.of(new LatrineSeat(on, cushion));
		}
		return Optional.empty();
	}

	/** False when somebody else is sitting there. */
	public boolean sit(ServerLevel world, LivingEntity who) {
		if (cushion == null) {
			if (!Miniatures.sit(world, on, who)) return false;
		} else {
			if (cushion.isRemoved() || cushion.isVehicle() || !who.startRiding(cushion)) return false;
			world.playSound(null, on, SoundEvents.CUSHION_SIT, SoundSource.NEUTRAL, 1.0F, 1.0F);
		}
		who.addTag(SITTING);
		return true;
	}

	/** Gets up whoever sat down here; nobody else, whatever they ride. */
	public static void standUp(LivingEntity who) {
		if (who.removeTag(SITTING)) who.stopRiding();
	}

	/** Minicraft's seats, by the calls its api gives for them; none without it, or with one too old to have them. */
	private static final class Miniatures {
		private static final MethodHandle IS_SEAT = find("isSeat", Level.class, BlockPos.class);
		private static final MethodHandle SIT = find("sit", ServerLevel.class, BlockPos.class, LivingEntity.class);

		private static MethodHandle find(String name, Class<?>... takes) {
			if (!FabricLoader.getInstance().isModLoaded("minicraft-justfatlard")) return null;
			try {
				return MethodHandles.publicLookup().findStatic(Class.forName("justfatlard.minicraft.api.MinicraftApi"), name,
					MethodType.methodType(boolean.class, takes));
			} catch (ReflectiveOperationException e) {
				org.slf4j.LoggerFactory.getLogger(Main.MOD_ID).warn("This Minicraft is too old to say which of its miniatures are seats; villagers stand at a latrine with one", e);
				return null;
			}
		}

		static boolean isSeat(ServerLevel world, BlockPos pos) {
			return IS_SEAT != null && asked(() -> (boolean) IS_SEAT.invokeExact((Level) world, pos));
		}

		static boolean sit(ServerLevel world, BlockPos pos, LivingEntity who) {
			return SIT != null && asked(() -> (boolean) SIT.invokeExact(world, pos, who));
		}

		private interface Call { boolean ask() throws Throwable; }

		private static boolean asked(Call call) {
			try {
				return call.ask();
			} catch (RuntimeException | Error e) {
				throw e;
			} catch (Throwable e) {
				throw new IllegalStateException(e);
			}
		}
	}
}
