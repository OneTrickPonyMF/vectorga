package com.vectorga.client;

import com.vectorga.VectorgaMod;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;

/** Botón "Guía" pegado al costado izquierdo del inventario: abre la Guía de supervivencia (libro de Patchouli). */
@Mod.EventBusSubscriber(modid = VectorgaMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class GuideButton extends Button {
    public static final ResourceLocation BOOK = new ResourceLocation(VectorgaMod.MOD_ID, "guia");
    private static final ItemStack ICON = new ItemStack(Items.WRITTEN_BOOK);

    private static final int GAP = 4;
    private final InventoryScreen screen;

    private GuideButton(InventoryScreen screen) {
        super(screen.getGuiLeft() - 54 - GAP, screen.getGuiTop(), 54, 20, Component.translatable("vectorga.guia.boton"), b -> open(), DEFAULT_NARRATION);
        setTooltip(Tooltip.create(Component.translatable("vectorga.guia.tooltip")));
        this.screen = screen;
    }

    @SubscribeEvent
    public static void onInit(ScreenEvent.Init.Post event) {
        if (event.getScreen() instanceof InventoryScreen inv && ModList.get().isLoaded("patchouli")) {
            event.addListener(new GuideButton(inv));
        }
    }

    @Override
    protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        // Pegado al costado izquierdo del inventario; se mueve con él si se abre el libro de recetas.
        setPosition(screen.getGuiLeft() - getWidth() - GAP, screen.getGuiTop());
        super.renderWidget(g, mouseX, mouseY, partialTick);
        g.renderItem(ICON, getX() + 2, getY() + 2);
    }

    @Override
    public void renderString(GuiGraphics g, net.minecraft.client.gui.Font font, int color) {
        renderScrollingString(g, font, getMessage(), getX() + 20, getY(), getX() + getWidth() - 3,
                getY() + getHeight(), color);
    }

    /** Abre el libro con la API de Patchouli (por reflexión: Patchouli no es dependencia para compilar). */
    static void open() {
        try {
            Object api = Class.forName("vazkii.patchouli.api.PatchouliAPI").getMethod("get").invoke(null);
            Class.forName("vazkii.patchouli.api.PatchouliAPI$IPatchouliAPI")
                    .getMethod("openBookGUI", ResourceLocation.class).invoke(api, BOOK);
        } catch (ReflectiveOperationException | LinkageError e) {
            VectorgaMod.LOGGER.warn("Vectorga: no pude abrir la guía", e);
        }
    }
}
