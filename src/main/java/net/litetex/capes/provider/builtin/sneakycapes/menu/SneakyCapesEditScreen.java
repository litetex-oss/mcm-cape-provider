package net.litetex.capes.provider.builtin.sneakycapes.menu;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;
import java.util.function.Supplier;

import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.mojang.blaze3d.Blaze3D;
import com.mojang.blaze3d.platform.NativeImage;

import net.litetex.capes.Capes;
import net.litetex.capes.access.skin_body_access.ClientAssetDownloadedTextureAccess;
import net.litetex.capes.provider.builtin.sneakycapes.pixels.SneakyCapesCopyPixels;
import net.litetex.capes.provider.builtin.sneakycapes.pixels.SneakyCapesMarkerPixels;
import net.litetex.capes.ui.playerpreview.PreviewPlayerScreen;
import net.litetex.capes.util.CapeProviderTextureAsset;
import net.litetex.lang.LazyConstantSuppliers;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractScrollArea;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.MultiLineTextWidget;
import net.minecraft.client.gui.components.ScrollableLayout;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.Identifier;
import net.minecraft.util.PngInfo;


public class SneakyCapesEditScreen extends PreviewPlayerScreen<ViewModel>
{
	private static final Logger LOG = LoggerFactory.getLogger(SneakyCapesEditScreen.class);
	private static final Identifier ID_CAPE_TEXTURE = Identifier.fromNamespaceAndPath(Capes.MOD_ID, "sc-temp-cape");
	private static final Supplier<Path> BASE_TEMP_DIR_PATH = LazyConstantSuppliers.of(() -> {
		try
		{
			return Files.createTempDirectory("cp-sc-dwl");
		}
		catch(IOException ioe)
		{
			throw new UncheckedIOException(ioe);
		}
	});
	
	private static final ScopedValue<Boolean> IGNORE_TXT_CAPE_SOURCE_FILE_PATH_RESPONDER = ScopedValue.newInstance();
	
	private final LinearLayout contentLayout = LinearLayout.vertical().spacing(5);
	
	private final MultiLineTextWidget lblCapeSource;
	private final EditBox txtCapeSourceFilePath;
	private final MultiLineTextWidget lblLoadResult;
	private final Button btnApplyAndDownload;
	private final MultiLineTextWidget lblSaveResult;
	
	private ScrollableLayout scrollableLayout;
	
	private final AtomicReference<TextureResources> loadedCapeTextureResources = new AtomicReference<>();
	private Optional<PathAndNativeImage> loadedCapeInfo = Optional.empty();
	
	@SuppressWarnings("checkstyle:MagicNumber")
	public SneakyCapesEditScreen(final Minecraft client, final Screen lastScreen)
	{
		super(client, lastScreen, Component.translatable("cape-provider.screen.sneaky_capes_editor"), new ViewModel());
		
		this.lblCapeSource = new MultiLineTextWidget(
			Component.translatable("cape-provider.sneaky_capes_editor.drop_hint"),
			this.font);
		this.contentLayout.addChild(this.lblCapeSource);
		
		this.txtCapeSourceFilePath = new EditBox(
			this.font,
			20,
			20,
			Component.translatable("cape-provider.sneaky_capes_editor.source_path"));
		this.txtCapeSourceFilePath.setMaxLength(4000);
		this.txtCapeSourceFilePath.setResponder(s -> {
			if(IGNORE_TXT_CAPE_SOURCE_FILE_PATH_RESPONDER.isBound()
				&& Boolean.TRUE.equals(IGNORE_TXT_CAPE_SOURCE_FILE_PATH_RESPONDER.get()))
			{
				return;
			}
			
			this.updateCapeFilePath(toCleanCapeFilePath(s));
		});
		this.contentLayout.addChild(this.txtCapeSourceFilePath);
		
		this.lblLoadResult = new MultiLineTextWidget(Component.empty(), this.font);
		this.contentLayout.addChild(this.lblLoadResult);
		
		this.btnApplyAndDownload = Button.builder(
				Component.translatable("cape-provider.button.apply_to_skin_and_download"),
				_ -> this.applyToCurrentSkinAndDownload(this.loadedCapeInfo.orElseThrow()))
			.build();
		this.btnApplyAndDownload.active = false;
		this.contentLayout.addChild(this.btnApplyAndDownload);
		
		this.lblSaveResult = new MultiLineTextWidget(Component.empty(), this.font);
		this.contentLayout.addChild(this.lblSaveResult);
	}
	
