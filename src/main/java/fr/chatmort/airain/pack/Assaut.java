package fr.chatmort.airain.pack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import org.joml.Vector3f;

import fr.chatmort.airain.AirainMod;
import fr.chatmort.airain.balise.BaliseBlockEntity;
import fr.chatmort.airain.balise.BalisePartieBlock;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Assauts de la balise de défense, chapitre VII (autrefois airain_balise.js).
 *   Accroupi + clic droit (au repos) : rayon d'apparition (48, 64, 96, 128) et aperçu du cercle d'arrivée.
 *   Clic droit : assaut de 5 vagues après un compte à rebours. Accroupi + clic droit pendant l'assaut : abandon.
 * Les ennemis n'apparaissent que sur du sol naturel à ciel ouvert, sur le cercle. 30 s de répit entre deux vagues.
 * Si tout le monde meurt ou s'éloigne, seule la vague en cours recommence au retour. Plus d'ennemis à deux,
 * et un quart de plus à chaque victoire (jusqu'au double). La première victoire valide la quête (étiquette airain_assaut).
 */
public final class Assaut {
	private Assaut() {}

	static final int[] RAYONS = {48, 64, 96, 128};
	static final int REPIT = 30, COMPTE = 8, SIRENE = 20, LUEUR = 90, ATTENTE_MAX = 600;
	static final String ARAIGNEE = "mebahelcreaturesdwarven:dwarven_spider", SPHERE = "mebahelcreaturesdwarven:dwarven_sphere",
		GARDIENNE = "mebahelcreaturesdwarven:dwarven_spider_guardian", CENTURION = "mebahelcreaturesdwarven:dwarven_centurion";
	record Groupe(String id, int nombre, int plafond) {}
	// les centurions ne sont jamais multipliés
	static final Groupe[][] VAGUES = {
		{new Groupe(ARAIGNEE, 6, 14)},
		{new Groupe(ARAIGNEE, 5, 12), new Groupe(SPHERE, 4, 10)},
		{new Groupe(ARAIGNEE, 4, 10), new Groupe(SPHERE, 4, 10), new Groupe(GARDIENNE, 2, 5)},
		{new Groupe(CENTURION, 1, 1), new Groupe(GARDIENNE, 3, 7), new Groupe(SPHERE, 4, 10)},
		{new Groupe(CENTURION, 2, 2), new Groupe(GARDIENNE, 3, 7), new Groupe(ARAIGNEE, 6, 14)}
	};
	static final int VAGUE_FORCE = 5;   // ses ennemis reçoivent Force I
	record Rare(String id, int nombre, int poids) {}
	static final Rare[] RARES = {
		new Rare("minecraft:totem_of_undying", 1, 3), new Rare("minecraft:golden_apple", 3, 4), new Rare("minecraft:experience_bottle", 16, 4),
		new Rare("minecraft:diamond", 4, 4), new Rare("minecraft:netherite_scrap", 2, 2), new Rare("kubejs:fragment_resonance", 3, 3),
		new Rare("minecraft:enchanted_golden_apple", 1, 1)};
	static final DustParticleOptions ROUGE = new DustParticleOptions(new Vector3f(1f, 0.15f, 0.1f), 3f);

	enum Etat { COMPTE, REPIT, COMBAT, ABSENCE }

	static final class Session {
		String cle; ServerLevel level; BlockPos pos; int rayon; double facteur;
		int vague = 1, attente = COMPTE, duree, total, absence; Etat etat = Etat.COMPTE;
		boolean orage; ServerBossEvent barre; final List<Mob> suivi = new ArrayList<>();
		Vec3 centre() { return new Vec3(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5); }
		List<ServerPlayer> qui() { return Echo.proches(level, centre(), rayon + 32); }
	}
	record Apercu(ServerLevel level, BlockPos pos, int rayon, int[] reste) {}

	static final Map<String, Session> SESSIONS = new HashMap<>();
	static final Map<String, Apercu> APERCUS = new HashMap<>();
	static int orages;
	static boolean[] meteo;   // pluie, orage d'avant l'assaut

	public static void charger() {
		NeoForge.EVENT_BUS.addListener(Assaut::clic);
		NeoForge.EVENT_BUS.addListener(Assaut::casse);
		NeoForge.EVENT_BUS.addListener(Assaut::tick);
		NeoForge.EVENT_BUS.addListener((ServerStoppingEvent e) -> { SESSIONS.clear(); APERCUS.clear(); orages = 0; meteo = null; });
	}

	// ---------- rayon et victoires de chaque balise (gardés avec la partie) ----------
	static String cle(ServerLevel l, BlockPos p) { return l.dimension().location() + "|" + p.getX() + "|" + p.getY() + "|" + p.getZ(); }
	static int lire(MinecraftServer s, String cle, String champ, int defaut) {
		String k = "airain_balise_" + champ + "|" + cle;
		var d = DonneesPack.tag(s);
		return d.contains(k) ? d.getInt(k) : defaut;
	}
	static void ecrire(MinecraftServer s, String cle, String champ, int v) {
		DonneesPack.tag(s).putInt("airain_balise_" + champ + "|" + cle, v);
		DonneesPack.modifie(s);
	}

	// ---------- sol naturel à ciel ouvert ----------
	static Integer sol(ServerLevel l, int x, int z) {
		if (!l.hasChunk(x >> 4, z >> 4)) return null;
		int h = l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
		BlockState b = l.getBlockState(new BlockPos(x, h - 1, z));
		Block k = b.getBlock();
		if (k == Blocks.GRAVEL || k == Blocks.SNOW_BLOCK || k == Blocks.POWDER_SNOW || k == Blocks.CLAY || k == Blocks.SOUL_SAND
			|| k == Blocks.SOUL_SOIL || k == Blocks.END_STONE || k == Blocks.CALCITE || k == Blocks.TUFF) return h;
		if (b.is(BlockTags.DIRT) || b.is(BlockTags.SAND) || b.is(BlockTags.BASE_STONE_OVERWORLD) || b.is(BlockTags.TERRACOTTA)
			|| b.is(BlockTags.SNOW) || b.is(BlockTags.NYLIUM) || b.is(BlockTags.BASE_STONE_NETHER)) return h;
		return null;
	}

	// une case de la tour renvoie à son cœur
	static BlockPos coeur(BlockState s, BlockPos p) {
		return s.is(AirainMod.BALISE_PARTIE.get()) ? BalisePartieBlock.coeur(s, p) : p;
	}
	static boolean balise(BlockState s) { return s.is(AirainMod.BALISE.get()) || s.is(AirainMod.BALISE_PARTIE.get()); }

	// ---------- ambiance ----------
	static void son(Session s, SoundEvent ev, SoundSource src, double x, double y, double z, float v, float h) {
		s.level.playSound(null, x, y, z, ev, src, v, h);
	}
	static void son(Session s, SoundEvent ev, SoundSource src, float v, float h) {
		Vec3 c = s.centre(); son(s, ev, src, c.x, c.y, c.z, v, h);
	}
	static void dire(Session s, Component c) { for (ServerPlayer p : s.qui()) p.sendSystemMessage(c); }

	// le ciel se couvre pendant les vagues ; la météo d'avant revient à la fin
	static void orage(Session s, boolean on) {
		MinecraftServer srv = s.level.getServer();
		if (on) {
			if (orages++ == 0) meteo = new boolean[]{srv.overworld().isRaining(), srv.overworld().isThundering()};
			DonneesPack.cmd(srv, "weather thunder 1d");
		} else if (orages > 0 && --orages == 0 && meteo != null) {
			DonneesPack.cmd(srv, meteo[1] ? "weather thunder" : meteo[0] ? "weather rain" : "weather clear");
			meteo = null;
		}
	}
	static final SoundEvent[] RUMEURS = {SoundEvents.IRON_GOLEM_STEP, SoundEvents.PISTON_EXTEND, SoundEvents.ANVIL_LAND};
	static void rumeur(Session s, RandomSource r) {
		double a = r.nextDouble() * 2 * Math.PI;
		Vec3 c = s.centre();
		son(s, RUMEURS[r.nextInt(RUMEURS.length)], SoundSource.HOSTILE, c.x + Math.cos(a) * s.rayon, c.y, c.z + Math.sin(a) * s.rayon, 5f, 0.5f);
	}
	static final ResourceLocation[] COUPES = {ResourceLocation.parse("item.goat_horn.sound.6"), ResourceLocation.parse("entity.warden.heartbeat"),
		ResourceLocation.parse("block.note_block.basedrum")};
	// la corne de la vague coupe d'un coup les battements et la sirène
	static void silence(Session s) {
		for (ServerPlayer p : s.qui()) for (ResourceLocation r : COUPES) p.connection.send(new ClientboundStopSoundPacket(r, null));
	}

	static void cercle(ServerLevel l, BlockPos c, int rayon) {
		List<ServerPlayer> qui = Echo.proches(l, new Vec3(c.getX() + 0.5, c.getY(), c.getZ() + 0.5), rayon + 32);
		int n = (int) Math.ceil(2 * Math.PI * rayon / 3);
		for (int i = 0; i < n; i++) {
			double a = i * 2 * Math.PI / n;
			int x = (int) Math.floor(c.getX() + Math.cos(a) * rayon), z = (int) Math.floor(c.getZ() + Math.sin(a) * rayon);
			Integer h = sol(l, x, z);
			if (h == null) continue;
			for (ServerPlayer p : qui) l.sendParticles(p, ROUGE, true, x + 0.5, h + 0.6, z + 0.5, 2, 0, 0.4, 0, 0);
		}
	}

	static void barre(Session s, String cle, Object arg, int valeur, int max) {
		s.barre.setName(Component.translatable(cle, String.valueOf(arg)));
		s.barre.setProgress(Math.max(0, Math.min(valeur, max)) / (float) Math.max(1, max));
		List<ServerPlayer> qui = s.qui();
		for (ServerPlayer p : new ArrayList<>(s.barre.getPlayers())) if (!qui.contains(p)) s.barre.removePlayer(p);
		for (ServerPlayer p : qui) s.barre.addPlayer(p);
	}

	// les ennemis restants repartent sous terre, sans rien laisser
	static void vider(Session s) {
		for (Mob m : s.suivi) if (!m.isRemoved()) m.discard();
		s.suivi.clear();
	}

	static void alerte(Session s, boolean on) {
		if (s.level.getBlockEntity(s.pos) instanceof BaliseBlockEntity b) b.alerter(on);
	}

	static void fin(String cle, String message) {
		Session s = SESSIONS.remove(cle);
		if (s == null) return;
		vider(s);
		alerte(s, false);
		if (s.orage) { orage(s, false); s.orage = false; }
		if (message != null) dire(s, Component.translatable(message).withStyle(ChatFormatting.GOLD));
		s.barre.removeAllPlayers();
	}

	static void lancer(Session s) {
		RandomSource r = s.level.random;
		int total = 0;
		s.suivi.clear();
		for (Groupe g : VAGUES[s.vague - 1]) {
			int nb = g.id.equals(CENTURION) ? g.nombre : Math.min(g.plafond, Math.max(1, (int) Math.round(g.nombre * s.facteur)));
			for (int i = 0; i < nb; i++) {
				int[] pos = null;
				for (int essai = 0; essai < 40 && pos == null; essai++) {
					double a = r.nextDouble() * 2 * Math.PI, d = s.rayon + r.nextDouble() * 8;
					int x = (int) Math.floor(s.pos.getX() + Math.cos(a) * d), z = (int) Math.floor(s.pos.getZ() + Math.sin(a) * d);
					Integer h = sol(s.level, x, z);
					if (h != null) pos = new int[]{x, h, z};
				}
				if (pos == null) continue;
				Entity e = BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse(g.id)).create(s.level);
				if (!(e instanceof Mob m)) continue;
				m.moveTo(pos[0] + 0.5, pos[1], pos[2] + 0.5, r.nextFloat() * 360f, 0f);
				m.addTag("airain_vague");
				m.setPersistenceRequired();
				if (s.vague == VAGUE_FORCE) m.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, MobEffectInstance.INFINITE_DURATION, 0, false, false));
				if (!s.level.addFreshEntity(m)) {
					com.mojang.logging.LogUtils.getLogger().warn("[balise] invocation refusée : {} en {} {} {}", g.id, pos[0], pos[1], pos[2]);
					continue;
				}
				s.suivi.add(m);
				total++;
			}
		}
		s.total = total;
		if (!s.orage) { orage(s, true); s.orage = true; }
		s.etat = Etat.COMBAT;
		s.duree = 0;
		if (total == 0) { fin(s.cle, "airain.balise.pas_de_sol"); return; }
		silence(s);
		son(s, SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 64f, 0.8f);
		Component t = Component.translatable("airain.balise.vague", String.valueOf(s.vague)).withStyle(ChatFormatting.RED);
		for (ServerPlayer p : s.qui()) p.connection.send(new ClientboundSetActionBarTextPacket(t));
		barre(s, "airain.balise.barre", s.vague, total, total);
	}

	static ItemStack pile(String id, int n) { return Echo.pile(id, n); }

	static void victoire(Session s) {
		MinecraftServer srv = s.level.getServer();
		int victoires = lire(srv, s.cle, "victoires", 0) + 1;
		ecrire(srv, s.cle, "victoires", victoires);
		fr.chatmort.airain.chronique.Chronique.noter(srv, "airain.chronique.j.assaut", String.valueOf(victoires));
		RandomSource r = s.level.random;
		int poids = 0;
		for (Rare x : RARES) poids += x.poids;
		for (ServerPlayer p : s.qui()) {
			DonneesPack.etape(p, "airain_assaut");
			Echo.donner(p, pile("numismatics:cog", Math.min(1 + victoires, 6)));
			// un objet rare garanti, et une chance d'en avoir un second
			int tirages = r.nextDouble() < 0.5 ? 2 : 1;
			for (int t = 0; t < tirages; t++) {
				double v = r.nextDouble() * poids;
				for (Rare x : RARES) { v -= x.poids; if (v <= 0) { Echo.donner(p, pile(x.id, x.nombre)); break; } }
			}
		}
		son(s, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 64f, 1f);
		fin(s.cle, "airain.balise.victoire");
	}

	// ---------- clic droit sur la balise ----------
	static void clic(PlayerInteractEvent.RightClickBlock e) {
		if (!(e.getLevel() instanceof ServerLevel l) || e.getHand() != InteractionHand.MAIN_HAND) return;
		BlockState st = l.getBlockState(e.getPos());
		if (!balise(st)) return;
		Player p = e.getEntity();
		if (fr.chatmort.airain.Sacre.plaque(p.getMainHandItem())) return;   // la plaque sacrée consacre la tour (BaliseBlock)
		e.setCanceled(true);
		BlockPos c = coeur(st, e.getPos());
		String cle = cle(l, c);
		MinecraftServer srv = l.getServer();
		boolean accroupi = p.isShiftKeyDown();
		if (SESSIONS.containsKey(cle)) {
			if (accroupi) fin(cle, "airain.balise.abandon");
			else p.displayClientMessage(Component.translatable("airain.balise.en_cours").withStyle(ChatFormatting.GOLD), true);
			return;
		}
		int rayon = lire(srv, cle, "rayon", 64);
		if (accroupi) {
			int i = 0;
			for (int k = 0; k < RAYONS.length; k++) if (RAYONS[k] == rayon) i = k;
			rayon = RAYONS[(i + 1) % RAYONS.length];
			ecrire(srv, cle, "rayon", rayon);
			p.displayClientMessage(Component.translatable("airain.balise.rayon", String.valueOf(rayon)).withStyle(ChatFormatting.GOLD), true);
			APERCUS.put(cle, new Apercu(l, c, rayon, new int[]{6}));
			return;
		}
		int victoires = lire(srv, cle, "victoires", 0);
		Session s = new Session();
		s.cle = cle; s.level = l; s.pos = c; s.rayon = rayon;
		s.facteur = (1 + 0.25 * Math.min(victoires, 4)) * (s.qui().size() >= 2 ? 1.5 : 1);
		s.barre = new ServerBossEvent(Component.empty(), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_10);
		SESSIONS.put(cle, s);
		APERCUS.remove(cle);
		dire(s, Component.translatable("airain.balise.appel").withStyle(ChatFormatting.RED, ChatFormatting.ITALIC));
		alerte(s, true);
		barre(s, "airain.balise.compte", s.attente, 0, COMPTE);
	}

	static void casse(BlockEvent.BreakEvent e) {
		if (!(e.getLevel() instanceof ServerLevel l) || !balise(e.getState())) return;
		String cle = cle(l, coeur(e.getState(), e.getPos()));
		APERCUS.remove(cle);
		if (SESSIONS.containsKey(cle)) fin(cle, "airain.balise.abandon");
	}

	// ---------- chaque seconde ----------
	static void tick(ServerTickEvent.Post e) {
		if (e.getServer().getTickCount() % 20 != 0) return;
		for (Iterator<Map.Entry<String, Apercu>> it = APERCUS.entrySet().iterator(); it.hasNext(); ) {
			Apercu a = it.next().getValue();
			cercle(a.level, a.pos, a.rayon);
			if (--a.reste[0] <= 0) it.remove();
		}
		for (Session s : new ArrayList<>(SESSIONS.values())) seconde(s);
	}

	static void seconde(Session s) {
		RandomSource r = s.level.random;
		// tout le monde est mort ou parti : la vague en cours est retirée, elle recommencera
		if (s.qui().isEmpty()) {
			if (s.etat == Etat.COMBAT) vider(s);
			if (s.etat != Etat.ABSENCE) { s.etat = Etat.ABSENCE; s.absence = 0; }
			if (++s.absence >= ATTENTE_MAX) fin(s.cle, null);
			return;
		}
		if (s.etat == Etat.ABSENCE) {
			s.etat = Etat.REPIT;
			s.attente = REPIT;
			dire(s, Component.translatable("airain.balise.reprise", String.valueOf(s.vague)).withStyle(ChatFormatting.GOLD));
		}
		if (s.etat == Etat.COMPTE || s.etat == Etat.REPIT) {
			boolean compte = s.etat == Etat.COMPTE;
			if (compte) cercle(s.level, s.pos, s.rayon);
			s.attente--;
			if (compte) son(s, SoundEvents.NOTE_BLOCK_BASEDRUM.value(), SoundSource.BLOCKS, 2f, 0.6f);
			if ((compte || s.attente <= SIRENE) && s.attente > 0 && s.attente % 4 == 0) {
				Vec3 c = s.centre();   // la sirène des haut-parleurs
				son(s, SoundEvents.GOAT_HORN_SOUND_VARIANTS.get(6).value(), SoundSource.BLOCKS, c.x, c.y + 5, c.z, 4f, 0.55f);
			} else {
				if (s.attente % 6 == 0) rumeur(s, r);
				if (s.attente <= 10 && s.attente > 0) son(s, SoundEvents.WARDEN_HEARTBEAT, SoundSource.AMBIENT, 0.6f + (10 - s.attente) * 0.08f, 1f);
			}
			int max = compte ? COMPTE : REPIT;
			barre(s, compte ? "airain.balise.compte" : "airain.balise.repit", s.vague, max - s.attente, max);
			if (s.attente <= 0) lancer(s);
			return;
		}
		// combat
		s.duree++;
		int restants = (int) s.suivi.stream().filter(m -> !m.isRemoved() && m.isAlive()).count();
		barre(s, "airain.balise.barre", s.vague, restants, s.total);
		if (s.duree == LUEUR)
			for (Mob m : s.suivi) if (m.isAlive()) m.addEffect(new MobEffectInstance(MobEffects.GLOWING, MobEffectInstance.INFINITE_DURATION, 0, false, false));
		if (restants > 0) return;
		// vague vidée dans les toutes premières secondes : les ennemis ont disparu, ce n'est pas une victoire (on le note)
		if (s.duree <= 3) {
			var log = com.mojang.logging.LogUtils.getLogger();
			log.warn("[balise] vague {} : {} ennemis, plus aucun après {} s ({} {})", s.vague, s.total, s.duree, s.level.dimension().location(), s.pos);
			for (Mob m : s.suivi) log.warn("[balise]   {} en {} : retirée ({}), vie {}", m.getType(), m.blockPosition(), m.getRemovalReason(), m.getHealth());
			fin(s.cle, "airain.balise.disparus");
			return;
		}
		if (s.vague >= VAGUES.length) { victoire(s); return; }
		for (ServerPlayer p : s.qui()) Echo.donner(p, pile("numismatics:sprocket", s.vague));
		dire(s, Component.translatable("airain.balise.vague_ok", String.valueOf(s.vague), String.valueOf(REPIT)).withStyle(ChatFormatting.GOLD));
		s.vague++;
		s.etat = Etat.REPIT;
		s.attente = REPIT;
	}
}
