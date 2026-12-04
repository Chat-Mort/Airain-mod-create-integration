package fr.chatmort.airain.plans;

import java.util.EnumMap;
import java.util.Map;

import fr.chatmort.airain.AirainMod;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/** 1.90 : les plans impériaux. Pour chaque machine : un plan (objet), un cœur (bloc) et son entité. */
public final class Plans {
	private Plans() {}

	public static final Map<Machine, DeferredBlock<CoeurBlock>> COEURS = new EnumMap<>(Machine.class);
	public static final Map<Machine, DeferredItem<Item>> PLANS = new EnumMap<>(Machine.class);
	public static final Map<Machine, DeferredHolder<BlockEntityType<?>, BlockEntityType<CoeurBE>>> BE = new EnumMap<>(Machine.class);

	static {
		for (Machine m : Machine.values()) {
			DeferredBlock<CoeurBlock> b = AirainMod.BLOCKS.register(m.coeur(), () -> new CoeurBlock(m, BlockBehaviour.Properties.of()
				.mapColor(MapColor.COLOR_ORANGE).strength(5f, 12f).requiresCorrectToolForDrops().sound(SoundType.COPPER)));
			COEURS.put(m, b);
			AirainMod.ITEMS.register(m.coeur(), () -> new BlockItem(b.get(), new Item.Properties().rarity(Rarity.UNCOMMON)));
			PLANS.put(m, AirainMod.ITEMS.register(m.plan(), () -> (Item) new PlanImperialItem(m, new Item.Properties().stacksTo(1).rarity(Rarity.RARE))));
			BE.put(m, AirainMod.BLOCK_ENTITIES.register(m.coeur(), () -> creerType(m, b)));
		}
	}

	@SuppressWarnings("DataFlowIssue")
	private static BlockEntityType<CoeurBE> creerType(Machine m, DeferredBlock<CoeurBlock> b) {
		return BlockEntityType.Builder.<CoeurBE>of((p, s) -> nouveau(m, p, s), b.get()).build(null);
	}

	public static CoeurBE nouveau(Machine m, BlockPos p, BlockState s) {
		return switch (m) {
			case LAVOIR -> new LavoirBE(p, s);
			case FORGE -> new ForgeBE(p, s);
			case PRESSE -> new PresseBE(p, s);
			case RAFFINERIE -> new RaffinerieBE(p, s);
			case TRIAGE -> new TriageBE(p, s);
		};
	}

	/** Entonnoirs et tuyaux : chaque cœur montre ce qu'il prend et ce qu'il rend. */
	public static void capacites(RegisterCapabilitiesEvent e) {
		e.registerBlockEntity(Capabilities.ItemHandler.BLOCK, BE.get(Machine.LAVOIR).get(), (be, side) -> ((LavoirBE) be).acces);
		e.registerBlockEntity(Capabilities.FluidHandler.BLOCK, BE.get(Machine.FORGE).get(), (be, side) -> ((ForgeBE) be).acces);
		e.registerBlockEntity(Capabilities.ItemHandler.BLOCK, BE.get(Machine.PRESSE).get(), (be, side) -> ((PresseBE) be).acces);
		e.registerBlockEntity(Capabilities.ItemHandler.BLOCK, BE.get(Machine.RAFFINERIE).get(), (be, side) -> ((RaffinerieBE) be).charbon());
		e.registerBlockEntity(Capabilities.FluidHandler.BLOCK, BE.get(Machine.RAFFINERIE).get(), (be, side) -> ((RaffinerieBE) be).acces);
	}

	public static void charger() {}
}
