package com.poppo.wifiVisuals.client.core.setting;

import com.poppo.wifiVisuals.client.core.util.Lang;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class FileSetting extends ModeSetting {
   public FileSetting(String id) {
      super(id, "", new ArrayList());
   }

   public void setFiles(List<String> files) {
      if (!this.modes.equals(files)) {
         this.modes.clear();
         this.modes.addAll(files);
      }

      if (this.value.isEmpty() && !this.modes.isEmpty()) {
         this.set((String)this.modes.get(0));
      }
   }

   public boolean hasFile() {
      return !this.value.isEmpty() && this.modes.contains(this.value);
   }

   @Override
   public void cycle(int dir) {
      if (!this.modes.isEmpty()) {
         this.set((String)this.modes.get(Math.floorMod(this.index() + dir, this.modes.size())));
      }
   }

   @Override
   public String modeName(String mode) {
      if (mode != null && !mode.isEmpty()) {
         int dot = mode.lastIndexOf(46);
         return dot > 0 ? mode.substring(0, dot) : mode;
      } else {
         return Lang.get("wifi.mode.no_files");
      }
   }

   @Override
   protected String sanitize(String v) {
      return v != null && !v.equals(".") && !v.equals("..") && v.indexOf(47) < 0 && v.indexOf(92) < 0 && v.indexOf(58) < 0 && v.indexOf(0) < 0 ? v : "";
   }
}
