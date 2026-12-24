package fr.modeminecraft.item;

import fr.modeminecraft.entity.cargo.CargoEntity;
import fr.modeminecraft.entity.cargo.CargoRegistry;
import fr.modeminecraft.entity.cargo.ForkliftEntity;
import fr.modeminecraft.entity.cargo.GantryEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

import java.util.List;

/** Pose un engin de manutention ou une charge : palette, conteneur, chariot élévateur, portique, pont roulant. */
public class CargoItem extends Item {
    public enum What { PALLET, CONTAINER_20, CONTAINER_40, FORKLIFT, PORT_GANTRY, BRIDGE_CRANE }

    private final What what;

    public CargoItem(What what, Properties p) {
        super(p);
        this.what = what;
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        BlockPos pos = ctx.getClickedPos().relative(ctx.getClickedFace());
        float yaw = ctx.getPlayer() == null ? 0 : Math.round(ctx.getPlayer().getYRot() / 90f) * 90f;
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        Entity e = create(level, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, yaw);
        if (e == null) {
            return InteractionResult.FAIL;
        }
        if (e instanceof CargoEntity c && !level.noBlockCollision(e, c.footprint(e.getX(), e.getY(), e.getZ(), e.getYRot()).deflate(0.1))
                || e instanceof ForkliftEntity && !level.noBlockCollision(e, e.getBoundingBox().deflate(0.1))) {
            if (ctx.getPlayer() != null) {
                ctx.getPlayer().displayClientMessage(Component.translatable("message.modeminecraft.crane.noroom")
                        .withStyle(ChatFormatting.RED), true);
            }
            return InteractionResult.FAIL;
        }
        level.addFreshEntity(e);
        ctx.getItemInHand().consume(1, ctx.getPlayer());
        return InteractionResult.CONSUME;
    }

    private Entity create(Level level, double x, double y, double z, float yaw) {
        if (what == What.FORKLIFT) {
            ForkliftEntity f = CargoRegistry.FORKLIFT.get().create(level);
            if (f != null) {
                f.setPos(x, y, z);
                f.setup(yaw);
            }
            return f;
        }
        if (what == What.PORT_GANTRY || what == What.BRIDGE_CRANE) {
            GantryEntity g = CargoRegistry.GANTRY.get().create(level);
            if (g != null) {
                g.setPos(x, y, z);
                if (what == What.PORT_GANTRY) {
                    g.setup(GantryEntity.Kind.PORT, yaw, 18, 5, 14);
                } else {
                    g.setup(GantryEntity.Kind.BRIDGE, yaw, 6, 7, 8);
                }
            }
            return g;
        }
        CargoEntity c = CargoRegistry.CARGO.get().create(level);
        if (c != null) {
            c.setPos(x, y, z);
            CargoEntity.Kind kind = what == What.PALLET ? CargoEntity.Kind.PALLET
                    : what == What.CONTAINER_20 ? CargoEntity.Kind.CONTAINER_20 : CargoEntity.Kind.CONTAINER_40;
            c.setup(kind, level.random.nextInt(6), yaw, null);
        }
        return c;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext c, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.modeminecraft." + what.name().toLowerCase(java.util.Locale.ROOT))
                .withStyle(ChatFormatting.DARK_GRAY));
    }
}
