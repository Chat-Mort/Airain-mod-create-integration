package fr.chatmort.airain.fonderie;

import fr.chatmort.airain.affichage.EmailBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/**
 * 1.76 : écran du voyant d'alerte (maquette validée, lot 21) : source, sens, deux seuils, aperçu des trois états,
 * couleur et effet de chaque état, palette des 16 couleurs, délai sans valeur, son, test. Tout est dessiné à plat.
 */
public class VoyantScreen extends Screen {
	private static final int W = 320, H = 236, X = 64;
	// couleurs de la maquette (panneau d'ardoise cerclé de cramoisi, touches d'airain)
	private static final int ROUGE_S = 0xFF6E0F16, ROUGE = 0xFFAF1D25, ROUGE_C = 0xFFD65046, ARD = 0xFF363A44, ARD2 = 0xFF2F333C, CREUX = 0xFF1E2128;
	private static final int OR = 0xFFE1BA6E, OR_S = 0xFF8A5E2E, OR_C = 0xFFF0CD82, T_NORM = 0xFFBE965A, T_NORM_C = 0xFFCDAA69, ENCRE = 0xFF3C1E0A;
	private static final int GRIS = 0xFF9696A0, BLANC = 0xFFEBE6DC, SEL = 0xFF424754;
	private final BlockPos pos;
	private final CompoundTag r;
	private int choisi = 2;
	private boolean sale; private int attente;
	private record Zone(int x0, int y0, int x1, int y1, Runnable a) {}
	private final List<Zone> zones = new ArrayList<>();

	public VoyantScreen(BlockPos pos, CompoundTag r) { super(Component.translatable("block.airain.indicator_light")); this.pos = pos; this.r = r.copy(); }
	private int ox() { return width / 2 - W / 2; }
	private int oy() { return height / 2 - H / 2; }
	private Voyant.BE be() { return Minecraft.getInstance().level != null && Minecraft.getInstance().level.getBlockEntity(pos) instanceof Voyant.BE b ? b : null; }
	private static Component tr(String k, Object... a) { return Component.translatable("airain.voyant." + k, a); }
	private void change() { sale = true; }
	private void envoyer(boolean test) { sale = false; attente = 0; PacketDistributor.sendToServer(new Voyant.Reglages(pos, r, test)); }
	@Override public void tick() { if (sale && ++attente >= 4) envoyer(false); if (be() == null) onClose(); }
	@Override public void onClose() { if (sale) envoyer(false); super.onClose(); }
	@Override public boolean isPauseScreen() { return false; }

	// ---------------------------------------------------------------- dessin à plat
	private void R(GuiGraphics g, int x, int y, int w, int h, int c) { g.fill(x, y, x + w, y + h, c); }
	private void panneau(GuiGraphics g, int x, int y, int w, int h) {
		R(g, x, y, w, h, ROUGE_S); R(g, x + 1, y + 1, w - 2, h - 2, ROUGE); R(g, x + 2, y + 2, w - 4, h - 4, ARD);
		for (int yy = y + 4; yy < y + h - 3; yy += 3) R(g, x + 3, yy, w - 6, 1, ARD2);
		for (int[] c : new int[][] {{x + 1, y + 1}, {x + w - 2, y + 1}, {x + 1, y + h - 2}, {x + w - 2, y + h - 2}}) R(g, c[0], c[1], 1, 1, ROUGE_C);
	}
	private void creux(GuiGraphics g, int x, int y, int w, int h) { R(g, x, y, w, h, ROUGE); R(g, x + 1, y + 1, w - 2, h - 2, CREUX); }
	private void filet(GuiGraphics g, int x, int y, int w) { R(g, x, y, w, 1, 0xFF22252D); R(g, x, y + 1, w, 1, 0xFF4A4F5C); }
	private void texte(GuiGraphics g, Component t, int x, int y, int c) { g.drawString(font, t, x, y, c, false); }
	private void bouton(GuiGraphics g, Component t, int x, int y, int w, int h, boolean actif, Runnable a) {
		R(g, x, y, w, h, OR_S); R(g, x, y, w - 1, h - 1, actif ? OR : T_NORM); R(g, x + 1, y + 1, w - 3, h - 3, actif ? OR_C : T_NORM_C);
		g.drawString(font, t, x + (w - font.width(t)) / 2, y + (h - 8) / 2, ENCRE, false);
		zones.add(new Zone(x, y, x + w, y + h, a));
	}
	private void choix(GuiGraphics g, String[] cles, int x, int y, int w, int actif, java.util.function.IntConsumer f) {
		for (int i = 0; i < cles.length; i++) { final int k = i; bouton(g, tr(cles[i]), x + i * (w + 2), y, w, 12, i == actif, () -> { f.accept(k); change(); }); }
	}
	private void pastille(GuiGraphics g, int x, int y, int w, int h, int couleur, boolean sel, Runnable a) {
		R(g, x, y, w, h, sel ? OR_C : OR_S); R(g, x + 1, y + 1, w - 2, h - 2, CREUX); R(g, x + 2, y + 2, w - 4, h - 4, 0xFF000000 | Voyant.COULEURS[couleur]);
		zones.add(new Zone(x, y, x + w, y + h, a));
	}
	/** Réglage numérique : − valeur + ; clic ±1, Maj ±10, Ctrl ±100. */
	private void regle(GuiGraphics g, int x, int y, String val, java.util.function.DoubleConsumer pas) {
		bouton(g, Component.literal("−"), x, y, 12, 12, true, () -> { pas.accept(-cran()); change(); });
		creux(g, x + 14, y, 52, 12);
		g.drawString(font, val, x + 14 + (52 - font.width(val)) / 2, y + 2, OR, false);
		bouton(g, Component.literal("+"), x + 68, y, 12, 12, true, () -> { pas.accept(cran()); change(); });
	}
	private static int cran() { return hasControlDown() ? 100 : hasShiftDown() ? 10 : 1; }
	/** Le voyant vu de face, 20 × 20 : lunette d'airain, globe teinté, cage en croix. */
	private void lampe(GuiGraphics g, int x, int y, int couleur, float e) {
		R(g, x, y, 20, 20, OR_S); R(g, x + 1, y + 1, 18, 18, OR); R(g, x + 2, y + 2, 16, 16, OR_S);
		int c = VoyantRendu.teinte(couleur, e);
		R(g, x + 3, y + 3, 14, 14, 0xFF000000 | c);
		if (e > 0.05f) { R(g, x + 5, y + 5, 2, 2, 0xFFFFFFF0); R(g, x + 4, y + 4, 8, 1, 0x40FFFFFF); }
		R(g, x + 9, y + 2, 2, 16, OR); R(g, x + 2, y + 9, 16, 2, OR);
	}

