package fr.chatmort.airain.fonderie;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * 1.73 : écran de la table du vitrier (maquette validée). Mode Couches : 6 couches au plus, motif ‹ ›, × pour retirer,
 * pastille + palette pour la couleur. Mode Scènes : 7 scènes, 4 couleurs. Taille 1 à 6 de chaque côté, aperçu en direct.
 */
public class VitrierScreen extends AbstractContainerScreen<VitrierMenu> {
	private static final ResourceLocation FOND = ResourceLocation.fromNamespaceAndPath("airain", "textures/gui/glaziers_table.png");
	private static final int OR = 0xFFE1BA6E, OR_S = 0xFF8A5E2E, BLANC = 0xFFEBE6DC, GRIS = 0xFFBEBEBE, SEL = 0xFF463C28, CROIX = 0xFFD25F55;

	// réglages gardés tant que le jeu tourne
	private static int[] couches = {0, VitrailDessin.ROUGE, 1, VitrailDessin.JAUNE, 6, VitrailDessin.BLANC, 14, VitrailDessin.ORANGE};
	private static int[] roles = VitrailDessin.ROLES[0].clone();
	private static int w = 3, h = 4, scene = -1, derniereScene = 0, choixCouche = 3, choixRole = 3;
	private Button bCouches, bScenes;

	public VitrierScreen(VitrierMenu m, Inventory inv, Component t) {
		super(m, inv, t);
		imageWidth = 264; imageHeight = 290;
		inventoryLabelY = 10000;   // l'inventaire n'a pas de titre sur ce fond
	}

	private CompoundTag dessin() {
		CompoundTag d = new CompoundTag();
		d.putInt("w", w); d.putInt("h", h); d.putInt("scene", scene);
		d.putIntArray("roles", roles.clone()); d.putIntArray("couches", couches.clone());
		return VitrailDessin.borne(d);
	}
	/** Le dessin change : l'écran et le serveur sont à jour (la sortie se recalcule). */
	private void envoyer() {
		menu.dessin = dessin();
		PacketDistributor.sendToServer(new GrandVitrail.Choix(menu.dessin));
		bCouches.active = scene >= 0; bScenes.active = scene < 0;
	}

	@Override
	protected void init() {
		super.init();
		int x = leftPos, y = topPos;
		bCouches = addRenderableWidget(Button.builder(Component.translatable("airain.vitrier.couches"), b -> { scene = -1; envoyer(); }).bounds(x + 8, y + 18, 52, 12).build());
		bScenes = addRenderableWidget(Button.builder(Component.translatable("airain.vitrier.scenes"), b -> { scene = derniereScene; envoyer(); }).bounds(x + 62, y + 18, 52, 12).build());
		addRenderableWidget(Button.builder(Component.literal("-"), b -> { w = Math.max(1, w - 1); envoyer(); }).bounds(x + 150, y + 150, 12, 12).build());
		addRenderableWidget(Button.builder(Component.literal("+"), b -> { w = Math.min(VitrailDessin.MAX, w + 1); envoyer(); }).bounds(x + 174, y + 150, 12, 12).build());
		addRenderableWidget(Button.builder(Component.literal("-"), b -> { h = Math.max(1, h - 1); envoyer(); }).bounds(x + 220, y + 150, 12, 12).build());
		addRenderableWidget(Button.builder(Component.literal("+"), b -> { h = Math.min(VitrailDessin.MAX, h + 1); envoyer(); }).bounds(x + 244, y + 150, 12, 12).build());
		envoyer();
	}

	private void pastille(GuiGraphics g, int x, int y, int lw, int lh, int couleur, boolean choisi) {
		g.fill(x, y, x + lw, y + lh, choisi ? OR : OR_S);
		g.fill(x + 1, y + 1, x + lw - 1, y + lh - 1, 0xFF000000 | VitrailDessin.COULEURS[couleur]);
	}

