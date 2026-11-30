package ru.death.chaosshard.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import ru.death.chaosshard.core.TileCarrierBeetle;

/** Клиент → сервер: режим и канал Жука-переносчика из его окна. */
public class PacketBeetleConfig implements IMessage {

    private long pos;
    private boolean receive;
    private String channel = "";

    public PacketBeetleConfig() {
    }

    public PacketBeetleConfig(BlockPos pos, boolean receive, String channel) {
        this.pos = pos.toLong();
        this.receive = receive;
        this.channel = channel;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        pos = buf.readLong();
        receive = buf.readBoolean();
        channel = ByteBufUtils.readUTF8String(buf);
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeLong(pos);
        buf.writeBoolean(receive);
        ByteBufUtils.writeUTF8String(buf, channel);
    }

    public static class Handler implements IMessageHandler<PacketBeetleConfig, IMessage> {
        @Override
        public IMessage onMessage(PacketBeetleConfig m, MessageContext ctx) {
            EntityPlayerMP p = ctx.getServerHandler().player;
            p.getServerWorld().addScheduledTask(() -> {
                BlockPos at = BlockPos.fromLong(m.pos);
                if (p.getDistanceSq(at) > 8 * 8) {
                    return;
                }
                TileEntity te = p.world.getTileEntity(at);
                if (te instanceof TileCarrierBeetle && (((TileCarrierBeetle) te).getOwner() == null
                        || p.getUniqueID().equals(((TileCarrierBeetle) te).getOwner()))) {
                    ((TileCarrierBeetle) te).configure(m.receive, m.channel);
                }
            });
            return null;
        }
    }
}
