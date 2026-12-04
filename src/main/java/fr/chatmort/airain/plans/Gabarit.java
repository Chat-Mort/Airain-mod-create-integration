package fr.chatmort.airain.plans;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.packs.resources.Resource;

/**
 * Le gabarit d'une machine : son schéma (data/airain/plans/id.nbt, le même fichier que celui du canon à schémas),
 * lu une fois. Seuls les blocs comptent (pas l'air) ; la position et l'orientation du cœur servent de repère.
 */
public final class Gabarit {
	/** Une case du schéma : position dans le schéma, nom du bloc (patine et cire retirées), bloc posé juste dessous. */
	public record Case(BlockPos pos, String nom, String dessous) {}

	public final List<Case> cases;
	public final BlockPos coeur;
	public final Direction face;

	private Gabarit(List<Case> cases, BlockPos coeur, Direction face) { this.cases = cases; this.coeur = coeur; this.face = face; }

	private static final Map<Machine, Gabarit> CACHE = new EnumMap<>(Machine.class);

	/** Le gabarit de la machine, ou null si le fichier manque (journal d'erreur une seule fois). */
	public static synchronized Gabarit de(ServerLevel level, Machine m) {
		if (CACHE.containsKey(m)) return CACHE.get(m);
		Gabarit g = null;
		try {
			Optional<Resource> r = level.getServer().getResourceManager().getResource(ResourceLocation.fromNamespaceAndPath("airain", "plans/" + m.id + ".nbt"));
			if (r.isPresent()) try (InputStream in = r.get().open()) { g = lire(NbtIo.readCompressed(in, NbtAccounter.unlimitedHeap()), m); }
		} catch (Exception e) {
			org.slf4j.LoggerFactory.getLogger("airain").error("Plan impérial illisible : " + m.id, e);
		}
		CACHE.put(m, g);
		return g;
	}

	private static Gabarit lire(CompoundTag t, Machine m) {
		ListTag pal = t.getList("palette", Tag.TAG_COMPOUND);
		String[] noms = new String[pal.size()];
		Direction[] faces = new Direction[pal.size()];
		for (int i = 0; i < pal.size(); i++) {
			CompoundTag e = pal.getCompound(i);
			noms[i] = e.getString("Name");
			Direction d = Direction.byName(e.getCompound("Properties").getString("facing"));
			faces[i] = d == null ? Direction.NORTH : d;
		}
		Map<BlockPos, String> tout = new java.util.HashMap<>();
		BlockPos coeur = BlockPos.ZERO; Direction face = Direction.NORTH;
		ListTag blocs = t.getList("blocks", Tag.TAG_COMPOUND);
		for (int i = 0; i < blocs.size(); i++) {
			CompoundTag b = blocs.getCompound(i);
			ListTag p = b.getList("pos", Tag.TAG_INT);
			BlockPos pos = new BlockPos(p.getInt(0), p.getInt(1), p.getInt(2));
			int s = b.getInt("state");
			String nom = noms[s];
			if (nom.equals("minecraft:air") || nom.equals("minecraft:structure_void")) continue;
			if (nom.equals("airain:" + m.coeur())) { coeur = pos; face = faces[s]; }
			tout.put(pos, normal(nom));
		}
		List<Case> cases = new ArrayList<>();
		for (var e : tout.entrySet()) cases.add(new Case(e.getKey(), e.getValue(), tout.getOrDefault(e.getKey().below(), "")));
		return new Gabarit(cases, coeur, face);
	}

	/** Nom comparable : l'airain qui a pris sa patine ou sa cire reste le même bloc pour la machine. */
	public static String normal(String nom) {
		if (!nom.startsWith("airain:")) return nom;
		String c = nom.substring(7);
		boolean change = true;
		while (change) {
			change = false;
			for (String p : new String[]{"waxed_", "exposed_", "weathered_", "oxidized_"})
				if (c.startsWith(p)) { c = c.substring(p.length()); change = true; }
		}
		return "airain:" + c;
	}
}
