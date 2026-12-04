package fr.chatmort.airain.plans;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** Le cœur en main : son mode d'emploi au survol (pour que les deux joueurs le sachent sans demander). */
public class CoeurItem extends BlockItem {
	private final Machine machine;

	public CoeurItem(CoeurBlock b, Properties p) { super(b, p); this.machine = b.machine; }

	@Override
	public void appendHoverText(ItemStack s, TooltipContext c, List<Component> l, TooltipFlag f) {
		aide(machine, l);
	}

	/** Le mode d'emploi d'une machine, aussi affiché sur son plan. */
	static void aide(Machine m, List<Component> l) {
		int n = m == Machine.TRIAGE ? 3 : 2;
		for (int i = 1; i <= n; i++) l.add(Component.translatable("airain.machine." + m.id + ".aide" + i).withStyle(ChatFormatting.GRAY));
	}
}
