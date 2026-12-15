package net.litetex.capes.provider.custom.remote;

import java.util.List;
import java.util.Objects;

import org.jspecify.annotations.Nullable;

import net.litetex.capes.provider.custom.BaseCustomProviderConfig;
import net.litetex.capes.provider.custom.Owners;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;


public record RemoteCustomProviderConfig(
	String id,
	String name,
	@Nullable
	Owners owners,
	String uriTemplate,
	@Nullable
	String textureResolverId,
	String changeCapeUrl,
	String homepage,
	List<String> antiFeatures,
	Double rateLimitedReqPerSec,
	@Nullable
	Component displayNameOverride
) implements BaseCustomProviderConfig
{
	public RemoteCustomProviderConfig
	{
		Objects.requireNonNull(id);
		Objects.requireNonNull(name);
		Objects.requireNonNull(uriTemplate);
		if(uriTemplate.isEmpty())
		{
			throw new IllegalArgumentException("uri is empty");
		}
	}
	
	public RemoteCustomProviderConfig(final String id, final String name, final String uriTemplate)
	{
		this(id, name, null, uriTemplate, null, null, null, null, null, null);
	}
	
	public RemoteCustomProviderConfig(
		final String id,
		final String name,
		final String uriTemplate,
		@Nullable final Component displayNameOverride)
	{
		this(id, name, null, uriTemplate, null, null, null, null, null, displayNameOverride);
	}
	
	@Override
	public MutableComponent displayName()
	{
		return this.displayNameOverride != null
			? this.displayNameOverride.copy()
			: Component.literal(this.name());
	}
}
