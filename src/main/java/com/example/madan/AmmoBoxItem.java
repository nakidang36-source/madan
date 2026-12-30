package com.example.madan;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import java.util.List;

public class AmmoBoxItem extends Item {
    public static final int SIZE = 12;

    public AmmoBoxItem() {
        super(new Item.Properties().stacksTo(1));
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        int used = stack.hasTag() ? stack.getTag().getInt("Used") : 0;
        lines.add(Component.literal("Còn " + (SIZE - used) + "/" + SIZE + " viên"));
    }
}
