package justfatlard.poopsmith;

import justfatlard.pandorical.api.BlockRegistration;
import justfatlard.pandorical.api.ItemRegistration;
import justfatlard.pandorical.api.PandoricalApi;
import justfatlard.poopsmith.integration.VillageBuilderIntegration;
import justfatlard.poopsmith.player.BedAccident;
import justfatlard.poopsmith.player.PlayerPoopManager;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.dispenser.DispenseBehaviorIds;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.Compostable;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProvider;
import net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt;
import net.minecraft.core.component.DataComponents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Set;

import net.minecraft.world.level.block.sounds.BlockSoundSets;
public class Main implements ModInitializer {
	public static final String MOD_ID = "poopsmith";
	private static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static final Identifier POOP_ID = Identifier.fromNamespaceAndPath(MOD_ID, "poop");
	public static final Identifier POOP_LAYER_ID = Identifier.fromNamespaceAndPath(MOD_ID, "poop_layer");
	public static final Identifier POOP_BLOCK_ID = Identifier.fromNamespaceAndPath(MOD_ID, "poop_block");
	public static final Identifier GUANO_ID = Identifier.fromNamespaceAndPath(MOD_ID, "guano");
	public static final Identifier GUANO_LAYER_ID = Identifier.fromNamespaceAndPath(MOD_ID, "guano_layer");
	public static final Identifier GUANO_BLOCK_ID = Identifier.fromNamespaceAndPath(MOD_ID, "guano_block");
	public static final Identifier BAT_BOX_ID = Identifier.fromNamespaceAndPath(MOD_ID, "bat_box");

	public static final ResourceKey<Block> POOP_LAYER_BLOCK_KEY = ResourceKey.create(Registries.BLOCK, POOP_LAYER_ID);
	public static final ResourceKey<Block> POOP_BLOCK_BLOCK_KEY = ResourceKey.create(Registries.BLOCK, POOP_BLOCK_ID);
	public static final ResourceKey<Block> GUANO_LAYER_BLOCK_KEY = ResourceKey.create(Registries.BLOCK, GUANO_LAYER_ID);
	public static final ResourceKey<Block> GUANO_BLOCK_BLOCK_KEY = ResourceKey.create(Registries.BLOCK, GUANO_BLOCK_ID);
	public static final ResourceKey<Block> BAT_BOX_BLOCK_KEY = ResourceKey.create(Registries.BLOCK, BAT_BOX_ID);
	public static final ResourceKey<Item> POOP_ITEM_KEY = ResourceKey.create(Registries.ITEM, POOP_ID);
	public static final ResourceKey<Item> POOP_LAYER_ITEM_KEY = ResourceKey.create(Registries.ITEM, POOP_LAYER_ID);
	public static final ResourceKey<Item> POOP_BLOCK_ITEM_KEY = ResourceKey.create(Registries.ITEM, POOP_BLOCK_ID);
	public static final ResourceKey<Item> GUANO_ITEM_KEY = ResourceKey.create(Registries.ITEM, GUANO_ID);
	public static final ResourceKey<Item> GUANO_LAYER_ITEM_KEY = ResourceKey.create(Registries.ITEM, GUANO_LAYER_ID);
	public static final ResourceKey<Item> GUANO_BLOCK_ITEM_KEY = ResourceKey.create(Registries.ITEM, GUANO_BLOCK_ID);
	public static final ResourceKey<Item> BAT_BOX_ITEM_KEY = ResourceKey.create(Registries.ITEM, BAT_BOX_ID);
	public static final ResourceKey<EntityType<?>> POOP_ENTITY_KEY = ResourceKey.create(Registries.ENTITY_TYPE, POOP_ID);