	@Override
	protected int initSelfManagedDrawableChildsDeterminePreviewX(final int contentY, final int contentWidth)
	{
		this.lblCapeSource.setMaxWidth(contentWidth);
		this.txtCapeSourceFilePath.setWidth(contentWidth);
		this.lblLoadResult.setMaxWidth(contentWidth);
		this.btnApplyAndDownload.setWidth(contentWidth);
		this.lblSaveResult.setMaxWidth(contentWidth);
		
		this.scrollableLayout = new ScrollableLayout(
			this.minecraft,
			this.contentLayout,
			this.layout.getContentHeight(),
			AbstractScrollArea.defaultSettings(10),
			DEFAULT_SPACING,
			ScrollableLayout.ReserveStrategy.BOTH,
			null);
		this.scrollableLayout.visitWidgets(this::addSelfManagedDrawableChild);
		this.scrollableLayout.setPosition(DEFAULT_SPACING, contentY);
		this.scrollableLayout.arrangeElements();
		
		return DEFAULT_SPACING
			+ contentWidth
			+ DEFAULT_SPACING;
	}
	
	private void updateCapeFilePath(final Path path)
	{
		this.lblLoadResult.setMessage(Component.empty());
		this.viewModel.updateCapeTextureSupplier(null);
		this.btnApplyAndDownload.active = false;
		this.freeCurrentLoadedCapeTextureResources();
		this.loadedCapeInfo = Optional.empty();
		
		final Result<PathAndNativeImage> loadedNativeImage = checkCapeFileAtPath(path)
			.flatMap(p -> {
				try
				{
					return Result.ok(new PathAndNativeImage(
						p,
						NativeImage.read(Files.readAllBytes(p))));
				}
				catch(final Exception ex)
				{
					LOG.warn("Failed to read image", ex);
					return Result.error(Component.translatable(
						"cape-provider.sneaky_capes_editor.error.read_image",
						ex.getMessage()));
				}
			});
		
		if(loadedNativeImage.hasError())
		{
			this.lblLoadResult.setMessage(errorComp(loadedNativeImage.errorMsg()));
		}
		else
		{
			this.loadedCapeInfo = Optional.ofNullable(loadedNativeImage.result());
			this.loadedCapeInfo.map(PathAndNativeImage::nativeImage).ifPresent(ni -> {
				final TextureResources textureResources = TextureResources.from2dImage(ID_CAPE_TEXTURE::toString, ni);
				this.loadedCapeTextureResources.set(textureResources);
				this.minecraft.getTextureManager().registerProvider(
					ID_CAPE_TEXTURE,
					new ExternalTextureProvider(textureResources));
				this.viewModel.updateCapeTextureSupplier(() -> new CapeProviderTextureAsset(ID_CAPE_TEXTURE));
			});
			this.btnApplyAndDownload.active = true;
		}
		// Otherwise multi line text might be incorrectly aligned
		this.scrollableLayout.arrangeElements();
	}
	
