package com.michaelsebero.manytweaks.slimes;

import com.michaelsebero.manytweaks.client.SlimeTextures;
import io.netty.buffer.ByteBuf;
import net.minecraft.item.EnumDyeColor;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public final class ColorMessage implements IMessage {

    private int entityId;
    private EnumDyeColor color;

    public ColorMessage() { }

    ColorMessage(int entityId, EnumDyeColor color) {
        this.entityId = entityId;
        this.color = color;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        entityId = buf.readInt();
        color = EnumDyeColor.byMetadata(buf.readByte());
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(entityId);
        buf.writeByte(color.getMetadata());
    }

    public static final class Handler implements IMessageHandler<ColorMessage, IMessage> {

        @Override
        public IMessage onMessage(ColorMessage message, MessageContext context) {
            SlimeTextures.receive(message.entityId, message.color);
            return null;
        }
    }
}
