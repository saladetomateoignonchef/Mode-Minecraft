package fr.modeminecraft.mixin.client;

import com.mojang.blaze3d.audio.Channel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Numéro de source OpenAL d'un canal (pour y brancher le filtre et la réverbération). */
@Mixin(Channel.class)
public interface ChannelAccessor {
    @Accessor("source")
    int modeminecraft$source();
}
