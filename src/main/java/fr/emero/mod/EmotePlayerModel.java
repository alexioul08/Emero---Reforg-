package fr.emero.mod;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

/** Modèle du joueur qui, pendant une emote, remplace la pose des bras, jambes, tronc et tête par un mouvement animé. */
final class EmotePlayerModel extends PlayerModel {
   EmotePlayerModel(ModelPart root, boolean slim) {
      super(root, slim);
   }

   private static void set(ModelPart p, float w, float x, float y, float z) {
      p.xRot = Mth.lerp(w, p.xRot, x);
      p.yRot = Mth.lerp(w, p.yRot, y);
      p.zRot = Mth.lerp(w, p.zRot, z);
   }

   private static void copy(ModelPart to, ModelPart from) {
      to.x = from.x;
      to.y = from.y;
      to.z = from.z;
      to.xRot = from.xRot;
      to.yRot = from.yRot;
      to.zRot = from.zRot;
   }

   @Override
   public void setupAnim(AvatarRenderState s) {
      super.setupAnim(s);
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null) return;
      Entity e = mc.level.getEntity(s.id);
      if (e == null) return;
      CosmeticStore.Play pl = CosmeticStore.emote(e.getUUID());
      if (pl == null) return;
      float el = s.ageInTicks - pl.start();
      int dur = pl.dur();
      if (el < 0.0F || el > dur || s.walkAnimationSpeed > 0.2F || s.isCrouching) return;
      float w = Mth.clamp(Math.min(el, dur - el) / 6.0F, 0.0F, 1.0F);
      w = w * w * (3.0F - 2.0F * w);
      switch (pl.id()) {
         case "cos:emote-wave" -> {
            float sw = Mth.sin(el * 0.55F);
            set(rightArm, w, -2.85F, 0.0F, -0.35F + sw * 0.45F);
            set(leftArm, w, 0.15F, 0.0F, 0.12F);
            set(head, w, -0.1F, 0.2F, sw * 0.06F);
            set(body, w, 0.0F, -0.12F, 0.0F);
         }
         case "cos:emote-cheer" -> {
            float pump = Mth.sin(el * 0.55F);
            set(rightArm, w, -2.9F + 0.25F * pump, 0.0F, -0.5F - 0.15F * pump);
            set(leftArm, w, -2.9F + 0.25F * pump, 0.0F, 0.5F + 0.15F * pump);
            set(rightLeg, w, 0.15F * pump, 0.0F, 0.05F);
            set(leftLeg, w, -0.15F * pump, 0.0F, -0.05F);
            set(body, w, -0.08F + 0.05F * pump, 0.0F, 0.0F);
            set(head, w, -0.35F, 0.0F, 0.0F);
         }
         default -> {
            float sn = Mth.sin(el * 0.32F);
            float cs = Mth.cos(el * 0.32F);
            set(body, w, 0.0F, sn * 0.45F, sn * 0.08F);
            set(head, w, 0.0F, -sn * 0.4F, cs * 0.08F);
            set(rightArm, w, -1.5F + sn * 0.9F, 0.0F, -0.3F);
            set(leftArm, w, -1.5F - sn * 0.9F, 0.0F, 0.3F);
            set(rightLeg, w, sn * 0.5F, 0.0F, 0.08F);
            set(leftLeg, w, -sn * 0.5F, 0.0F, -0.08F);
         }
      }
      // les couches (manches, pantalon, veste, chapeau) suivent les membres
      copy(rightSleeve, rightArm);
      copy(leftSleeve, leftArm);
      copy(rightPants, rightLeg);
      copy(leftPants, leftLeg);
      copy(jacket, body);
      copy(hat, head);
   }
}
