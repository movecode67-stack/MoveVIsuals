package com.poppo.wifiVisuals.client.render.post;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import org.joml.Matrix4f;

@Environment(EnvType.CLIENT)
public interface UboWriter {
   UboWriter putVec4(float var1, float var2, float var3, float var4);

   UboWriter putMat4f(Matrix4f var1);
}
