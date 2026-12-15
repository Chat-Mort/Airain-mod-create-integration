package fr.chatmort.airain.plans;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/**
 * Le cœur d'une machine des plans impériaux. Toutes les 2 secondes, il compare la construction à son schéma :
 * 90 % des blocs au moins, et toutes les pièces actives (ventilateurs, presses, brûleur, vannes, tonneaux…).
 * La première fois que la machine est complète, elle est homologuée : son nom et ceux de l'équipe sont annoncés.
 */
public abstract class CoeurBE extends BlockEntity {
	public static final double SEUIL = 0.9;

	public final Machine machine;
	protected boolean complet;
	protected int presents, total;
	protected boolean cles = true;
	protected String manque = "";
	protected BlockPos manqueOu = null;
	protected boolean homologue;
	protected String equipe = "";
	private int attente;
	/** 2.0 : dernier tick où la machine a vraiment travaillé (pour la montrer en marche). */
	private long dernierTravail = -1000;

	protected CoeurBE(BlockEntityType<?> type, Machine m, BlockPos pos, BlockState st) {
		super(type, pos, st);
		this.machine = m;
	}

	/** Les pièces actives de la machine : elles doivent toutes être là. */
	protected abstract boolean cle(Gabarit.Case c);
	/** Le travail de la machine complète, à chaque tick. */
	protected abstract void travailler(ServerLevel l, Gabarit g);
	/** Les lignes d'état propres à la machine (clic droit). */
	protected abstract void etat(List<Component> lignes);
	/** Les objets à rendre quand le cœur est cassé. */
	public abstract List<ItemStack> contenu();

	public Gabarit gabarit() { return level instanceof ServerLevel s ? Gabarit.de(s, machine) : null; }

	public void tickServeur() {
		if (!(level instanceof ServerLevel s)) return;
		Gabarit g = Gabarit.de(s, machine);
		if (g == null) return;
		if (--attente <= 0) { attente = 40; verifier(s, g); }
		if (complet) travailler(s, g);
		if (s.getGameTime() % 10 == 0) montrerMarche(s);
	}

	/** À appeler quand la machine produit ou avance : elle reste montrée en marche 10 secondes. */
	protected void travail() { if (level != null) dernierTravail = level.getGameTime(); }

	private void montrerMarche(ServerLevel s) {
		boolean marche = complet && s.getGameTime() - dernierTravail < 200;
		BlockState st = getBlockState();
		if (!st.hasProperty(CoeurBlock.CHAUFFE)) return;
		// 2.0 : la machine monte en régime puis refroidit par paliers (une demi-seconde chacun), au lieu de s'allumer d'un coup
		int c = st.getValue(CoeurBlock.CHAUFFE), n = marche ? Math.min(3, c + 1) : Math.max(0, c - 1);
		if (n == c && st.getValue(CoeurBlock.LIT) == (n > 0)) return;
		s.setBlock(worldPosition, st.setValue(CoeurBlock.CHAUFFE, n).setValue(CoeurBlock.LIT, n > 0), net.minecraft.world.level.block.Block.UPDATE_ALL);
		var f = st.getValue(CoeurBlock.FACING);
		double x = worldPosition.getX() + 0.5 + f.getStepX() * 0.55, y = worldPosition.getY() + 0.5, z = worldPosition.getZ() + 0.5 + f.getStepZ() * 0.55;
		if (n == 3 && c == 2) {                                              // plein régime : une gerbe d'étincelles et le sifflet
			s.sendParticles(fr.chatmort.airain.effets.Effets.ETINCELLE.get(), x, y, z, 16, 0.15, 0.2, 0.15, 0.12);
			s.playSound(null, worldPosition, fr.chatmort.airain.effets.Sons.VAPEUR.get(), net.minecraft.sounds.SoundSource.BLOCKS, 0.3f, 1.7f);
		}
		if (n == 0 && c == 1) {                                              // à l'arrêt : un dernier soupir de vapeur
			s.sendParticles(fr.chatmort.airain.effets.Effets.VAPEUR.get(), x, y + 0.2, z, 10, 0.2, 0.15, 0.2, 0.02);
			s.playSound(null, worldPosition, fr.chatmort.airain.effets.Sons.VAPEUR.get(), net.minecraft.sounds.SoundSource.BLOCKS, 0.4f, 0.8f);
		}
	}

	// ------------------------------------------------------------------ repère du schéma dans le monde
	public Rotation rotation(Gabarit g) {
		var f = getBlockState().getValue(CoeurBlock.FACING);
		for (Rotation r : Rotation.values()) if (r.rotate(g.face) == f) return r;
		return Rotation.NONE;
	}
	public BlockPos monde(Gabarit g, BlockPos local) { return worldPosition.offset(local.subtract(g.coeur).rotate(rotation(g))); }
	/** Positions dans le monde des cases du schéma qui répondent au filtre. */
	public List<BlockPos> ou(Gabarit g, Predicate<Gabarit.Case> p) {
		List<BlockPos> l = new ArrayList<>();
		for (Gabarit.Case c : g.cases) if (p.test(c)) l.add(monde(g, c.pos()));
		return l;
	}
	public static Predicate<Gabarit.Case> nom(String n) { return c -> c.nom().equals(n); }

