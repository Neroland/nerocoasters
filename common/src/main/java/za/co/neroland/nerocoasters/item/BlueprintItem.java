package za.co.neroland.nerocoasters.item;

import java.util.function.Consumer;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerocoasters.design.PlanCode;
import za.co.neroland.nerocoasters.design.RidePlan;
import za.co.neroland.nerocoasters.menu.Names;
import za.co.neroland.nerocoasters.registry.ModDataComponents;

/** Paper for the plan of a ride: a Ride Designer writes on it and reads it. It never says who drew the ride. */
public class BlueprintItem extends Item {

    /** The code last read and what was on it: a tooltip asks for the same one every frame. */
    private record Last(String code, PlanCode.@Nullable Shared shared) {
    }

    private static volatile @Nullable Last last;

    public BlueprintItem(Item.Properties properties) {
        super(properties);
    }

    /** What is drawn on {@code stack}; null for an empty blueprint, one that cannot be read, and any other item. */
    public static PlanCode.@Nullable Shared read(ItemStack stack) {
        String code = stack.getItem() instanceof BlueprintItem ? ModDataComponents.code(stack) : null;
        if (code == null) {
            return null;
        }
        Last known = last;
        if (known == null || !known.code.equals(code)) {
            known = new Last(code, PlanCode.read(code));
            last = known;
        }
        return known.shared;
    }

    /** The plan on {@code stack}, without a place in the world; null when there is none. */
    public static @Nullable RidePlan plan(ItemStack stack) {
        PlanCode.Shared shared = read(stack);
        return shared == null ? null : shared.plan();
    }

    /** One blueprint like {@code stack} with {@code plan} on it; null when the plan is empty or too big for paper. */
    public static @Nullable ItemStack withPlan(ItemStack stack, String name, RidePlan plan) {
        String code = PlanCode.write(name, plan);
        if (code == null) {
            return null;
        }
        ItemStack out = stack.copyWithCount(1);
        ModDataComponents.setCode(out, code);
        return out;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
            Consumer<Component> lines, TooltipFlag flag) {
        PlanCode.Shared shared = read(stack);
        if (shared != null) {
            RidePlan plan = shared.plan();
            if (!shared.name().isEmpty()) {
                lines.accept(Component.literal(shared.name()).withStyle(ChatFormatting.WHITE));
            }
            lines.accept(Names.family(plan.livery().family()).copy().withStyle(ChatFormatting.GREEN));
            lines.accept(Component.translatable("nerocoasters.blueprint.facts", plan.nodes().size(), plan.trains(),
                    plan.cars()).withStyle(ChatFormatting.GRAY));
        }
        Tooltips.add(getDescriptionId(), lines);
    }
}
