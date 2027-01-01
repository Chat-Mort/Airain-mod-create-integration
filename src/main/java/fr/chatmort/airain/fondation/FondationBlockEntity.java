package fr.chatmort.airain.fondation;

import fr.chatmort.airain.AirainMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Porte d'un étendard (petit ou grand) ou d'une bannière murale : nom, rayon de la zone, apparence de la bannière,
 * hauteur du mât, mise en berne. La bannière murale est purement décorative : elle n'entre pas au registre.
 */
public class FondationBlockEntity extends BlockEntity {
	public static final int RAYON_MIN = 16, RAYON_MAX = 128, PAS = 16;
	private String nom = "";
	private String devise = "";
	private int rayon = 48;
	private int hauteur = GrandEtendardBlock.MAT;   // grand étendard : nombre de blocs du mât
	private Apparence apparence = Apparence.DEFAUT;
	private boolean berne;
	/** Position réglée par une rotation de Create (0 = hissée, 1 = en bas) ; la redstone l'emporte tant qu'elle est active. */
	private float manuelle;
	/** Hissage selon présence : personne dans la zone, la bannière est en bas. */
	private boolean autoBas;
	/** Côté client : position de la bannière, 0 = hissée, 1 = en berne (avec la valeur du tick précédent). */
	private float hisse, hisseAvant;

	public FondationBlockEntity(BlockPos pos, BlockState state) {
		super(AirainMod.FONDATION_BE.get(), pos, state);
	}

	public String nom() { return nom; }
	public String devise() { return devise; }
	public int rayon() { return rayon; }
	/** Fondation sacrée (plaque de netherite sacrée) : zone jusqu'à 192 blocs, 6 gardiens. */
	private boolean sacree;
	public static final int RAYON_MAX_SACREE = 192;
	public boolean sacree() { return sacree; }
	public int rayonMax() { return sacree ? Ameliorations.RAYONS[Ameliorations.Type.AGRANDISSEMENT.de(amelio)] : RAYON_MAX; }
	/** Améliorations de capitale (voir {@link Ameliorations}), et prochaine heure où la station météo répond. */
	private int amelio; private long meteoPret;
	public int amelio() { return amelio; }
	public int niveau(Ameliorations.Type t) { return t.de(amelio); }
	public void ameliorer(Ameliorations.Type t) {
		amelio = t.avec(amelio, t.de(amelio) + 1);
		if (t == Ameliorations.Type.AGRANDISSEMENT) rayon = rayonMax();
		enregistrer(); maj();
	}
	public long meteoPret() { return meteoPret; }
	public void meteoPret(long t) { meteoPret = t; setChanged(); }
	/** Capitale arcanique (bloc d'écho primordial, fin Écho) : mêmes avantages, aux couleurs des arcanes. */
	private boolean arcanique, plaque, imperiale;
	public boolean arcanique() { return arcanique; }
	/** Capitale impériale (plaque impériale, fin Empire). */
	public boolean imperiale() { return imperiale; }
	/** La plaque sacrée est-elle sertie (rendue si l'on casse le bloc) ? */
	public boolean plaque() { return plaque; }
	public void sacrer() { sacrer(false); }
	public void sacrer(boolean arcane) {
		if (!sacree) rayon = Math.min(RAYON_MAX_SACREE, rayon * 3 / 2);
		sacree = true;
		if (arcane) arcanique = true; else imperiale = true;
		enregistrer(); maj();                                    // 2.0 : les couleurs changent quand la plaque est vissée (SacreScenes)
	}
	/** La base prend les couleurs de la capitale (sacrée : noir et or ; arcanique : noir et violet). */
	public void couleurs() {
		if (level == null || level.isClientSide) return;
		BlockState s = getBlockState();
		if (!s.hasProperty(FondationBlock.CONSACRE)) return;
		int v = arcanique ? 2 : imperiale ? 1 : 0;
		if (s.getValue(FondationBlock.CONSACRE) != v) level.setBlock(worldPosition, s.setValue(FondationBlock.CONSACRE, v), Block.UPDATE_ALL);
	}
	public int hauteur() { return hauteur; }

	public void hauteur(int h) {
		hauteur = h; maj();
	}
	public Apparence apparence() { return apparence; }
	public boolean murale() { return getBlockState().getBlock() instanceof BanniereMuraleBlock; }
	public boolean grand() { return getBlockState().getBlock() instanceof GrandEtendardBlock; }

	public float hisse(float pt) { return hisseAvant + (hisse - hisseAvant) * pt; }

