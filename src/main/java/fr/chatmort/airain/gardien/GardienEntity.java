package fr.chatmort.airain.gardien;

import java.util.EnumSet;
import java.util.UUID;

import fr.chatmort.airain.fondation.FondationRegistre;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsTargetGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.tags.TagKey;
import net.minecraft.core.registries.Registries;

/**
 * Gardien d'airain : un golem de l'Empire. On le trouve en panne dans les ruines ;
 * réparé à la clé, il garde la fondation à laquelle il est rattaché (ou suit son escorte).
 */
public class GardienEntity extends IronGolem {
	private static final EntityDataAccessor<Boolean> PANNE = SynchedEntityData.defineId(GardienEntity.class, EntityDataSerializers.BOOLEAN);
	/** Modules montés : un octet par emplacement (tête, épaules, torse), code = ordinal * 2 + niveau. */
	private static final EntityDataAccessor<Integer> MODULES = SynchedEntityData.defineId(GardienEntity.class, EntityDataSerializers.INT);
	/** Second module par emplacement (capitaine impérial seulement), même codage. */
	private static final EntityDataAccessor<Integer> MODULES2 = SynchedEntityData.defineId(GardienEntity.class, EntityDataSerializers.INT);
	/** Rang : 0 gardien, 1 capitaine impérial, 2 gardien d'Écho. */
	private static final EntityDataAccessor<Byte> RANG = SynchedEntityData.defineId(GardienEntity.class, EntityDataSerializers.BYTE);
	public static final TagKey<EntityType<?>> CIBLES = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("airain", "cibles_gardien"));
	public static final ResourceLocation CLE = ResourceLocation.fromNamespaceAndPath("create", "wrench");
	public static final ResourceLocation FERRAILLE = ResourceLocation.fromNamespaceAndPath("kubejs", "ferraille");
	public static final ResourceLocation HUILE = ResourceLocation.fromNamespaceAndPath("kubejs", "huile_machine");
	public static final ResourceLocation ROUAGE = ResourceLocation.fromNamespaceAndPath("kubejs", "rouage_brise");
	public static final int COUT_FERRAILLE = 16, COUT_HUILE = 4, COUT_ROUAGE = 2;

	/** Clé de la fondation gardée (null : sans poste). */
	String fondation;
	/** Joueur escorté (null : pas d'escorte). */
	UUID escorte;
	/** Poste d'un gardien sans fondation. */
	BlockPos poste;

	public GardienEntity(EntityType<? extends IronGolem> type, Level level) {
		super(type, level);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder b) {
		super.defineSynchedData(b);
		b.define(PANNE, false);
		b.define(MODULES, 0);
		b.define(MODULES2, 0);
		b.define(RANG, (byte) 0);
	}

	public int rang() { return entityData.get(RANG); }
	public boolean capitaine() { return rang() == Elite.CAPITAINE; }
	public boolean echo() { return rang() == Elite.ECHO; }
	/** Le rang est pris tout de suite (et sauvegardé) ; la taille et la vie suivent quand il se relève (Elite). */
	void promouvoir(int r) { entityData.set(RANG, (byte) r); }

	// ---- 2.0 : les grandes scènes (effets/scene/SceneGardien et SceneSacre)
	/** Serveur : ticks pendant lesquels il vise ou charge (immobile), et pendant lesquels on le réveille ou on le promeut (immobile et intouchable). */
	int gele, sacre;
	/** Client : ticks de réveil joués par la scène, à la place du relevé simple. */
	public int miseEnScene;
	boolean enScene() { return gele > 0 || sacre > 0; }
	/** S'arrête net, tourné vers ce point. */
	float faireFace(double x, double z) {
		float c = (float) (net.minecraft.util.Mth.atan2(z - getZ(), x - getX()) * net.minecraft.util.Mth.RAD_TO_DEG) - 90;
		setYRot(c); yBodyRot = c; yHeadRot = c; getNavigation().stop(); setDeltaMovement(0, getDeltaMovement().y, 0); return c;
	}

	@Override
	protected Component getTypeName() {
		return rang() == 0 ? super.getTypeName() : Component.translatable(capitaine() ? "entity.airain.capitaine" : "entity.airain.gardien_echo");
	}

	public boolean enPanne() { return entityData.get(PANNE); }
	public void mettreEnPanne(boolean p) {
		entityData.set(PANNE, p);
		if (p && !level().isClientSide) GardienModules.eteindre(this);
	}

	// ---- modules
	/** Côté serveur : temps de recharge, lumière posée, sauvetages de la chaudière. */
	int rechargeCanon, rechargeTesla, sauvetages;
	long jourSauvetage = -1;
	BlockPos lumiere;

	public int codeModule(Module.Emplacement e) { return (entityData.get(MODULES) >> (e.ordinal() * 8)) & 0xFF; }
	public int codeModule2(Module.Emplacement e) { return (entityData.get(MODULES2) >> (e.ordinal() * 8)) & 0xFF; }
	void poserModule2(Module.Emplacement e, int code) {
		int v = entityData.get(MODULES2) & ~(0xFF << (e.ordinal() * 8));
		entityData.set(MODULES2, v | (code << (e.ordinal() * 8)));
		GardienModules.attributs(this);
	}
	void poserModule(Module.Emplacement e, int code) {
		int v = entityData.get(MODULES) & ~(0xFF << (e.ordinal() * 8));
		entityData.set(MODULES, v | (code << (e.ordinal() * 8)));
		GardienModules.attributs(this);
	}
	/** Niveau du module donné (0 s'il n'est pas monté). */
	public int niveau(Module m) {
		int c = codeModule(m.emplacement);
		if (Module.de(c) == m) return Module.niveau(c);
		int c2 = codeModule2(m.emplacement);
		return Module.de(c2) == m ? Module.niveau(c2) : 0;
	}
	/** Niveau du module donné s'il fonctionne (gardien en état de marche), sinon 0. */
	public int actif(Module m) { return enPanne() ? 0 : niveau(m); }

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.0, true));
		goalSelector.addGoal(2, new MoveTowardsTargetGoal(this, 0.9, 32f));
		goalSelector.addGoal(3, new Suivre());
		goalSelector.addGoal(4, new MoveTowardsRestrictionGoal(this, 1.0));
		goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.6));
		goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 6f));
		goalSelector.addGoal(8, new RandomLookAroundGoal(this));
		targetSelector.addGoal(1, new HurtByTargetGoal(this));
		targetSelector.addGoal(2, new GardienModules.Cibler(this));
	}

	static boolean hostile(LivingEntity e) {
		if (e instanceof GardienEntity) return false;
		return (e instanceof Enemy && !(e instanceof Creeper)) || e.getType().is(CIBLES) || e.getTags().contains("airain_vague");
	}

	// ---- en panne : immobile, sans IA (un mob immobile ne fait pas tourner ses objectifs)
	@Override
	public boolean isImmobile() { return enPanne() || enScene() || super.isImmobile(); }

	@Override
	public boolean isPushable() { return !enPanne() && sacre == 0 && super.isPushable(); }

	/** À l'arrêt, les monstres l'ignorent et seuls les joueurs peuvent l'abîmer : il attend d'être trouvé. */
	@Override
	public boolean canBeSeenAsEnemy() { return !enPanne() && sacre == 0 && super.canBeSeenAsEnemy(); }

	@Override
	public boolean hurt(net.minecraft.world.damagesource.DamageSource source, float n) {
		if (enPanne() && !(source.getEntity() instanceof Player)
			&& !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
		if (sacre > 0 && !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;   // rien ne le brise pendant qu'on le réveille ou qu'on le promeut
		int bl = actif(Module.BLINDAGE);
		if (bl > 0 && !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) n *= 1f - 0.2f * bl;   // −20 % / −40 %
		return super.hurt(source, n);
	}

	@Override
	public void die(net.minecraft.world.damagesource.DamageSource source) {
		if (!level().isClientSide && GardienModules.sauver(this)) return;            // chaudière de secours
		if (!level().isClientSide) { GardienModules.eteindre(this); GardienModules.lacher(this); }
		super.die(source);
	}

	/** 2.0 (client) : 0 = assis en panne, 1 = debout ; le gardien se relève ou s'effondre en une seconde au lieu de changer de pose d'un coup. */
	public float eveil = -1, eveilAvant;

	public float eveil(float pt) { return eveil < 0 ? (enPanne() ? 0 : 1) : eveilAvant + (eveil - eveilAvant) * pt; }   // pas encore de tick : déjà dans sa pose

	private void eveilClient() {
		if (miseEnScene > 0) { miseEnScene--; eveil = eveilAvant = 1; return; }
		float cible = enPanne() ? 0 : 1;
		if (eveil < 0) { eveil = eveilAvant = cible; return; }       // déjà dans cet état quand on l'a vu arriver : pas d'animation
		eveilAvant = eveil;
		if (eveil == cible) return;
		var r = random;
		if (cible == 1 && eveil == 0) {                                // réveil : la chaudière repart, vapeur et étincelles
			for (int i = 0; i < 14; i++)
				level().addParticle(fr.chatmort.airain.effets.Effets.VAPEUR.get(), getX() + (r.nextDouble() - 0.5) * 1.2, getY() + 0.6 + r.nextDouble(), getZ() + (r.nextDouble() - 0.5) * 1.2,
					(r.nextDouble() - 0.5) * 0.08, 0.06 + r.nextDouble() * 0.05, (r.nextDouble() - 0.5) * 0.08);
			for (int i = 0; i < 18; i++)
				level().addParticle(fr.chatmort.airain.effets.Effets.ETINCELLE.get(), getX(), getY() + 1.9, getZ(),
					(r.nextDouble() - 0.5) * 0.35, 0.1 + r.nextDouble() * 0.25, (r.nextDouble() - 0.5) * 0.35);
		}
		eveil = cible > eveil ? Math.min(1, eveil + 0.05f) : Math.max(0, eveil - 0.04f);
		if (eveil == 0)                                                // effondré : un nuage de poussière sous lui
			for (int i = 0; i < 16; i++)
				level().addParticle(ParticleTypes.POOF, getX() + (r.nextDouble() - 0.5) * 1.4, getY() + 0.1, getZ() + (r.nextDouble() - 0.5) * 1.4,
					(r.nextDouble() - 0.5) * 0.06, 0.02, (r.nextDouble() - 0.5) * 0.06);
	}

	@Override
	public void aiStep() {
		super.aiStep();
		if (level().isClientSide && enPanne() && random.nextInt(50) == 0)
			level().addParticle(fr.chatmort.airain.effets.Effets.SUIE.get(), getX() + (random.nextDouble() - 0.5) * 0.8, getY() + 1.4, getZ() + (random.nextDouble() - 0.5) * 0.8, 0, 0.02, 0);
		if (level().isClientSide) {
			eveilClient();
			if (!enPanne()) GardienModules.particules(this);
		}
	}

	@Override
	public void tick() {
		super.tick();
		if (!level().isClientSide && !enPanne() && tickCount % 20 == 0) majPoste();
		if (!level().isClientSide) { if (gele > 0) gele--; if (sacre > 0) sacre--; }
		if (!level().isClientSide && !enPanne() && sacre == 0) { GardienModules.tick(this); Elite.tick(this); fr.chatmort.airain.pouvoir.Siege.gardien(this); }
	}

	private void majPoste() {
		ServerLevel sl = (ServerLevel) level();
		Gardiens.renforcer(this);
		if (escorte != null) {
			if (sl.getPlayerByUUID(escorte) != null) { clearRestriction(); return; }
			restrictTo(blockPosition(), 8);
			return;
		}
		if (fondation != null) {
			FondationRegistre.Fondation f = FondationRegistre.de(sl.getServer()).par(fondation);
			if (f != null && f.dim().equals(sl.dimension().location())) {
				restrictTo(f.pos(), Math.min(f.rayon(), 48));
				return;
			}
			Gardiens.de(sl.getServer()).liberer(fondation, getUUID());
			fondation = null;
			poste = blockPosition();
		}
		if (poste == null) poste = blockPosition();
		restrictTo(poste, 10);
	}

	// ---- interactions
	static Item objet(ResourceLocation id) { return BuiltInRegistries.ITEM.get(id); }

	// 1.69.1 : la clé à molette d'airain (amélioration de la clé de Create) répare aussi
	static boolean estCle(ItemStack s) { return BuiltInRegistries.ITEM.getKey(s.getItem()).equals(CLE) || fr.chatmort.airain.fonderie.CleAirain.est(s); }

	@Override
	protected InteractionResult mobInteract(Player p, InteractionHand main) {
		ItemStack s = p.getItemInHand(main);
		boolean cle = estCle(s);
		if (sacre > 0) return InteractionResult.CONSUME;
		if (enPanne()) {
			if (level().isClientSide) return InteractionResult.SUCCESS;
			if (!cle) {
				p.displayClientMessage(Component.translatable("airain.gardien.aide", COUT_FERRAILLE, COUT_HUILE, COUT_ROUAGE), true);
				return InteractionResult.CONSUME;
			}
			if (!p.getAbilities().instabuild && !payer(p)) {
				level().playSound(null, blockPosition(), SoundEvents.IRON_GOLEM_HURT, SoundSource.NEUTRAL, 0.6f, 0.6f);
				p.displayClientMessage(Component.translatable("airain.gardien.manque", COUT_FERRAILLE, COUT_HUILE, COUT_ROUAGE), true);
				return InteractionResult.CONSUME;
			}
			reparer(p);
			return InteractionResult.CONSUME;
		}
		if (Elite.insigne(s) != 0) {
			if (level().isClientSide) return InteractionResult.SUCCESS;
			Elite.promouvoir(this, p, s);
			return InteractionResult.CONSUME;
		}
		if (s.getItem() instanceof ModuleItem mi) {
			if (level().isClientSide) return InteractionResult.SUCCESS;
			GardienModules.monter(this, p, s, mi);
			return InteractionResult.CONSUME;
		}
		if (s.isEmpty() && p.isShiftKeyDown() && main == InteractionHand.MAIN_HAND && (entityData.get(MODULES) != 0 || entityData.get(MODULES2) != 0)) {
			if (level().isClientSide) return InteractionResult.SUCCESS;
			GardienModules.demonter(this, p);
			return InteractionResult.CONSUME;
		}
		if (cle && p.isShiftKeyDown()) {
			if (level().isClientSide) return InteractionResult.SUCCESS;
			if (p.getUUID().equals(escorte)) {
				escorte = null; poste = blockPosition();
				p.displayClientMessage(Component.translatable("airain.gardien.poste_ici"), true);
			} else {
				quitterFondation();
				escorte = p.getUUID();
				p.displayClientMessage(Component.translatable("airain.gardien.escorte"), true);
			}
			level().playSound(null, blockPosition(), SoundEvents.IRON_GOLEM_STEP, SoundSource.NEUTRAL, 1f, 1.4f);
			majPoste();
			return InteractionResult.CONSUME;
		}
		if (s.is(objet(HUILE))) {
			if (getHealth() >= getMaxHealth()) return InteractionResult.PASS;
			if (level().isClientSide) return InteractionResult.SUCCESS;
			heal(25f);
			if (!p.getAbilities().instabuild) s.shrink(1);
			level().playSound(null, blockPosition(), SoundEvents.IRON_GOLEM_REPAIR, SoundSource.NEUTRAL, 1f, 0.9f + random.nextFloat() * 0.2f);
			((ServerLevel) level()).sendParticles(fr.chatmort.airain.effets.Effets.COPEAU.get(), getX(), getY() + 1.5, getZ(), 8, 0.5, 0.6, 0.5, 0.1);
			return InteractionResult.CONSUME;
		}
		if (cle) {
			if (!level().isClientSide) p.displayClientMessage(etat(), true);
			return InteractionResult.sidedSuccess(level().isClientSide);
		}
		return InteractionResult.PASS;
	}

	private Component etat() {
		return etatPoste().copy().append(GardienModules.resume(this));
	}

	private Component etatPoste() {
		if (escorte != null) return Component.translatable("airain.gardien.etat_escorte");
		if (fondation != null && level() instanceof ServerLevel sl) {
			FondationRegistre.Fondation f = FondationRegistre.de(sl.getServer()).par(fondation);
			if (f != null) return Component.translatable("airain.gardien.etat_base", f.nom().isEmpty() ? Component.translatable("airain.fondation.sans_nom") : Component.literal(f.nom()));
		}
		return Component.translatable("airain.gardien.etat_libre");
	}

	private static boolean payer(Player p) {
		var inv = p.getInventory();
		Item fe = objet(FERRAILLE), hu = objet(HUILE), ro = objet(ROUAGE);
		if (inv.countItem(fe) < COUT_FERRAILLE || inv.countItem(hu) < COUT_HUILE || inv.countItem(ro) < COUT_ROUAGE) return false;
		var grille = p.inventoryMenu.getCraftSlots();
		inv.clearOrCountMatchingItems(st -> st.is(fe), COUT_FERRAILLE, grille);
		inv.clearOrCountMatchingItems(st -> st.is(hu), COUT_HUILE, grille);
		inv.clearOrCountMatchingItems(st -> st.is(ro), COUT_ROUAGE, grille);
		return true;
	}

	private void reparer(Player p) {
		ServerLevel sl = (ServerLevel) level();
		mettreEnPanne(false);
		setPlayerCreated(true);
		setHealth(getMaxHealth());
		Gardiens.renforcer(this);
		// 2.0 : on le remonte comme une horloge ; tout est déjà acquis si le serveur s'arrête en route
		boolean premier = !p.getTags().contains("airain_gardien_repare"); sacre = premier ? GardienScenes.reveil(this, sl, p) : GardienScenes.reparation(this, sl, p); float dit = premier ? fr.chatmort.airain.effets.scene.SceneGardien.T_POING : 2.1f;
		FondationRegistre reg = FondationRegistre.de(sl.getServer());
		FondationRegistre.Fondation f = reg.zone(sl.dimension().location(), getX(), getZ());
		GardienModules.etape(p, "airain_gardien_repare");
		if (p instanceof net.minecraft.server.level.ServerPlayer sp) {
			fr.chatmort.airain.chronique.Chronique.auteur(sp);
			fr.chatmort.airain.chronique.Chronique.noter(sl.getServer(), "airain.chronique.j.gardien", sp.getGameProfile().getName());
		}
		if (f == null) {
			poste = blockPosition();
			GardienScenes.dire(sl, p, dit, Component.translatable("airain.gardien.reveil_libre"));
		} else if (!affecter(f)) {
			escorte = p.getUUID();
			GardienScenes.dire(sl, p, dit, Component.translatable("airain.gardien.base_pleine", Gardiens.limite(f)));
		} else {
			GardienScenes.dire(sl, p, dit, Component.translatable("airain.gardien.reveil_base", nom(f)));
		}
		majPoste();
	}

	static Component nom(FondationRegistre.Fondation f) {
		return f.nom().isEmpty() ? Component.translatable("airain.fondation.sans_nom") : Component.literal(f.nom());
	}

	/** Rattache le gardien à cette fondation, si elle a encore une place. */
	boolean affecter(FondationRegistre.Fondation f) {
		ServerLevel sl = (ServerLevel) level();
		String k = FondationRegistre.cle(f.dim(), f.pos());
		if (k.equals(fondation)) { escorte = null; return true; }
		if (!Gardiens.de(sl.getServer()).lier(k, getUUID(), Gardiens.limite(f))) return false;
		quitterFondation();
		fondation = k;
		escorte = null;
		majPoste();
		return true;
	}

	private void quitterFondation() {
		if (fondation != null && level() instanceof ServerLevel sl) Gardiens.de(sl.getServer()).liberer(fondation, getUUID());
		fondation = null;
	}

	String fondation() { return fondation; }

	public boolean escorte(Player p) { return p.getUUID().equals(escorte); }

	@Override
	public void remove(RemovalReason raison) {
		if (!level().isClientSide && raison.shouldDestroy()) { quitterFondation(); GardienModules.eteindre(this); }
		super.remove(raison);
	}

	// ---- sauvegarde
	@Override
	public void addAdditionalSaveData(CompoundTag t) {
		super.addAdditionalSaveData(t);
		t.putBoolean("Panne", enPanne());
		if (fondation != null) t.putString("Fondation", fondation);
		if (escorte != null) t.putUUID("Escorte", escorte);
		if (poste != null) t.put("Poste", NbtUtils.writeBlockPos(poste));
		t.putInt("Modules", entityData.get(MODULES));
		t.putInt("Modules2", entityData.get(MODULES2));
		t.putByte("Rang", entityData.get(RANG));
		if (lumiere != null) t.put("Lumiere", NbtUtils.writeBlockPos(lumiere));
		t.putInt("Sauvetages", sauvetages);
		t.putLong("JourSauvetage", jourSauvetage);
	}

	@Override
	public void readAdditionalSaveData(CompoundTag t) {
		super.readAdditionalSaveData(t);
		mettreEnPanne(t.getBoolean("Panne"));
		fondation = t.contains("Fondation") ? t.getString("Fondation") : null;
		escorte = t.hasUUID("Escorte") ? t.getUUID("Escorte") : null;
		poste = NbtUtils.readBlockPos(t, "Poste").orElse(null);
		entityData.set(MODULES, t.getInt("Modules"));
		entityData.set(MODULES2, t.getInt("Modules2"));
		entityData.set(RANG, t.getByte("Rang"));
		Elite.attributs(this);
		lumiere = NbtUtils.readBlockPos(t, "Lumiere").orElse(null);
		sauvetages = t.getInt("Sauvetages");
		jourSauvetage = t.contains("JourSauvetage") ? t.getLong("JourSauvetage") : -1;
		GardienModules.attributs(this);
	}

	/** Suit le joueur escorté ; se téléporte s'il est trop loin. */
	private class Suivre extends Goal {
		private Player cible;

		Suivre() { setFlags(EnumSet.of(Flag.MOVE)); }

		@Override
		public boolean canUse() {
			if (escorte == null || getTarget() != null) return false;
			cible = level().getPlayerByUUID(escorte);
			return cible != null && !cible.isSpectator() && distanceToSqr(cible) > 25;
		}

		@Override
		public boolean canContinueToUse() {
			return escorte != null && cible != null && cible.isAlive() && getTarget() == null && distanceToSqr(cible) > 9;
		}

		@Override
		public void tick() {
			getLookControl().setLookAt(cible, 10f, getMaxHeadXRot());
			if (distanceToSqr(cible) > 32 * 32 && cible.onGround()) {
				teleportTo(cible.getX(), cible.getY(), cible.getZ());
				getNavigation().stop();
			} else if (tickCount % 10 == 0) {
				getNavigation().moveTo(cible, 1.0);
			}
		}

		@Override
		public void stop() { getNavigation().stop(); cible = null; }
	}
}
