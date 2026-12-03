package fr.chatmort.airain.fonderie;

import java.util.List;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import fr.chatmort.airain.AirainMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.TemplateStructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorList;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 1.84 : ruine posée d'un seul gabarit (.nbt), tournée pour pointer vers la structure la plus proche d'un ensemble.
 * Sert à la conduite rompue : elle file vers la cité mécanique la plus proche, on peut la suivre.
 * La cité visée est celle que l'ensemble placerait dans les régions voisines, si le biome là-bas lui convient.
 */
public final class RuineOrientee {
	private RuineOrientee() {}

	// ------------------------------------------------------------------ enregistrement
	public static final DeferredRegister<StructureType<?>> TYPES = DeferredRegister.create(Registries.STRUCTURE_TYPE, AirainMod.ID);
	public static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, AirainMod.ID);
	public static final DeferredHolder<StructureType<?>, StructureType<Orientee>> TYPE = TYPES.register("orientee", () -> () -> Orientee.CODEC);
	public static final DeferredHolder<StructurePieceType, StructurePieceType> PIECE = PIECES.register("orientee",
		() -> (StructurePieceType) Piece::new);

	public static void charger(IEventBus bus) { TYPES.register(bus); PIECES.register(bus); }

	// ------------------------------------------------------------------ la structure
	public static class Orientee extends Structure {
		public static final MapCodec<Orientee> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(settingsCodec(i),
			ResourceLocation.CODEC.listOf().fieldOf("templates").forGetter(o -> o.templates),
			StructureProcessorType.LIST_CODEC.fieldOf("processors").forGetter(o -> o.processors),
			ResourceKey.codec(Registries.STRUCTURE_SET).fieldOf("toward").forGetter(o -> o.vers),
			Codec.INT.fieldOf("offset_y").forGetter(o -> o.decalage)).apply(i, Orientee::new));
		final List<ResourceLocation> templates;
		final Holder<StructureProcessorList> processors;
		final ResourceKey<StructureSet> vers;
		final int decalage;

		public Orientee(StructureSettings s, List<ResourceLocation> templates, Holder<StructureProcessorList> processors, ResourceKey<StructureSet> vers, int decalage) {
			super(s); this.templates = templates; this.processors = processors; this.vers = vers; this.decalage = decalage;
		}

		@Override
		protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
			ChunkPos c = ctx.chunkPos();
			int x = c.getMiddleBlockX(), z = c.getMiddleBlockZ();
			ChunkGenerator g = ctx.chunkGenerator();
			int sol = g.getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState());
			// pas dans l'eau
			if (sol - g.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, ctx.heightAccessor(), ctx.randomState()) > 2) return Optional.empty();
			ResourceLocation gabarit = templates.get(ctx.random().nextInt(templates.size()));
			Rotation rot = rotationVers(ctx, c);
			StructureTemplate t = ctx.structureTemplateManager().getOrCreate(gabarit);
			BoundingBox b = t.getBoundingBox(new StructurePlaceSettings().setRotation(rot), BlockPos.ZERO);
			// le gabarit tourné est centré sur le milieu du chunk
			BlockPos p = new BlockPos(x - (b.minX() + b.maxX()) / 2, sol + decalage, z - (b.minZ() + b.maxZ()) / 2);
			String proc = processors.unwrapKey().map(k -> k.location().toString()).orElse("");
			return Optional.of(new GenerationStub(p, pb -> pb.addPiece(new Piece(ctx.structureTemplateManager(), gabarit, p, rot, processors, proc))));
		}

		/** Le gabarit est bâti le long de x : on le tourne vers la structure visée la plus proche (au hasard si rien n'est trouvé). */
		Rotation rotationVers(GenerationContext ctx, ChunkPos c) {
			var set = ctx.registryAccess().registryOrThrow(Registries.STRUCTURE_SET).getHolder(vers).orElse(null);
			ChunkPos meilleur = null;
			if (set != null && set.value().placement() instanceof RandomSpreadStructurePlacement rsp) {
				int sp = rsp.spacing();
				long d2 = Long.MAX_VALUE;
				for (int i = -1; i <= 1; i++)
					for (int j = -1; j <= 1; j++) {
						ChunkPos cand = rsp.getPotentialStructureChunk(ctx.seed(), c.x + i * sp, c.z + j * sp);
						// le biome au centre de la cité candidate doit convenir à l'une des structures de l'ensemble
						var biome = ctx.biomeSource().getNoiseBiome(QuartPos.fromBlock(cand.getMiddleBlockX()), QuartPos.fromBlock(64),
							QuartPos.fromBlock(cand.getMiddleBlockZ()), ctx.randomState().sampler());
						boolean ok = set.value().structures().stream().anyMatch(e -> e.structure().value().biomes().contains(biome));
						if (!ok) continue;
						long dx = cand.x - c.x, dz = cand.z - c.z, d = dx * dx + dz * dz;
						if (d < d2) { d2 = d; meilleur = cand; }
					}
			}
			if (meilleur == null) return Rotation.getRandom(ctx.random());
			int dx = meilleur.x - c.x, dz = meilleur.z - c.z;
			if (Math.abs(dx) >= Math.abs(dz)) return dx >= 0 ? Rotation.NONE : Rotation.CLOCKWISE_180;
			return dz >= 0 ? Rotation.CLOCKWISE_90 : Rotation.COUNTERCLOCKWISE_90;
		}

		@Override public StructureType<?> type() { return TYPE.get(); }
	}

	// ------------------------------------------------------------------ la pièce : le gabarit, sa rotation et son usure
	public static class Piece extends TemplateStructurePiece {
		final String proc;

		Piece(StructureTemplateManager m, ResourceLocation gabarit, BlockPos p, Rotation rot, Holder<StructureProcessorList> procs, String proc) {
			super(PIECE.get(), 0, m, gabarit, gabarit.toString(), reglages(rot, procs), p);
			this.proc = proc;
		}

		Piece(StructurePieceSerializationContext ctx, CompoundTag tag) {
			super(PIECE.get(), tag, ctx.structureTemplateManager(), rl -> reglages(Rotation.valueOf(tag.getString("Rot")),
				ctx.registryAccess().registryOrThrow(Registries.PROCESSOR_LIST).getHolder(ResourceKey.create(Registries.PROCESSOR_LIST,
					ResourceLocation.parse(tag.getString("Proc").isEmpty() ? "minecraft:empty" : tag.getString("Proc")))).map(h -> (Holder<StructureProcessorList>) h).orElse(null)));
			this.proc = tag.getString("Proc");
		}

		static StructurePlaceSettings reglages(Rotation rot, Holder<StructureProcessorList> procs) {
			StructurePlaceSettings s = new StructurePlaceSettings().setRotation(rot);
			if (procs != null) procs.value().list().forEach(s::addProcessor);
			return s;
		}

		@Override
		protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
			super.addAdditionalSaveData(ctx, tag);
			tag.putString("Rot", this.placeSettings.getRotation().name());
			tag.putString("Proc", proc);
		}

		@Override
		protected void handleDataMarker(String name, BlockPos pos, ServerLevelAccessor level, RandomSource random, BoundingBox box) {}
	}
}
