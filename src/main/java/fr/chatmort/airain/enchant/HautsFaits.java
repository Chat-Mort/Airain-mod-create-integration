package fr.chatmort.airain.enchant;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import fr.chatmort.airain.AirainMod;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * 1.81 : compteur de hauts faits. Une arme, un outil, une pièce d'armure ou un bouclier se souvient de ce qu'il a vécu :
 * créatures vaincues, boss abattus, blocs extraits, dégâts amortis, coups parés, boss affrontés. Passé certains seuils,
 * l'objet gagne un titre (« Centurion », « Brise-Colosse », « Régicide »...) affiché sous son nom, et son porteur
 * l'apprend sur le moment. Tout est rangé dans un composant de l'objet : il suit l'objet partout (coffres, enclume, banc).
 */
public final class HautsFaits {
	private HautsFaits() {}

	// ------------------------------------------------------------------ données portées par l'objet

	/**
	 * Ce que l'objet a vécu. Les dégâts amortis sont en dixièmes de point de vie (un cœur = 20).
	 * {@code tues} : identifiants des boss abattus ou affrontés, sans doublon, dans l'ordre (16 au plus).
	 */
	public record Faits(int victimes, int boss, int blocs, int minerais, int amortis, int pares, int affrontes, boolean regicide, List<String> tues) {
		public static final Faits VIDE = new Faits(0, 0, 0, 0, 0, 0, 0, false, List.of());

