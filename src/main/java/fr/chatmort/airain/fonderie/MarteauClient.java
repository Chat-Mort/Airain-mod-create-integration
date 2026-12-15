package fr.chatmort.airain.fonderie;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** 1.69 : côté client du marteau-pilon (la touche Ctrl n'est connue que du jeu du joueur). */
public final class MarteauClient {
	private MarteauClient() {}
	static boolean ctrl() { return net.minecraft.client.gui.screens.Screen.hasControlDown(); }

	/** 2.0 : moment du dernier changement de mode, pour faire trembler la tête du marteau en main. */
	private static long bascule = -1000;
	static final int DUREE = 14;

	static void basculer(InteractionHand main) {
		var l = Minecraft.getInstance().level;
		if (l != null) bascule = l.getGameTime();
		PacketDistributor.sendToServer(new MarteauPilon.Mode(main == InteractionHand.MAIN_HAND));
	}

	/** 2.0 : en main, la tête du marteau tremble et se soulève pendant le changement de mode (le jet de vapeur vient du serveur). */
	static final IClientItemExtensions EXTENSION = new IClientItemExtensions() {
		@Override
		public boolean applyForgeHandTransform(PoseStack ps, LocalPlayer p, HumanoidArm bras, ItemStack s, float pt, float equipe, float coup) {
			if (p.level() == null) return false;
			// 2.0 : recul de chaque coup (plus lourd en 5 × 5)
			float c = fr.chatmort.airain.effets.GestesClient.local(fr.chatmort.airain.effets.Geste.MARTEAU_LOURD, pt), f = 0;
			if (c >= 0 && c < .35f) f = 1.6f * (1 - c / .35f);
			else if ((c = fr.chatmort.airain.effets.GestesClient.local(fr.chatmort.airain.effets.Geste.MARTEAU_COUP, pt)) >= 0 && c < .22f) f = 1 - c / .22f;
			if (f > 0) { f = f * f; ps.translate(0, 0.04f * f, 0.09f * f); ps.mulPose(com.mojang.math.Axis.XP.rotationDegrees(14 * f)); }
			float t = (p.level().getGameTime() - bascule) + pt;
			if (t < 0 || t > DUREE) return false;
			float k = 1f - t / DUREE;                                   // le tremblement s'éteint
			float tremble = (float) Math.sin(t * 2.7f) * 0.018f * k;
			float leve = (float) Math.sin(Math.PI * t / DUREE) * 0.07f;   // la tête se soulève puis retombe
			ps.translate(tremble, leve * 0.6f, 0);
			ps.mulPose(com.mojang.math.Axis.ZP.rotationDegrees((float) Math.sin(t * 3.1f) * 3.5f * k));
			return false;                                              // les placements du jeu s'appliquent ensuite
		}
	};

	public static void extensions(RegisterClientExtensionsEvent e) { e.registerItem(EXTENSION, MarteauPilon.MARTEAU.get()); }
}
