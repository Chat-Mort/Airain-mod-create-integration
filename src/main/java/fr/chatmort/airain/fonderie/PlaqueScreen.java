package fr.chatmort.airain.fonderie;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/** 1.76 : écran de la plaque de dédicace (maquette validée, lot 21) : aperçu, deux lignes, finition, lettres, filet, coins. */
public class PlaqueScreen extends Screen {
	private static final int W = 236, H = 186;
	private static final int ROUGE_S = 0xFF6E0F16, ROUGE = 0xFFAF1D25, ROUGE_C = 0xFFD65046, ARD = 0xFF363A44, ARD2 = 0xFF2F333C, CREUX = 0xFF1E2128;
	private static final int OR = 0xFFE1BA6E, OR_S = 0xFF8A5E2E, OR_C = 0xFFF0CD82, T_NORM = 0xFFBE965A, T_NORM_C = 0xFFCDAA69, ENCRE = 0xFF3C1E0A;
	private static final int GRIS = 0xFF9696A0, GRIS_F = 0xFF787880;
	private final BlockPos pos;
	private final int nb;
	private final Plaque.BE apercu;          // copie locale pour l'aperçu (rien n'est posé dans le monde)
	private boolean sale; private int attente;
	private EditBox l1, l2;
	private record Zone(int x0, int y0, int x1, int y1, Runnable a) {}
	private final List<Zone> zones = new ArrayList<>();

	public PlaqueScreen(BlockPos pos, int nb, CompoundTag r) {
		super(Component.translatable("block.airain.dedication_plaque"));
		this.pos = pos; this.nb = nb;
		apercu = new Plaque.BE(pos, Plaque.BLOC.get().defaultBlockState());
		apercu.lire(r);
	}
	private int ox() { return width / 2 - W / 2; }
	private int oy() { return height / 2 - H / 2; }
	private static Component tr(String k, Object... a) { return Component.translatable("airain.plaque." + k, a); }
	private void change() { sale = true; }
	private void envoyer() { sale = false; attente = 0; PacketDistributor.sendToServer(new Plaque.Reglages(pos, apercu.reglages())); }
	@Override public void tick() { if (sale && ++attente >= 4) envoyer(); }
	@Override public void onClose() { if (sale) envoyer(); super.onClose(); }
	@Override public boolean isPauseScreen() { return false; }

	@Override
	protected void init() {
		int max = Plaque.lettres(nb);
		l1 = champ(ox() + 44, oy() + 69, apercu.ligne1, max, v -> { apercu.ligne1 = v; change(); });
		l2 = champ(ox() + 44, oy() + 83, apercu.ligne2, max, v -> { apercu.ligne2 = v; change(); });
		setInitialFocus(l1);
	}
	private EditBox champ(int x, int y, String v, int max, java.util.function.Consumer<String> f) {
		EditBox e = new EditBox(font, x, y, 180, 10, Component.empty());
		e.setBordered(false); e.setTextColor(0xEBE6DC); e.setMaxLength(max); e.setValue(v.length() > max ? v.substring(0, max) : v); e.setResponder(f);
		return addRenderableWidget(e);
	}

	private void R(GuiGraphics g, int x, int y, int w, int h, int c) { g.fill(x, y, x + w, y + h, c); }
	private void creux(GuiGraphics g, int x, int y, int w, int h) { R(g, x, y, w, h, ROUGE); R(g, x + 1, y + 1, w - 2, h - 2, CREUX); }
	private void bouton(GuiGraphics g, Component t, int x, int y, int w, int h, boolean actif, Runnable a) {
		R(g, x, y, w, h, OR_S); R(g, x, y, w - 1, h - 1, actif ? OR : T_NORM); R(g, x + 1, y + 1, w - 3, h - 3, actif ? OR_C : T_NORM_C);
		g.drawString(font, t, x + (w - font.width(t)) / 2, y + (h - 8) / 2, ENCRE, false);
		zones.add(new Zone(x, y, x + w, y + h, a));
	}
	private void choix(GuiGraphics g, String[] cles, int x, int y, int w, int actif, java.util.function.IntConsumer f) {
		for (int i = 0; i < cles.length; i++) { final int k = i; bouton(g, tr(cles[i]), x + i * (w + 2), y, w, 12, i == actif, () -> { f.accept(k); change(); }); }
	}

