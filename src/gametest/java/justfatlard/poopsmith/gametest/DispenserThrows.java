package justfatlard.poopsmith.gametest;

import justfatlard.pandorical.gametest.Smoke;
import justfatlard.poopsmith.Main;
import justfatlard.poopsmith.PoopEntity;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.phys.AABB;

/**
 * A dispenser throws poop the way a hand does, as it throws a snowball, rather than dropping it.
 * Since 26.4 a dispenser does only what an item says it should, and one that says nothing is dropped.
 */
public final class DispenserThrows implements FabricClientGameTest {

	@Override
	public void runTest(ClientGameTestContext context) {
		BlockPos[] dispenser = new BlockPos[1];
		Smoke.run(context, "poopsmith", session -> {
			session.onServer(server -> {
				ServerLevel level = (ServerLevel) session.player().level();
				dispenser[0] = session.player().blockPosition().above(30).west(6);
				level.setBlockAndUpdate(dispenser[0], Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, Direction.UP));
				((DispenserBlockEntity) level.getBlockEntity(dispenser[0])).setItem(0, new ItemStack(Main.POOP_ITEM));
				level.setBlockAndUpdate(dispenser[0].east(), Blocks.REDSTONE_BLOCK.defaultBlockState());
			});
			session.waitTicks(6);
			session.onServer(server -> {
				ServerLevel level = (ServerLevel) session.player().level();
				AABB above = new AABB(dispenser[0]).inflate(1, 12, 1);
				if (level.getEntitiesOfClass(PoopEntity.class, above).isEmpty()) {
					throw new AssertionError("a powered dispenser did not throw its poop");
				}
				if (!level.getEntitiesOfClass(ItemEntity.class, above).isEmpty()) {
					throw new AssertionError("a powered dispenser dropped its poop rather than throwing it");
				}
			});
		});
	}
}
