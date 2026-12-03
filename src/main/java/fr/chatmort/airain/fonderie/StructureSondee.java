package fr.chatmort.airain.fonderie;

import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import fr.chatmort.airain.AirainMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.structures.JigsawStructure;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 1.85 : un avant-poste ou une cité ne s'installe que sur un plateau.
 * Le type sonde le relief autour du centre (grille de 5 × 5 points) puis délègue à l'assemblage habituel (blocs puzzle).
 * Refusé : trop de dénivelé, de l'eau sous le site, ou un sol au niveau de la mer ou plus bas.
 */
public final class StructureSondee {
	private StructureSondee() {}

	// ------------------------------------------------------------------ enregistrement
	public static final DeferredRegister<StructureType<?>> TYPES = DeferredRegister.create(Registries.STRUCTURE_TYPE, AirainMod.ID);
	public static final DeferredHolder<StructureType<?>, StructureType<Sondee>> TYPE = TYPES.register("sondee", () -> () -> Sondee.CODEC);

	public static void charger(IEventBus bus) { TYPES.register(bus); }

	// ------------------------------------------------------------------ la structure : relief sondé, puis assemblage ordinaire
	public static class Sondee extends Structure {
		public static final MapCodec<Sondee> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(settingsCodec(i),
			Codec.INT.fieldOf("portee").forGetter(s -> s.portee),
			Codec.INT.fieldOf("pente").forGetter(s -> s.pente),
			JigsawStructure.CODEC.codec().fieldOf("jigsaw").forGetter(s -> s.assemblage)).apply(i, Sondee::new));
		final int portee, pente;
		final JigsawStructure assemblage;

		public Sondee(StructureSettings s, int portee, int pente, JigsawStructure assemblage) {
			super(s); this.portee = portee; this.pente = pente; this.assemblage = assemblage;
		}

		@Override
		protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
			ChunkPos c = ctx.chunkPos();
			int x0 = c.getMiddleBlockX(), z0 = c.getMiddleBlockZ();
			ChunkGenerator g = ctx.chunkGenerator();
			int min = Integer.MAX_VALUE, max = Integer.MIN_VALUE;
			// 25 points de sonde, du centre jusqu'à « portee » blocs de chaque côté
			for (int i = -2; i <= 2; i++)
				for (int j = -2; j <= 2; j++) {
					int x = x0 + i * portee / 2, z = z0 + j * portee / 2;
					int sol = g.getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState());
					min = Math.min(min, sol); max = Math.max(max, sol);
					// de l'eau sous l'un des 9 points principaux (centre, milieux des bords, coins) : pas de site
					if ((Math.abs(i) != 1 && Math.abs(j) != 1)
						&& sol - g.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, ctx.heightAccessor(), ctx.randomState()) > 2)
						return Optional.empty();
				}
			if (max - min > pente) return Optional.empty();
			// le centre doit être au-dessus de la mer
			int centre = g.getBaseHeight(x0, z0, Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState());
			if (centre <= g.getSeaLevel()) return Optional.empty();
			return assemblage.findValidGenerationPoint(ctx);
		}

		@Override public StructureType<?> type() { return TYPE.get(); }
	}
}
