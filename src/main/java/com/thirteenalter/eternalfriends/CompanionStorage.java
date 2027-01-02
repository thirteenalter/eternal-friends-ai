package com.thirteenalter.eternalfriends;

import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.neoforged.neoforge.common.util.INBTSerializable;
import org.jetbrains.annotations.Nullable;

/** Stored with the owner's inventory so a transfer cannot be split across two save files. */
final class CompanionStorage implements INBTSerializable<CompoundTag> {
    static final int BASE_SIZE = 27;
    static final int EXPANDED_SIZE = 54;
    static final int EXPANSION_LEVEL = 50;

    private SimpleContainer inventory = new SimpleContainer(BASE_SIZE);
    private UUID companionId;
    private CompoundTag invalidData;

    @Nullable SimpleContainer forCompanion(Companion companion) {
        if (invalidData != null || (companionId != null && !companionId.equals(companion.getUUID()))) {
            return null;
        }
        companionId = companion.getUUID();
        if (inventory.getContainerSize() == BASE_SIZE && companion.progressionLevel() >= EXPANSION_LEVEL) {
            SimpleContainer enlarged = new SimpleContainer(EXPANDED_SIZE);
            for (int slot = 0; slot < BASE_SIZE; slot++) {
                enlarged.setItem(slot, inventory.removeItemNoUpdate(slot));
            }
            inventory = enlarged;
        }
        return inventory;
    }

    boolean holds(Container container) { return invalidData == null && inventory == container; }

    @Override
    public CompoundTag serializeNBT(HolderLookup.Provider registries) {
        if (invalidData != null) {
            return invalidData.copy();
        }
        var tag = new CompoundTag();
        if (companionId != null) {
            tag.putUUID("Companion", companionId);
        }
        tag.putInt("Capacity", inventory.getContainerSize());
        return ContainerHelper.saveAllItems(tag, inventory.getItems(), registries);
    }

    @Override
    public void deserializeNBT(HolderLookup.Provider registries, CompoundTag tag) {
        int size = tag.getInt("Capacity");
        if (!tag.contains("Capacity", Tag.TAG_INT) || (size != BASE_SIZE && size != EXPANDED_SIZE)
                || !(tag.get("Items") instanceof ListTag entries)
                || (!entries.isEmpty() && entries.getElementType() != Tag.TAG_COMPOUND)
                || (!tag.hasUUID("Companion") && (tag.contains("Companion") || !entries.isEmpty()))) {
            invalidData = tag.copy();
            return;
        }

        var loaded = new SimpleContainer(size);
        ContainerHelper.loadAllItems(tag, loaded.getItems(), registries);
        long occupiedSlots = loaded.getItems().stream().filter(stack -> !stack.isEmpty()).count();
        if (occupiedSlots != entries.size()) {
            invalidData = tag.copy();
            return;
        }
        invalidData = null;
        inventory = loaded;
        companionId = tag.hasUUID("Companion") ? tag.getUUID("Companion") : null;
    }
}
