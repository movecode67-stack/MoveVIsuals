package com.poppo.wifiVisuals.client.modules.client;

import com.poppo.wifiVisuals.client.WifiVisualsClient;
import com.poppo.wifiVisuals.client.compat.Gui;
import com.poppo.wifiVisuals.client.compat.Mc;
import com.poppo.wifiVisuals.client.core.Wifi;
import com.poppo.wifiVisuals.client.core.module.Category;
import com.poppo.wifiVisuals.client.core.module.Module;
import com.poppo.wifiVisuals.client.core.setting.BoolSetting;
import com.poppo.wifiVisuals.client.core.setting.ColorSetting;
import com.poppo.wifiVisuals.client.core.setting.FileSetting;
import com.poppo.wifiVisuals.client.core.setting.ModeSetting;
import com.poppo.wifiVisuals.client.core.setting.NumberSetting;
import com.poppo.wifiVisuals.client.gui.ClickGuiScreen;
import com.poppo.wifiVisuals.client.gui.DeckScreen;
import com.poppo.wifiVisuals.client.gui.MenuBackgroundPreviewScreen;
import com.poppo.wifiVisuals.client.gui.Previewable;
import com.poppo.wifiVisuals.client.gui.preview.Previews;
import com.poppo.wifiVisuals.client.render.ui.Ui;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.nio.file.attribute.FileAttribute;
import java.nio.file.attribute.FileTime;
import java.util.Iterator;
import java.util.Locale;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import javax.imageio.ImageReadParam;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.util.Util;
import net.minecraft.util.Identifier;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;

@Environment(EnvType.CLIENT)
public final class MenuBackground extends Module implements Previewable {
   private static final Path FOLDER = FabricLoader.getInstance().getConfigDir().resolve("move-visuals/backgrounds");
   private static final String VALLEY = "background_valley";
   private static final String CANYON = "background_canyon";
   private static final String DARK = "background_dark";
   private static final String CUSTOM = "background_custom";
   private static final String GOLDEN_ENERGY = "golden_energy";
   private static final String AURORA_FLOW = "background_aurora_flow";
   private static final String NEBULA = "background_nebula";
   private static final String PLASMA = "background_plasma";
   private static final String SOLAR = "background_solar";
   private static final String CHROME = "background_chrome";
   private static final Identifier VALLEY_TEXTURE = WifiVisualsClient.id("textures/gui/backgrounds/valley.png");
   private static final Identifier CANYON_TEXTURE = WifiVisualsClient.id("textures/gui/backgrounds/canyon.png");
   private static final Identifier CUSTOM_TEXTURE = WifiVisualsClient.id("menu/custom_background");
   private static final int PRESET_WIDTH = 1536;
   private static final int PRESET_HEIGHT = 864;
   private static final float PREVIEW_BUTTON = 11.0F;
   public final ModeSetting background = this.add(
      new ModeSetting(
         "background",
         "background_valley",
         "golden_energy",
         "background_plasma",
         "background_solar",
         "background_chrome",
         "background_aurora_flow",
         "background_nebula",
         "background_valley",
         "background_canyon",
         "background_dark",
         "background_custom"
      )
   );
   public final NumberSetting dim = this.add(new NumberSetting("dim", 25.0, 0.0, 85.0, 1.0).unit("%"));
   public final BoolSetting rainbow = this.add(new BoolSetting("rainbow", false)).visibleIf(() -> this.background.is("golden_energy"));
   public final ColorSetting energyColor = this.add(new ColorSetting("energy_color", -18098))
      .visibleIf(() -> this.background.is("golden_energy") && !this.rainbow.on());
   public final FileSetting image = this.add(new FileSetting("image")).visibleIf(() -> this.background.is("background_custom"));
   public final BoolSetting openFolder = this.add(new BoolSetting("open_folder", false)).visibleIf(() -> this.background.is("background_custom"));
   public final BoolSetting previewBackground = this.add(new BoolSetting("preview", false));
   private long nextScan;
   private String attemptedFile;
   private FileTime attemptedModified;
   private long attemptedSize;
   private int imageWidth;
   private int imageHeight;
   private final float[] energyHsv = new float[3];
   private int lastEnergyColor;
   private long previewPausedAt = -1L;
   private long previewPauseTime;
   private float previewButtonsX;
   private float previewButtonsY;

   public MenuBackground() {
      super("menu_background", Category.CLIENT, "image");
   }

   @Override
   public void onDisable() {
      this.clearImage();
   }

   public static void tickFiles() {
      MenuBackground module = Wifi.modules().get(MenuBackground.class);
      if (module != null) {
         Screen screen = mc.currentScreen;
         boolean settings = screen instanceof DeckScreen || screen instanceof ClickGuiScreen;
         if (module.previewBackground.on()) {
            module.previewBackground.set(false);
            if (settings) {
               mc.setScreen(new MenuBackgroundPreviewScreen(screen, module));
            }
         }

         if (!module.background.is("background_custom") || !module.isEnabled() && !settings && !(screen instanceof MenuBackgroundPreviewScreen)) {
            module.clearImage();
         } else {
            module.refreshImage();
         }
      }
   }

