package za.co.neroland.nerocoasters.client.screen;

import com.mojang.blaze3d.platform.NativeImage;
//? if >=1.21.5 {
import com.mojang.blaze3d.systems.RenderSystem;
//?}

import net.minecraft.client.Minecraft;
//? if >=26.4 {
import net.minecraft.client.gui.GuiPipeline;
//?}
import net.minecraft.client.gui.GuiGraphicsExtractor;
//? if >=1.21.5 && <26.4 {
/*import net.minecraft.client.renderer.RenderPipelines;
*///?}
//? if <26.4 {
/*import net.minecraft.client.renderer.texture.DynamicTexture;
*///?}
//? if >=26.4 {
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
//?}
import net.minecraft.resources.Identifier;

import za.co.neroland.nerocoasters.NeroCoastersCommon;

/** The one texture the Ride Designer's picture of a ride is shown with. Only changed when the picture is. */
final class PlanPicture {

    private static final Identifier ID = Identifier.fromNamespaceAndPath(NeroCoastersCommon.MOD_ID, "ride_designer_picture");

    private final int width;
    private final int height;
    //? if >=26.4 {
    private final NativeImage image;
    private final TextureResources texture;
    //?} else {
    /*private final DynamicTexture texture;
    *///?}

    PlanPicture(int width, int height) {
        this.width = width;
        this.height = height;
        //? if >=26.4 {
        image = new NativeImage(width, height, true);
        com.mojang.renderpearl.api.device.GpuDevice device = RenderSystem.getDevice();
        com.mojang.renderpearl.api.textures.GpuTexture gpu = device.createTexture("NeroCoasters ride designer",
                com.mojang.renderpearl.api.textures.GpuTexture.USAGE_COPY_DST
                        | com.mojang.renderpearl.api.textures.GpuTexture.USAGE_TEXTURE_BINDING,
                com.mojang.renderpearl.api.GpuFormat.RGBA8_UNORM, width, height, 1, 1);
        texture = new TextureResources(gpu, device.createTextureView(gpu), RenderSystem.getSamplerCache()
                .getRepeat(com.mojang.renderpearl.api.textures.FilterMode.NEAREST));
        Minecraft.getInstance().getTextureManager().registerProvider(ID, new ExternalTextureProvider(texture));
        //?} else if >=1.21.5 {
        /*texture = new DynamicTexture("NeroCoasters ride designer", width, height, true);
        Minecraft.getInstance().getTextureManager().register(ID, texture);
        *///?} else {
        /*texture = new DynamicTexture(width, height, true);
        Minecraft.getInstance().getTextureManager().register(ID, texture);
        *///?}
    }

    /** Shows {@code pixels}, row by row, alpha red green blue. */
    void show(int[] pixels) {
        //? if <26.4 {
        /*NativeImage image = texture.getPixels();
        if (image == null) {
            return;
        }
        *///?}
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int argb = pixels[y * width + x];
                //? if >=1.21.2 {
                image.setPixel(x, y, argb);
                //?} else {
                /*image.setPixelRGBA(x, y, argb & 0xFF00FF00 | argb >> 16 & 0xFF | (argb & 0xFF) << 16);
                *///?}
            }
        }
        //? if >=26.4 {
        image.writeToGpuTexture(RenderSystem.getDevice().createCommandEncoder(), texture.texture());
        //?} else {
        /*texture.upload();
        *///?}
    }

    void blit(GuiGraphicsExtractor graphics, int x, int y, int w, int h) {
        //? if >=26.4 {
        graphics.blit(GuiPipeline.TEXTURED, ID, x, y, 0F, 0F, w, h, width, height, width, height);
        //?} else if >=1.21.2 {
        /*graphics.blit(RenderPipelines.GUI_TEXTURED, ID, x, y, 0F, 0F, w, h, width, height, width, height);
        *///?} else {
        /*graphics.blit(ID, x, y, w, h, 0F, 0F, width, height, width, height);
        *///?}
    }

    void close() {
        Minecraft.getInstance().getTextureManager().release(ID);
        //? if >=26.4 {
        texture.close();
        image.close();
        //?}
    }
}
