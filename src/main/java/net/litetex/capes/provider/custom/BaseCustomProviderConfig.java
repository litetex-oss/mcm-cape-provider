package net.litetex.capes.provider.custom;

import org.jspecify.annotations.Nullable;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;


public interface BaseCustomProviderConfig
{
	String id();
	
	String name();
	
	@Nullable
	Owners owners();
	
	default MutableComponent displayName()
	{
		return Component.literal(this.name());
	}
}
