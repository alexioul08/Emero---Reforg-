package fr.emero.mod;

import com.mojang.blaze3d.vertex.PoseStack;
import emero.Cosmetics;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

/** Couche de rendu : dessine en 3D les cosmétiques équipés (chapeau, cape, dos) sur chaque joueur. */
final class CosmeticLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
   private static final Cosmetics.Slot[] SLOTS = {Cosmetics.Slot.HAT, Cosmetics.Slot.CAPE, Cosmetics.Slot.BACKPACK};
   private final Map<String, Anim> models = new HashMap<>();

   CosmeticLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent, EntityModelSet set) {
      super(parent);
      for (String id : CosmeticModels.IDS) {
         models.put("cos:" + id, new Anim(id, set.bakeLayer(CosmeticModels.loc(id))));
      }
   }

   @Override
   public void submit(PoseStack pose, SubmitNodeCollector out, int light, AvatarRenderState state, float yRot, float xRot) {
      if (state.isInvisible || state.isSpectator) return;
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null) return;
      Entity e = mc.level.getEntity(state.id);
      if (e == null) return;
      PlayerModel pm = getParentModel();
      for (Cosmetics.Slot slot : SLOTS) {
         String id = CosmeticStore.get(e.getUUID(), slot);
         Anim a = id == null ? null : models.get(id);
         if (a == null) continue;
         pose.pushPose();
         if (slot == Cosmetics.Slot.HAT) pm.head.translateAndRotate(pose);
         else pm.body.translateAndRotate(pose);
         a.setupAnim(state);
         out.submitModel(a, state, pose, CosmeticModels.texture(a.id), light, OverlayTexture.NO_OVERLAY, 0);
         pose.popPose();
      }
   }

   /** Modèle d'un cosmétique, avec sa petite personnalité (balancement de cape, battement d'ailes, lanterne). */
   static final class Anim extends Model<AvatarRenderState> {
      final String id;

      Anim(String id, ModelPart root) {
         super(root, RenderTypes::entityCutout);
         this.id = id;
      }

      private void rot(String part, float x, float y, float z) {
         if (root.hasChild(part)) {
            ModelPart p = root.getChild(part);
            p.xRot += x;
            p.yRot += y;
            p.zRot += z;
         }
      }

      @Override
      public void setupAnim(AvatarRenderState s) {
         resetPose();
         float t = s.ageInTicks;
         if (id.startsWith("cape-")) {
            float total = Mth.clamp(6.0F + s.capeLean / 2.0F + s.capeFlap, 0.0F, 70.0F) * Mth.DEG_TO_RAD;
            float side = Mth.clamp(s.capeLean2 / 2.0F, -25.0F, 25.0F) * Mth.DEG_TO_RAD;
            float wob = Mth.sin(t * 0.09F) * 0.03F;
            for (int i = 1; i <= 4; i++) {
               rot("seg" + i, total / 4.0F + wob * i * 0.5F, 0.0F, side / 4.0F);
            }
            for (int j = 0; j < 3; j++) rot("tail" + j, Mth.sin(t * 0.11F + j) * 0.08F, 0.0F, 0.0F);
         } else if (id.equals("back-wings")) {
            float flap = Mth.sin(t * 0.14F) * 0.10F + (s.isCrouching ? 0.25F : 0.0F);
            rot("wingL", 0.0F, -flap * 0.6F, -flap);
            rot("wingR", 0.0F, flap * 0.6F, flap);
            for (int i = 0; i < 5; i++) {
               float r = Mth.sin(t * 0.14F - i * 0.35F) * 0.05F;
               rot("fL" + i, 0.0F, 0.0F, -r);
               rot("fR" + i, 0.0F, 0.0F, r);
            }
         } else if (id.equals("back-satchel")) {
            rot("lantern", Mth.sin(t * 0.1F) * 0.12F, 0.0F, Mth.cos(t * 0.08F) * 0.10F);
         } else if (id.equals("hat-explorer")) {
            rot("feather", 0.0F, 0.0F, Mth.sin(t * 0.12F) * 0.05F);
         }
      }
   }
}
