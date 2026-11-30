package ru.death.chaosshard.core;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.ClickType;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraftforge.items.SlotItemHandler;

/** Окно жука: 9 ячеек-образцов фильтра (предмет не тратится) и сумка игрока. */
public class ContainerCarrierBeetle extends Container {

    public static final int FX = 8, FY = 74, PX = 8, PY = 108;
    public final TileCarrierBeetle tile;

    public ContainerCarrierBeetle(EntityPlayer player, TileCarrierBeetle tile) {
        this.tile = tile;
        for (int i = 0; i < TileCarrierBeetle.FILTER; i++) {
            addSlotToContainer(new SlotItemHandler(tile.filter, i, FX + i * 18, FY) {
                @Override
                public boolean canTakeStack(EntityPlayer p) {
                    return false;
                }
            });
        }
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 9; c++) {
                addSlotToContainer(new Slot(player.inventory, c + r * 9 + 9, PX + c * 18, PY + r * 18));
            }
        }
        for (int c = 0; c < 9; c++) {
            addSlotToContainer(new Slot(player.inventory, c, PX + c * 18, PY + 58));
        }
    }

    /** Ячейки фильтра — образцы: клик предметом кладёт его копию, пустой рукой — очищает. */
    @Override
    public ItemStack slotClick(int slotId, int dragType, ClickType type, EntityPlayer player) {
        if (slotId >= 0 && slotId < TileCarrierBeetle.FILTER) {
            ItemStack held = player.inventory.getItemStack();
            tile.filter.setStackInSlot(slotId, held.isEmpty() ? ItemStack.EMPTY : net.minecraftforge.items.ItemHandlerHelper.copyStackWithSize(held, 1));
            return ItemStack.EMPTY;
        }
        return super.slotClick(slotId, dragType, type, player);
    }

    @Override
    public boolean canInteractWith(EntityPlayer p) {
        return !tile.isInvalid() && p.getDistanceSq(tile.getPos()) <= 64;
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        if (index >= TileCarrierBeetle.FILTER) {
            Slot s = inventorySlots.get(index);
            if (s != null && s.getHasStack()) {
                // Shift-клик из сумки — образец в первую свободную ячейку фильтра
                for (int i = 0; i < TileCarrierBeetle.FILTER; i++) {
                    if (tile.filter.getStackInSlot(i).isEmpty()) {
                        tile.filter.setStackInSlot(i, net.minecraftforge.items.ItemHandlerHelper.copyStackWithSize(s.getStack(), 1));
                        break;
                    }
                }
            }
        }
        return ItemStack.EMPTY;
    }
}
