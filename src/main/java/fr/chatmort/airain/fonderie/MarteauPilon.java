package fr.chatmort.airain.fonderie;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;

import fr.chatmort.airain.AirainMod;
import fr.chatmort.airain.banc.BancEntretienBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * 1.69 : le marteau-pilon d'airain. Creuse en 3 × 3 sur la face visée (accroupi : un seul bloc).
 * Ctrl + clic droit : mode 5 × 5 (tête en airain rouge impérial), au prix de 20 mB d'huile de machine par bloc cassé,
 * prise sur le joueur (réserve du marteau, seaux, réservoirs, sacs à dos, burettes). Sans assez d'huile : 3 × 3.
 */
public final class MarteauPilon {
	private MarteauPilon() {}

	public static final int HUILE_PAR_BLOC = 20, BURETTE = BancEntretienBlockEntity.BURETTE;
	static final String MODE = "airain_marteau_5x5", RESERVE = "airain_marteau_huile";
	/** Ce que le marteau peut casser : ce que minent la pioche et la pelle. */
	public static final TagKey<Block> MINABLE = TagKey.create(net.minecraft.core.registries.Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("airain", "mineable/steam_hammer"));

	// Palier : niveau du diamant, un peu plus lent (le poids), 2 400 coups, réparé à l'airain
	static final Tier PALIER = new Tier() {
		public int getUses() { return 2400; }
		public float getSpeed() { return 6f; }
		public float getAttackDamageBonus() { return 0f; }
		public TagKey<Block> getIncorrectBlocksForDrops() { return BlockTags.INCORRECT_FOR_DIAMOND_TOOL; }
		public int getEnchantmentValue() { return 12; }
		public Ingredient getRepairIngredient() { return Ingredient.of(MetalAirain.LINGOT.get()); }
	};

	public static final DeferredItem<Item> MARTEAU = AirainMod.ITEMS.register("airain_steam_hammer", () -> new Marteau(new Item.Properties()
		.attributes(DiggerItem.createAttributes(PALIER, 6f, -3.3f))));

	public static void charger() {}

	// ------------------------------------------------------------------ l'objet
	public static class Marteau extends DiggerItem {
		Marteau(Properties p) { super(PALIER, MINABLE, p); }

		// Ctrl + clic droit : c'est le jeu du joueur qui voit la touche Ctrl, il demande au serveur de changer de mode
		@Override
		public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand main) {
			ItemStack s = p.getItemInHand(main);
			if (level.isClientSide && FMLEnvironment.dist.isClient() && MarteauClient.ctrl()) {
				MarteauClient.basculer(main);
				return InteractionResultHolder.success(s);
			}
			return InteractionResultHolder.pass(s);
		}
		@Override
		public net.minecraft.world.InteractionResult useOn(net.minecraft.world.item.context.UseOnContext c) {
			if (c.getLevel().isClientSide && FMLEnvironment.dist.isClient() && MarteauClient.ctrl()) {
				MarteauClient.basculer(c.getHand());
				return net.minecraft.world.InteractionResult.SUCCESS;
			}
			return net.minecraft.world.InteractionResult.PASS;
		}

