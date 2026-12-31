package com.oceanorealista;

import com.oceanorealista.agua.Simulacion;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** Clic: coloca un cubo de 900 gotas. Agachado + clic: quita el agua. */
public class CubetaAgua extends Item {
    public CubetaAgua(Properties propiedades) {
        super(propiedades);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand mano) {
        ItemStack pila = player.getItemInHand(mano);
        if (level.isClientSide) {
            if (player.isShiftKeyDown()) {
                Simulacion.limpiar();
            } else {
                BlockHitResult golpe = getPlayerPOVHitResult(level, player, ClipContext.Fluid.NONE);
                BlockPos donde = golpe.getType() == HitResult.Type.BLOCK
                        ? golpe.getBlockPos().relative(golpe.getDirection())
                        : BlockPos.containing(player.getEyePosition().add(player.getLookAngle().scale(3)));
                if (Simulacion.colocar(level, donde)) {
                    player.playSound(net.minecraft.sounds.SoundEvents.BUCKET_EMPTY, 1.0F, 1.0F);
                } else {
                    player.displayClientMessage(Component.literal("Limite de agua alcanzado. Usa /water clear"), true);
                }
            }
        }
        return InteractionResultHolder.sidedSuccess(pila, level.isClientSide);
    }
}
