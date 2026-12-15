package dev.sandbox.qol.mixin;

import dev.sandbox.qol.SandboxQol;
import dev.sandbox.qol.event.PlayerMotionEvent;
import net.minecraft.client.network.ClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayerEntity.class)
public abstract class ClientPlayerEntityMixin {
    @Unique
    private boolean sandboxqol$overridden;
    @Unique
    private double sandboxqol$savedX;
    @Unique
    private double sandboxqol$savedY;
    @Unique
    private double sandboxqol$savedZ;
    @Unique
    private float sandboxqol$savedYaw;
    @Unique
    private float sandboxqol$savedPitch;
    @Unique
    private boolean sandboxqol$savedOnGround;

    @Inject(method = "sendMovementPackets", at = @At("HEAD"), cancellable = true)
    private void sandboxqol$motionPre(CallbackInfo ci) {
        ClientPlayerEntity self = (ClientPlayerEntity) (Object) this;

        double x = self.getX();
        double y = self.getY();
        double z = self.getZ();
        float yaw = self.getYaw();
        float pitch = self.getPitch();
        boolean onGround = self.isOnGround();

        PlayerMotionEvent event = SandboxQol.events().post(new PlayerMotionEvent(x, y, z, yaw, pitch, onGround));
        if (event.isCancelled()) {
            ci.cancel();
            return;
        }

        boolean moved = event.getX() != x || event.getY() != y || event.getZ() != z;
        boolean turned = event.getYaw() != yaw || event.getPitch() != pitch;
        boolean groundChanged = event.isOnGround() != onGround;
        if (!moved && !turned && !groundChanged) {
            return;
        }

        sandboxqol$overridden = true;
        sandboxqol$savedX = x;
        sandboxqol$savedY = y;
        sandboxqol$savedZ = z;
        sandboxqol$savedYaw = yaw;
        sandboxqol$savedPitch = pitch;
        sandboxqol$savedOnGround = onGround;

        if (moved) {
            self.setPosition(event.getX(), event.getY(), event.getZ());
        }
        if (turned) {
            self.setYaw(event.getYaw());
            self.setPitch(event.getPitch());
        }
        if (groundChanged) {
            self.setOnGround(event.isOnGround());
        }
    }

    @Inject(method = "sendMovementPackets", at = @At("RETURN"))
    private void sandboxqol$motionPost(CallbackInfo ci) {
        if (!sandboxqol$overridden) {
            return;
        }
        sandboxqol$overridden = false;

        ClientPlayerEntity self = (ClientPlayerEntity) (Object) this;
        self.setPosition(sandboxqol$savedX, sandboxqol$savedY, sandboxqol$savedZ);
        self.setYaw(sandboxqol$savedYaw);
        self.setPitch(sandboxqol$savedPitch);
        self.setOnGround(sandboxqol$savedOnGround);
    }
}
