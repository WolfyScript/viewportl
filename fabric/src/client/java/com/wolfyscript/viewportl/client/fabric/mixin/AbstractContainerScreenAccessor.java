package com.wolfyscript.viewportl.client.fabric.mixin;

import net.minecraft.client.gui.components.inventory.SlotGroup;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.util.List;

@Mixin(AbstractContainerScreen.class)
public interface AbstractContainerScreenAccessor {

    @Accessor("slotGroups")
    List<SlotGroup> viewportl_getSlotGroups();

    @Accessor("isQuickCrafting")
    boolean viewportl_isQuickCrafting();

    @Accessor("isQuickCrafting")
    void viewportl_setIsQuickCrafting(boolean value);

    @Accessor("doubleclick")
    boolean viewportl_isDoubleClick();

    @Accessor("doubleclick")
    void viewportl_setDoubleClick(boolean value);

    @Accessor("lastClickSlotWidget")
    SlotWidget viewportl_getLastClickSlotWidget();

    @Accessor("lastClickSlotWidget")
    void viewportl_setLastClickSlotWidget(SlotWidget value);

    @Accessor("skipNextRelease")
    boolean viewportl_skipNextRelease();

    @Accessor("skipNextRelease")
    void viewportl_setSkipNextRelease(boolean value);

    @Accessor("quickCraftingButton")
    int viewportl_getQuickCraftingButton();

    @Invoker("tryPickUpItem")
    void viewportl_tryPickUpItem(final @Nullable SlotWidget slotWidget, final int slotId, final int button, final boolean cloning, final boolean hasShiftDown);

    @Invoker("setupQuickCrafting")
    void viewportl_setupQuickCrafting(final boolean shouldBeCharitable, final boolean shouldBeGreedy, final boolean cloning, final int button);

    @Invoker("shouldAddSlotToQuickCraft")
    boolean viewportl_shouldAddSlotToQuickCraft(final SlotWidget slotWidget, final ItemStack carried, final boolean doublePress);

    @Invoker("recalculateQuickCraftRemaining")
    void viewportl_recalculateQuickCraftRemaining();

    @Invoker("handleDoublePress")
    boolean viewportl_handleDoublePress(final @Nullable SlotWidget slotWidget, final boolean isDoublePress, final boolean hasShiftDown, final int button);

    @Invoker("quickCraftToSlots")
    void viewportl_quickCraftToSlots();

    @Invoker("releaseCarriedItem")
    void viewportl_releaseCarriedItem(final @Nullable SlotWidget slotWidget, final int slotId, final int button, final boolean cloning, final boolean hasShiftDown);

}
