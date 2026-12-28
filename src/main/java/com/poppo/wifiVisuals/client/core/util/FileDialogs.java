package com.poppo.wifiVisuals.client.core.util;

import com.poppo.wifiVisuals.client.WifiVisualsClient;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.function.Consumer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.Util;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.Util.OperatingSystem;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.util.tinyfd.TinyFileDialogs;

@Environment(EnvType.CLIENT)
public final class FileDialogs {
   private static volatile boolean open;

   private FileDialogs() {
   }

   public static void openJson(String title, Consumer<Path> picked) {
      if (!open) {
         open = true;
         Runnable ask = () -> {
            String chosen = null;

            try {
               chosen = askJson(title);
            } finally {
               String answer = chosen;
               MinecraftClient.getInstance().execute(() -> {
                  open = false;
                  if (answer != null && !answer.isBlank()) {
                     picked.accept(Path.of(answer, new String[0]));
                  }
               });
            }
         };
         if (Util.getOperatingSystem() == OperatingSystem.field_1137) {
            ask.run();
         } else {
            Thread thread = new Thread(ask, "MoveVisuals file window");
            thread.setDaemon(true);
            thread.start();
         }
      }
   }

   private static String askJson(String title) {
      try {
         MemoryStack stack = MemoryStack.stackPush();

         String var3;
         try {
            PointerBuffer patterns = stack.mallocPointer(1);
            patterns.put(stack.UTF8("*.json"));
            patterns.flip();
            var3 = TinyFileDialogs.tinyfd_openFileDialog(title, startFolder(), patterns, "JSON (*.json)", false);
         } catch (Throwable var5) {
            if (stack != null) {
               try {
                  stack.close();
               } catch (Throwable var4) {
                  var5.addSuppressed(var4);
               }
            }

            throw var5;
         }

         if (stack != null) {
            stack.close();
         }

         return var3;
      } catch (Throwable e) {
         WifiVisualsClient.LOGGER.warn("Could not open the file window", e);
         return null;
      }
   }

   private static String startFolder() {
      Path home = Path.of(System.getProperty("user.home", "."), new String[0]);
      Path downloads = home.resolve("Downloads");
      return (Files.isDirectory(downloads, new LinkOption[0]) ? downloads : home).toAbsolutePath() + File.separator;
   }
}
