package dev.sandbox.qol.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.sandbox.qol.SandboxQol;
import dev.sandbox.qol.event.PacketEvent;
import dev.sandbox.qol.util.PacketBypass;
import net.minecraft.network.ClientConnection;
import net.minecraft.network.NetworkSide;
import net.minecraft.network.listener.PacketListener;
import net.minecraft.network.packet.Packet;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(ClientConnection.class)
public abstract class ClientConnectionMixin {
    @WrapMethod(method = "send(Lnet/minecraft/network/packet/Packet;)V")
    private void sandboxqol$send(Packet<?> packet, Operation<Void> original) {
        if (PacketBypass.isActive() || packet.getPacketType().side() != NetworkSide.SERVERBOUND) {
            original.call(packet);
            return;
        }

        PacketEvent.Send event = SandboxQol.events().post(new PacketEvent.Send(packet));
        if (event.isCancelled()) {
            return;
        }
        original.call(event.getPacket());
    }

    @WrapMethod(method = "handlePacket")
    private static void sandboxqol$receive(Packet<?> packet, PacketListener listener, Operation<Void> original) {
        if (PacketBypass.isActive() || packet.getPacketType().side() != NetworkSide.CLIENTBOUND) {
            original.call(packet, listener);
            return;
        }

        PacketEvent.Receive event = SandboxQol.events().post(new PacketEvent.Receive(packet));
        if (event.isCancelled()) {
            return;
        }
        original.call(event.getPacket(), listener);
    }
}
