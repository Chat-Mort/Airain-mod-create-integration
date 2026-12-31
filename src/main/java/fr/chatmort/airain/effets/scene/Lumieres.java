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

	/** Texture lissée avec ses réductions (mipmaps) : les traits fins du cadran ne scintillent pas de loin. */
	private static final class Lisse extends AbstractTexture {
		final ResourceLocation lieu; final boolean repete;
		Lisse(ResourceLocation lieu, boolean repete) { this.lieu = lieu; this.repete = repete; }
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
				im.upload(i, 0, 0, 0, 0, im.getWidth(), im.getHeight(), true, false);
				if (i < n) { NativeImage p = moitie(im); im.close(); im = p; }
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
	private static ResourceLocation texture(String n, boolean repete) {
		ResourceLocation r = ResourceLocation.fromNamespaceAndPath("airain", "textures/effect/jugement/" + n + ".png");
		if (PRETES.add(r)) Minecraft.getInstance().getTextureManager().register(r, new Lisse(r, repete));
		return r;
	}

	private static final Map<M, RenderType> TYPES = new EnumMap<>(M.class);
	public static RenderType type(M m) { return TYPES.computeIfAbsent(m, Lumieres::creer); }

	private static RenderType creer(M m) {
		boolean solide = m.ordinal() <= M.BLOC.ordinal(), sol = !solide && m.ordinal() <= M.ANNEAU.ordinal() || m == M.CADRAN_ECLAT;
		var tex = switch (m) {
			case VOXEL, LUM -> NO_TEXTURE;
			case BLOC -> new TextureStateShard(TextureAtlas.LOCATION_BLOCKS, false, false);
			case AIRAIN -> new TextureStateShard(ResourceLocation.fromNamespaceAndPath("airain", "textures/effect/jugement/airain.png"), false, false);
			case FISSURES_NOIRES -> new TextureStateShard(texture("fissures_noires", false), true, true);
			case FISSURES_OR -> new TextureStateShard(texture("fissures_or", false), true, true);
			case CADRAN_SOL, CADRAN_ECLAT -> new TextureStateShard(texture("cadran_sol", false), true, true);
			case CADRAN_CIEL -> new TextureStateShard(texture("cadran_ciel", false), true, true);
			case ANNEAU -> new TextureStateShard(texture("anneau", false), true, true);
			case HALO -> new TextureStateShard(texture("halo", false), true, true);
			case COLONNE -> new TextureStateShard(texture("colonne", true), true, true);
		};
		boolean nu = m == M.VOXEL || m == M.LUM;
		CompositeState e = CompositeState.builder()
			.setShaderState(new ShaderStateShard(nu ? GameRenderer::getPositionColorShader : GameRenderer::getPositionTexColorShader))
			.setTextureState(tex).setCullState(NO_CULL).setDepthTestState(LEQUAL_DEPTH_TEST)
			.setTransparencyState(solide ? NO_TRANSPARENCY : m.ordinal() <= M.ANNEAU.ordinal() ? TRANSLUCENT_TRANSPARENCY : AJOUT)
			.setWriteMaskState(solide ? COLOR_DEPTH_WRITE : COLOR_WRITE)
			.setLayeringState(sol ? POLYGON_OFFSET_LAYERING : NO_LAYERING).createCompositeState(false);
		return create("airain_scene_" + m.name().toLowerCase(java.util.Locale.ROOT), nu ? DefaultVertexFormat.POSITION_COLOR : DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS, 65536, e);
	}
}
