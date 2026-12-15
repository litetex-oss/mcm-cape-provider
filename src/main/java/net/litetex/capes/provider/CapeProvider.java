package net.litetex.capes.provider;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;

import org.apache.commons.io.IOUtils;
import org.apache.commons.io.input.BoundedInputStream;

import com.mojang.authlib.GameProfile;

import net.litetex.capes.provider.antifeature.AntiFeature;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;


public interface CapeProvider
{
	double DEFAULT_RATE_LIMIT_REQ_PER_SEC = 20;
	double NO_RATE_LIMIT_REQ_PER_SEC = -1;
	
	int DEFAULT_MAX_DOWNLOAD_BYTES = 10_000_000; // 10 MB
	
	String id();
	
	String name();
	
	default MutableComponent displayName()
	{
		return Component.literal(this.name());
	}
	
	// null -> will not be resolved for current player
	// empty -> will not create any client- or request-builder
	// normal string -> will resolve normally
	String getBaseUrl(GameProfile profile);
	
	default ResolvedTextureInfo resolveTexture(
		final HttpClient.Builder clientBuilder,
		final HttpRequest.Builder requestBuilder,
		final GameProfile profile) throws IOException, InterruptedException
	{
		return resolveTextureDefault(clientBuilder, requestBuilder, this.textureResolverId());
	}
	
	default String textureResolverId()
	{
		return null;
	}
	
	default boolean hasChangeCapeUrl()
	{
		return false;
	}
	
	default URI changeCapeUri(final Minecraft client)
	{
		return null;
	}
	
	default boolean hasChangeCapeScreen()
	{
		return false;
	}
	
	default Screen changeCapeScreen(final Minecraft client, final Screen lastScreen)
	{
		return null;
	}
	
	default URI homepageUri()
	{
		return null;
	}
	
	default List<AntiFeature> antiFeatures()
	{
		return List.of();
	}
	
	default double rateLimitedReqPerSec()
	{
		return DEFAULT_RATE_LIMIT_REQ_PER_SEC;
	}
	
	default boolean canUseCache()
	{
		return false;
	}
	
	static ResolvedTextureInfo.ByteArrayTextureInfo resolveTextureDefault(
		final HttpClient.Builder clientBuilder,
		final HttpRequest.Builder requestBuilder,
		final String textureResolverId) throws IOException, InterruptedException
	{
		try(final HttpClient client = clientBuilder.build())
		{
			final HttpResponse<InputStream> response =
				client.send(requestBuilder.GET().build(), HttpResponse.BodyHandlers.ofInputStream());
			
			if(response.statusCode() / 100 != 2)
			{
				return null;
			}
			
			try(final BoundedInputStream cappedIS = BoundedInputStream.builder()
				.setInputStream(response.body())
				.setMaxCount(DEFAULT_MAX_DOWNLOAD_BYTES)
				.get())
			{
				final ResolvedTextureInfo.ByteArrayTextureInfo byteArrayTextureInfo =
					new ResolvedTextureInfo.ByteArrayTextureInfo(
						IOUtils.toByteArray(cappedIS),
						textureResolverId);
				if(cappedIS.getCount() >= DEFAULT_MAX_DOWNLOAD_BYTES)
				{
					throw new IllegalStateException(
						"Aborted download because it exceeded the maximum allowed size: " + DEFAULT_MAX_DOWNLOAD_BYTES);
				}
				return byteArrayTextureInfo;
			}
		}
	}
	
	default URI convertToURI(final String url)
	{
		if(url == null)
		{
			return null;
		}
		
		try
		{
			return URI.create(url);
		}
		catch(Exception _)
		{
			return null;
		}
	}
}