	/** Fires at the splat of any poop that fell, with how far; "Off a Cliff" listens for 100. */
	public static final justfatlard.poopsmith.advancement.PoopDropCriterion POOP_DROPPED =
		net.minecraft.core.Registry.register(
			net.minecraft.core.registries.BuiltInRegistries.TRIGGER_TYPES,
			Identifier.fromNamespaceAndPath(MOD_ID, "poop_dropped"),
			new justfatlard.poopsmith.advancement.PoopDropCriterion());

	// Vanilla data-driven composting providers: medium ≈ moderate, medium_high ≈ high
	private static final Compostable COMPOSTABLE_MEDIUM = new Compostable(ResolvableInt.fromKey(
		ResourceKey.create(Registries.CONTEXT_INT_PROVIDER, Identifier.parse("minecraft:compostable/medium"))));
	private static final Compostable COMPOSTABLE_HIGH = new Compostable(ResolvableInt.fromKey(
		ResourceKey.create(Registries.CONTEXT_INT_PROVIDER, Identifier.parse("minecraft:compostable/medium_high"))));
	// always_add_one is the top of the vanilla compostable ladder (a flat 1.0);
	// no "high" provider exists in this snapshot
	private static final ResourceKey<ContextIntProvider> COMPOSTABLE_ALWAYS_KEY =
		ResourceKey.create(Registries.CONTEXT_INT_PROVIDER, Identifier.parse("minecraft:compostable/always_add_one"));

	// Furnace fuel is data-driven in this snapshot: cooking-time number providers,
	// halved in fast-cooking blocks. Ours live in data/poopsmith/context_int_provider/cooking/.
	private static final ResourceKey<ContextIntProvider> FUEL_POOP_KEY =
		ResourceKey.create(Registries.CONTEXT_INT_PROVIDER, Identifier.fromNamespaceAndPath(MOD_ID, "cooking/time_poop"));
	private static final ResourceKey<ContextIntProvider> FUEL_POOP_BLOCK_KEY =
		ResourceKey.create(Registries.CONTEXT_INT_PROVIDER, Identifier.fromNamespaceAndPath(MOD_ID, "cooking/time_poop_block"));
	private static final ResourceKey<ContextIntProvider> FUEL_GUANO_KEY =
		ResourceKey.create(Registries.CONTEXT_INT_PROVIDER, Identifier.fromNamespaceAndPath(MOD_ID, "cooking/time_guano"));
	private static final ResourceKey<ContextIntProvider> FUEL_GUANO_BLOCK_KEY =
		ResourceKey.create(Registries.CONTEXT_INT_PROVIDER, Identifier.fromNamespaceAndPath(MOD_ID, "cooking/time_guano_block"));
	private static final ResourceKey<ContextIntProvider> FUEL_WOOD_BLOCKS_KEY =
		ResourceKey.create(Registries.CONTEXT_INT_PROVIDER, Identifier.parse("minecraft:cooking/time_wood_blocks"));

	public static final PoopLayerBlock POOP_LAYER_BLOCK = new PoopLayerBlock(
		BlockBehaviour.Properties.ofFullCopy(Blocks.SNOW)
			.mapColor(MapColor.COLOR_BROWN)
			// Snow's own 0.1, not a number of our own. The client's stand-in for a synced block is
			// built from the base block named at registration - Blocks.SNOW for both layers - so a
			// strength that disagrees with it means the client finishes the break at half the
			// server's progress, the server puts the block back, and the dig restarts: the pile
			// animates, breaks, drops nothing and comes straight back. The full blocks were fine
			// because 0.5 is exactly what mud and sand already weigh.
			.strength(0.1F)
			.sound(BlockSoundSets.MUD)
			.randomTicks()
			.setId(POOP_LAYER_BLOCK_KEY),
		PoopLayerBlock.PILE_HEIGHTS
	);

	public static final Block POOP_BLOCK = new Block(
		BlockBehaviour.Properties.of()
			.mapColor(MapColor.COLOR_BROWN)
			.strength(0.5F)
			.sound(BlockSoundSets.MUD)
			// Snow parity with the layers: drops need a shovel; a shovel-less
			// break force-decays instead (see the AFTER handler below)
			.requiresCorrectToolForDrops()
			.setId(POOP_BLOCK_BLOCK_KEY)
	);

