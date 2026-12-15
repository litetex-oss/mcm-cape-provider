package net.litetex.capes.provider.custom.local;

import java.util.Objects;

import org.jspecify.annotations.Nullable;

import net.litetex.capes.provider.custom.BaseCustomProviderConfig;
import net.litetex.capes.provider.custom.Owners;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;


public record LocalCustomProviderConfig(
	String id,
	String name,
	@Nullable
	Component displayNameOverride,
	@Nullable
	String homepage,
	@Nullable
	Owners owners,
	byte[] capeTexture
) implements BaseCustomProviderConfig
{
	public LocalCustomProviderConfig
	{
		Objects.requireNonNull(id);
		Objects.requireNonNull(name);
		Objects.requireNonNull(capeTexture);
		if(capeTexture.length == 0)
		{
			throw new IllegalArgumentException("empty cape texture");
		}
	}
	
	@Override
	public MutableComponent displayName()
	{
		return this.displayNameOverride != null
			? this.displayNameOverride.copy()
			: Component.literal(this.name());
	}
}
