package com.poppo.wifiVisuals.updater;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.CopyOption;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.concurrent.TimeUnit;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class SwapHelper {
   private SwapHelper() {
   }

   public static void main(String[] args) throws InterruptedException {
      if (args.length == 4) {
         long game = Long.parseLong(args[0]);
         Path jar = Path.of(args[1], new String[0]);
         Path update = Path.of(args[2], new String[0]);
         Path signature = Path.of(args[3], new String[0]);
         ProcessHandle.of(game).ifPresent(process -> {
            try {
               process.onExit().get(10L, TimeUnit.MINUTES);
            } catch (Exception var2) {
            }
         });

         for (int attempt = 0; attempt < 120; attempt++) {
            if (!Files.isRegularFile(update, new LinkOption[0])) {
               return;
            }

            try {
               try {
                  Files.move(update, jar, new CopyOption[]{StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE});
               } catch (AtomicMoveNotSupportedException e) {
                  Files.move(update, jar, new CopyOption[]{StandardCopyOption.REPLACE_EXISTING});
               }

               Files.deleteIfExists(signature);
               return;
            } catch (IOException e) {
               Thread.sleep(500L);
            }
         }
      }
   }
}
