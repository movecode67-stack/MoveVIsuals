package com.poppo.wifiVisuals.client.mixin;

import com.poppo.wifiVisuals.client.core.Wifi;
import com.poppo.wifiVisuals.client.gui.DirectServerPreview;
import com.poppo.wifiVisuals.client.modules.client.ClickGuiModule;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.text.Text;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.gui.Element;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.screen.multiplayer.DirectConnectScreen;
import net.minecraft.client.gui.screen.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(EnvType.CLIENT)
@Mixin(DirectConnectScreen.class)
public abstract class DirectConnectScreenMixin extends Screen {
   @Shadow
   private TextFieldWidget addressField;
   @Shadow
   private ButtonWidget selectServerButton;
   @Unique
   private DirectServerPreview wifi$preview;
   @Unique
   private int wifi$previewY;

   protected DirectConnectScreenMixin(Text title) {
      super(title);
   }

   @Inject(method = "init", at = @At("TAIL"))
   private void wifi$addServerRow(CallbackInfo ci) {
      ClickGuiModule settings = Wifi.modules().get(ClickGuiModule.class);
      this.wifi$removePreview();
      if (settings.directServerPreview.on()) {
         this.wifi$preview = new DirectServerPreview(this.client, Math.max(1, Math.min(305, this.width - 20)));
         this.wifi$preview.setAddress(this.addressField.getText());
         boolean shortScreen = this.height < 230;
         this.wifi$previewY = shortScreen ? 52 : this.addressField.getBottom() + 10;
         if (!shortScreen) {
            int shift = Math.max(0, this.wifi$previewY + 36 + 8 - this.selectServerButton.getY());

            for (Element element : this.children()) {
               if (element instanceof ButtonWidget button) {
                  button.setY(button.getY() + shift);
               }
            }
         }
      }
   }

   @Inject(method = "onAddressFieldChanged", at = @At("TAIL"))
   private void wifi$updateAddress(CallbackInfo ci) {
      if (this.wifi$preview != null) {
         this.wifi$preview.setAddress(this.addressField.getText());
      }
   }

   public void tick() {
      super.tick();
      if (this.wifi$preview != null) {
         this.wifi$preview.tick();
      }
   }

   @Inject(method = "render", at = @At("TAIL"))
   private void wifi$renderPreview(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
      if (this.wifi$preview != null) {
         this.wifi$preview.render(context, this.textRenderer, this.width / 2, this.wifi$previewY, mouseX, mouseY);
      }
   }

   @Inject(method = "removed", at = @At("TAIL"))
   private void wifi$onRemoved(CallbackInfo ci) {
      this.wifi$removePreview();
   }

   @Unique
   private void wifi$removePreview() {
      if (this.wifi$preview != null) {
         this.wifi$preview.close();
         this.wifi$preview = null;
      }
   }
}
