package dev.sandbox.qol.mixin;

import dev.sandbox.qol.SandboxQol;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MinecraftClient.class)
public abstract class MinecraftClientMixin {
    @Inject(method = "tick", at = @At("HEAD"))
    private void sandboxqol$pollKeys(CallbackInfo ci) {
        SandboxQol.keys().poll((MinecraftClient) (Object) this);
    }
}
