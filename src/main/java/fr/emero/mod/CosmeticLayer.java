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
   private final Map<String, Anim> models = new HashMap<>();

   CosmeticLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent, EntityModelSet set) {
      super(parent);
      for (String id : CosmeticModels.IDS) {
         models.put(id, new Anim(id, set.bakeLayer(CosmeticModels.loc(id))));
      }
   }

   private void draw(String model, ModelPart attach, PoseStack pose, SubmitNodeCollector out, int light, AvatarRenderState state) {
      Anim a = models.get(model);
      if (a == null) return;
      pose.pushPose();
      attach.translateAndRotate(pose);
      a.setupAnim(state);
      out.submitModel(a, state, pose, CosmeticModels.texture(model), light, OverlayTexture.NO_OVERLAY, 0);
      pose.popPose();
   }

   private static String strip(String id) {
      return id == null ? null : id.startsWith("cos:") ? id.substring(4) : id;
   }

   @Override
   public void submit(PoseStack pose, SubmitNodeCollector out, int light, AvatarRenderState state, float yRot, float xRot) {
      if (state.isInvisible || state.isSpectator) return;
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null) return;
      Entity e = mc.level.getEntity(state.id);
      if (e == null) return;
      PlayerModel pm = getParentModel();
      java.util.UUID u = e.getUUID();
      String hat = strip(CosmeticStore.get(u, Cosmetics.Slot.HAT));
      if (hat != null) draw(hat, pm.head, pose, out, light, state);
      String cape = strip(CosmeticStore.get(u, Cosmetics.Slot.CAPE));
      if (cape != null) draw(cape, pm.body, pose, out, light, state);
      String pack = strip(CosmeticStore.get(u, Cosmetics.Slot.BACKPACK));
      if (pack != null) draw(pack, pm.body, pose, out, light, state);
      String armor = CosmeticStore.get(u, Cosmetics.Slot.ARMOR);
      if (armor != null) {
         for (String piece : armor.split(",")) {
            switch (strip(piece)) {
               case "armor-helm" -> draw("armor-helm", pm.head, pose, out, light, state);
               case "armor-chest" -> {
                  draw("armor-chest", pm.body, pose, out, light, state);
                  draw("armor-pauld-r", pm.rightArm, pose, out, light, state);
                  draw("armor-pauld-l", pm.leftArm, pose, out, light, state);
               }
               case "armor-legs" -> {
                  draw("armor-legs", pm.rightLeg, pose, out, light, state);
                  draw("armor-legs", pm.leftLeg, pose, out, light, state);
               }
               case "armor-boots" -> {
                  draw("armor-boots", pm.rightLeg, pose, out, light, state);
                  draw("armor-boots", pm.leftLeg, pose, out, light, state);
               }
               default -> { }
            }
         }
      }
      CosmeticStore.Play play = CosmeticStore.emote(u);
      if (play != null) {
         float el = state.ageInTicks - play.start();
         if (el > play.dur() || state.walkAnimationSpeed > 0.2F || state.isCrouching) CosmeticStore.stopEmote(u);
         else if (el >= 0.0F) draw(strip(play.id()), pm.head, pose, out, light, state);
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

      private void off(String part, float x, float y, float z) {
         if (root.hasChild(part)) {
            ModelPart p = root.getChild(part);
            p.x += x;
            p.y += y;
            p.z += z;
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
         } else if (id.equals("back-wings") || id.equals("back-bat") || id.equals("back-dragon")) {
            float flap = Mth.sin(t * 0.14F) * 0.10F + (s.isCrouching ? 0.25F : 0.0F);
            rot("wingL", 0.0F, -flap * 0.6F, -flap);
            rot("wingR", 0.0F, flap * 0.6F, flap);
            for (int i = 0; i < 5; i++) {
               float r = Mth.sin(t * 0.14F - i * 0.35F) * 0.05F;
               rot("fL" + i, 0.0F, 0.0F, -r);
               rot("fR" + i, 0.0F, 0.0F, r);
            }
         } else if (id.equals("back-jetpack")) {
            for (String n : new String[]{"flameL", "flameR"}) {
               rot(n, 0.0F, 0.0F, Mth.sin(t * 0.9F + n.length()) * 0.08F);
               off(n, 0.0F, Mth.sin(t * 1.3F) * 0.5F, 0.0F);
            }
         } else if (id.equals("back-miner")) {
            rot("lamp", Mth.sin(t * 0.1F) * 0.1F, 0.0F, Mth.cos(t * 0.08F) * 0.08F);
         } else if (id.equals("hat-halo")) {
            off("halo", 0.0F, Mth.sin(t * 0.08F) * 0.6F, 0.0F);
            rot("halo", 0.0F, t * 0.03F, 0.0F);
         } else if (id.equals("hat-wizard")) {
            rot("tip", Mth.sin(t * 0.1F) * 0.12F, 0.0F, Mth.cos(t * 0.08F) * 0.12F);
         } else if (id.equals("back-satchel")) {
            rot("lantern", Mth.sin(t * 0.1F) * 0.12F, 0.0F, Mth.cos(t * 0.08F) * 0.10F);
         } else if (id.equals("emote-wave")) {
            rot("hand", 0.0F, 0.0F, Mth.sin(t * 0.55F) * 0.55F);
            for (int i = 0; i < 3; i++) {
               rot("spark" + i, 0.0F, t * 0.1F, 0.0F);
               off("spark" + i, 0.0F, Mth.sin(t * 0.25F + i * 2.0F) * 1.5F, 0.0F);
            }
         } else if (id.equals("emote-cheer")) {
            rot("trophy", 0.0F, t * 0.08F, 0.0F);
            off("trophy", 0.0F, Mth.sin(t * 0.3F) * 1.2F, 0.0F);
            rot("ring", 0.0F, t * 0.12F, 0.0F);
         } else if (id.equals("emote-dance")) {
            rot("orbit", 0.0F, t * 0.1F, 0.0F);
            for (int i = 0; i < 3; i++) off("note" + i, 0.0F, Mth.sin(t * 0.3F + i * 2.0F) * 2.0F, 0.0F);
         } else if (id.equals("hat-explorer")) {
            rot("feather", 0.0F, 0.0F, Mth.sin(t * 0.12F) * 0.05F);
         }
      }
   }
}