	public static final EntityType<PoopEntity> POOP_ENTITY_TYPE = EntityType.Builder
		.<PoopEntity>of(PoopEntity::new, MobCategory.MISC)
		.sized(0.25F, 0.25F)
		.clientTrackingRange(4)
		.updateInterval(10)
		.build(POOP_ENTITY_KEY);

	public static final PoopItem POOP_ITEM = new PoopItem(
		new Item.Properties()
			.setId(POOP_ITEM_KEY)
			.stacksTo(16)
			// Thrown from a dispenser as from a hand: since 26.4 a dispenser does only what an item says
			.dispensed(DispenseBehaviorIds.DEFAULT_PROJECTILE)
			.component(DataComponents.COMPOSTABLE, COMPOSTABLE_MEDIUM)
			.cookingFuel(FUEL_POOP_KEY)
	);

	public static final PoopLayerItem POOP_LAYER_ITEM = new PoopLayerItem(
		POOP_LAYER_BLOCK,
		new Item.Properties()
			.setId(POOP_LAYER_ITEM_KEY)
			.useBlockDescriptionPrefix()
			.cookingFuel(FUEL_POOP_KEY)
	);

	public static final BlockItem POOP_BLOCK_ITEM = new BlockItem(
		POOP_BLOCK,
		new Item.Properties()
			.setId(POOP_BLOCK_ITEM_KEY)
			.useBlockDescriptionPrefix()
			.component(DataComponents.COMPOSTABLE, COMPOSTABLE_HIGH)
			.cookingFuel(FUEL_POOP_BLOCK_KEY)
	);

	public static final PoopLayerBlock GUANO_LAYER_BLOCK = new PoopLayerBlock(
		BlockBehaviour.Properties.ofFullCopy(Blocks.SNOW)
			.mapColor(MapColor.COLOR_LIGHT_GRAY)
			// Snow's own 0.1, not a number of our own. The client's stand-in for a synced block is
			// built from the base block named at registration - Blocks.SNOW for both layers - so a
			// strength that disagrees with it means the client finishes the break at half the
			// server's progress, the server puts the block back, and the dig restarts: the pile
			// animates, breaks, drops nothing and comes straight back. The full blocks were fine
			// because 0.5 is exactly what mud and sand already weigh.
			.strength(0.1F)
			.sound(BlockSoundSets.SNOW)
			.setId(GUANO_LAYER_BLOCK_KEY),
		PoopLayerBlock.SHEET_HEIGHTS,
		false
	);

	public static final Block GUANO_BLOCK = new Block(
		BlockBehaviour.Properties.of()
			.mapColor(MapColor.TERRACOTTA_WHITE)
			.strength(0.5F)
			.sound(BlockSoundSets.SAND)
			.requiresCorrectToolForDrops()
			.setId(GUANO_BLOCK_BLOCK_KEY)
	);

	public static final BatBoxBlock BAT_BOX_BLOCK = new BatBoxBlock(
		BlockBehaviour.Properties.of()
			.mapColor(MapColor.WOOD)
			.strength(1.5F)
			.sound(BlockSoundSets.WOOD)
			.setId(BAT_BOX_BLOCK_KEY)
	);

	public static final BlockEntityType<BatBoxBlockEntity> BAT_BOX_BLOCK_ENTITY =
		new BlockEntityType<>(BatBoxBlockEntity::new, Set.of(BAT_BOX_BLOCK));

	// Eaten (not thrown): a plain low-value food, always edible because its
	// real job is curing diarrhea (see PlayerPoopManager.onAte)
	public static final Item GUANO_ITEM = new Item(
		new Item.Properties()
			.setId(GUANO_ITEM_KEY)
			.food(new FoodProperties.Builder().nutrition(1).saturationModifier(0.2F).alwaysEdible().build())
			.compostable(COMPOSTABLE_ALWAYS_KEY)
			.cookingFuel(FUEL_GUANO_KEY)
	);