	/** Le bloc posé à cet endroit tient-il la place de cette case du schéma ? Par défaut, il faut le même bloc. */
	protected boolean conforme(ServerLevel l, BlockPos p, Gabarit.Case c, String ici) { return ici.equals(c.nom()); }

	private void verifier(ServerLevel l, Gabarit g) {
		int ok = 0; boolean toutesCles = true; String premier = ""; BlockPos ou = null;
		Rotation r = rotation(g);
		for (Gabarit.Case c : g.cases) {
			BlockPos p = worldPosition.offset(c.pos().subtract(g.coeur).rotate(r));
			if (!l.isLoaded(p)) return;                      // un bout de la machine est hors des chunks chargés : on attend
			String ici = Gabarit.normal(BuiltInRegistries.BLOCK.getKey(l.getBlockState(p).getBlock()).toString());
			if (conforme(l, p, c, ici)) { ok++; continue; }
			if (cle(c)) toutesCles = false;
			if (ou == null || cle(c)) { premier = c.nom(); ou = p; }
		}
		presents = ok; total = g.cases.size(); cles = toutesCles; manque = premier; manqueOu = ou;
		boolean avant = complet;
		complet = toutesCles && ok >= SEUIL * total;
		if (complet && !homologue) homologuer(l);
		if (avant != complet) setChanged();
	}

	private void homologuer(ServerLevel l) {
		homologue = true;
		List<String> noms = new ArrayList<>();
		List<ServerPlayer> proches = l.getPlayers(p -> p.distanceToSqr(worldPosition.getCenter()) < 48 * 48);
		for (ServerPlayer p : proches) noms.add(p.getGameProfile().getName());
		equipe = String.join(", ", noms);
		Component nom = Component.translatable("airain.machine." + machine.id);
		for (ServerPlayer p : proches)
			p.sendSystemMessage(Component.translatable("airain.machine.homologuee", nom, machine.serie, equipe).withStyle(ChatFormatting.GOLD));
		for (ServerPlayer p : proches) etape(p);
		l.playSound(null, worldPosition, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.BLOCKS, 1f, 1f);
		setChanged();
	}

	/** Étape de quête « machine homologuée » (FTB Quests). */
	private void etape(ServerPlayer p) {
		fr.chatmort.airain.pack.DonneesPack.etape(p, "airain_machine_" + machine.id);
	}

	/** Clic droit à main nue : l'état de la machine. */
	public void afficher(Player p) {
		// celui qui n'était pas là à l'homologation valide sa quête en consultant le cœur
		if (homologue && p instanceof ServerPlayer sp) etape(sp);
		List<Component> t = new ArrayList<>();
		t.add(Component.translatable("airain.machine." + machine.id).withStyle(ChatFormatting.GOLD)
			.append(Component.literal(" " + machine.serie).withStyle(ChatFormatting.GRAY)));
		if (homologue && !equipe.isEmpty()) t.add(Component.translatable("airain.machine.equipe", equipe).withStyle(ChatFormatting.DARK_GRAY));
		if (total == 0) t.add(Component.translatable("airain.machine.verification").withStyle(ChatFormatting.GRAY));
		else if (complet) { t.add(Component.translatable("airain.machine.complete").withStyle(ChatFormatting.GREEN)); etat(t); }
		else {
			t.add(Component.translatable("airain.machine.incomplete", presents * 100 / total, (int) (SEUIL * 100)).withStyle(ChatFormatting.RED));
			if (manqueOu != null)
				t.add(Component.translatable(cles ? "airain.machine.manque" : "airain.machine.manque_cle",
					BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse(manque)).getName(),
					manqueOu.getX(), manqueOu.getY(), manqueOu.getZ()).withStyle(ChatFormatting.GRAY));
		}
		if (!complet) CoeurItem.aide(machine, t);
		for (Component c : t) p.sendSystemMessage(c);
	}

	// ------------------------------------------------------------------ outils communs
	/** Pose une pile dans le conteneur (tonneau…) à cette position ; rend ce qui n'est pas entré. */
	protected ItemStack verser(ServerLevel l, BlockPos p, ItemStack s, boolean simuler) {
		IItemHandler h = l.getCapability(Capabilities.ItemHandler.BLOCK, p, null);
		return h == null ? s : ItemHandlerHelper.insertItemStacked(h, s, simuler);
	}

	@Override
	protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) {
		super.saveAdditional(t, r);
		t.putBoolean("homologue", homologue); t.putString("equipe", equipe); t.putBoolean("complet", complet);
	}
	@Override
	protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) {
		super.loadAdditional(t, r);
		homologue = t.getBoolean("homologue"); equipe = t.getString("equipe"); complet = t.getBoolean("complet");
	}
}