	/** Signal de redstone : la bannière descend (ou s'enroule) lentement, puis remonte. */
	public void mettreEnBerne(boolean b) {
		if (b != berne) { berne = b; maj(); }
	}

	/** Tick côté client : animation de la mise en berne, claquements de toile par grand vent ou par orage. */
	public void tickClient() {
		hisseAvant = hisse;
		float cible = berne ? 1f : apparence.selonPresence() || apparence.selonTrophees() ? (autoBas ? 1f : 0f) : manuelle;
		hisse = hisse < cible ? Math.min(cible, hisse + 1 / 40f) : Math.max(cible, hisse - 1 / 40f);
		if (level == null) return;
		BlockPos haut = worldPosition.above(grand() ? hauteur : murale() ? 0 : 2);
		float chance = (grand() || murale()) && apparence.vent() == 2 ? 0.004f : 0f;
		if (level.canSeeSky(haut)) chance += level.isThundering() ? 0.03f : level.isRaining() ? 0.012f : 0f;
		if (chance > 0 && level.random.nextFloat() < chance)
			level.playLocalSound(haut.getX() + 0.5, haut.getY(), haut.getZ() + 0.5, net.minecraft.sounds.SoundEvents.PHANTOM_FLAP,
				net.minecraft.sounds.SoundSource.BLOCKS, 0.22f, 0.55f + level.random.nextFloat() * 0.25f, false);
	}

	/**
	 * Tick serveur (grand étendard et bannière murale) : un arbre de Create qui tourne contre le piédestal ou la bannière
	 * la hisse ou l'abaisse selon le sens, d'autant plus vite qu'il tourne vite (10 s de course à 32 tr/min).
	 */
	public void tickServeur() {
		if (level == null || !(grand() || murale())) return;
		if (apparence.selonPresence() && level instanceof ServerLevel sl) {
			// toutes les bannières d'une zone lisent le même état, mis à jour au même tick : elles bougent ensemble
			// (la présence n'est recalculée qu'une fois par seconde : inutile de relire la zone à chaque tick)
			if (level.getGameTime() % 20 != 1) return;
			FondationRegistre reg = FondationRegistre.de(sl.getServer());
			FondationRegistre.Fondation f = reg.zone(level.dimension().location(), worldPosition.getX() + 0.5, worldPosition.getZ() + 0.5);
			boolean bas = f != null && !reg.occupee(f.dim(), f.pos());
			if (bas != autoBas) { autoBas = bas; maj(); }
			return;
		}
		if (apparence.selonTrophees() && level instanceof ServerLevel sl) {
			// toutes à la même seconde : les bannières de la zone se lèvent ensemble quand un trophée y est exposé
			if (level.getGameTime() % 20 != 0) return;
			FondationRegistre.Fondation f = FondationRegistre.de(sl.getServer()).zone(level.dimension().location(), worldPosition.getX() + 0.5, worldPosition.getZ() + 0.5);
			boolean bas = f != null && !fr.chatmort.airain.trophee.TropheeRegistre.de(sl.getServer()).dansZone(f);
			if (bas != autoBas) { autoBas = bas; maj(); }
			return;
		}
		float v = vitesseCreate();
		if (v == 0) return;
		float avant = manuelle;
		manuelle = Math.max(0f, Math.min(1f, manuelle - v / 6400f));
		if (manuelle != avant) {
			setChanged();
			if (level.getGameTime() % 5 == 0 || manuelle == 0f || manuelle == 1f) maj();
		}
	}

	private float vitesseCreate() {
		for (net.minecraft.core.Direction d : net.minecraft.core.Direction.values()) {
			BlockPos n = worldPosition.relative(d);
			if (level.getBlockEntity(n) instanceof com.simibubi.create.content.kinetics.base.KineticBlockEntity k && k.getSpeed() != 0) {
				BlockState s = level.getBlockState(n);
				if (s.getBlock() instanceof com.simibubi.create.content.kinetics.base.IRotate r && r.hasShaftTowards(level, n, s, d.getOpposite()))
					return k.getSpeed();
			}
		}
		return 0;
	}

	/** Vent dû à la météo, si le ciel est visible au sommet. */
	public float meteo() {
		if (level == null) return 1f;
		BlockPos haut = worldPosition.above(grand() ? hauteur : murale() ? 0 : 2);
		if (!level.canSeeSky(haut)) return 1f;
		return level.isThundering() ? 1.8f : level.isRaining() ? 1.35f : 1f;
	}