   private void refreshImage() {
      boolean showFolder = this.openFolder.on();
      if (showFolder) {
         this.openFolder.set(false);
      }

      long now = Util.getMeasuringTimeMs();
      if (showFolder || now >= this.nextScan) {
         this.nextScan = now + 750L;

         try {
            Files.createDirectories(FOLDER, new FileAttribute[0]);
            if (showFolder) {
               Util.getOperatingSystem().open(FOLDER);
            }

            Stream<Path> files = Files.list(FOLDER);

            try {
               this.image
                  .setFiles(
                     files.filter(x$0 -> Files.isRegularFile(x$0, new LinkOption[0]))
                        .map(pathx -> pathx.getFileName().toString())
                        .filter(MenuBackground::supported)
                        .sorted(String.CASE_INSENSITIVE_ORDER)
                        .toList()
                  );
            } catch (Throwable var8) {
               if (files != null) {
                  try {
                     files.close();
                  } catch (Throwable var7) {
                     var8.addSuppressed(var7);
                  }
               }

               throw var8;
            }

            if (files != null) {
               files.close();
            }

            if (!this.image.hasFile()) {
               this.clearImage();
               return;
            }

            String name = this.image.get();
            Path path = FOLDER.resolve(name);
            BasicFileAttributes attributes = Files.readAttributes(path, BasicFileAttributes.class, new LinkOption[0]);
            if (name.equals(this.attemptedFile) && attributes.lastModifiedTime().equals(this.attemptedModified) && attributes.size() == this.attemptedSize) {
               return;
            }

            this.clearImage();
            this.attemptedFile = name;
            this.attemptedModified = attributes.lastModifiedTime();
            this.attemptedSize = attributes.size();
            this.loadImage(path);
         } catch (IOException | RuntimeException e) {
            WifiVisualsClient.LOGGER.debug("Could not load custom menu background", e);
         }
      }
   }

   private static boolean supported(String filename) {
      String name = filename.toLowerCase(Locale.ROOT);
      return name.endsWith(".png") || name.endsWith(".jpg") || name.endsWith(".jpeg");
   }

   private void loadImage(Path path) throws IOException {
      ImageInputStream stream = ImageIO.createImageInputStream(path.toFile());

      label127: {
         label128: {
            BufferedImage source;
            try {
               if (stream == null) {
                  break label127;
               }

               Iterator<ImageReader> readers = ImageIO.getImageReaders(stream);
               if (!readers.hasNext()) {
                  break label128;
               }

               ImageReader reader = (ImageReader)readers.next();

               try {
                  reader.setInput(stream, true, true);
                  int largestSide = Math.max(reader.getWidth(0), reader.getHeight(0));
                  int sampling = Math.max(1, (largestSide - 1) / 2048 + 1);
                  ImageReadParam parameters = reader.getDefaultReadParam();
                  parameters.setSourceSubsampling(sampling, sampling, 0, 0);
                  source = reader.read(0, parameters);
               } finally {
                  reader.dispose();
               }
            } catch (Throwable var17) {
               if (stream != null) {
                  try {
                     stream.close();
                  } catch (Throwable var14) {
                     var17.addSuppressed(var14);
                  }
               }

               throw var17;
            }

            if (stream != null) {
               stream.close();
            }

            int width = source.getWidth();
            int height = source.getHeight();
            NativeImage texture = new NativeImage(width, height, false);

            try {
               int[] pixels = source.getRGB(0, 0, width, height, null, 0, width);

               for (int y = 0; y < height; y++) {
                  for (int x = 0; x < width; x++) {
                     Mc.setArgb(texture, x, y, pixels[y * width + x]);
                  }
               }

               Mc.registerLinearTexture(CUSTOM_TEXTURE, texture, "Custom menu background");
               this.imageWidth = width;
               this.imageHeight = height;
               return;
            } catch (RuntimeException e) {
               texture.close();
               throw e;
            }
         }

         if (stream != null) {
            stream.close();
         }

         return;
      }

      if (stream != null) {
         stream.close();
      }
   }

   private void clearImage() {
      if (this.imageWidth > 0) {
         mc.getTextureManager().destroyTexture(CUSTOM_TEXTURE);
      }

      this.imageWidth = 0;
      this.imageHeight = 0;
      this.attemptedFile = null;
   }

   public static boolean render(DrawContext context) {
      if (Wifi.modules() == null) {
         return false;
      } else {
         MenuBackground module = Wifi.modules().get(MenuBackground.class);
         if (module != null && module.isEnabled()) {
            module.draw(context);
            return true;
         } else {
            return false;
         }
      }
   }

   private void draw(DrawContext context) {
      this.drawPreview(context, this.background.get(), 0.0F, 0.0F, context.getScaledWindowWidth(), context.getScaledWindowHeight());
   }

