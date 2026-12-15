package net.litetex.capes.provider.antifeature;

import java.util.Map;

import net.minecraft.network.chat.Component;


public final class AntiFeatures
{
	public static final AntiFeature BAD_CONNECTION =
		new DefaultAntiFeature(Component.translatable("cape-provider.antifeature.bad_connection"));
	public static final AntiFeature PAYMENT_TO_UNLOCK =
		new DefaultAntiFeature(Component.translatable("cape-provider.antifeature.payment_to_unlock"));
	public static final AntiFeature EXPLICIT =
		new DefaultAntiFeature(Component.translatable("cape-provider.antifeature.explicit"));
	public static final AntiFeature ABANDONED =
		new DefaultAntiFeature(Component.translatable("cape-provider.antifeature.abandoned"));
	public static final AntiFeature OVERWRITES =
		new DefaultAntiFeature(Component.translatable("cape-provider.antifeature.overwrite"));
	public static final AntiFeature NO_FREE_CHOICE =
		new DefaultAntiFeature(Component.translatable("cape-provider.antifeature.no_free_choice"));
	public static final AntiFeature MICROTRANSACTIONS =
		new DefaultAntiFeature(Component.translatable("cape-provider.antifeature.microtransactions"));
	
	public static final Map<String, AntiFeature> ALL_DEFAULT = Map.ofEntries(
		Map.entry("bad_connection", BAD_CONNECTION),
		// Legacy
		Map.entry("payment_to_unlock_cape", PAYMENT_TO_UNLOCK),
		Map.entry("payment_to_unlock", PAYMENT_TO_UNLOCK),
		Map.entry("explicit", EXPLICIT),
		Map.entry("abandoned", ABANDONED),
		Map.entry("overwrite", OVERWRITES),
		Map.entry("no_free_choice", NO_FREE_CHOICE),
		Map.entry("microtransactions", MICROTRANSACTIONS)
	);
	
	private AntiFeatures()
	{
	}
}