	/** Ticker client commun aux trois blocs. */
	@SuppressWarnings("unchecked")
	public static <T extends BlockEntity> net.minecraft.world.level.block.entity.BlockEntityTicker<T> ticker(
			net.minecraft.world.level.Level l, net.minecraft.world.level.block.entity.BlockEntityType<T> type) {
		if (type != AirainMod.FONDATION_BE.get()) return null;
		return l.isClientSide ? (lv, p, st, be) -> ((FondationBlockEntity) be).tickClient()
			: (lv, p, st, be) -> ((FondationBlockEntity) be).tickServeur();
	}

	/** Position de la porte d'un étendard ou d'une bannière murale à partir de n'importe lequel de ses blocs. */
	public static BlockPos porte(net.minecraft.world.level.Level l, BlockPos pos) {
		BlockState s = l.getBlockState(pos);
		if (s.getBlock() instanceof GrandEtendardBlock) return pos.below(s.getValue(GrandEtendardBlock.PARTIE));
		if (s.getBlock() instanceof FondationBlock)
			return s.getValue(FondationBlock.HALF) == net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER ? pos.below() : pos;
		if (s.getBlock() instanceof BanniereMuraleBlock) return pos;
		return null;
	}

	public void configurer(String n, String d, Apparence a) {
		if (!(getBlockState().getBlock() instanceof GrandEtendardBlock) && a.estMasque()) {   // seul le grand peut être décoratif
			int[] v = a.valeurs(); v[12] = 0; a = Apparence.depuis(v);
		}
		nom = n; devise = d; apparence = a;
		if (level != null && !level.isClientSide && getBlockState().getBlock() instanceof FondationBlock)
			FondationBlock.appliquerStyle(level, worldPosition, Apparence.styleSimple(a.style()));   // le bloc n'a que trois modèles
		enregistrer(); maj();
	}

	public void regler(int r) {
		rayon = Math.max(RAYON_MIN, Math.min(rayonMax(), r)); enregistrer(); maj();
	}

	public void enregistrer() {
		if (level instanceof ServerLevel sl && !murale())
			FondationRegistre.de(sl.getServer()).mettre(level, worldPosition, nom, rayon, devise, apparence.pack(), apparence.packExt(), sacree, arcanique, imperiale, amelio);
	}

	@Override
	public void onLoad() {
		super.onLoad();
		if (level != null && !level.isClientSide && getBlockState().getBlock() instanceof GrandEtendardBlock)
			level.getServer().execute(() -> GrandEtendardBlock.marquerSommet(level, worldPosition, hauteur));   // étendards posés avant la hauteur réglable
		if (level != null && !level.isClientSide) level.getServer().execute(this::couleurs);
		enregistrer();
	}

	private void maj() {
		setChanged();
		if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
	}

	@Override
	protected void saveAdditional(CompoundTag tag, HolderLookup.Provider r) {
		super.saveAdditional(tag, r);
		tag.putString("nom", nom); tag.putString("devise", devise); tag.putInt("rayon", rayon); tag.putInt("apparence", apparence.pack()); tag.putInt("ext", apparence.packExt()); tag.putBoolean("berne", berne); tag.putFloat("manuelle", manuelle); tag.putBoolean("autoBas", autoBas); tag.putInt("hauteur", hauteur);
		tag.putBoolean("sacree", sacree); tag.putBoolean("arcanique", arcanique); tag.putBoolean("plaque", plaque); tag.putBoolean("imperiale", imperiale); tag.putInt("amelio", amelio); tag.putLong("meteoPret", meteoPret);
	}

	@Override
	protected void loadAdditional(CompoundTag tag, HolderLookup.Provider r) {
		super.loadAdditional(tag, r);
		nom = tag.getString("nom"); devise = tag.getString("devise"); rayon = tag.contains("rayon") ? tag.getInt("rayon") : 48;
		sacree = tag.getBoolean("sacree"); arcanique = tag.getBoolean("arcanique"); plaque = tag.contains("plaque") ? tag.getBoolean("plaque") : sacree; imperiale = tag.getBoolean("imperiale"); amelio = tag.getInt("amelio"); meteoPret = tag.getLong("meteoPret");
		berne = tag.getBoolean("berne"); manuelle = tag.getFloat("manuelle"); autoBas = tag.getBoolean("autoBas");
		hauteur = tag.contains("hauteur") ? tag.getInt("hauteur") : GrandEtendardBlock.MAT;
		apparence = tag.contains("apparence") ? Apparence.unpack(tag.getInt("apparence"), tag.getInt("ext")) : Apparence.DEFAUT;
	}

	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider r) { CompoundTag t = saveWithoutMetadata(r); t.putBoolean("sync", true); return t; }

	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
}
