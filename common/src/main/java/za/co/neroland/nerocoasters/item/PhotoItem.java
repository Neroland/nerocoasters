package za.co.neroland.nerocoasters.item;

import java.util.Locale;
import java.util.function.Consumer;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerocoasters.design.PlanCode;
import za.co.neroland.nerocoasters.menu.Names;
import za.co.neroland.nerocoasters.network.ClientSink;
import za.co.neroland.nerocoasters.registry.ModDataComponents;
import za.co.neroland.nerocoasters.registry.ModItems;
import za.co.neroland.nerocoasters.ride.Photo;

/** An on-ride photo. Using it opens the picture. */
public class PhotoItem extends Item {

    public PhotoItem(Item.Properties properties) {
        super(properties);
    }

    public static ItemStack of(Photo photo) {
        ItemStack stack = new ItemStack(ModItems.RIDE_PHOTO.get());
        ModDataComponents.setPhoto(stack, photo);
        return stack;
    }

    /** The picture on {@code stack}; null when it shows nothing. */
    public static @Nullable Photo photo(ItemStack stack) {
        return stack.getItem() instanceof PhotoItem ? ModDataComponents.photo(stack) : null;
    }

    @Override
    //? if >=1.21.2 {
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
    //?} else {
    /*public net.minecraft.world.InteractionResultHolder<ItemStack> use(Level level, Player player,
            InteractionHand hand) {
    *///?}
        ItemStack stack = player.getItemInHand(hand);
        Photo photo = photo(stack);
        if (photo != null && level.isClientSide()) {
            ClientSink.Holder.get().photo(photo);
        }
        //? if >=1.21.2 {
        return photo == null ? InteractionResult.PASS : InteractionResult.SUCCESS;
        //?} else {
        /*return photo == null ? net.minecraft.world.InteractionResultHolder.pass(stack)
                : net.minecraft.world.InteractionResultHolder.success(stack);
        *///?}
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
            Consumer<Component> lines, TooltipFlag flag) {
        Photo photo = photo(stack);
        if (photo != null) {
            // Not only the camera can have made it.
            String ride = PlanCode.name(photo.ride());
            lines.accept((ride.isEmpty() ? Names.family(photo.livery().family()).copy() : Component.literal(ride))
                    .withStyle(ChatFormatting.WHITE));
            lines.accept(facts(photo).withStyle(ChatFormatting.GREEN));
            photo.name().map(PlanCode::name).filter(name -> !name.isEmpty()).ifPresent(name -> lines
                    .accept(Component.translatable("nerocoasters.photo.rider", name).withStyle(ChatFormatting.GRAY)));
        }
        Tooltips.add(getDescriptionId(), lines);
    }

    private static MutableComponent facts(Photo photo) {
        return Component.translatable("nerocoasters.photo.facts", number(photo.speed()), number(photo.force()),
                Math.round(photo.height()));
    }

    private static String number(float value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }
}