	@Override
	protected void renderBg(GuiGraphics g, float pt, int mx, int my) {
		int x = leftPos, y = topPos;
		g.blit(FOND, x, y, 0, 0, imageWidth, imageHeight, 512, 512);
		if (scene < 0) {
			int n = couches.length / 2;
			for (int i = 0; i < n; i++) {
				int ly = y + 34 + i * 16;
				if (i == choixCouche) g.fill(x + 9, ly, x + 113, ly + 16, SEL);
				pastille(g, x + 11, ly + 2, 12, 12, couches[2 * i + 1], false);
				g.drawString(font, Component.translatable("airain.vitrail.motif." + VitrailDessin.MOTIFS[couches[2 * i]]), x + 27, ly + 4, i == choixCouche ? OR : BLANC, false);
				g.drawString(font, "<", x + 83, ly + 4, GRIS, false); g.drawString(font, ">", x + 92, ly + 4, GRIS, false);
				if (n > 1) g.drawString(font, "×", x + 104, ly + 4, CROIX, false);
			}
			if (n < VitrailDessin.COUCHES)
				g.drawString(font, Component.translatable("airain.vitrier.ajouter", n, VitrailDessin.COUCHES), x + 11, y + 34 + n * 16 + 4, GRIS, false);
		} else {
			for (int i = 0; i < VitrailDessin.SCENES.length; i++) {
				int ly = y + 34 + i * 14;
				if (i == scene) g.fill(x + 9, ly, x + 113, ly + 14, SEL);
				g.drawString(font, Component.translatable("airain.vitrail.scene." + VitrailDessin.SCENES[i]), x + 12, ly + 3, i == scene ? OR : BLANC, false);
			}
			g.drawString(font, Component.translatable("airain.vitrier.couleurs"), x + 11, y + 134, GRIS, false);
			for (int i = 0; i < 4; i++) pastille(g, x + 50 + i * 16, y + 132, 14, 11, roles[i], i == choixRole);
		}
		int choisie = scene < 0 ? (choixCouche < couches.length / 2 ? couches[2 * choixCouche + 1] : -1) : roles[choixRole];
		for (int i = 0; i < 16; i++) pastille(g, x + 9 + (i % 8) * 13, y + 149 + (i / 8) * 9, 12, 8, i, i == choisie);
		// aperçu : ciel derrière le verre, vitrail à l'échelle qui tient dans le cadre
		CompoundTag d = menu.dessin;
		int W = 16 * VitrailDessin.largeur(d), H = 16 * VitrailDessin.hauteur(d);
		float k = Math.min(134f / W, 126f / H);
		int pw = Math.round(W * k), ph = Math.round(H * k), px = x + 121 + (134 - pw) / 2, py = y + 19 + (126 - ph) / 2;
		g.fill(px, py, px + pw, py + ph, 0xFF96BEE1);
		RenderSystem.enableBlend();
		g.blit(VitrailRendu.texture(d), px, py, pw, ph, 0, 0, W, H, W, H);
		RenderSystem.disableBlend();
	}

	@Override
	protected void renderLabels(GuiGraphics g, int mx, int my) {
		g.drawString(font, title, 8, 5, OR, false);
		g.drawString(font, Component.translatable("airain.vitrier.largeur"), 120, 152, BLANC, false);
		g.drawString(font, String.valueOf(w), 165, 152, OR, false);
		g.drawString(font, Component.translatable("airain.vitrier.hauteur"), 190, 152, BLANC, false);
		g.drawString(font, String.valueOf(h), 235, 152, OR, false);
		g.drawString(font, Component.translatable("airain.vitrier.vitres"), 8, 172, GRIS, false);
		g.drawString(font, "×" + menu.vitres(), 28, 186, BLANC, false);
		g.drawString(font, Component.translatable("airain.vitrier.pepites"), 70, 172, GRIS, false);
		g.drawString(font, "×" + menu.pepites(), 90, 186, BLANC, false);
		g.drawString(font, "→", 212, 186, OR, false);
	}

	@Override
	public void render(GuiGraphics g, int mx, int my, float pt) {
		super.render(g, mx, my, pt);
		renderTooltip(g, mx, my);
	}

	private void clic() { Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1f)); }

	@Override
	public boolean mouseClicked(double mx, double my, int bt) {
		int x = (int) mx - leftPos, y = (int) my - topPos;
		// palette
		for (int i = 0; i < 16; i++) {
			int px = 9 + (i % 8) * 13, py = 149 + (i / 8) * 9;
			if (x >= px && x < px + 12 && y >= py && y < py + 8) {
				if (scene < 0) { if (choixCouche < couches.length / 2) couches[2 * choixCouche + 1] = i; }
				else roles[choixRole] = i;
				clic(); envoyer(); return true;
			}
		}
		if (x >= 9 && x < 113 && y >= 34 && y < 145) {
			if (scene < 0) {
				int n = couches.length / 2, i = (y - 34) / 16;
				if (i < n) {
					if (x >= 82 && x < 90) couches[2 * i] = Math.floorMod(couches[2 * i] - 1, VitrailDessin.MOTIFS.length);
					else if (x >= 91 && x < 99) couches[2 * i] = Math.floorMod(couches[2 * i] + 1, VitrailDessin.MOTIFS.length);
					else if (x >= 102 && x < 112 && n > 1) {
						int[] c = new int[couches.length - 2];
						System.arraycopy(couches, 0, c, 0, 2 * i); System.arraycopy(couches, 2 * i + 2, c, 2 * i, couches.length - 2 * i - 2);
						couches = c; choixCouche = Math.min(choixCouche, c.length / 2 - 1);
					}
					choixCouche = Math.min(i, couches.length / 2 - 1);
					clic(); envoyer(); return true;
				}
				if (i == n && n < VitrailDessin.COUCHES) {
					int[] c = java.util.Arrays.copyOf(couches, couches.length + 2);
					c[c.length - 2] = 5; c[c.length - 1] = VitrailDessin.BLANC;   // nouvelle couche : un disque blanc
					couches = c; choixCouche = n;
					clic(); envoyer(); return true;
				}
			} else {
				int i = (y - 34) / 14;
				if (i >= 0 && i < VitrailDessin.SCENES.length && y < 34 + 7 * 14) {
					if (i != scene) roles = VitrailDessin.ROLES[i].clone();
					scene = derniereScene = i; clic(); envoyer(); return true;
				}
				for (int r = 0; r < 4; r++)
					if (x >= 50 + r * 16 && x < 64 + r * 16 && y >= 132 && y < 143) { choixRole = r; clic(); return true; }
			}
		}
		return super.mouseClicked(mx, my, bt);
	}
}