		public static final Codec<Faits> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.INT.optionalFieldOf("kills", 0).forGetter(Faits::victimes),
			Codec.INT.optionalFieldOf("bosses", 0).forGetter(Faits::boss),
			Codec.INT.optionalFieldOf("blocks", 0).forGetter(Faits::blocs),
			Codec.INT.optionalFieldOf("ores", 0).forGetter(Faits::minerais),
			Codec.INT.optionalFieldOf("absorbed", 0).forGetter(Faits::amortis),
			Codec.INT.optionalFieldOf("parried", 0).forGetter(Faits::pares),
			Codec.INT.optionalFieldOf("faced", 0).forGetter(Faits::affrontes),
			Codec.BOOL.optionalFieldOf("regicide", false).forGetter(Faits::regicide),
			Codec.STRING.listOf().optionalFieldOf("slain", List.of()).forGetter(Faits::tues)
		).apply(i, Faits::new));

		boolean vide() { return victimes == 0 && boss == 0 && blocs == 0 && amortis == 0 && pares == 0 && affrontes == 0 && !regicide; }

		/** Ajoute un boss à la liste (sans doublon, 16 au plus). */
		List<String> avec(String id) {
			if (id == null || tues.contains(id) || tues.size() >= 16) return tues;
			List<String> l = new ArrayList<>(tues);
			l.add(id);
			return List.copyOf(l);
		}
	}

	public static final DeferredHolder<DataComponentType<?>, DataComponentType<Faits>> FAITS = Reflets.COMPOSANTS.register("feats",
		() -> DataComponentType.<Faits>builder().persistent(Faits.CODEC).networkSynchronized(ByteBufCodecs.fromCodec(Faits.CODEC)).build());

	/** Les boss reconnus (tag du mod, que le pack peut compléter ; il inclut #c:bosses). */
	public static final TagKey<EntityType<?>> BOSS = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath(AirainMod.ID, "feats/bosses"));
	/** L'Empereur (même identifiant que pour le choix final). */
	private static final ResourceLocation EMPEREUR = ResourceLocation.fromNamespaceAndPath("cataclysm", "the_harbinger");

	public static Faits de(ItemStack s) { return s.getOrDefault(FAITS.get(), Faits.VIDE); }

	/** Seuls les objets qui s'usent (armes, outils, armures, boucliers) tiennent le compte. */
	private static boolean compte(ItemStack s) { return !s.isEmpty() && s.isDamageableItem(); }

	// ------------------------------------------------------------------ titres

	/** Un titre : sa clé de traduction et son rang (1 à 6, qui donne sa couleur). */
	public record Titre(String cle, int rang) {}

	/** Échelles de titres : seuil, clé, rang. La plus haute atteinte, toutes échelles confondues, donne le titre. */
	private static final int[] SEUILS_VICTIMES = {25, 150, 500, 1500, 5000};
	private static final String[] TITRES_VICTIMES = {"sentinel", "legionary", "centurion", "tribune", "legate"};
	private static final int[] SEUILS_BOSS = {1, 3, 6};
	private static final String[] TITRES_BOSS = {"colossus_breaker", "bane_of_titans", "hand_of_the_empire"};
	private static final int[] SEUILS_BLOCS = {1000, 5000, 20000, 75000};
	private static final String[] TITRES_BLOCS = {"navvy", "sapper", "borer", "tunneler"};
	/** En dixièmes de point : 50 cœurs, 250, 1 000, 4 000. */
	private static final int[] SEUILS_AMORTIS = {1000, 5000, 20000, 80000};
	private static final String[] TITRES_AMORTIS = {"guard", "bulwark", "bastion", "citadel"};

	/** Rang d'une échelle : les boss commencent au rang 3, les autres au rang 1. */
	private static int palier(int valeur, int[] seuils) {
		int n = 0;
		while (n < seuils.length && valeur >= seuils[n]) n++;
		return n;
	}

	public static Titre titre(Faits f) {
		if (f.regicide()) return new Titre("regicide", 6);
		Titre t = null;
		int b = palier(f.boss(), SEUILS_BOSS);
		if (b > 0) t = new Titre(TITRES_BOSS[b - 1], b + 2);
		int v = palier(f.victimes(), SEUILS_VICTIMES);
		if (v > 0 && (t == null || v > t.rang())) t = new Titre(TITRES_VICTIMES[v - 1], v);
		int o = palier(f.blocs(), SEUILS_BLOCS);
		if (o > 0 && (t == null || o > t.rang())) t = new Titre(TITRES_BLOCS[o - 1], o);
		int a = palier(f.amortis() + f.affrontes() * 2000, SEUILS_AMORTIS);   // un boss affronté vaut 10 cœurs encaissés
		if (a > 0 && (t == null || a > t.rang())) t = new Titre(TITRES_AMORTIS[a - 1], a);
		return t;
	}

	/** Prochain titre de l'échelle principale de l'objet : clé, seuil, valeur actuelle (null s'il n'y en a plus). */
	private record Prochain(String cle, int seuil, int valeur, String unite) {}

	private static Prochain prochain(Faits f) {
		if (f.regicide()) return null;
		// l'échelle « principale » est celle où l'objet a le plus avancé, relativement à son prochain seuil
		Prochain meilleur = null;
		double avance = -1;
		Object[][] echelles = {
			{SEUILS_VICTIMES, TITRES_VICTIMES, f.victimes(), "kills"},
			{SEUILS_BLOCS, TITRES_BLOCS, f.blocs(), "blocks"},
			{SEUILS_AMORTIS, TITRES_AMORTIS, f.amortis() + f.affrontes() * 2000, "absorbed"}};
		for (Object[] e : echelles) {
			int[] s = (int[]) e[0];
			int val = (Integer) e[2];
			int n = palier(val, s);
			if (val == 0 || n >= s.length) continue;
			double r = (double) val / s[n];
			if (r > avance) { avance = r; meilleur = new Prochain(((String[]) e[1])[n], s[n], val, (String) e[3]); }
		}
		return meilleur;
	}

	// ------------------------------------------------------------------ mise à jour, et annonce d'un nouveau titre

	/** Modifie les faits de l'objet ; si son titre monte, le porteur l'apprend (message au-dessus de la barre, son). */
	private static void noter(ServerPlayer p, ItemStack s, java.util.function.UnaryOperator<Faits> f) {
		if (!compte(s)) return;
		Faits avant = de(s), apres = f.apply(avant);
		if (apres.equals(avant)) return;
		s.set(FAITS.get(), apres);
		Titre t0 = titre(avant), t1 = titre(apres);
		if (t1 == null || (t0 != null && t0.cle().equals(t1.cle())) || (t0 != null && t1.rang() < t0.rang())) return;
		if (p == null) return;
		p.displayClientMessage(Component.translatable("airain.feats.earned", s.getHoverName(), nomTitre(t1, false)), true);
		// rang 4 et plus : fanfare des défis ; sinon le tintement de la montée de niveau, en plus discret
		if (t1.rang() >= 4) p.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.6f, 1f);
		else p.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.5f, 1.4f);
	}

	// ------------------------------------------------------------------ événements serveur

	/** Joueurs qui ont frappé chaque boss en vie (identifiant de l'entité → joueurs). Vidé à l'arrêt du serveur. */
	private static final Map<UUID, Set<UUID>> COMBATTANTS = new HashMap<>();

	/** Un joueur frappe un boss : il comptera parmi ceux qui l'ont abattu. */
	public static void coup(LivingIncomingDamageEvent e) {
		if (e.getEntity().level().isClientSide() || !e.getEntity().getType().is(BOSS)) return;
		if (e.getSource().getEntity() instanceof ServerPlayer p)
			COMBATTANTS.computeIfAbsent(e.getEntity().getUUID(), k -> new HashSet<>()).add(p.getUUID());
	}

	/** L'arme qui a porté le coup : la main pour un coup direct, le trident lancé lui-même, l'arc ou l'arbalète tenu pour une flèche. */
	private static ItemStack arme(ServerPlayer p, net.minecraft.world.entity.Entity direct) {
		if (direct == p) return p.getMainHandItem();
		if (direct instanceof ThrownTrident t) return t.getWeaponItem();
		if (direct instanceof AbstractArrow a) {
			ItemStack tir = a.getWeaponItem();
			for (ItemStack s : new ItemStack[] {p.getMainHandItem(), p.getOffhandItem()})
				if (s.getItem() instanceof ProjectileWeaponItem && (tir == null || tir.is(s.getItem()))) return s;
		}
		return ItemStack.EMPTY;
	}

	public static void mort(LivingDeathEvent e) {
		if (e.isCanceled()) return;
		LivingEntity victime = e.getEntity();
		if (victime.level().isClientSide() || victime instanceof Player || victime instanceof ArmorStand) return;
		boolean boss = victime.getType().is(BOSS);
		String id = BuiltInRegistries.ENTITY_TYPE.getKey(victime.getType()).toString();
		boolean empereur = BuiltInRegistries.ENTITY_TYPE.getKey(victime.getType()).equals(EMPEREUR);
		Set<UUID> combattants = COMBATTANTS.remove(victime.getUUID());

		ServerPlayer tueur = e.getSource().getEntity() instanceof ServerPlayer p ? p : null;
		if (tueur != null) {
			ItemStack arme = arme(tueur, e.getSource().getDirectEntity());
			noter(tueur, arme, f -> new Faits(f.victimes() + 1, f.boss() + (boss ? 1 : 0), f.blocs(), f.minerais(), f.amortis(), f.pares(),
				f.affrontes(), f.regicide() || empereur, boss ? f.avec(id) : f.tues()));
		}
		if (!boss || !(victime.level() instanceof net.minecraft.server.level.ServerLevel sl)) return;

		// boss : les autres joueurs qui l'ont frappé comptent aussi le boss sur l'arme qu'ils tiennent (on joue ensemble)
		for (ServerPlayer p : sl.players()) {
			boolean frappe = combattants != null && combattants.contains(p.getUUID());
			if (frappe && p != tueur)
				noter(p, p.getMainHandItem(), f -> new Faits(f.victimes(), f.boss() + 1, f.blocs(), f.minerais(), f.amortis(), f.pares(),
					f.affrontes(), f.regicide() || empereur, f.avec(id)));
			// l'armure de tous ceux qui étaient là (frappé, ou à 48 blocs) se souvient de l'avoir affronté
			if (frappe || p.distanceToSqr(victime) < 48 * 48)
				for (EquipmentSlot slot : EquipmentSlot.values())
					if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR)
						noter(p, p.getItemBySlot(slot), f -> new Faits(f.victimes(), f.boss(), f.blocs(), f.minerais(), f.amortis(), f.pares(),
							f.affrontes() + 1, f.regicide(), f.avec(id)));
		}
	}

	/** Bloc cassé : compté sur l'outil en main (le marteau-pilon compte chaque bloc de sa zone). */
	public static void bloc(BlockEvent.BreakEvent e) {
		if (e.isCanceled() || !(e.getPlayer() instanceof ServerPlayer p)) return;
		if (e.getState().getDestroySpeed(e.getLevel(), e.getPos()) <= 0) return;   // herbes, fleurs, torches : rien à extraire
		boolean minerai = e.getState().is(Tags.Blocks.ORES);
		noter(p, p.getMainHandItem(), f -> new Faits(f.victimes(), f.boss(), f.blocs() + 1, f.minerais() + (minerai ? 1 : 0), f.amortis(),
			f.pares(), f.affrontes(), f.regicide(), f.tues()));
	}

	/** Dégâts encaissés par un joueur : la part arrêtée par l'armure est répartie sur les pièces portées. */
	public static void degats(LivingDamageEvent.Post e) {
		if (!(e.getEntity() instanceof ServerPlayer p)) return;
		float arrete = e.getReduction(DamageContainer.Reduction.ARMOR);
		if (arrete <= 0) return;
		List<ItemStack> pieces = new ArrayList<>();
		for (EquipmentSlot slot : EquipmentSlot.values())
			if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR && compte(p.getItemBySlot(slot))) pieces.add(p.getItemBySlot(slot));
		if (pieces.isEmpty()) return;
		int part = Math.max(1, Math.round(arrete * 10 / pieces.size()));
		for (ItemStack s : pieces)
			noter(p, s, f -> new Faits(f.victimes(), f.boss(), f.blocs(), f.minerais(), f.amortis() + part, f.pares(), f.affrontes(),
				f.regicide(), f.tues()));
	}

	/** Coup paré au bouclier : un coup de plus, et les dégâts arrêtés comptent comme amortis. */
	public static void parade(LivingShieldBlockEvent e) {
		if (!e.getBlocked() || !(e.getEntity() instanceof ServerPlayer p)) return;
		ItemStack bouclier = p.getUseItem();
		int part = Math.max(0, Math.round(e.getBlockedDamage() * 10));
		noter(p, bouclier, f -> new Faits(f.victimes(), f.boss(), f.blocs(), f.minerais(), f.amortis() + part, f.pares() + 1, f.affrontes(),
			f.regicide(), f.tues()));
	}

	public static void arret(ServerStoppedEvent e) { COMBATTANTS.clear(); }

	/** Banc d'entretien : deux objets identiques fondus en un additionnent leurs hauts faits. */
	public static void fusionner(ItemStack dans, ItemStack autre) {
		Faits a = de(dans), b = de(autre);
		if (b.vide()) return;
		List<String> tues = a.tues();
		for (String id : b.tues()) tues = new Faits(0, 0, 0, 0, 0, 0, 0, false, tues).avec(id);
		dans.set(FAITS.get(), new Faits(a.victimes() + b.victimes(), a.boss() + b.boss(), a.blocs() + b.blocs(), a.minerais() + b.minerais(),
			a.amortis() + b.amortis(), a.pares() + b.pares(), a.affrontes() + b.affrontes(), a.regicide() || b.regicide(), tues));
	}

	// ------------------------------------------------------------------ bulle d'aide

	/** Couleurs des rangs : airain terni, airain neuf, or, cramoisi oxydé, pourpre impérial ; le régicide est animé. */
	private static final int[] COULEURS = {0xB08E5E, 0xD8A95E, 0xF0CC6E, 0xE0553F, 0xC27BEA};
	private static final ResourceLocation POLICE = ResourceLocation.fromNamespaceAndPath(AirainMod.ID, "imperiale");
	private static final ResourceLocation ICONES = ResourceLocation.fromNamespaceAndPath(AirainMod.ID, "feats");

	/** Icône de la police des hauts faits (couleurs gardées : texte blanc). */
	private static MutableComponent icone(int n) {
		return Component.literal(String.valueOf((char) (0xE100 + n))).withStyle(Style.EMPTY.withFont(ICONES).withColor(0xFFFFFF).withItalic(false));
	}

	/** « Centurion » en police impériale, à la couleur de son rang ; le régicide passe du cramoisi à l'or avec un éclat. */
	public static MutableComponent nomTitre(Titre t, boolean anime) {
		Style base = Style.EMPTY.withFont(POLICE).withItalic(false);
		// côté serveur (message d'annonce), la traduction se fait chez le joueur : composant traduisible
		if (t.rang() < 6 || !anime) return Component.literal("« ").append(Component.translatable("airain.feats.title." + t.cle())).append(" »")
			.withStyle(base.withColor(t.rang() >= 6 ? 0xF0CC6E : COULEURS[t.rang() - 1]));
		String texte = "« " + Language.getInstance().getOrDefault("airain.feats.title." + t.cle()) + " »";
		int[] lettres = texte.codePoints().toArray();
		double temps = (net.minecraft.Util.getMillis() % 3200L) / 3200.0;
		double eclat = temps * 1.6 * (lettres.length + 6) - 3;
		MutableComponent m = Component.empty();
		for (int i = 0; i < lettres.length; i++) {
			// vague cramoisi → or le long du titre, puis un éclat blanc qui balaie (comme les noms à reflet)
			double u = 0.5 + 0.5 * Math.sin((i * 0.45 - temps * 2 * Math.PI));
			double r = 0xE0 + (0xF0 - 0xE0) * u, g = 0x55 + (0xCC - 0x55) * u, b = 0x3F + (0x6E - 0x3F) * u;
			double e = Math.max(0, 1 - Math.abs(i - eclat) / 1.6) * .7;
			int rgb = (int) (r + (255 - r) * e) << 16 | (int) (g + (255 - g) * e) << 8 | (int) (b + (255 - b) * e);
			m.append(Component.literal(new String(Character.toChars(lettres[i]))).withStyle(base.withColor(TextColor.fromRgb(rgb))));
		}
		return m;
	}

	/** 12 450 (français) ou 12,450 (anglais) : le séparateur vient du fichier de langue. */
	private static String nombre(int n) {
		String sep = Language.getInstance().getOrDefault("airain.feats.sep", ",");
		String s = Integer.toString(n);
		StringBuilder b = new StringBuilder();
		for (int i = 0; i < s.length(); i++) {
			if (i > 0 && (s.length() - i) % 3 == 0) b.append(sep);
			b.append(s.charAt(i));
		}
		return b.toString();
	}

	/** Dégâts amortis en cœurs (dixièmes de point → cœurs, une décimale sous 10 cœurs). */
	private static String coeurs(int dixiemes) {
		double c = dixiemes / 20.0;
		return c < 10 ? String.format(java.util.Locale.ROOT, "%.1f", c).replace(".", Language.getInstance().getOrDefault("airain.feats.dec", ".")) : nombre((int) c);
	}

	private static MutableComponent ligne(int icone, String cle, Object... args) {
		return Component.literal(" ").append(icone(icone)).append(" ").append(Component.translatable(cle, args).withStyle(ChatFormatting.GRAY));
	}

	/** Titre sous le nom ; en bas, le registre des hauts faits (Maj : liste des boss et prochain titre). */
	public static void infobulle(ItemTooltipEvent e) {
		ItemStack s = e.getItemStack();
		Faits f = s.get(FAITS.get());
		if (f == null || f.vide()) return;
		List<Component> l = e.getToolTip();
		Titre t = titre(f);
		if (t != null && !l.isEmpty()) l.add(1, nomTitre(t, true));

		l.add(Component.translatable("airain.feats.header").withStyle(Style.EMPTY.withColor(0xD8A95E)));
		if (f.regicide()) l.add(ligne(6, "airain.feats.regicide"));
		if (f.victimes() > 0) l.add(ligne(0, f.victimes() == 1 ? "airain.feats.kills.one" : "airain.feats.kills", nombre(f.victimes())));
		if (f.boss() > 0) l.add(ligne(1, f.boss() == 1 ? "airain.feats.bosses.one" : "airain.feats.bosses", nombre(f.boss())));
		if (f.blocs() > 0) l.add(f.minerais() > 0
			? ligne(2, "airain.feats.blocks.ores", nombre(f.blocs()), nombre(f.minerais()))
			: ligne(2, "airain.feats.blocks", nombre(f.blocs())));
		if (f.amortis() > 0) l.add(ligne(3, "airain.feats.absorbed", coeurs(f.amortis())));
		if (f.pares() > 0) l.add(ligne(4, f.pares() == 1 ? "airain.feats.parried.one" : "airain.feats.parried", nombre(f.pares())));
		if (f.affrontes() > 0) l.add(ligne(5, f.affrontes() == 1 ? "airain.feats.faced.one" : "airain.feats.faced", nombre(f.affrontes())));

		if (!maj()) {
			l.add(Component.translatable("airain.feats.more").withStyle(ChatFormatting.DARK_GRAY));
			return;
		}
		// Maj : les boss par leur nom, puis le prochain titre et ce qu'il manque
		if (!f.tues().isEmpty()) {
			MutableComponent noms = Component.empty();
			for (int i = 0; i < f.tues().size(); i++) {
				if (i > 0) noms.append(", ");
				EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse(f.tues().get(i)));
				noms.append(type.getDescription());
			}
			l.add(Component.literal("   ").append(Component.translatable("airain.feats.slain", noms)).withStyle(ChatFormatting.DARK_GRAY));
		}
		Prochain n = prochain(f);
		if (n != null) {
			String reste = n.unite().equals("absorbed") ? coeurs(n.seuil() - n.valeur()) : nombre(n.seuil() - n.valeur());
			l.add(Component.translatable("airain.feats.next." + n.unite(),
				Component.literal(Language.getInstance().getOrDefault("airain.feats.title." + n.cle())).withStyle(Style.EMPTY.withColor(0xD8A95E)),
				reste).withStyle(ChatFormatting.DARK_GRAY));
		}
	}

	/** Maj enfoncée (côté client seulement : la bulle d'aide ne s'affiche que là). */
	private static boolean maj() {
		return net.neoforged.fml.loading.FMLEnvironment.dist.isClient() && HautsFaitsClient.maj();
	}

	public static void charger(IEventBus bus) {
		NeoForge.EVENT_BUS.addListener(HautsFaits::coup);
		NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, HautsFaits::mort);
		NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, HautsFaits::bloc);
		NeoForge.EVENT_BUS.addListener(HautsFaits::degats);
		NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, HautsFaits::parade);
		NeoForge.EVENT_BUS.addListener(HautsFaits::arret);
		// après l'affûtage du banc, pour que le titre reste juste sous le nom
		NeoForge.EVENT_BUS.addListener(EventPriority.LOW, HautsFaits::infobulle);
	}
}