	private void applyToCurrentSkinAndDownload(final PathAndNativeImage pathAndNativeImage)
	{
		this.lblSaveResult.setMessage(Component.empty());
		
		// Find the native image of the body
		final byte[] bodyImageData = ClientAssetDownloadedTextureAccess.extractBodyImageData(this.viewModel.skin());
		if(bodyImageData == null)
		{
			this.lblSaveResult.setMessage(errorComp(
				Component.translatable("cape-provider.sneaky_capes_editor.error.body_texture_not_found")));
			this.scrollableLayout.arrangeElements();
			return;
		}
		
		try(final NativeImage originalBodyImg = NativeImage.read(bodyImageData);
			final NativeImage img = new NativeImage(64, 64, true))
		{
			// Copy everything from body over
			originalBodyImg.copyRect(
				img,
				0, 0,
				0, 0,
				originalBodyImg.getWidth(), originalBodyImg.getHeight(),
				false, false);
			
			// Copy cape
			SneakyCapesCopyPixels.capeToBody(pathAndNativeImage.nativeImage(), img);
			
			// Add markers
			SneakyCapesMarkerPixels.applyMarkers(img);
			
			final Path tempDir = BASE_TEMP_DIR_PATH.get().resolve(String.valueOf(img.getPixelBytes().hashCode()));
			if(!Files.exists(tempDir))
			{
				Files.createDirectory(tempDir);
			}
			final Path generatedFile = tempDir.resolve("skin.png");
			img.writeToFile(generatedFile);
			
			LOG.info("Successfully generated skin file: {}", generatedFile);
			this.lblSaveResult.setMessage(
				Component.translatable("cape-provider.sneaky_capes_editor.success.generated_skin")
					.append(Component.translatable("cape-provider.sneaky_capes_editor.success.upload_instructions")
						.withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD)));
			Blaze3D.openPath(tempDir);
		}
		catch(final Exception e)
		{
			LOG.warn("Unexpected problem while saving generated file", e);
			this.lblSaveResult.setMessage(errorComp(Component.translatable(
				"cape-provider.sneaky_capes_editor.error.save_generated_file",
				e.getMessage())));
		}
		finally
		{
			// Otherwise multi line text might be incorrectly aligned
			this.scrollableLayout.arrangeElements();
		}
	}
	
	@Override
	public void onFilesDrop(final List<Path> files)
	{
		this.updateCapeFilePath(!files.isEmpty() ? files.getFirst() : null);
		ScopedValue.where(IGNORE_TXT_CAPE_SOURCE_FILE_PATH_RESPONDER, true)
			.run(() -> this.txtCapeSourceFilePath.setValue(this.loadedCapeInfo
				.map(PathAndNativeImage::path)
				.map(Path::toString)
				.orElse("")));
	}
	
	@Override
	public void removed()
	{
		this.freeCurrentLoadedCapeTextureResources();
		this.releaseTempCapeTexture();
		super.removed();
	}
	
	private void freeCurrentLoadedCapeTextureResources()
	{
		final TextureResources prevTextureResources = this.loadedCapeTextureResources.getAndSet(null);
		if(prevTextureResources != null)
		{
			prevTextureResources.close();
		}
	}
	
	private void releaseTempCapeTexture()
	{
		this.minecraft.getTextureManager().release(ID_CAPE_TEXTURE);
	}
	
	@SuppressWarnings("checkstyle:FinalParameters")
	@Nullable
	static Path toCleanCapeFilePath(String filePath)
	{
		filePath = filePath.trim();
		
		if(filePath.isEmpty())
		{
			return null;
		}
		
		if(filePath.startsWith("\"") && filePath.endsWith("\""))
		{
			filePath = filePath.substring(1, filePath.length() - 1);
		}
		
		// Resolve user home (Unix based systems)
		if(filePath.startsWith("~"))
		{
			filePath = System.getProperty("user.home") + filePath.substring(1);
		}
		
		try
		{
			return Paths.get(filePath);
		}
		catch(final Exception ex)
		{
			return null;
		}
	}
	
	static Result<Path> checkCapeFileAtPath(final Path path)
	{
		try
		{
			if(path == null)
			{
				return Result.error(Component.translatable("cape-provider.sneaky_capes_editor.error.path_empty"));
			}
			if(!Files.exists(path))
			{
				return Result.error(Component.translatable("cape-provider.sneaky_capes_editor.error.file_not_found"));
			}
			if(!Files.isRegularFile(path))
			{
				return Result.error(
					Component.translatable("cape-provider.sneaky_capes_editor.error.not_regular_file"));
			}
			
			final String fileName = path.getFileName().toString().toLowerCase();
			if(!fileName.endsWith(".png"))
			{
				return Result.error(Component.translatable("cape-provider.sneaky_capes_editor.error.not_png"));
			}
			
			try
			{
				final PngInfo metadata = PngInfo.fromStream(Files.newInputStream(path));
				final int width = metadata.width();
				final int height = metadata.height();
				if(width != 64 || height != 32)
				{
					return Result.error(Component.translatable(
						"cape-provider.sneaky_capes_editor.error.invalid_dimensions",
						width,
						height));
				}
				
				return Result.ok(path);
			}
			catch(final Exception _)
			{
				return Result.error(Component.translatable("cape-provider.sneaky_capes_editor.error.png_metadata"));
			}
		}
		catch(final Exception ex)
		{
			LOG.warn("Unexpected error while processing file", ex);
			return Result.error(Component.translatable(
				"cape-provider.sneaky_capes_editor.error.unexpected",
				ex.getMessage()));
		}
	}
	
	private static Component errorComp(final Component text)
	{
		return text.copy().withColor(TextColor.RED);
	}
	
	record PathAndNativeImage(Path path, NativeImage nativeImage)
	{
	}
	
	record Result<T>(T result, Component errorMsg)
	{
		boolean hasError()
		{
			return this.errorMsg != null;
		}
		
		<R> Result<R> flatMap(final Function<T, Result<R>> mapping)
		{
			return this.hasError()
				? Result.error(this.errorMsg())
				: mapping.apply(this.result());
		}
		
		static <T> Result<T> ok(final T result)
		{
			return new Result<>(result, null);
		}
		
		static <T> Result<T> error(final Component errorMsg)
		{
			return new Result<>(null, errorMsg);
		}
	}
}
