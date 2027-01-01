package fr.chatmort.airain.effets.scene;

import java.io.IOException;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.TextureUtil;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;

import fr.chatmort.airain.effets.scene.Toile.M;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;

/**
 * 2.0 : les matières des grandes scènes. Uniquement des états de rendu et des shaders du jeu : pas de shader propre, pour rester
 * compatible avec Flywheel et les packs de shaders. Hérite de RenderType pour accéder aux états protégés ; jamais instancié.
 */
public abstract class Lumieres extends RenderType {
	private Lumieres() { super("airain_lumieres", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 256, false, false, () -> {}, () -> {}); }

	/** La lumière s'ajoute au décor, selon son opacité. */
	private static final TransparencyStateShard AJOUT = new TransparencyStateShard("airain_ajout", () -> {
		RenderSystem.enableBlend();
		RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE, GlStateManager.SourceFactor.ZERO, GlStateManager.DestFactor.ONE);
	}, () -> { RenderSystem.disableBlend(); RenderSystem.defaultBlendFunc(); });

	/** Lumière pure : tout s'ajoute, sans tenir compte de l'opacité. */
	private static final TransparencyStateShard PUR = new TransparencyStateShard("airain_pur", () -> {
		RenderSystem.enableBlend();
		RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE, GlStateManager.SourceFactor.ZERO, GlStateManager.DestFactor.ONE);
	}, () -> { RenderSystem.disableBlend(); RenderSystem.defaultBlendFunc(); });

	/*
	 * Le shader « position_tex_color » jette tout pixel d'opacité inférieure à 0,1 : les halos auraient un bord net.
	 * Les lumières passent donc en couleur pure (opacité 1, noir = rien), et les décalques par le shader du faisceau de balise, qui ne jette rien.
	 */
	public static boolean eclat(M m) { return m == M.RAYONS || m == M.LUEUR || m == M.ECLIPSE || m.ordinal() > M.FUMEE.ordinal() && m.ordinal() < M.LUM.ordinal(); }
	/** Matières sans image, en couleur seule. */
	public static boolean nu(M m) { return m == M.VOXEL || m == M.VOXEL_T || m == M.LUM || m == M.SPECTRE; }
	public static boolean decalque(M m) { return m != M.ECLIPSE && m.ordinal() > M.LUEUR.ordinal() && m.ordinal() <= M.FUMEE.ordinal() || m.ordinal() > M.LUM.ordinal() && m != M.SPECTRE; }

	/** Texture lissée avec ses réductions (mipmaps) : les traits fins du cadran ne scintillent pas de loin. */
	private static final class Lisse extends AbstractTexture {
		final ResourceLocation lieu; final boolean repete, pur;
		Lisse(ResourceLocation lieu, boolean repete, boolean pur) { this.lieu = lieu; this.repete = repete; this.pur = pur; }
		@Override public void load(ResourceManager rm) throws IOException {
			NativeImage im;
			try (var in = rm.open(lieu)) { im = NativeImage.read(in); }
			NativeImage prete = im;
			if (RenderSystem.isOnRenderThreadOrInit()) poser(prete); else RenderSystem.recordRenderCall(() -> poser(prete));
		}
		private void poser(NativeImage im) {
			int n = 0;
			while (n < 5 && (im.getWidth() >> n + 1) > 1 && (im.getHeight() >> n + 1) > 1) n++;
			TextureUtil.prepareImage(getId(), n, im.getWidth(), im.getHeight());
			for (int i = 0; i <= n; i++) {
				NativeImage p = i < n ? moitie(im) : null;
				if (pur) for (int y = 0; y < im.getHeight(); y++) for (int x = 0; x < im.getWidth(); x++) {
					int c = im.getPixelRGBA(x, y), o = c >>> 24;
					im.setPixelRGBA(x, y, 0xFF000000 | (c >> 16 & 255) * o / 255 << 16 | (c >> 8 & 255) * o / 255 << 8 | (c & 255) * o / 255);
				}
				im.upload(i, 0, 0, 0, 0, im.getWidth(), im.getHeight(), true, false);
				if (p != null) { im.close(); im = p; }
			}
			im.close();
			setFilter(true, n > 0);
			int bord = repete ? 10497 : 33071;                              // GL_REPEAT ou GL_CLAMP_TO_EDGE
			GlStateManager._texParameter(3553, 10242, bord);
			GlStateManager._texParameter(3553, 10243, 33071);
		}
		/** Réduit de moitié en pesant les couleurs par leur opacité (pas de liseré sombre). */
		private static NativeImage moitie(NativeImage a) {
			NativeImage b = new NativeImage(a.getWidth() / 2, a.getHeight() / 2, false);
			for (int y = 0; y < b.getHeight(); y++) for (int x = 0; x < b.getWidth(); x++) {
				int al = 0, c0 = 0, c1 = 0, c2 = 0;
				for (int k = 0; k < 4; k++) { int p = a.getPixelRGBA(x * 2 + (k & 1), y * 2 + (k >> 1)), o = p >>> 24; al += o; c0 += (p & 255) * o; c1 += (p >> 8 & 255) * o; c2 += (p >> 16 & 255) * o; }
				b.setPixelRGBA(x, y, al == 0 ? 0 : (al / 4) << 24 | (c2 / al) << 16 | (c1 / al) << 8 | c0 / al);
			}
			return b;
		}
	}

	private static final Set<ResourceLocation> PRETES = new HashSet<>();
	private static ResourceLocation texture(String n, boolean repete, boolean pur) {
		ResourceLocation r = ResourceLocation.fromNamespaceAndPath("airain", "textures/effect/" + (n.indexOf('/') < 0 ? "jugement/" : "") + n + ".png"), id = r.withSuffix(pur ? "_pur" : "_lisse");
		if (PRETES.add(id)) Minecraft.getInstance().getTextureManager().register(id, new Lisse(r, repete, pur));
		return id;
	}

	/** Le voile qui assombrit le monde derrière les grandes lumières : couvre tout l'écran, sans regarder la profondeur. */
	public static final RenderType VOILE = create("airain_voile", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 256, CompositeState.builder()
		.setShaderState(new ShaderStateShard(GameRenderer::getPositionColorShader)).setTextureState(NO_TEXTURE).setCullState(NO_CULL)
		.setDepthTestState(NO_DEPTH_TEST).setTransparencyState(TRANSLUCENT_TRANSPARENCY).setWriteMaskState(COLOR_WRITE).createCompositeState(false));

	/** 2.0 (choix final) : le ciel repeint derrière tout le décor, et ce qui y brille (étoiles, aurores). */
	public static final RenderType CIEL = create("airain_ciel", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 65536, CompositeState.builder()
		.setShaderState(new ShaderStateShard(GameRenderer::getPositionColorShader)).setTextureState(NO_TEXTURE).setCullState(NO_CULL)
		.setDepthTestState(NO_DEPTH_TEST).setTransparencyState(TRANSLUCENT_TRANSPARENCY).setWriteMaskState(COLOR_WRITE).createCompositeState(false));
	public static final RenderType AURORE = create("airain_aurore", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 262144, CompositeState.builder()
		.setShaderState(new ShaderStateShard(GameRenderer::getPositionColorShader)).setTextureState(NO_TEXTURE).setCullState(NO_CULL)
		.setDepthTestState(NO_DEPTH_TEST).setTransparencyState(PUR).setWriteMaskState(COLOR_WRITE).createCompositeState(false));

	/** 2.0 (choix final) : le sol nu du vide, qui cache ce qui sort de terre. */
	public static final RenderType SOL = create("airain_sol", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 262144, CompositeState.builder()
		.setShaderState(new ShaderStateShard(GameRenderer::getPositionColorShader)).setTextureState(NO_TEXTURE).setCullState(NO_CULL)
		.setDepthTestState(LEQUAL_DEPTH_TEST).setTransparencyState(TRANSLUCENT_TRANSPARENCY).setWriteMaskState(COLOR_DEPTH_WRITE).createCompositeState(false));

	private static final Map<M, RenderType> TYPES = new EnumMap<>(M.class);
	public static RenderType type(M m) { return TYPES.computeIfAbsent(m, Lumieres::creer); }

	private static RenderType creer(M m) {
		boolean solide = m.ordinal() <= M.PLASMA.ordinal(), fondu = solide && m.ordinal() > M.BLOC.ordinal() && m != M.PLASMA, sol = m.ordinal() >= M.FISSURES_NOIRES.ordinal() && m.ordinal() <= M.MAGIE_PETITS.ordinal() || m == M.EAU || m == M.CADRAN5 || m == M.CADRAN_ECLAT || m == M.ANNEAU_B || m == M.CADRAN_SONAR;
		var tex = switch (m) {
			case VOXEL, VOXEL_T, LUM, SPECTRE -> NO_TEXTURE;
			case BLOC -> new TextureStateShard(TextureAtlas.LOCATION_BLOCKS, false, false);
			case AIRAIN, AIRAIN_T -> new TextureStateShard(ResourceLocation.fromNamespaceAndPath("airain", "textures/effect/jugement/airain.png"), false, false);
			case ETOFFE -> new TextureStateShard(ResourceLocation.fromNamespaceAndPath("airain", "textures/effect/scene/etoffe.png"), false, false);
			// 2.0 : les ailes de lune et les papillons de la nuée
			case AILE_H, AILE_B, PAPILLON -> new TextureStateShard(ResourceLocation.fromNamespaceAndPath("airain", "textures/effect/scene/" + m.name().toLowerCase(java.util.Locale.ROOT) + ".png"), false, false);
			// 2.0 : le sacre et les capitales
			case PIERRE, PIERRE_T -> new TextureStateShard(ResourceLocation.fromNamespaceAndPath("airain", "textures/effect/scene/pierre.png"), false, false);
			case GARDE_CAPITAINE -> new TextureStateShard(ResourceLocation.fromNamespaceAndPath("airain", "textures/entity/guardian_captain.png"), false, false);
			case GARDE_ECHO -> new TextureStateShard(ResourceLocation.fromNamespaceAndPath("airain", "textures/entity/guardian_echo.png"), false, false);
			case BANNIERE_IMPERIALE, BANNIERE_ARCANE, SOCLE_ARCANE -> new TextureStateShard(texture("scene/" + m.name().toLowerCase(java.util.Locale.ROOT), false, false), true, true);
			case LUNE_ARCANE -> new TextureStateShard(texture("scene/lune_arcane", true, false), true, true);
			case PLAN_VILLE, ROSACE, OMBRELLE, CADRAN_SONAR, LETTRES -> new TextureStateShard(texture("scene/" + m.name().toLowerCase(java.util.Locale.ROOT), false, true), true, true);
			case PARCHEMIN, MONNAIE, PRESSION, BAROMETRE, PETALE -> new TextureStateShard(texture("scene/" + m.name().toLowerCase(java.util.Locale.ROOT), false, false), true, true);
			case PLASMA -> new TextureStateShard(texture("scene/plasma", true, false), true, true);
			case FISSURES_NOIRES -> new TextureStateShard(texture("fissures_noires", false, false), true, true);
			case FISSURES_OR -> new TextureStateShard(texture("fissures_or", false, false), true, true);
			case CADRAN_SOL -> new TextureStateShard(texture("cadran_sol", false, false), true, true);
			case CADRAN_ECLAT -> new TextureStateShard(texture("cadran_sol", false, true), true, true);
			case CADRAN_CIEL -> new TextureStateShard(texture("cadran_ciel", false, false), true, true);
			case ANNEAU -> new TextureStateShard(texture("anneau", false, false), true, true);
			case HALO -> new TextureStateShard(texture("halo", false, true), true, true);
			case COLONNE -> new TextureStateShard(texture("colonne", true, true), true, true);
			case SOLEIL, LUNE, CLOCHE, FOND, IRIS, PUPILLE, EAU, MAGIE_GRAND, MAGIE_ETOILE, MAGIE_COEUR, MAGIE_PETITS -> new TextureStateShard(texture("scene/" + m.name().toLowerCase(java.util.Locale.ROOT), m == M.CLOCHE, false), true, true);
			case OMBRE, NOIR -> new TextureStateShard(texture("scene/blanc", false, false), true, true);
			case FUMEE -> new TextureStateShard(texture("scene/halo", false, false), true, true);
			case AILE_H_ECLAT, AILE_B_ECLAT, LUNE_CRATERES, RAYONS, ECLIPSE, RUNES, AMES, CLOCHE_ECLAT, DOME, NAPPE -> new TextureStateShard(texture("scene/" + m.name().toLowerCase(java.util.Locale.ROOT), m == M.CLOCHE_ECLAT, true), true, true);
			case LUEUR, HALO_B -> new TextureStateShard(texture("scene/halo", false, true), true, true);
			case ANNEAU_B -> new TextureStateShard(texture("scene/anneau", false, true), true, true);
			case NUAGES -> new TextureStateShard(texture("scene/nuages", false, false), true, true);
			case MUR_SEUIL, MUR_ETAGE, MUR_CRETE -> new TextureStateShard(texture("scene/" + m.name().toLowerCase(java.util.Locale.ROOT), true, true), true, true);
			case CADRAN8 -> new TextureStateShard(texture("scene/cadran_huit", false, true), true, true);
			case CADRAN5 -> new TextureStateShard(texture("scene/cadran_cinq", false, true), true, true);
			case CHIFFRES -> new TextureStateShard(texture("scene/chiffres", false, true), true, true);
			case ENCRE -> new TextureStateShard(texture("scene/encre", false, true), true, true);
			case MUR_B -> new TextureStateShard(texture("scene/mur", true, true), true, true);
		};
		boolean nu = nu(m);
		CompositeState e = CompositeState.builder()
			.setShaderState(decalque(m) ? RENDERTYPE_BEACON_BEAM_SHADER : new ShaderStateShard(nu ? GameRenderer::getPositionColorShader : GameRenderer::getPositionTexColorShader))
			.setTextureState(tex).setCullState(NO_CULL).setDepthTestState(m == M.SPECTRE ? NO_DEPTH_TEST : LEQUAL_DEPTH_TEST)   // le sonar voit à travers les murs
			.setTransparencyState(fondu ? TRANSLUCENT_TRANSPARENCY : solide ? NO_TRANSPARENCY : decalque(m) ? TRANSLUCENT_TRANSPARENCY : eclat(m) ? PUR : AJOUT)
			.setWriteMaskState(solide ? COLOR_DEPTH_WRITE : COLOR_WRITE)
			.setLayeringState(sol ? POLYGON_OFFSET_LAYERING : NO_LAYERING).createCompositeState(false);
		return create("airain_scene_" + m.name().toLowerCase(java.util.Locale.ROOT), decalque(m) ? DefaultVertexFormat.BLOCK : nu ? DefaultVertexFormat.POSITION_COLOR : DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS, 65536, e);
	}
}
