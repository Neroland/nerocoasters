package za.co.neroland.nerocoasters.registry;

import com.mojang.serialization.Codec;

//? if >=1.20.5 {
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
//?} else {
/*import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
*///?}
import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerocoasters.NeroCoastersCommon;
import za.co.neroland.nerocoasters.design.PlanCode;
import za.co.neroland.nerocoasters.ride.Photo;
//? if >=1.20.5 {
import za.co.neroland.nerolandcore.registry.RegistrationProvider;
import za.co.neroland.nerolandcore.registry.RegistrationProvider.RegistryEntry;
//?}

/**
 * What NeroCoasters' items keep: the plan on a blueprint, as its share code, and the picture on a photo. Item components
 * from 1.20.5; before that the same data under the same names in the item's tag.
 */
public final class ModDataComponents {

    private static final Codec<String> CODE = Codec.STRING;

    //? if >=1.20.5 {
    public static final RegistrationProvider<DataComponentType<?>> COMPONENTS =
            RegistrationProvider.get(Registries.DATA_COMPONENT_TYPE, NeroCoastersCommon.MOD_ID);

    /** {@code nerocoasters:blueprint}. */
    private static final RegistryEntry<DataComponentType<String>> BLUEPRINT =
            COMPONENTS.register("blueprint", key -> DataComponentType.<String>builder()
                    .persistent(CODE)
                    .networkSynchronized(ByteBufCodecs.stringUtf8(PlanCode.LONGEST))
                    .build());

    /** {@code nerocoasters:photo}. */
    private static final RegistryEntry<DataComponentType<Photo>> PHOTO =
            COMPONENTS.register("photo", key -> DataComponentType.<Photo>builder()
                    .persistent(Photo.CODEC)
                    .networkSynchronized(ByteBufCodecs.fromCodecWithRegistries(Photo.CODEC))
                    .build());
    //?} else {
    /*private static final String BLUEPRINT = NeroCoastersCommon.MOD_ID + ":blueprint";
    private static final String PHOTO = NeroCoastersCommon.MOD_ID + ":photo";

    private static <T> @Nullable T read(ItemStack stack, String name, Codec<T> codec) {
        CompoundTag tag = stack.getTag();
        return tag == null || !tag.contains(name) ? null
                : codec.parse(NbtOps.INSTANCE, tag.get(name)).result().orElse(null);
    }

    private static <T> void write(ItemStack stack, String name, Codec<T> codec, T value) {
        codec.encodeStart(NbtOps.INSTANCE, value).result().ifPresent(tag -> stack.getOrCreateTag().put(name, tag));
    }
    *///?}

    private ModDataComponents() {
    }

    /** The share code on a blueprint; null on an empty one. */
    public static @Nullable String code(ItemStack stack) {
        //? if >=1.20.5 {
        return stack.get(BLUEPRINT.get());
        //?} else {
        /*return read(stack, BLUEPRINT, CODE);
        *///?}
    }

    public static void setCode(ItemStack stack, String code) {
        //? if >=1.20.5 {
        stack.set(BLUEPRINT.get(), code);
        //?} else {
        /*write(stack, BLUEPRINT, CODE, code);
        *///?}
    }

    /** The picture on a photo; null when there is none. */
    public static @Nullable Photo photo(ItemStack stack) {
        //? if >=1.20.5 {
        return stack.get(PHOTO.get());
        //?} else {
        /*return read(stack, PHOTO, Photo.CODEC);
        *///?}
    }

    public static void setPhoto(ItemStack stack, Photo photo) {
        //? if >=1.20.5 {
        stack.set(PHOTO.get(), photo);
        //?} else {
        /*write(stack, PHOTO, Photo.CODEC, photo);
        *///?}
    }

    /** Forces registration (common init step 3). */
    public static void init() {
    }
}