	@Override
	public void render(GuiGraphics g, int mx, int my, float pt) {
		zones.clear();
		renderBackground(g, mx, my, pt);
		int x = ox(), y = oy();
		// panneau d'ardoise cerclé de cramoisi
		R(g, x, y, W, H, ROUGE_S); R(g, x + 1, y + 1, W - 2, H - 2, ROUGE); R(g, x + 2, y + 2, W - 4, H - 4, ARD);
		for (int yy = y + 4; yy < y + H - 3; yy += 3) R(g, x + 3, yy, W - 6, 1, ARD2);
		for (int[] c : new int[][] {{x + 1, y + 1}, {x + W - 2, y + 1}, {x + 1, y + H - 2}, {x + W - 2, y + H - 2}}) R(g, c[0], c[1], 1, 1, ROUGE_C);
		g.drawString(font, title.copy().withStyle(s -> s.withBold(true)), x + 8, y + 6, OR, false);
		// aperçu
		creux(g, x + 20, y + 18, 196, 44);
		apercu(g, x + 22, y + 20, 192, 40);
		// lignes
		g.drawString(font, tr("ligne", 1), x + 8, y + 70, GRIS, false); creux(g, x + 40, y + 67, 188, 12);
		g.drawString(font, tr("ligne", 2), x + 8, y + 84, GRIS, false); creux(g, x + 40, y + 81, 188, 12);
		g.drawString(font, tr("limite", nb, Plaque.lettres(nb)), x + 40, y + 96, GRIS_F, false);
		g.drawString(font, tr("fini"), x + 8, y + 109, GRIS, false);
		choix(g, new String[] {"fini.0", "fini.1", "fini.2", "fini.3"}, x + 48, y + 107, 42, apercu.fini, k -> apercu.fini = k);
		g.drawString(font, tr("lettres"), x + 8, y + 125, GRIS, false);
		choix(g, new String[] {"lettres.0", "lettres.1", "lettres.2"}, x + 48, y + 123, 57, apercu.lettres, k -> apercu.lettres = k);
		g.drawString(font, tr("bord"), x + 8, y + 141, GRIS, false);
		choix(g, new String[] {"bord.2", "bord.1", "bord.0"}, x + 48, y + 139, 57, 2 - apercu.bord, k -> apercu.bord = 2 - k);
		g.drawString(font, tr("coins"), x + 8, y + 157, GRIS, false);
		choix(g, new String[] {"coins.1", "coins.0"}, x + 48, y + 155, 57, 1 - apercu.coins, k -> apercu.coins = 1 - k);
		bouton(g, Component.translatable("gui.done"), x + 176, y + 168, 52, 12, true, this::onClose);
		for (var w : renderables) w.render(g, mx, my, pt);
	}
	/** La plaque telle qu'elle sera posée, réduite pour tenir dans le cadre (texture de la plaque, lettres gravées). */
	private void apercu(GuiGraphics g, int x, int y, int w, int h) {
		boolean deux = !apercu.ligne2.isEmpty();
		int th = deux ? 48 : 32, tw = nb * 64;
		float s = Math.min((float) w / tw, (float) h / th);
		var rl = PlaqueRendu.texture(nb, th, apercu.fini, apercu.bord, apercu.coins);
		g.pose().pushPose();
		g.pose().translate(x + (w - tw * s) / 2f, y + (h - th * s) / 2f, 0);
		g.pose().scale(s, s, 1);
		g.blit(rl, 0, 0, 0, 0, tw, th, tw, th);
		String[] L = deux ? new String[] {apercu.ligne1, apercu.ligne2} : new String[] {apercu.ligne1};
		int haut = 7 * L.length + 3 * (L.length - 1), ytop = (th - haut) / 2;
		int encre = PlaqueRendu.encre(apercu.lettres, apercu.fini), lis = PlaqueRendu.FINIS[apercu.fini][0];
		for (int i = 0; i < L.length; i++) {
			int lx = (tw - font.width(L[i])) / 2, ly = ytop + i * 10;
			g.drawString(font, L[i], lx, ly + 1, 0xFF000000 | lis, false);
			g.drawString(font, L[i], lx, ly, 0xFF000000 | encre, false);
		}
		g.pose().popPose();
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