	@Override
	public void render(GuiGraphics g, int mx, int my, float pt) {
		zones.clear();
		renderBackground(g, mx, my, pt);
		Voyant.BE be = be();
		int x = ox(), y = oy();
		panneau(g, x, y, W, H);
		g.drawString(font, title.copy().withStyle(s -> s.withBold(true)), x + 8, y + 6, OR, false);
		int src = r.getInt("source");
		// source et ce qu'elle donne
		texte(g, tr("source"), x + 8, y + 24, GRIS);
		choix(g, new String[] {"src.liaison", "src.tableau", "src.redstone", "src.curseur"}, x + X, y + 22, 58, src, k -> r.putInt("source", k));
		boolean fleches = src == Voyant.TABLEAU && be != null && be.lienTableau != null;
		int lw = fleches ? 210 : 238;
		creux(g, x + X, y + 37, lw, 12);
		g.drawString(font, font.plainSubstrByWidth(info(be, src).getString(), lw - 6), x + X + 3, y + 39, BLANC, false);
		if (fleches) {
			int ligne = r.getInt("ligne");
			bouton(g, Component.literal("‹"), x + X + lw + 2, y + 37, 12, 12, true, () -> { r.putInt("ligne", Math.max(0, ligne - 1)); change(); });
			bouton(g, Component.literal("›"), x + X + lw + 16, y + 37, 12, 12, true, () -> { r.putInt("ligne", Math.min(31, ligne + 1)); change(); });
		}
		// sens et seuils
		String unite = be == null ? "" : uniteDe(be.texte);
		texte(g, tr("sens"), x + 8, y + 58, GRIS);
		choix(g, new String[] {"bas", "haut"}, x + X, y + 56, 58, r.getBoolean("haut") ? 1 : 0, k -> r.putBoolean("haut", k == 1));
		texte(g, tr("attention"), x + 8, y + 74, GRIS);
		regle(g, x + X, y + 72, Voyant.format(r.getDouble("attention")) + unite, d -> r.putDouble("attention", borne(src, r.getDouble("attention") + d)));
		texte(g, tr("alarme"), x + 8, y + 90, GRIS);
		regle(g, x + X, y + 88, Voyant.format(r.getDouble("alarme")) + unite, d -> r.putDouble("alarme", borne(src, r.getDouble("alarme") + d)));
		// aperçu : les trois états, celui du moment allumé avec son effet
		int[] coul = r.getIntArray("couleur"), eff = r.getIntArray("effet");
		creux(g, x + 206, y + 54, 106, 48);
		int etat = be == null ? 0 : be.etat;
		double t = Minecraft.getInstance().level == null ? 0 : fr.chatmort.airain.effets.Temps.fluide(Minecraft.getInstance().level, pt);
		String[] noms = {"ok", "warn", "alarm"};
		for (int i = 0; i < 3; i++) {
			lampe(g, x + 210 + i * 34 + 3, y + 58, coul[i], i == etat ? VoyantRendu.eclat(eff[i], t) : 0);
			Component n = tr("court." + noms[i]);
			g.drawString(font, n, x + 210 + i * 34 + 13 - font.width(n) / 2, y + 87, i == etat ? OR : GRIS, false);
		}
		filet(g, x + 8, y + 106, 304);
		// les trois états
		texte(g, tr("etat"), x + 8, y + 111, GRIS); texte(g, tr("couleur"), x + X - 2, y + 111, GRIS); texte(g, tr("effet"), x + X + 26, y + 111, GRIS);
		String[] etats = {"normal", "attention_etat", "alarme_etat"};
		for (int k = 0; k < 3; k++) {
			int yy = y + 122 + k * 16; final int kk = k;
			if (k == choisi) R(g, x + 6, yy - 2, 308, 16, SEL);
			zones.add(new Zone(x + 6, yy - 2, x + X, yy + 14, () -> choisi = kk));
			texte(g, tr(etats[k]), x + 8, yy + 2, k == choisi ? BLANC : GRIS);
			pastille(g, x + X, yy, 14, 12, coul[k], k == choisi, () -> choisi = kk);
			choix(g, new String[] {"eff.0", "eff.1", "eff.2", "eff.3", "eff.4"}, x + X + 26, yy, 40, eff[k], f -> { eff[kk] = f; r.putIntArray("effet", eff); });
		}
		texte(g, tr("palette"), x + 8, y + 173, GRIS);
		for (int i = 0; i < 16; i++) {
			final int ii = i;
			pastille(g, x + 8 + i * 19, y + 183, 17, 13, i, coul[choisi] == i, () -> { coul[choisi] = ii; r.putIntArray("couleur", coul); change(); });
		}
		filet(g, x + 8, y + 201, 304);
		// délai sans valeur, son, test
		texte(g, tr("fige"), x + 8, y + 212, GRIS);
		int fige = r.getInt("fige");
		regle(g, x + X, y + 210, fige == 0 ? tr("jamais").getString() : fige + " s", d -> r.putInt("fige", (int) Math.max(0, Math.min(600, fige + Math.signum(d) * (Math.abs(d) >= 10 ? 30 : 5)))));
		texte(g, tr("vers_alarme"), x + X + 84, y + 212, GRIS);
		texte(g, tr("son"), x + 186, y + 212, GRIS);
		choix(g, new String[] {"non", "oui"}, x + 214, y + 210, 26, r.getBoolean("son") ? 1 : 0, k -> r.putBoolean("son", k == 1));
		bouton(g, tr("test"), x + 274, y + 210, 38, 12, true, () -> envoyer(true));
	}
	private static double borne(int src, double v) { return src >= Voyant.REDSTONE ? Math.max(0, Math.min(15, v)) : v; }
	private static String uniteDe(String t) { Object[] v = Voyant.lire(t); return v == null || ((String) v[1]).isEmpty() ? "" : " " + v[1]; }
	private Component info(Voyant.BE be, int src) {
		if (be == null) return Component.empty();
		switch (src) {
			case Voyant.TABLEAU -> {
				if (be.lienTableau == null) return tr("info.sans_tableau");
				var l = Minecraft.getInstance().level; BlockPos p = BlockPos.of(be.lienTableau.getLong("pos"));
				String v = l != null && l.getBlockEntity(p) instanceof EmailBlockEntity e ? e.valeur(r.getInt("ligne")) : "";
				return tr("info.tableau", r.getInt("ligne") + 1, v.isEmpty() ? tr("aucune").getString() : v);
			}
			case Voyant.REDSTONE -> { return tr("info.redstone", be.texte); }
			case Voyant.CURSEUR -> {
				if (be.lienPupitre == null) return tr("info.sans_curseur");
				return tr("info.curseur", be.lienPupitre.getInt("curseur") + 1, be.texte);
			}
			default -> { return be.texte.isEmpty() ? tr("info.attente") : tr("info.liaison", be.texte); }
		}
	}
	@Override
	public boolean mouseClicked(double mx, double my, int b) {
		if (b == 0) for (Zone z : zones) if (mx >= z.x0() && mx < z.x1() && my >= z.y0() && my < z.y1()) {
			z.a().run();
			Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1f));
			return true;
		}
		return super.mouseClicked(mx, my, b);
	}
}
