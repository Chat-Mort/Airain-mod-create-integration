package fr.chatmort.airain.plans;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Un plan impérial : la planche d'ingénieur d'une machine, avec la note de son auteur dans la marge.
 * Au clic droit, il donne le schéma de Create de la machine (le plan est gardé) ; il sert ensuite à fabriquer le cœur.
 */
public class PlanImperialItem extends Item {
	public final Machine machine;

	public PlanImperialItem(Machine m, Properties p) { super(p); this.machine = m; }

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand main) {
		ItemStack pile = p.getItemInHand(main);
		if (level.isClientSide) return InteractionResultHolder.success(pile);
		ItemStack schema = com.simibubi.create.content.schematics.SchematicItem.create(level, machine.schema(), fr.chatmort.airain.comptoir.PlanItem.PROPRIETAIRE);
		schema.set(DataComponents.CUSTOM_NAME, Component.translatable("item.airain." + machine.plan()).withStyle(s -> s.withItalic(false)));
		if (!p.getInventory().add(schema)) p.drop(schema, false);
		level.playSound(null, p.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1f, 0.7f);
		p.getCooldowns().addCooldown(this, 40);
		return InteractionResultHolder.consume(pile);
	}

	@Override
	public void appendHoverText(ItemStack s, TooltipContext c, List<Component> l, TooltipFlag f) {
		l.add(Component.translatable("airain.plan_imperial." + machine.id + ".auteur").withStyle(ChatFormatting.GOLD));
		l.add(Component.translatable("airain.plan_imperial." + machine.id + ".note").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
		CoeurItem.aide(machine, l);
		l.add(Component.translatable("airain.plan_imperial.aide").withStyle(ChatFormatting.DARK_GRAY));
	}
}
