package com.superscythe;

import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.MaceItem;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

/** Upgraded Mace: keeps the smash attack, adds Chain Pull + Dark Tracker. */
public class SuperScytheItem extends MaceItem {
    public SuperScytheItem(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult use(World world, PlayerEntity player, Hand hand) {
        if (world.isClient()) {
            return ActionResult.SUCCESS; // swing animation on the client
        }
        ServerPlayerEntity sp = (ServerPlayerEntity) player;
        ItemStack stack = player.getStackInHand(hand);

        // Sneak + right-click = Dark Tracker pulse
        if (sp.isSneaking()) {
            DarkTracker.pulse(sp);
            return ActionResult.SUCCESS;
        }

        // Right-click while already chained = release
        if (Grapple.isActive(sp)) {
            Grapple.release(sp, true);
            return ActionResult.SUCCESS;
        }

        if (player.getItemCooldownManager().isCoolingDown(stack)) {
            return ActionResult.PASS;
        }

        if (Grapple.fire(sp)) {
            player.getItemCooldownManager().set(stack, 20);
            stack.damage(1, sp, EquipmentSlot.MAINHAND);
        }
        return ActionResult.SUCCESS;
    }
}
