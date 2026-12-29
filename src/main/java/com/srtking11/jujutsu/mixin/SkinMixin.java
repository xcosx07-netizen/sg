package com.srtking11.jujutsu.mixin;

import com.srtking11.jujutsu.Jujutsu;
import com.srtking11.jujutsu.client.Looks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.ClientAsset;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractClientPlayer.class)
public abstract class SkinMixin {
    @Inject(method = "getSkin", at = @At("RETURN"), cancellable = true)
    private void jujutsu$skin(CallbackInfoReturnable<PlayerSkin> cir) {
        int look = Looks.MAP.getOrDefault(((AbstractClientPlayer) (Object) this).getUUID(), 0);
        if (look < 1 || look > 3) return;
        String name = new String[] {"yuji", "gojo", "sukuna"}[look - 1];
        ClientAsset.ResourceTexture body = new ClientAsset.ResourceTexture(Jujutsu.id("skins/" + name));
        // no PNG supplied: keep the player's own skin
        if (Minecraft.getInstance().getResourceManager().getResource(body.texturePath()).isEmpty()) return;
        PlayerSkin old = cir.getReturnValue();
        cir.setReturnValue(new PlayerSkin(body, old.cape(), old.elytra(), PlayerModelType.WIDE, old.secure()));
    }
}