   public boolean hasPreview(String mode) {
      return !mode.equals("background_custom") || this.imageWidth > 0;
   }

   @Override
   public float previewHeight(float width) {
      return Math.round(width * 0.56F);
   }

   @Override
   public void drawPreview(DrawContext context, float x, float y, float width, float height) {
      long now = this.previewPausedAt >= 0L ? this.previewPausedAt : Util.getMeasuringTimeMs();
      this.drawPreview(context, this.background.get(), x, y, width, height, now - this.previewPauseTime);
      Ui.stroke(context, x, y, width, height, 0.0F, 1.0F, 520093695);
      this.previewButtonsX = x + width - 4.0F - 22.0F - 3.5F;
      this.previewButtonsY = y + 4.0F;
      Previews.controlButton(context, this.previewButtonsX, this.previewButtonsY, 11.0F, this.previewPausedAt >= 0L ? "play" : "pause", false);
      Previews.controlButton(context, this.previewButtonsX + 11.0F + 3.5F, this.previewButtonsY, 11.0F, "monitor", false);
   }

   @Override
   public boolean mouseClicked(float x, float y) {
      if (Ui.hover(x, y, this.previewButtonsX, this.previewButtonsY, 11.0F, 11.0F)) {
         long now = Util.getMeasuringTimeMs();
         if (this.previewPausedAt < 0L) {
            this.previewPausedAt = now;
         } else {
            this.previewPauseTime = this.previewPauseTime + (now - this.previewPausedAt);
            this.previewPausedAt = -1L;
         }

         return true;
      } else if (Ui.hover(x, y, this.previewButtonsX + 11.0F + 3.5F, this.previewButtonsY, 11.0F, 11.0F)) {
         this.previewBackground.set(true);
         return true;
      } else {
         return false;
      }
   }

   public void drawPreview(DrawContext context, String mode, float x, float y, float width, float height) {
      this.drawPreview(context, mode, x, y, width, height, Util.getMeasuringTimeMs());
   }

   private void drawPreview(DrawContext context, String mode, float x, float y, float width, float height, long millis) {
      if (!(width <= 0.0F) && !(height <= 0.0F)) {
         int effect = switch (mode) {
            case "golden_energy" -> 0;
            case "background_aurora_flow" -> 1;
            case "background_nebula" -> 2;
            case "background_dark" -> 3;
            case "background_plasma" -> 4;
            case "background_solar" -> 5;
            case "background_chrome" -> 6;
            default -> -1;
         };
         if (effect >= 0) {
            int color = this.energyColor.color();
            if (color != this.lastEnergyColor) {
               this.lastEnergyColor = color;
               Color.RGBtoHSB(color >>> 16 & 0xFF, color >>> 8 & 0xFF, color & 0xFF, this.energyHsv);
            }

            Ui.menuBackdrop(
               context, x, y, width, height, effect, this.dim.f(), millis, this.energyHsv[0], this.energyHsv[1], this.energyHsv[2], this.rainbow.on()
            );
         } else {
            boolean custom = mode.equals("background_custom") && this.imageWidth > 0;
            if (custom) {
               Ui.rect(context, x, y, width, height, 0.0F, -15592942);
            }

            Identifier texture = custom ? CUSTOM_TEXTURE : (mode.equals("background_canyon") ? CANYON_TEXTURE : VALLEY_TEXTURE);
            cover(context, texture, x, y, width, height, custom ? this.imageWidth : 1536, custom ? this.imageHeight : 864, millis * 0.001);
            if (this.dim.f() > 0.0F) {
               Ui.rect(context, x, y, width, height, 0.0F, Math.round(this.dim.f() * 2.55F) << 24);
            }
         }
      }
   }

   private static void cover(DrawContext context, Identifier texture, float x, float y, float width, float height, int sourceWidth, int sourceHeight, double time) {
      double scale = 1.12 * Math.max(width / sourceWidth, height / sourceHeight);
      int cropWidth = Math.max(1, (int)Math.floor(width / scale));
      int cropHeight = Math.max(1, (int)Math.floor(height / scale));
      float u = (sourceWidth - cropWidth) * 0.5F + Math.min(sourceWidth - cropWidth, cropWidth * 0.12F) * 0.46F * (float)Math.sin(time * 0.23);
      float v = (sourceHeight - cropHeight) * 0.5F + Math.min(sourceHeight - cropHeight, cropHeight * 0.12F) * 0.34F * (float)Math.cos(time * 0.19);
      int left = (int)Math.floor(x);
      int top = (int)Math.floor(y);
      int w = (int)Math.ceil(x + width) - left;
      int h = (int)Math.ceil(y + height) - top;
      int color = Math.round(Ui.alpha() * 255.0F) << 24 | 16777215;
      Gui.region(context, texture, left, top, w, h, u, v, cropWidth, cropHeight, sourceWidth, sourceHeight, color);
   }
}