	public static final PoopLayerItem GUANO_LAYER_ITEM = new PoopLayerItem(
		GUANO_LAYER_BLOCK,
		new Item.Properties()
			.setId(GUANO_LAYER_ITEM_KEY)
			.useBlockDescriptionPrefix()
			.cookingFuel(FUEL_GUANO_KEY)
	);

	public static final BlockItem GUANO_BLOCK_ITEM = new BlockItem(
		GUANO_BLOCK,
		new Item.Properties()
			.setId(GUANO_BLOCK_ITEM_KEY)
			.useBlockDescriptionPrefix()
			.compostable(COMPOSTABLE_ALWAYS_KEY)
			.cookingFuel(FUEL_GUANO_BLOCK_KEY)
	);

	public static final BlockItem BAT_BOX_ITEM = new BlockItem(
		BAT_BOX_BLOCK,
		new Item.Properties()
			.setId(BAT_BOX_ITEM_KEY)
			.useBlockDescriptionPrefix()
			// Planks parity, matching vanilla's wooden shelves
			.cookingFuel(FUEL_WOOD_BLOCKS_KEY)
	);

	@Override
	public void onInitialize() {
      // Guarded class load: the tip registration names block-tip types.
      if (net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("block-tip")) {
         justfatlard.poopsmith.integration.BatBoxTipRegistration.register();
         justfatlard.poopsmith.integration.PoopTipRegistration.register();
      }

		PandoricalApi.content().registerBlock(MOD_ID + ":poop_layer", new BlockRegistration()
			.baseBlock("minecraft:snow")
			.model(MOD_ID + ":block/poop_pile1"));
		PandoricalApi.content().registerBlock(MOD_ID + ":poop_block", new BlockRegistration()
			.baseBlock("minecraft:mud")
			.model(MOD_ID + ":block/poop_block"));
		PandoricalApi.content().registerItem(MOD_ID + ":poop", new ItemRegistration()
			.model(MOD_ID + ":item/poop"));
		PandoricalApi.content().registerItem(MOD_ID + ":poop_layer", new ItemRegistration()
			.model(MOD_ID + ":item/poop_layer"));
		PandoricalApi.content().registerItem(MOD_ID + ":poop_block", new ItemRegistration()
			.model(MOD_ID + ":item/poop_block"));
		PandoricalApi.content().registerBlock(MOD_ID + ":guano_layer", new BlockRegistration()
			.baseBlock("minecraft:snow")
			.model(MOD_ID + ":block/guano_height2"));
		PandoricalApi.content().registerBlock(MOD_ID + ":guano_block", new BlockRegistration()
			.baseBlock("minecraft:sand")
			.model(MOD_ID + ":block/guano_block"));
		PandoricalApi.content().registerBlock(MOD_ID + ":bat_box", new BlockRegistration()
			.baseBlock("minecraft:oak_planks")
			.interactive()
			.model(MOD_ID + ":block/bat_box"));
		PandoricalApi.content().registerItem(MOD_ID + ":guano", new ItemRegistration()
			.model(MOD_ID + ":item/guano"));
		PandoricalApi.content().registerItem(MOD_ID + ":guano_layer", new ItemRegistration()
			.model(MOD_ID + ":item/guano_layer"));
		PandoricalApi.content().registerItem(MOD_ID + ":guano_block", new ItemRegistration()
			.model(MOD_ID + ":item/guano_block"));
		PandoricalApi.content().registerItem(MOD_ID + ":bat_box", new ItemRegistration()
			.model(MOD_ID + ":item/bat_box"));
		PandoricalApi.content().registerModAssets(MOD_ID);

		Registry.register(BuiltInRegistries.BLOCK, POOP_LAYER_ID, POOP_LAYER_BLOCK);
		Registry.register(BuiltInRegistries.BLOCK, POOP_BLOCK_ID, POOP_BLOCK);
		Registry.register(BuiltInRegistries.BLOCK, GUANO_LAYER_ID, GUANO_LAYER_BLOCK);
		Registry.register(BuiltInRegistries.BLOCK, GUANO_BLOCK_ID, GUANO_BLOCK);
		Registry.register(BuiltInRegistries.BLOCK, BAT_BOX_ID, BAT_BOX_BLOCK);
		Registry.register(BuiltInRegistries.ITEM, POOP_ID, POOP_ITEM);
		Registry.register(BuiltInRegistries.ITEM, POOP_LAYER_ID, POOP_LAYER_ITEM);
		Registry.register(BuiltInRegistries.ITEM, POOP_BLOCK_ID, POOP_BLOCK_ITEM);
		Registry.register(BuiltInRegistries.ITEM, GUANO_ID, GUANO_ITEM);
		Registry.register(BuiltInRegistries.ITEM, GUANO_LAYER_ID, GUANO_LAYER_ITEM);
		Registry.register(BuiltInRegistries.ITEM, GUANO_BLOCK_ID, GUANO_BLOCK_ITEM);
		Registry.register(BuiltInRegistries.ITEM, BAT_BOX_ID, BAT_BOX_ITEM);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, BAT_BOX_ID, BAT_BOX_BLOCK_ENTITY);
		Registry.register(BuiltInRegistries.ENTITY_TYPE, POOP_ID, POOP_ENTITY_TYPE);
		PandoricalApi.registerEntityRenderer(POOP_ENTITY_TYPE, "thrown_item");

