package com.thirteenalter.eternalfriends;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

final class CompanionInventoryMenu extends ChestMenu {
    private final Player viewer;
    private final @Nullable Companion companion;

    CompanionInventoryMenu(MenuType<ChestMenu> type, int id, Inventory playerInventory,
                           Container slots, @Nullable Companion companion) {
        super(type, id, playerInventory, slots, slots.getContainerSize() / 9);
        this.viewer = playerInventory.player;
        this.companion = companion;
    }

    static ChestMenu smallClient(int id, Inventory inventory) {
        return new CompanionInventoryMenu(EternalFriends.SMALL_PACK.get(), id, inventory,
                new SimpleContainer(CompanionStorage.BASE_SIZE), null);
    }

    static ChestMenu largeClient(int id, Inventory inventory) {
        return new CompanionInventoryMenu(EternalFriends.LARGE_PACK.get(), id, inventory,
                new SimpleContainer(CompanionStorage.EXPANDED_SIZE), null);
    }

    static boolean canAccess(ServerPlayer player, Companion companion) {
        return !player.isSpectator() && companion.canInteract(player) && player.distanceToSqr(companion) <= 36;
    }

    @Override
    public boolean stillValid(Player player) {
        if (viewer != player) {
            return false;
        }
        return companion == null ? player.level().isClientSide()
                : player instanceof ServerPlayer serverPlayer && canAccess(serverPlayer, companion)
                        && serverPlayer.getData(EternalFriends.COMPANION_STORAGE).holds(getContainer());
    }

    @Override
    public void clicked(int slot, int button, ClickType clickType, Player player) {
        // Quick moves stay in the two saved inventories. No cursor stacks or item drops.
        if (clickType == ClickType.QUICK_MOVE && slot >= 0 && slot < slots.size() && stillValid(player)) {
            super.clicked(slot, button, clickType, player);
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return index >= 0 && index < slots.size() && stillValid(player) ? super.quickMoveStack(player, index) : ItemStack.EMPTY;
    }
}