		@Override
		public void appendHoverText(ItemStack s, TooltipContext c, List<Component> l, TooltipFlag f) {
			l.add(Component.translatable(cinq(s) ? "airain.marteau.mode5" : "airain.marteau.mode3").withStyle(cinq(s) ? ChatFormatting.RED : ChatFormatting.GOLD));
			l.add(Component.translatable("airain.marteau.aide").withStyle(ChatFormatting.GRAY));
			l.add(Component.translatable("airain.marteau.aide_huile", HUILE_PAR_BLOC).withStyle(ChatFormatting.GRAY));
			int r = reserve(s);
			if (r > 0) l.add(Component.translatable("airain.marteau.reserve", r).withStyle(ChatFormatting.DARK_GRAY));
		}
	}

	public static boolean cinq(ItemStack s) { CustomData d = s.get(DataComponents.CUSTOM_DATA); return d != null && d.copyTag().getBoolean(MODE); }
	static int reserve(ItemStack s) { CustomData d = s.get(DataComponents.CUSTOM_DATA); return d == null ? 0 : d.copyTag().getInt(RESERVE); }
	private static void ecrire(ItemStack s, String cle, int v, boolean b, boolean estBool) {
		CustomData.update(DataComponents.CUSTOM_DATA, s, t -> { if (estBool) t.putBoolean(cle, b); else if (v <= 0) t.remove(cle); else t.putInt(cle, v); });
	}

	// ------------------------------------------------------------------ le changement de mode (paquet client -> serveur)
	public record Mode(boolean mainPrincipale) implements CustomPacketPayload {
		public static final Type<Mode> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("airain", "marteau_mode"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Mode> CODEC = StreamCodec.composite(ByteBufCodecs.BOOL, Mode::mainPrincipale, Mode::new);
		@Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

		public static void traiter(Mode m, IPayloadContext ctx) {
			ctx.enqueueWork(() -> {
				if (!(ctx.player() instanceof ServerPlayer p)) return;
				ItemStack s = p.getItemInHand(m.mainPrincipale() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND);
				if (!s.is(MARTEAU.get())) return;
				boolean nouveau = !cinq(s);
				ecrire(s, MODE, 0, nouveau, true);
				// 1.69.5 : petit déclic sec, plus aigu en passant au 5 × 5
				p.level().playSound(null, p.blockPosition(), SoundEvents.COMPARATOR_CLICK, SoundSource.PLAYERS, 0.7f, nouveau ? 1.3f : 1.0f);
				p.displayClientMessage(Component.translatable(nouveau ? "airain.marteau.mode5" : "airain.marteau.mode3").withStyle(nouveau ? ChatFormatting.RED : ChatFormatting.GOLD), true);
				effetBascule(p, nouveau);
			});
		}
	}

	// ------------------------------------------------------------------ 2.0 : les effets
	/** Où se trouve la tête du marteau, à peu près : devant le joueur, côté main droite. */
	private static net.minecraft.world.phys.Vec3 tete(ServerPlayer p) {
		var regard = p.getLookAngle();
		var droite = regard.cross(new net.minecraft.world.phys.Vec3(0, 1, 0)).normalize();
		return p.getEyePosition().add(regard.scale(0.7)).add(droite.scale(0.35)).add(0, -0.35, 0);
	}

	/** Changement de mode : la vapeur fuse des deux côtés de la tête ; en passant au 5 × 5, des braises montent. */
	static void effetBascule(ServerPlayer p, boolean cinq) {
		if (!(p.level() instanceof net.minecraft.server.level.ServerLevel sl)) return;
		fr.chatmort.airain.effets.Geste.MARTEAU_BASCULE.envoyer(p);           // 2.0 : on soulève le marteau à deux mains pour régler la tête
		var c = tete(p);
		var droite = p.getLookAngle().cross(new net.minecraft.world.phys.Vec3(0, 1, 0)).normalize();
		for (int s = -1; s <= 1; s += 2)
			for (int i = 0; i < 4; i++)
				sl.sendParticles(fr.chatmort.airain.effets.Effets.VAPEUR.get(), c.x + droite.x * 0.15 * s, c.y, c.z + droite.z * 0.15 * s, 0,
					droite.x * s * 0.12, 0.02 + sl.random.nextDouble() * 0.03, droite.z * s * 0.12, 1);
		if (cinq) sl.sendParticles(fr.chatmort.airain.effets.Effets.ETINCELLE.get(), c.x, c.y, c.z, 8, 0.08, 0.05, 0.08, 0.06);
		sl.playSound(null, p.blockPosition(), (cinq ? fr.chatmort.airain.effets.Sons.MARTEAU_5 : fr.chatmort.airain.effets.Sons.MARTEAU_3).get(), SoundSource.PLAYERS, 1f, 1f);
		sl.playSound(null, p.blockPosition(), fr.chatmort.airain.effets.Sons.VAPEUR.get(), SoundSource.PLAYERS, 1f, cinq ? 1f : 1.6f);
	}

	/** Le coup : 3 × 3, un jet de vapeur ; 5 × 5, coup lourd (étincelles, éclats de pierre, gouttes d'huile, grondement). */
	static void effetCoup(ServerPlayer p, BlockPos centre, Direction face, BlockState s, boolean cinq) {
		if (!(p.level() instanceof net.minecraft.server.level.ServerLevel sl)) return;
		(cinq ? fr.chatmort.airain.effets.Geste.MARTEAU_LOURD : fr.chatmort.airain.effets.Geste.MARTEAU_COUP).envoyer(p);   // 2.0 : recul du coup
		var h = tete(p);
		sl.sendParticles(fr.chatmort.airain.effets.Effets.VAPEUR.get(), h.x, h.y, h.z, cinq ? 10 : 4, 0.12, 0.08, 0.12, 0.03);
		if (!cinq) return;
		double x = centre.getX() + 0.5 + face.getStepX() * 0.55, y = centre.getY() + 0.5 + face.getStepY() * 0.55, z = centre.getZ() + 0.5 + face.getStepZ() * 0.55;
		sl.sendParticles(fr.chatmort.airain.effets.Effets.ETINCELLE.get(), x, y, z, 30, 0.6, 0.6, 0.6, 0.22);
		sl.sendParticles(new net.minecraft.core.particles.BlockParticleOption(net.minecraft.core.particles.ParticleTypes.BLOCK, s), x, y, z, 60, 1.1, 1.1, 1.1, 0.35);
		sl.sendParticles(net.minecraft.core.particles.ParticleTypes.SQUID_INK, x, y, z, 6, 0.4, 0.4, 0.4, 0.05);   // l'huile brûlée
		sl.playSound(null, centre, fr.chatmort.airain.effets.Sons.COUP_LOURD.get(), SoundSource.PLAYERS, 1f, 1f);
		sl.playSound(null, centre, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.3f, 1.4f);
	}

	// ------------------------------------------------------------------ le coup : les blocs autour du bloc cassé
	/** Coups en cours (le marteau casse lui-même les blocs voisins : leurs événements ne doivent pas relancer le coup). */
	private static boolean enCours;

	public static void casse(BlockEvent.BreakEvent e) {
		if (enCours || !(e.getPlayer() instanceof ServerPlayer p) || p.isShiftKeyDown() || e.isCanceled()) return;
		ItemStack outil = p.getMainHandItem();
		if (!outil.is(MARTEAU.get())) return;
		BlockState centre = e.getState();
		if (!outil.isCorrectToolForDrops(centre)) return;
		HitResult h = p.pick(p.blockInteractionRange(), 0f, false);
		if (!(h instanceof BlockHitResult bh) || !bh.getBlockPos().equals(e.getPos())) return;
		Direction face = bh.getDirection();
		Level l = p.level();
		float durete = centre.getDestroySpeed(l, e.getPos());
		// les voisins que le coup cassera vraiment (ni air, ni plus durs, ni à inventaire, ni mauvais outil)
		List<BlockPos> cinq = voisins(l, e.getPos(), face, 2, outil, durete), trois = voisins(l, e.getPos(), face, 1, outil, durete);
		List<BlockPos> cibles = trois;
		if (cinq(outil)) {
			int besoin = (cinq.size() + 1) * HUILE_PAR_BLOC;               // le bloc visé compte aussi
			if (huile(p, outil, besoin, false) >= besoin) { huile(p, outil, besoin, true); cibles = cinq; }
			else p.displayClientMessage(Component.translatable("airain.marteau.sans_huile", besoin).withStyle(ChatFormatting.RED), true);
		}
		enCours = true;
		try {
			for (BlockPos q : cibles) {
				if (outil.isEmpty() || !p.getMainHandItem().is(MARTEAU.get())) break;    // marteau cassé en route
				p.gameMode.destroyBlock(q);                                   // comme si le joueur minait : protections, enchantements, usure
			}
		} finally { enCours = false; }
		effetCoup(p, e.getPos(), face, centre, cibles == cinq && cinq(outil));
	}

	private static List<BlockPos> voisins(Level l, BlockPos c, Direction face, int r, ItemStack outil, float durete) {
		List<BlockPos> v = new ArrayList<>();
		Direction.Axis ax = face.getAxis();
		for (int i = -r; i <= r; i++)
			for (int j = -r; j <= r; j++) {
				if (i == 0 && j == 0) continue;
				BlockPos q = switch (ax) { case X -> c.offset(0, i, j); case Y -> c.offset(i, 0, j); default -> c.offset(i, j, 0); };
				BlockState s = l.getBlockState(q);
				if (s.isAir() || l.getBlockEntity(q) != null || !outil.isCorrectToolForDrops(s) || !s.is(MINABLE)) continue;
				float d = s.getDestroySpeed(l, q);
				if (d < 0 || d > durete + 0.01f) continue;
				v.add(q);
			}
		return v;
	}

	// ------------------------------------------------------------------ l'huile : réserve du marteau, récipients, sacs à dos, burettes
	/** Compte (executer = false) ou prend (executer = true) jusqu'à n mB d'huile ; renvoie ce qui est disponible / pris. */
	static int huile(ServerPlayer p, ItemStack marteau, int n, boolean executer) {
		int pris = Math.min(n, reserve(marteau));
		if (executer && pris > 0) ecrire(marteau, RESERVE, reserve(marteau) - pris, false, false);
		// récipients : tout objet qui contient un liquide (seaux, réservoirs portables, sacs à dos avec réservoir)
		IdentityHashMap<ItemStack, Boolean> vus = new IdentityHashMap<>();
		var inv = p.getInventory();
		for (int i = 0; i < inv.getContainerSize() && pris < n; i++) {
			ItemStack s = inv.getItem(i);
			if (s.isEmpty() || estBurette(s) || s == marteau) continue;
			vus.put(s, true);
			IFluidHandlerItem fh = s.getCapability(Capabilities.FluidHandler.ITEM);
			if (fh == null) {
				// 1.69.8 : seau d'huile sans « réservoir » déclaré : on le vide à la main, le surplus va dans la réserve du marteau
				if (s.getItem() instanceof net.minecraft.world.item.BucketItem b && b.content.defaultFluidState().is(BancEntretienBlockEntity.HUILES)) {
					int k = n - pris;
					pris = n;
					if (executer) {
						ecrire(marteau, RESERVE, reserve(marteau) + 1000 - k, false, false);
						if (s.getCount() == 1) inv.setItem(i, new ItemStack(net.minecraft.world.item.Items.BUCKET));
						else { s.shrink(1); if (!inv.add(new ItemStack(net.minecraft.world.item.Items.BUCKET))) p.drop(new ItemStack(net.minecraft.world.item.Items.BUCKET), false); }
					}
				}
				continue;
			}
			int k = vider(fh, n - pris, executer, marteau);
			pris += k;
			if (executer && k > 0 && fh.getContainer() != s) inv.setItem(i, fh.getContainer());   // seau vidé : il redevient un seau vide
		}
		// sacs à dos portés ailleurs (emplacements d'accessoires) : Sophisticated Backpacks les connaît tous
		for (ItemStack sac : sacs(p)) {
			if (pris >= n) break;
			if (vus.containsKey(sac)) continue;
			IFluidHandlerItem fh = sac.getCapability(Capabilities.FluidHandler.ITEM);
			if (fh != null) pris += vider(fh, n - pris, executer, marteau);
		}
		// burettes : 500 mB chacune ; ce qui n'est pas utilisé reste dans la réserve du marteau
		for (int i = 0; i < inv.getContainerSize() && pris < n; i++) {
			ItemStack s = inv.getItem(i);
			if (!estBurette(s)) continue;
			int dispo = s.getCount() * BURETTE;
			if (!executer) { pris += Math.min(dispo, n - pris); continue; }
			while (pris < n && !s.isEmpty()) {
				s.shrink(1);
				int k = Math.min(BURETTE, n - pris);
				pris += k;
				if (k < BURETTE) ecrire(marteau, RESERVE, reserve(marteau) + BURETTE - k, false, false);
			}
		}
		return pris;
	}

	private static int vider(IFluidHandlerItem fh, int n, boolean executer, ItemStack marteau) {
		int pris = 0;
		for (int t = 0; t < fh.getTanks() && pris < n; t++) {
			FluidStack f = fh.getFluidInTank(t);
			if (f.isEmpty() || !f.is(BancEntretienBlockEntity.HUILES)) continue;
			IFluidHandler.FluidAction a = executer ? IFluidHandler.FluidAction.EXECUTE : IFluidHandler.FluidAction.SIMULATE;
			int besoin = n - pris;
			FluidStack d = fh.drain(f.copyWithAmount(besoin), a);
			// 1.69.8 : un seau ne se vide que d'un coup (1 000 mB) : on le prend en entier et le surplus va dans la réserve du marteau
			if (d.isEmpty() && f.getAmount() > besoin) {
				FluidStack tout = fh.drain(f.copy(), a);
				if (!tout.isEmpty()) {
					if (executer && tout.getAmount() > besoin) ecrire(marteau, RESERVE, reserve(marteau) + tout.getAmount() - besoin, false, false);
					d = tout.copyWithAmount(Math.min(besoin, tout.getAmount()));
				}
			}
			pris += d.getAmount();
		}
		return pris;
	}

	private static boolean estBurette(ItemStack s) { return !s.isEmpty() && BuiltInRegistries.ITEM.getKey(s.getItem()).equals(BancEntretienBlockEntity.BURETTE_ID); }

	/** Les sacs à dos du joueur, où qu'ils soient portés (inventaire, plastron, accessoires), via Sophisticated Backpacks s'il est là. */
	@SuppressWarnings("unchecked")
	private static List<ItemStack> sacs(Player p) {
		List<ItemStack> l = new ArrayList<>();
		try {
			Class<?> prov = Class.forName("net.p3pp3rf1y.sophisticatedbackpacks.util.PlayerInventoryProvider");
			Class<?> conso = Class.forName("net.p3pp3rf1y.sophisticatedbackpacks.util.PlayerInventoryProvider$BackpackInventorySlotConsumer");
			Object instance = prov.getMethod("get").invoke(null);
			Object c = java.lang.reflect.Proxy.newProxyInstance(conso.getClassLoader(), new Class<?>[] {conso}, (o, m, a) -> {
				if (m.getName().equals("accept")) { l.add((ItemStack) a[0]); return false; }   // false : on continue de chercher
				return m.getDeclaringClass() == Object.class ? m.invoke(l, a) : null;
			});
			prov.getMethod("runOnBackpacks", Player.class, conso).invoke(instance, p, c);
		} catch (Throwable t) { /* Sophisticated Backpacks absent ou changé : seuls les sacs de l'inventaire comptent */ }
		return l;
	}
}