		// Beside vanilla's kin: the droppings after bone meal, the fertiliser they are, in both tabs
		// that list it; the blocks and layers after snow's, the layer they are modelled on; the bat
		// box after the beehive
		for (ResourceKey<CreativeModeTab> tab : List.of(CreativeModeTabs.TOOLS_AND_UTILITIES, CreativeModeTabs.INGREDIENTS)) {
			CreativeModeTabEvents.modifyOutputEvent(tab)
				.register(output -> output.insertAfter(Items.BONE_MEAL, POOP_ITEM, GUANO_ITEM));
		}
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.NATURAL_BLOCKS)
			.register(output -> output.insertAfter(Items.SNOW, POOP_BLOCK_ITEM, POOP_LAYER_ITEM, GUANO_BLOCK_ITEM, GUANO_LAYER_ITEM));
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS)
			.register(output -> output.insertAfter(Items.BEEHIVE, BAT_BOX_ITEM));

		// The poop keybind is a Pandorical pooled keybind: no poopsmith client
		// code exists at all. 10 is InputConstants.KEY_G in this snapshot's
		// own key table (NOT GLFW's 71, which is scroll lock here); a literal
		// because InputConstants is client-only, absent on a dedicated server
		PandoricalApi.keybinds().register(MOD_ID + ":poop", 10, "Poop",
			PlayerPoopManager::tryManualPoop);

		// The same thing the key does, for a client that has no keys of ours.
		//
		// Going voluntarily is a Pandorical keybind and the gauge is a Pandorical HUD, so a player
		// on a plain client had no way to do either and met this mod only as accidents. The command
		// is the way in that needs nothing installed.
		CommandRegistrationCallback.EVENT.register((dispatcher, registry, environment) ->
			dispatcher.register(Commands.literal("poop")
				.executes(context -> {
					PlayerPoopManager.tryManualPoop(context.getSource().getPlayerOrException());
					return 1;
				})
				// Aiming is sneak and the key together, and on a pad both sit under the left thumb.
				// A word on the command is the aim without the chord, and the button below presses it.
				.then(Commands.literal("behind").executes(context -> {
					PlayerPoopManager.tryManualPoop(context.getSource().getPlayerOrException(), true);
					return 1;
				}))));
		PandoricalApi.commandHelp().describe("/poop",
			"Go, if you need to. Says how you are getting on if you do not.");
		PandoricalApi.commandHelp().describe("/poop behind",
			"Go one block behind you, as sneaking aims it: into a pit at your back, or onto a crop.");
		PandoricalApi.actionMenus().suggestButton(justfatlard.pandorical.api.ActionMenuApi.Button
			.runs(MOD_ID + ":poop", "Poop", "poop"));
		// Its own picture, a layer rather than the item, so the two read as two buttons.
		PandoricalApi.actionMenus().suggestButton(justfatlard.pandorical.api.ActionMenuApi.Button
			.runs(MOD_ID + ":poop_layer", "Poop behind", "poop behind"));

		ServerTickEvents.END_SERVER_TICK.register(PlayerPoopManager::onServerTick);
		ServerTickEvents.END_SERVER_TICK.register(PoopFlies::onServerTick);
		ServerTickEvents.END_SERVER_TICK.register(DropTheater::tick);
		BedAccident.register();
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
			PlayerPoopManager.onPlayerJoin(handler.getPlayer()));
		// Dying empties the bar, and the respawned player is told so once their client is
		// listening again. Two events because the death and the new body are two moments.
		net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AFTER_DEATH.register(
			(entity, source) -> {
				if (entity instanceof net.minecraft.server.level.ServerPlayer dead) {
					PlayerPoopManager.onPlayerDeath(dead);
				}
			});
		net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents.AFTER_RESPAWN.register(
			(oldPlayer, newPlayer, alive) -> {
				if (!alive) PlayerPoopManager.onPlayerRespawn(newPlayer);
			});

		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
			PlayerPoopManager.onPlayerDisconnect(handler.getPlayer().getUUID());
			PoopFlies.forget(handler.getPlayer().getUUID());
		});
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> PlayerPoopManager.onServerStopping());
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			DropTheater.clear();
			PoopOwners.clear();
		});
		// The first-ever-Nether-entry scare is detected in PlayerPoopManager's
		// per-tick loop (see checkFirstNetherEntry for why not an event)

		// Forced decay: breaking any poop-family block without a shovel
		// applies the decay's bonemeal action instead of drops (drops are
		// tool-gated via requiresCorrectToolForDrops + the mineable/shovel
		// tag, snow-style). One fertilize charge per layer; a full block is
		// nine, the same nine poop it crafts from. Creative breaking stays clean.
		net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.AFTER.register(
			(world, player, pos, state, blockEntity) -> {
				if (!(world instanceof net.minecraft.server.level.ServerLevel serverWorld)) return;
				if (player.isCreative()) return;
				boolean isLayer = state.is(POOP_LAYER_BLOCK) || state.is(GUANO_LAYER_BLOCK);
				boolean isBlock = state.is(POOP_BLOCK) || state.is(GUANO_BLOCK);
				if (!isLayer && !isBlock) return;
				if (player.getMainHandItem().is(net.minecraft.tags.ItemTags.SHOVELS)) return;
				// A full block is nine: the eight layers a heap stacks to, and the block that caps it.
				int charges = isLayer ? state.getValue(PoopLayerBlock.LAYERS) : PoopLayerBlock.MAX_LAYERS + 1;
				for (int i = 0; i < charges; i++) {
					PoopPlacement.fertilizeAround(serverWorld, pos);
				}
			});

		LatrineStructureInjector.register();
		VillageBuilderIntegration.registerStructures();

		// Latrine quests: guarded class load, LatrineQuestRegistration
		// references village-quests types directly (compileOnly)
		if (net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("village-quests-justfatlard")) {
			justfatlard.poopsmith.integration.LatrineQuestRegistration.register();
			justfatlard.poopsmith.integration.BatBoxDialogue.register();
			justfatlard.poopsmith.integration.StreetSweeping.register();
		}

		LOGGER.info("Loaded poopsmith (server-side with Pandorical)");
	}
}
