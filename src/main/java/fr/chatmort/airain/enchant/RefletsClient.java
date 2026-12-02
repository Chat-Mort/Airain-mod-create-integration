package fr.chatmort.airain.enchant;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;

import fr.chatmort.airain.AirainMod;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.RegisterRenderBuffersEvent;

/**
 * 1.79 : rendu des reflets colorés. Le jeu demande son reflet par RenderType.glint() & co. sans savoir quel objet il
 * dessine : on retient l'objet en cours (objet dessiné, ou pièce d'armure / élytres portées) et, s'il a une couleur, on
 * rend un reflet identique à celui du jeu mais avec la texture du cristal.
 * Hérite de RenderType uniquement pour accéder aux états de rendu protégés ; jamais instancié.
 */
public abstract class RefletsClient extends RenderType {
	private RefletsClient() { super("airain_reflets", DefaultVertexFormat.POSITION_TEX, VertexFormat.Mode.QUADS, 256, false, false, () -> {}, () -> {}); }

	/** Sortes de reflets du jeu, dans l'ordre des tableaux de TYPES. */
	public static final int GLINT = 0, GLINT_TRANSLUCENT = 1, ENTITY_GLINT = 2, ENTITY_GLINT_DIRECT = 3, ARMOR = 4;

	// ---- objet en cours de rendu
	private static final ArrayDeque<String> PILE = new ArrayDeque<>();
	private static String porte;

	/** Début du rendu d'un objet (pile : un objet peut en dessiner un autre). "" = reflet vanilla. */
	public static void pousser(ItemStack s) {
		// les cristaux eux-mêmes brillent d'un reflet doux de leur couleur (« ~nom »), violet compris
		if (s.getItem() instanceof Reflets.Cristal c) { PILE.push("~" + c.nom); return; }
		String n = Reflets.reflet(s);
		PILE.push(n == null ? "" : n);
	}

	public static void retirer() { if (!PILE.isEmpty()) PILE.pop(); }

	/** Pièce d'armure ou élytres portées en cours de rendu sur une entité. */
	public static ItemStack porter(ItemStack s) {
		String n = Reflets.reflet(s);
		porte = n == null ? "" : n;
		return s;
	}

	public static void deposer() { porte = null; }

	private static String actuel() {
		String n = PILE.isEmpty() ? porte : PILE.peek();
		return n == null || n.isEmpty() ? null : n;
	}

	// ---- types de rendu
	/** Ombre (noir, gris, éclipse) : couleur + fond × (1 − alpha), pour pouvoir assombrir et éclairer en une passe. */
	private static final TransparencyStateShard OMBRE = new TransparencyStateShard("airain_shadow_glint", () -> {
		RenderSystem.enableBlend();
		RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
			GlStateManager.SourceFactor.ZERO, GlStateManager.DestFactor.ONE);
	}, () -> {
		RenderSystem.disableBlend();
		RenderSystem.defaultBlendFunc();
	});

	private static final Map<String, RenderType[]> TYPES = new HashMap<>();
	static {
		for (String n : Reflets.NOMS) {
			if (!n.equals(Reflets.VANILLA)) TYPES.put(n, construire(n, ""));
			// reflet doux des cristaux (textures « _soft »)
			TYPES.put("~" + n, construire(n, "_soft"));
		}
	}

	private static CompositeState etat(ShaderStateShard shader, ResourceLocation tex, TransparencyStateShard tr, TexturingStateShard tx,
		OutputStateShard sortie, LayeringStateShard couche) {
		return CompositeState.builder().setShaderState(shader).setTextureState(new TextureStateShard(tex, true, false))
			.setWriteMaskState(COLOR_WRITE).setCullState(NO_CULL).setDepthTestState(EQUAL_DEPTH_TEST).setTransparencyState(tr)
			.setTexturingState(tx).setOutputState(sortie).setLayeringState(couche).createCompositeState(false);
	}

	/** Les 5 reflets du jeu (objet, objet translucide, entité, entité direct, armure) avec la texture du cristal. */
	private static RenderType[] construire(String n, String suffixe) {
		ResourceLocation objet = ResourceLocation.fromNamespaceAndPath(AirainMod.ID, "textures/misc/glint/" + n + "_item" + suffixe + ".png");
		ResourceLocation entite = ResourceLocation.fromNamespaceAndPath(AirainMod.ID, "textures/misc/glint/" + n + "_entity" + suffixe + ".png");
		boolean ombre = n.equals("black") || n.equals("gray") || n.equals("eclipse");
		TransparencyStateShard tr = ombre ? OMBRE : GLINT_TRANSPARENCY;
		String p = "airain_glint_" + n + suffixe;
		return new RenderType[] {
			create(p, DefaultVertexFormat.POSITION_TEX, VertexFormat.Mode.QUADS, 1536,
				etat(RENDERTYPE_GLINT_SHADER, objet, tr, GLINT_TEXTURING, MAIN_TARGET, NO_LAYERING)),
			create(p + "_translucent", DefaultVertexFormat.POSITION_TEX, VertexFormat.Mode.QUADS, 1536,
				etat(RENDERTYPE_GLINT_TRANSLUCENT_SHADER, objet, tr, GLINT_TEXTURING, ITEM_ENTITY_TARGET, NO_LAYERING)),
			create(p + "_entity", DefaultVertexFormat.POSITION_TEX, VertexFormat.Mode.QUADS, 1536,
				etat(RENDERTYPE_ENTITY_GLINT_SHADER, entite, tr, ENTITY_GLINT_TEXTURING, ITEM_ENTITY_TARGET, NO_LAYERING)),
			create(p + "_entity_direct", DefaultVertexFormat.POSITION_TEX, VertexFormat.Mode.QUADS, 1536,
				etat(RENDERTYPE_ENTITY_GLINT_DIRECT_SHADER, entite, tr, ENTITY_GLINT_TEXTURING, MAIN_TARGET, NO_LAYERING)),
			create(p + "_armor", DefaultVertexFormat.POSITION_TEX, VertexFormat.Mode.QUADS, 1536,
				etat(RENDERTYPE_ARMOR_ENTITY_GLINT_SHADER, entite, tr, ENTITY_GLINT_TEXTURING, MAIN_TARGET, VIEW_OFFSET_Z_LAYERING))
		};
	}

	/** Appelé au début de RenderType.glint() & co. : remplace le reflet si l'objet en cours a une couleur. */
	public static RenderType remplacer(int sorte) {
		String n = actuel();
		if (n == null) return null;
		RenderType[] t = TYPES.get(n);
		return t == null ? null : t[sorte];
	}

	/** Tampons fixes, comme les reflets du jeu : sinon le reflet et l'objet se disputeraient le tampon partagé. */
	public static void tampons(RegisterRenderBuffersEvent e) {
		for (RenderType[] t : TYPES.values()) for (RenderType r : t) e.registerRenderBuffer(r);
	}
}
