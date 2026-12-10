package fr.emero.mod;

import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.Identifier;

/** GÉNÉRÉ par gen_cosmetics.py — modèles 3D (multi-cubes) des cosmétiques. Ne pas modifier à la main. */
final class CosmeticModels {
   private CosmeticModels() {
   }

   static ModelLayerLocation loc(String id) {
      return new ModelLayerLocation(Identifier.fromNamespaceAndPath("emero", id), "main");
   }

   static Identifier texture(String id) {
      return Identifier.fromNamespaceAndPath("emero", "textures/cosmetic/" + id + ".png");
   }

   static final String[] IDS = {"hat-crown", "hat-explorer", "cape-emerald", "cape-dusk", "back-satchel", "back-wings", "armor-helm", "armor-chest", "armor-pauld-r", "armor-pauld-l", "armor-legs", "armor-boots", "emote-wave", "emote-cheer", "emote-dance", "hat-wizard", "hat-viking", "hat-halo", "hat-tophat", "hat-leaf", "hat-pirate", "cape-flame", "cape-royal", "cape-cosmos", "back-bat", "back-dragon", "back-jetpack", "back-quiver", "back-miner"};

   static LayerDefinition definition(String id) {
      return switch (id) {
         case "hat-crown" -> hat_crown();
         case "hat-explorer" -> hat_explorer();
         case "cape-emerald" -> cape_emerald();
         case "cape-dusk" -> cape_dusk();
         case "back-satchel" -> back_satchel();
         case "back-wings" -> back_wings();
         case "armor-helm" -> armor_helm();
         case "armor-chest" -> armor_chest();
         case "armor-pauld-r" -> armor_pauld_r();
         case "armor-pauld-l" -> armor_pauld_l();
         case "armor-legs" -> armor_legs();
         case "armor-boots" -> armor_boots();
         case "emote-wave" -> emote_wave();
         case "emote-cheer" -> emote_cheer();
         case "emote-dance" -> emote_dance();
         case "hat-wizard" -> hat_wizard();
         case "hat-viking" -> hat_viking();
         case "hat-halo" -> hat_halo();
         case "hat-tophat" -> hat_tophat();
         case "hat-leaf" -> hat_leaf();
         case "hat-pirate" -> hat_pirate();
         case "cape-flame" -> cape_flame();
         case "cape-royal" -> cape_royal();
         case "cape-cosmos" -> cape_cosmos();
         case "back-bat" -> back_bat();
         case "back-dragon" -> back_dragon();
         case "back-jetpack" -> back_jetpack();
         case "back-quiver" -> back_quiver();
         case "back-miner" -> back_miner();
         default -> throw new IllegalArgumentException(id);
      };
   }

   private static LayerDefinition hat_crown() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.getRoot();
      PartDefinition p_ring = root.addOrReplaceChild("ring", CubeListBuilder.create()
         .texOffs(0, 16).addBox(-5F, -10F, -5F, 10F, 2F, 1F, new CubeDeformation(0.05F))
         .texOffs(20, 11).addBox(-5F, -10F, 4F, 10F, 2F, 1F, new CubeDeformation(0.05F))
         .texOffs(19, 0).addBox(-5F, -10F, -4F, 1F, 2F, 8F, new CubeDeformation(0.05F))
         .texOffs(0, 0).addBox(4F, -10F, -4F, 1F, 2F, 8F, new CubeDeformation(0.05F)),
         PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
      PartDefinition p_spikes = root.addOrReplaceChild("spikes", CubeListBuilder.create()
         .texOffs(5, 20).addBox(-5F, -12F, -5F, 1F, 2F, 1F, CubeDeformation.NONE)
         .texOffs(55, 20).addBox(-4.75F, -13F, -4.75F, 0.5F, 1F, 0.5F, CubeDeformation.NONE)
         .texOffs(0, 20).addBox(-5F, -12F, 4F, 1F, 2F, 1F, CubeDeformation.NONE)
         .texOffs(52, 20).addBox(-4.75F, -13F, 4.25F, 0.5F, 1F, 0.5F, CubeDeformation.NONE)
         .texOffs(15, 11).addBox(-2.5F, -13F, -5F, 1F, 3F, 1F, CubeDeformation.NONE)
         .texOffs(49, 20).addBox(-2.25F, -14F, -4.75F, 0.5F, 1F, 0.5F, CubeDeformation.NONE)
         .texOffs(10, 11).addBox(-2.5F, -13F, 4F, 1F, 3F, 1F, CubeDeformation.NONE)
         .texOffs(46, 20).addBox(-2.25F, -14F, 4.25F, 0.5F, 1F, 0.5F, CubeDeformation.NONE)
         .texOffs(43, 0).addBox(0F, -15F, -5F, 1F, 5F, 1F, CubeDeformation.NONE)
         .texOffs(43, 20).addBox(0.25F, -16F, -4.75F, 0.5F, 1F, 0.5F, CubeDeformation.NONE)
         .texOffs(38, 0).addBox(0F, -15F, 4F, 1F, 5F, 1F, CubeDeformation.NONE)
         .texOffs(40, 20).addBox(0.25F, -16F, 4.25F, 0.5F, 1F, 0.5F, CubeDeformation.NONE)
         .texOffs(5, 11).addBox(2.5F, -13F, -5F, 1F, 3F, 1F, CubeDeformation.NONE)
         .texOffs(37, 20).addBox(2.75F, -14F, -4.75F, 0.5F, 1F, 0.5F, CubeDeformation.NONE)
         .texOffs(0, 11).addBox(2.5F, -13F, 4F, 1F, 3F, 1F, CubeDeformation.NONE)
         .texOffs(34, 20).addBox(2.75F, -14F, 4.25F, 0.5F, 1F, 0.5F, CubeDeformation.NONE)
         .texOffs(55, 16).addBox(4F, -12F, -5F, 1F, 2F, 1F, CubeDeformation.NONE)
         .texOffs(31, 20).addBox(4.25F, -13F, -4.75F, 0.5F, 1F, 0.5F, CubeDeformation.NONE)
         .texOffs(50, 16).addBox(4F, -12F, 4F, 1F, 2F, 1F, CubeDeformation.NONE)
         .texOffs(28, 20).addBox(4.25F, -13F, 4.25F, 0.5F, 1F, 0.5F, CubeDeformation.NONE)
         .texOffs(45, 16).addBox(-5F, -12F, -2.5F, 1F, 2F, 1F, CubeDeformation.NONE)
         .texOffs(25, 20).addBox(-4.75F, -13F, -2.25F, 0.5F, 1F, 0.5F, CubeDeformation.NONE)
         .texOffs(40, 16).addBox(4F, -12F, -2.5F, 1F, 2F, 1F, CubeDeformation.NONE)
         .texOffs(22, 20).addBox(4.25F, -13F, -2.25F, 0.5F, 1F, 0.5F, CubeDeformation.NONE)
         .texOffs(35, 16).addBox(-5F, -12F, 1.5F, 1F, 2F, 1F, CubeDeformation.NONE)
         .texOffs(19, 20).addBox(-4.75F, -13F, 1.75F, 0.5F, 1F, 0.5F, CubeDeformation.NONE)
         .texOffs(30, 16).addBox(4F, -12F, 1.5F, 1F, 2F, 1F, CubeDeformation.NONE)
         .texOffs(16, 20).addBox(4.25F, -13F, 1.75F, 0.5F, 1F, 0.5F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
      PartDefinition p_gems = root.addOrReplaceChild("gems", CubeListBuilder.create()
         .texOffs(23, 16).addBox(-1F, -9.7F, -5.5F, 2F, 1.7F, 0.7F, CubeDeformation.NONE)
         .texOffs(55, 0).addBox(-5.5F, -9.7F, -1F, 0.7F, 1.7F, 2F, CubeDeformation.NONE)
         .texOffs(48, 0).addBox(4.8F, -9.7F, -1F, 0.7F, 1.7F, 2F, CubeDeformation.NONE)
         .texOffs(10, 20).addBox(-0.8F, -12.2F, -5.3F, 1.6F, 1.2F, 0.6F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
      return LayerDefinition.create(mesh, 64, 64);
   }

   private static LayerDefinition hat_explorer() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.getRoot();
      PartDefinition p_hat = root.addOrReplaceChild("hat", CubeListBuilder.create()
         .texOffs(0, 0).addBox(-6.5F, -9F, -6.5F, 13F, 1F, 13F, CubeDeformation.NONE)
         .texOffs(0, 15).addBox(-4.5F, -13F, -4.5F, 9F, 4F, 9F, new CubeDeformation(0.05F))
         .texOffs(0, 42).addBox(-3F, -13.7F, -3F, 6F, 0.7F, 6F, CubeDeformation.NONE)
         .texOffs(0, 29).addBox(-4.8F, -10.5F, -4.8F, 9.6F, 1.5F, 9.6F, CubeDeformation.NONE)
         .texOffs(31, 42).addBox(-1.2F, -10.4F, -5.3F, 2.4F, 1.3F, 0.6F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(0F, 0F, 0F, -0.04F, 0F, 0.07F));
      PartDefinition p_feather = p_hat.addOrReplaceChild("feather", CubeListBuilder.create()
         .texOffs(40, 29).addBox(-0.4F, -8F, -1.2F, 0.8F, 8F, 2.4F, CubeDeformation.NONE)
         .texOffs(25, 42).addBox(-0.6F, -1F, -0.5F, 1.2F, 1.5F, 1F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(4.9F, -10.6F, -0.5F, 0F, 0F, 0.55F));
      return LayerDefinition.create(mesh, 64, 64);
   }

   private static LayerDefinition cape_emerald() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.getRoot();
      PartDefinition p_seg1 = root.addOrReplaceChild("seg1", CubeListBuilder.create()
         .texOffs(30, 25).addBox(-5F, 0F, 0.85F, 3.283F, 4F, 1F, CubeDeformation.NONE)
         .texOffs(10, 18).addBox(-1.667F, 0F, 0.1F, 3.283F, 4F, 1.05F, CubeDeformation.NONE)
         .texOffs(20, 25).addBox(1.667F, 0F, 0.85F, 3.333F, 4F, 1F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(0F, 0.3F, 2.15F, 0.1F, 0F, 0F));
      PartDefinition p_seg2 = p_seg1.addOrReplaceChild("seg2", CubeListBuilder.create()
         .texOffs(10, 25).addBox(-5F, 0F, 0.35F, 3.283F, 4F, 1F, CubeDeformation.NONE)
         .texOffs(0, 18).addBox(-1.667F, 0F, 0F, 3.283F, 4F, 1.05F, CubeDeformation.NONE)
         .texOffs(0, 25).addBox(1.667F, 0F, 0.35F, 3.333F, 4F, 1F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(0F, 4F, 0F, 0.07F, 0F, 0F));
      PartDefinition p_seg3 = p_seg2.addOrReplaceChild("seg3", CubeListBuilder.create()
         .texOffs(50, 18).addBox(-5F, 0F, 0.85F, 3.283F, 4F, 1F, CubeDeformation.NONE)
         .texOffs(48, 10).addBox(-1.667F, 0F, 0.1F, 3.283F, 4F, 1.05F, CubeDeformation.NONE)
         .texOffs(40, 18).addBox(1.667F, 0F, 0.85F, 3.333F, 4F, 1F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(0F, 4F, 0F, 0.07F, 0F, 0F));
      PartDefinition p_seg4 = p_seg3.addOrReplaceChild("seg4", CubeListBuilder.create()
         .texOffs(30, 18).addBox(-5F, 0F, 0.35F, 3.283F, 4F, 1F, CubeDeformation.NONE)
         .texOffs(38, 10).addBox(-1.667F, 0F, 0F, 3.283F, 4F, 1.05F, CubeDeformation.NONE)
         .texOffs(20, 18).addBox(1.667F, 0F, 0.35F, 3.333F, 4F, 1F, CubeDeformation.NONE)
         .texOffs(40, 25).addBox(-5F, 3.2F, -0.05F, 10F, 0.8F, 1.25F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(0F, 4F, 0F, 0.07F, 0F, 0F));
      PartDefinition p_collar = root.addOrReplaceChild("collar", CubeListBuilder.create()
         .texOffs(0, 0).addBox(-6F, -0.7F, -3F, 12F, 2.2F, 6F, new CubeDeformation(0.05F))
         .texOffs(0, 10).addBox(-6.1F, 1.1F, -3.1F, 12.2F, 0.5F, 6.2F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
      PartDefinition p_brooch = root.addOrReplaceChild("brooch", CubeListBuilder.create()
         .texOffs(5, 31).addBox(-2.6F, 0.2F, -3.5F, 1.4F, 1.4F, 0.6F, CubeDeformation.NONE)
         .texOffs(0, 31).addBox(1.2F, 0.2F, -3.5F, 1.4F, 1.4F, 0.6F, CubeDeformation.NONE)
         .texOffs(10, 31).addBox(-1.2F, 0.6F, -3.4F, 2.4F, 0.4F, 0.3F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
      return LayerDefinition.create(mesh, 64, 64);
   }

   private static LayerDefinition cape_dusk() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.getRoot();
      PartDefinition p_seg1 = root.addOrReplaceChild("seg1", CubeListBuilder.create()
         .texOffs(33, 18).addBox(-5F, 0F, 0.85F, 3.283F, 4F, 1F, CubeDeformation.NONE)
         .texOffs(38, 10).addBox(-1.667F, 0F, 0.1F, 3.283F, 4F, 1.05F, CubeDeformation.NONE)
         .texOffs(23, 18).addBox(1.667F, 0F, 0.85F, 3.333F, 4F, 1F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(0F, 0.3F, 2.15F, 0.1F, 0F, 0F));
      PartDefinition p_seg2 = p_seg1.addOrReplaceChild("seg2", CubeListBuilder.create()
         .texOffs(9, 25).addBox(-4.5F, 0F, 0.35F, 2.95F, 4F, 1F, CubeDeformation.NONE)
         .texOffs(0, 18).addBox(-1.5F, 0F, 0F, 2.95F, 4F, 1.05F, CubeDeformation.NONE)
         .texOffs(0, 25).addBox(1.5F, 0F, 0.35F, 3F, 4F, 1F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(0F, 4F, 0F, 0.07F, 0F, 0F));
      PartDefinition p_seg3 = p_seg2.addOrReplaceChild("seg3", CubeListBuilder.create()
         .texOffs(52, 18).addBox(-4F, 0F, 0.85F, 2.617F, 4F, 1F, CubeDeformation.NONE)
         .texOffs(48, 10).addBox(-1.333F, 0F, 0.1F, 2.617F, 4F, 1.05F, CubeDeformation.NONE)
         .texOffs(43, 18).addBox(1.333F, 0F, 0.85F, 2.667F, 4F, 1F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(0F, 4F, 0F, 0.07F, 0F, 0F));
      PartDefinition p_seg4 = p_seg3.addOrReplaceChild("seg4", CubeListBuilder.create()
         .texOffs(32, 25).addBox(-3F, 0F, 0.35F, 1.95F, 4F, 1F, CubeDeformation.NONE)
         .texOffs(16, 18).addBox(-1F, 0F, 0F, 1.95F, 4F, 1.05F, CubeDeformation.NONE)
         .texOffs(25, 25).addBox(1F, 0F, 0.35F, 2F, 4F, 1F, CubeDeformation.NONE)
         .texOffs(46, 25).addBox(-3F, 3.2F, -0.05F, 6F, 0.8F, 1.25F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(0F, 4F, 0F, 0.07F, 0F, 0F));
      PartDefinition p_tail0 = p_seg4.addOrReplaceChild("tail0", CubeListBuilder.create()
         .texOffs(39, 25).addBox(-2.6F, 0F, 0.1F, 1.9F, 3F, 1F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(0F, 4F, 0F, 0.06F, 0F, 0F));
      PartDefinition p_tail1 = p_seg4.addOrReplaceChild("tail1", CubeListBuilder.create()
         .texOffs(9, 18).addBox(-0.8F, 0F, 0.1F, 1.9F, 5F, 1F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(0F, 4F, 0F, 0.12F, 0F, 0F));
      PartDefinition p_tail2 = p_seg4.addOrReplaceChild("tail2", CubeListBuilder.create()
         .texOffs(18, 25).addBox(1F, 0F, 0.1F, 1.9F, 3.5F, 1F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(0F, 4F, 0F, 0.18F, 0F, 0F));
      PartDefinition p_collar = root.addOrReplaceChild("collar", CubeListBuilder.create()
         .texOffs(0, 0).addBox(-6F, -0.7F, -3F, 12F, 2.2F, 6F, new CubeDeformation(0.05F))
         .texOffs(0, 10).addBox(-6.1F, 1.1F, -3.1F, 12.2F, 0.5F, 6.2F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
      PartDefinition p_brooch = root.addOrReplaceChild("brooch", CubeListBuilder.create()
         .texOffs(0, 31).addBox(3F, 0.2F, -3.5F, 1.7F, 1.7F, 0.6F, CubeDeformation.NONE)
         .texOffs(6, 31).addBox(3F, 0.6F, -3.55F, 0.9F, 0.9F, 0.5F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
      return LayerDefinition.create(mesh, 64, 64);
   }

   private static LayerDefinition back_satchel() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.getRoot();
      PartDefinition p_bag = root.addOrReplaceChild("bag", CubeListBuilder.create()
         .texOffs(0, 0).addBox(-4F, 3F, 2.2F, 8F, 8F, 3.5F, CubeDeformation.NONE)
         .texOffs(0, 21).addBox(-4.2F, 2.6F, 5.4F, 8.4F, 4.2F, 0.8F, CubeDeformation.NONE)
         .texOffs(56, 21).addBox(-1F, 5.2F, 6.1F, 2F, 1.7F, 0.5F, CubeDeformation.NONE)
         .texOffs(0, 13).addBox(-4.9F, 6F, 3F, 1F, 4F, 2.4F, CubeDeformation.NONE)
         .texOffs(54, 0).addBox(3.9F, 6F, 3F, 1F, 4F, 2.4F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
      PartDefinition p_roll = root.addOrReplaceChild("roll", CubeListBuilder.create()
         .texOffs(8, 13).addBox(-5F, 0.1F, 2F, 10F, 3F, 3F, CubeDeformation.NONE)
         .texOffs(44, 0).addBox(-2.2F, -0.1F, 1.9F, 1F, 3.2F, 3.2F, CubeDeformation.NONE)
         .texOffs(34, 0).addBox(1.4F, -0.1F, 1.9F, 1F, 3.2F, 3.2F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
      PartDefinition p_straps = root.addOrReplaceChild("straps", CubeListBuilder.create()
         .texOffs(25, 21).addBox(-3.4F, 0F, 2F, 1.4F, 4F, 0.45F, CubeDeformation.NONE)
         .texOffs(20, 21).addBox(2F, 0F, 2F, 1.4F, 4F, 0.45F, CubeDeformation.NONE)
         .texOffs(49, 13).addBox(-3.4F, -0.45F, -2.45F, 1.4F, 0.45F, 4.9F, CubeDeformation.NONE)
         .texOffs(35, 13).addBox(2F, -0.45F, -2.45F, 1.4F, 0.45F, 4.9F, CubeDeformation.NONE)
         .texOffs(29, 0).addBox(-3.4F, 0F, -2.45F, 1.4F, 8F, 0.45F, CubeDeformation.NONE)
         .texOffs(24, 0).addBox(2F, 0F, -2.45F, 1.4F, 8F, 0.45F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
      PartDefinition p_lantern = root.addOrReplaceChild("lantern", CubeListBuilder.create()
         .texOffs(30, 21).addBox(-0.8F, 0F, -0.8F, 1.6F, 2.4F, 1.6F, CubeDeformation.NONE)
         .texOffs(47, 21).addBox(-1F, -0.4F, -1F, 2F, 0.5F, 2F, CubeDeformation.NONE)
         .texOffs(38, 21).addBox(-1F, 2.3F, -1F, 2F, 0.5F, 2F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(4.9F, 8.2F, 4.3F, 0F, 0F, 0F));
      return LayerDefinition.create(mesh, 64, 64);
   }

   private static LayerDefinition back_wings() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.getRoot();
      PartDefinition p_wingL = root.addOrReplaceChild("wingL", CubeListBuilder.create()
         .texOffs(22, 22).addBox(0F, -0.6F, -0.6F, 9F, 1.2F, 1.2F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(2.2F, 1.5F, 2.6F, 0F, 0.55F, -0.18F));
      PartDefinition p_fL0 = p_wingL.addOrReplaceChild("fL0", CubeListBuilder.create()
         .texOffs(42, 0).addBox(-0.8F, 0F, -0.3F, 1.6F, 8F, 0.6F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(1.2F, 0.2F, 0F, 0F, 0F, -0.1F));
      PartDefinition p_cL0 = p_wingL.addOrReplaceChild("cL0", CubeListBuilder.create()
         .texOffs(35, 14).addBox(-0.7F, 0F, -0.2F, 1.4F, 4F, 0.5F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(1.2F, 0.1F, -0.5F, 0F, 0F, -0.09F));
      PartDefinition p_fL1 = p_wingL.addOrReplaceChild("fL1", CubeListBuilder.create()
         .texOffs(18, 0).addBox(-0.8F, 0F, -0.3F, 1.6F, 10.5F, 0.6F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(3F, 0.2F, 0F, 0F, 0F, -0.24F));
      PartDefinition p_cL1 = p_wingL.addOrReplaceChild("cL1", CubeListBuilder.create()
         .texOffs(25, 14).addBox(-0.7F, 0F, -0.2F, 1.4F, 5.25F, 0.5F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(3F, 0.1F, -0.5F, 0F, 0F, -0.216F));
      PartDefinition p_fL2 = p_wingL.addOrReplaceChild("fL2", CubeListBuilder.create()
         .texOffs(6, 0).addBox(-0.8F, 0F, -0.3F, 1.6F, 12F, 0.6F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(4.8F, 0.2F, 0F, 0F, 0F, -0.38F));
      PartDefinition p_cL2 = p_wingL.addOrReplaceChild("cL2", CubeListBuilder.create()
         .texOffs(5, 14).addBox(-0.7F, 0F, -0.2F, 1.4F, 6F, 0.5F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(4.8F, 0.1F, -0.5F, 0F, 0F, -0.342F));
      PartDefinition p_fL3 = p_wingL.addOrReplaceChild("fL3", CubeListBuilder.create()
         .texOffs(30, 0).addBox(-0.8F, 0F, -0.3F, 1.6F, 10F, 0.6F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(6.6F, 0.2F, 0F, 0F, 0F, -0.52F));
      PartDefinition p_cL3 = p_wingL.addOrReplaceChild("cL3", CubeListBuilder.create()
         .texOffs(20, 14).addBox(-0.7F, 0F, -0.2F, 1.4F, 5F, 0.5F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(6.6F, 0.1F, -0.5F, 0F, 0F, -0.468F));
      PartDefinition p_fL4 = p_wingL.addOrReplaceChild("fL4", CubeListBuilder.create()
         .texOffs(54, 0).addBox(-0.8F, 0F, -0.3F, 1.6F, 7F, 0.6F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(8.4F, 0.2F, 0F, 0F, 0F, -0.66F));
      PartDefinition p_cL4 = p_wingL.addOrReplaceChild("cL4", CubeListBuilder.create()
         .texOffs(45, 14).addBox(-0.7F, 0F, -0.2F, 1.4F, 3.5F, 0.5F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(8.4F, 0.1F, -0.5F, 0F, 0F, -0.594F));
      PartDefinition p_wingR = root.addOrReplaceChild("wingR", CubeListBuilder.create()
         .texOffs(0, 22).addBox(-9F, -0.6F, -0.6F, 9F, 1.2F, 1.2F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(-2.2F, 1.5F, 2.6F, 0F, -0.55F, 0.18F));
      PartDefinition p_fR0 = p_wingR.addOrReplaceChild("fR0", CubeListBuilder.create()
         .texOffs(36, 0).addBox(-0.8F, 0F, -0.3F, 1.6F, 8F, 0.6F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(-1.2F, 0.2F, 0F, 0F, 0F, 0.1F));
      PartDefinition p_cR0 = p_wingR.addOrReplaceChild("cR0", CubeListBuilder.create()
         .texOffs(30, 14).addBox(-0.7F, 0F, -0.2F, 1.4F, 4F, 0.5F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(-1.2F, 0.1F, -0.5F, 0F, 0F, 0.09F));
      PartDefinition p_fR1 = p_wingR.addOrReplaceChild("fR1", CubeListBuilder.create()
         .texOffs(12, 0).addBox(-0.8F, 0F, -0.3F, 1.6F, 10.5F, 0.6F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(-3F, 0.2F, 0F, 0F, 0F, 0.24F));
      PartDefinition p_cR1 = p_wingR.addOrReplaceChild("cR1", CubeListBuilder.create()
         .texOffs(15, 14).addBox(-0.7F, 0F, -0.2F, 1.4F, 5.25F, 0.5F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(-3F, 0.1F, -0.5F, 0F, 0F, 0.216F));
      PartDefinition p_fR2 = p_wingR.addOrReplaceChild("fR2", CubeListBuilder.create()
         .texOffs(0, 0).addBox(-0.8F, 0F, -0.3F, 1.6F, 12F, 0.6F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(-4.8F, 0.2F, 0F, 0F, 0F, 0.38F));
      PartDefinition p_cR2 = p_wingR.addOrReplaceChild("cR2", CubeListBuilder.create()
         .texOffs(0, 14).addBox(-0.7F, 0F, -0.2F, 1.4F, 6F, 0.5F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(-4.8F, 0.1F, -0.5F, 0F, 0F, 0.342F));
      PartDefinition p_fR3 = p_wingR.addOrReplaceChild("fR3", CubeListBuilder.create()
         .texOffs(24, 0).addBox(-0.8F, 0F, -0.3F, 1.6F, 10F, 0.6F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(-6.6F, 0.2F, 0F, 0F, 0F, 0.52F));
      PartDefinition p_cR3 = p_wingR.addOrReplaceChild("cR3", CubeListBuilder.create()
         .texOffs(10, 14).addBox(-0.7F, 0F, -0.2F, 1.4F, 5F, 0.5F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(-6.6F, 0.1F, -0.5F, 0F, 0F, 0.468F));
      PartDefinition p_fR4 = p_wingR.addOrReplaceChild("fR4", CubeListBuilder.create()
         .texOffs(48, 0).addBox(-0.8F, 0F, -0.3F, 1.6F, 7F, 0.6F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(-8.4F, 0.2F, 0F, 0F, 0F, 0.66F));
      PartDefinition p_cR4 = p_wingR.addOrReplaceChild("cR4", CubeListBuilder.create()
         .texOffs(40, 14).addBox(-0.7F, 0F, -0.2F, 1.4F, 3.5F, 0.5F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(-8.4F, 0.1F, -0.5F, 0F, 0F, 0.594F));
      return LayerDefinition.create(mesh, 64, 64);
   }

   private static LayerDefinition armor_helm() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.getRoot();
      PartDefinition p_shell = root.addOrReplaceChild("shell", CubeListBuilder.create()
         .texOffs(0, 0).addBox(-4.7F, -8.9F, -4.7F, 9.4F, 3.1F, 9.4F, CubeDeformation.NONE)
         .texOffs(39, 0).addBox(-4.8F, -6.3F, -4.8F, 9.6F, 0.7F, 9.6F, CubeDeformation.NONE)
         .texOffs(113, 0).addBox(-5.3F, -7.2F, -2.6F, 0.7F, 4.4F, 5.2F, CubeDeformation.NONE)
         .texOffs(100, 0).addBox(4.6F, -7.2F, -2.6F, 0.7F, 4.4F, 5.2F, CubeDeformation.NONE)
         .texOffs(68, 14).addBox(-1.1F, -8.3F, -5.3F, 2.2F, 2F, 0.6F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
      PartDefinition p_crest = root.addOrReplaceChild("crest", CubeListBuilder.create()
         .texOffs(79, 0).addBox(-0.6F, -11.4F, -4.2F, 1.2F, 2.6F, 8.4F, CubeDeformation.NONE)
         .texOffs(36, 14).addBox(-0.5F, -12.6F, -2.2F, 1F, 1.4F, 4.4F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
      PartDefinition p_bladeL = root.addOrReplaceChild("bladeL", CubeListBuilder.create()
         .texOffs(18, 14).addBox(0F, -0.6F, -2F, 4.5F, 1.2F, 4F, CubeDeformation.NONE)
         .texOffs(58, 14).addBox(3F, -0.4F, -1F, 2.5F, 0.8F, 2F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(5F, -7.2F, 0F, 0F, 0F, -0.7F));
      PartDefinition p_bladeR = root.addOrReplaceChild("bladeR", CubeListBuilder.create()
         .texOffs(0, 14).addBox(-4.5F, -0.6F, -2F, 4.5F, 1.2F, 4F, CubeDeformation.NONE)
         .texOffs(48, 14).addBox(-5.5F, -0.4F, -1F, 2.5F, 0.8F, 2F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(-5F, -7.2F, 0F, 0F, 0F, 0.7F));
      return LayerDefinition.create(mesh, 128, 128);
   }

   private static LayerDefinition armor_chest() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.getRoot();
      PartDefinition p_torso = root.addOrReplaceChild("torso", CubeListBuilder.create()
         .texOffs(0, 0).addBox(-4.6F, -0.3F, -2.7F, 9.2F, 7.4F, 5.4F, CubeDeformation.NONE)
         .texOffs(0, 14).addBox(-0.8F, -0.35F, -2.8F, 1.6F, 7.4F, 0.3F, CubeDeformation.NONE)
         .texOffs(97, 0).addBox(-4.7F, 7.1F, -2.8F, 9.4F, 1.8F, 5.6F, CubeDeformation.NONE)
         .texOffs(66, 0).addBox(-4.6F, 8.9F, -2.7F, 9.2F, 2.6F, 5.4F, CubeDeformation.NONE)
         .texOffs(31, 0).addBox(-5.2F, -1.2F, -3.2F, 10.4F, 1.5F, 6.4F, CubeDeformation.NONE)
         .texOffs(5, 14).addBox(-1.4F, 1.6F, -3.2F, 2.8F, 2.8F, 0.5F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
      return LayerDefinition.create(mesh, 128, 128);
   }

   private static LayerDefinition armor_pauld_r() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.getRoot();
      PartDefinition p_pad = root.addOrReplaceChild("pad", CubeListBuilder.create()
         .texOffs(51, 0).addBox(-4.4F, -2.8F, -3F, 5.8F, 1.6F, 6F, CubeDeformation.NONE)
         .texOffs(23, 0).addBox(-4.9F, -1.4F, -3.3F, 6.8F, 1.3F, 6.6F, CubeDeformation.NONE)
         .texOffs(99, 0).addBox(-5.3F, -4.3F, -0.6F, 1.2F, 2.4F, 1.2F, CubeDeformation.NONE)
         .texOffs(0, 0).addBox(-4.1F, 5.8F, -2.7F, 5.2F, 3F, 5.4F, CubeDeformation.NONE)
         .texOffs(76, 0).addBox(-4.2F, 5.6F, -2.8F, 5.4F, 0.7F, 5.6F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
      return LayerDefinition.create(mesh, 128, 128);
   }

   private static LayerDefinition armor_pauld_l() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.getRoot();
      PartDefinition p_pad = root.addOrReplaceChild("pad", CubeListBuilder.create()
         .texOffs(51, 0).addBox(-1.4F, -2.8F, -3F, 5.8F, 1.6F, 6F, CubeDeformation.NONE)
         .texOffs(23, 0).addBox(-1.9F, -1.4F, -3.3F, 6.8F, 1.3F, 6.6F, CubeDeformation.NONE)
         .texOffs(99, 0).addBox(4.1F, -4.3F, -0.6F, 1.2F, 2.4F, 1.2F, CubeDeformation.NONE)
         .texOffs(0, 0).addBox(-1.1F, 5.8F, -2.7F, 5.2F, 3F, 5.4F, CubeDeformation.NONE)
         .texOffs(76, 0).addBox(-1.2F, 5.6F, -2.8F, 5.4F, 0.7F, 5.6F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
      return LayerDefinition.create(mesh, 128, 128);
   }

   private static LayerDefinition armor_legs() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.getRoot();
      PartDefinition p_guard = root.addOrReplaceChild("guard", CubeListBuilder.create()
         .texOffs(0, 0).addBox(-2.6F, -0.2F, -2.6F, 5.2F, 5F, 5.2F, CubeDeformation.NONE)
         .texOffs(44, 0).addBox(-2.7F, 4.7F, -3.1F, 5.4F, 2.4F, 1F, CubeDeformation.NONE)
         .texOffs(22, 0).addBox(-2.6F, 4.8F, -2.6F, 5.2F, 2.4F, 5.2F, CubeDeformation.NONE)
         .texOffs(58, 0).addBox(-1F, 0.6F, -2.9F, 2F, 2F, 0.4F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
      return LayerDefinition.create(mesh, 64, 64);
   }

   private static LayerDefinition armor_boots() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.getRoot();
      PartDefinition p_boot = root.addOrReplaceChild("boot", CubeListBuilder.create()
         .texOffs(0, 0).addBox(-2.6F, 8F, -2.6F, 5.2F, 3.6F, 5.2F, CubeDeformation.NONE)
         .texOffs(30, 10).addBox(-2.7F, 10.3F, -3.5F, 5.4F, 1.5F, 1.1F, CubeDeformation.NONE)
         .texOffs(22, 0).addBox(-2.8F, 11.5F, -3.1F, 5.6F, 0.6F, 6.2F, CubeDeformation.NONE)
         .texOffs(23, 10).addBox(-0.5F, 8.4F, 2.6F, 1F, 3F, 2F, CubeDeformation.NONE)
         .texOffs(0, 10).addBox(-2.7F, 7.6F, -2.7F, 5.4F, 0.6F, 5.4F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
      return LayerDefinition.create(mesh, 64, 64);
   }

   private static LayerDefinition emote_wave() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.getRoot();
      PartDefinition p_hand = root.addOrReplaceChild("hand", CubeListBuilder.create()
         .texOffs(0, 0).addBox(-2F, -4F, -0.6F, 4F, 4F, 1.2F, CubeDeformation.NONE)
         .texOffs(46, 0).addBox(2F, -3.2F, -0.6F, 1.4F, 2.4F, 1.2F, CubeDeformation.NONE)
         .texOffs(58, 0).addBox(-2F, -7F, -0.5F, 0.9F, 3F, 1F, CubeDeformation.NONE)
         .texOffs(17, 0).addBox(-0.9F, -7.8F, -0.5F, 0.9F, 3.8F, 1F, CubeDeformation.NONE)
         .texOffs(12, 0).addBox(0.2F, -7.4F, -0.5F, 0.9F, 3.4F, 1F, CubeDeformation.NONE)
         .texOffs(53, 0).addBox(1.2F, -6.5F, -0.5F, 0.9F, 2.5F, 1F, CubeDeformation.NONE)
         .texOffs(0, 7).addBox(-2.2F, 0F, -0.8F, 4.4F, 1.2F, 1.6F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(0F, -16F, 0F, 0F, 0F, 0F));
      PartDefinition p_spark0 = root.addOrReplaceChild("spark0", CubeListBuilder.create()
         .texOffs(38, 0).addBox(-0.8F, -0.8F, -0.8F, 1.6F, 1.6F, 1.6F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(-5F, -21F, 0F, 0F, 0F, 0.78F));
      PartDefinition p_spark1 = root.addOrReplaceChild("spark1", CubeListBuilder.create()
         .texOffs(30, 0).addBox(-0.8F, -0.8F, -0.8F, 1.6F, 1.6F, 1.6F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(5F, -20F, 0F, 0F, 0F, 0.78F));
      PartDefinition p_spark2 = root.addOrReplaceChild("spark2", CubeListBuilder.create()
         .texOffs(22, 0).addBox(-0.8F, -0.8F, -0.8F, 1.6F, 1.6F, 1.6F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(0F, -24F, 0F, 0F, 0F, 0.78F));
      return LayerDefinition.create(mesh, 64, 64);
   }

   private static LayerDefinition emote_cheer() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.getRoot();
      PartDefinition p_trophy = root.addOrReplaceChild("trophy", CubeListBuilder.create()
         .texOffs(0, 0).addBox(-2.5F, -6F, -2.5F, 5F, 3.4F, 5F, CubeDeformation.NONE)
         .texOffs(53, 0).addBox(-3.6F, -5.4F, -0.6F, 1.2F, 2.4F, 1.2F, CubeDeformation.NONE)
         .texOffs(47, 0).addBox(2.4F, -5.4F, -0.6F, 1.2F, 2.4F, 1.2F, CubeDeformation.NONE)
         .texOffs(40, 0).addBox(-0.7F, -2.6F, -0.7F, 1.4F, 2F, 1.4F, CubeDeformation.NONE)
         .texOffs(21, 0).addBox(-2.2F, -0.6F, -2.2F, 4.4F, 1.2F, 4.4F, CubeDeformation.NONE)
         .texOffs(36, 10).addBox(-1.2F, -5.2F, -2.7F, 2.4F, 1.2F, 0.4F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(0F, -15F, 0F, 0F, 0F, 0F));
      PartDefinition p_ring = root.addOrReplaceChild("ring", CubeListBuilder.create(),
         PartPose.offsetAndRotation(0F, -18F, 0F, 0F, 0F, 0F));
      PartDefinition p_conf0 = p_ring.addOrReplaceChild("conf0", CubeListBuilder.create()
         .texOffs(30, 10).addBox(-0.9F, -0.9F, -0.3F, 1.8F, 1.8F, 0.6F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(6F, 0F, 0F, 0F, 0F, 0F));
      PartDefinition p_conf1 = p_ring.addOrReplaceChild("conf1", CubeListBuilder.create()
         .texOffs(24, 10).addBox(-0.9F, -0.9F, -0.3F, 1.8F, 1.8F, 0.6F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(3F, 2.479F, 5.196F, 0.4F, 0.3F, 0F));
      PartDefinition p_conf2 = p_ring.addOrReplaceChild("conf2", CubeListBuilder.create()
         .texOffs(18, 10).addBox(-0.9F, -0.9F, -0.3F, 1.8F, 1.8F, 0.6F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(-3F, -0.639F, 5.196F, 0.8F, 0.6F, 0F));
      PartDefinition p_conf3 = p_ring.addOrReplaceChild("conf3", CubeListBuilder.create()
         .texOffs(12, 10).addBox(-0.9F, -0.9F, -0.3F, 1.8F, 1.8F, 0.6F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(-6F, -2.315F, 0F, 1.2F, 0.9F, 0F));
      PartDefinition p_conf4 = p_ring.addOrReplaceChild("conf4", CubeListBuilder.create()
         .texOffs(6, 10).addBox(-0.9F, -0.9F, -0.3F, 1.8F, 1.8F, 0.6F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(-3F, 1.235F, -5.196F, 1.6F, 1.2F, 0F));
      PartDefinition p_conf5 = p_ring.addOrReplaceChild("conf5", CubeListBuilder.create()
         .texOffs(0, 10).addBox(-0.9F, -0.9F, -0.3F, 1.8F, 1.8F, 0.6F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(3F, 1.996F, -5.196F, 2F, 1.5F, 0F));
      return LayerDefinition.create(mesh, 64, 64);
   }

   private static LayerDefinition emote_dance() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.getRoot();
      PartDefinition p_orbit = root.addOrReplaceChild("orbit", CubeListBuilder.create(),
         PartPose.offsetAndRotation(0F, -17F, 0F, 0F, 0F, 0F));
      PartDefinition p_note0 = p_orbit.addOrReplaceChild("note0", CubeListBuilder.create()
         .texOffs(33, 0).addBox(-1.4F, 0F, -0.5F, 2.8F, 2F, 1F, CubeDeformation.NONE)
         .texOffs(10, 0).addBox(0.5F, -5F, -0.4F, 0.9F, 5.2F, 0.8F, CubeDeformation.NONE)
         .texOffs(0, 7).addBox(0.5F, -5F, -0.4F, 2.6F, 1.1F, 0.8F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(6.5F, 0F, 0F, 0F, 0F, 0F));
      PartDefinition p_note1 = p_orbit.addOrReplaceChild("note1", CubeListBuilder.create()
         .texOffs(24, 0).addBox(-1.4F, 0F, -0.5F, 2.8F, 2F, 1F, CubeDeformation.NONE)
         .texOffs(5, 0).addBox(0.5F, -5F, -0.4F, 0.9F, 5.2F, 0.8F, CubeDeformation.NONE)
         .texOffs(50, 0).addBox(0.5F, -5F, -0.4F, 2.6F, 1.1F, 0.8F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(-3.25F, 0F, 5.629F, 0F, 0F, 0F));
      PartDefinition p_note2 = p_orbit.addOrReplaceChild("note2", CubeListBuilder.create()
         .texOffs(15, 0).addBox(-1.4F, 0F, -0.5F, 2.8F, 2F, 1F, CubeDeformation.NONE)
         .texOffs(0, 0).addBox(0.5F, -5F, -0.4F, 0.9F, 5.2F, 0.8F, CubeDeformation.NONE)
         .texOffs(42, 0).addBox(0.5F, -5F, -0.4F, 2.6F, 1.1F, 0.8F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(-3.25F, 0F, -5.629F, 0F, 0F, 0F));
      return LayerDefinition.create(mesh, 64, 64);
   }

   private static LayerDefinition hat_wizard() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.getRoot();
      PartDefinition p_hat = root.addOrReplaceChild("hat", CubeListBuilder.create()
         .texOffs(0, 0).addBox(-7F, -9F, -7F, 14F, 1F, 14F, CubeDeformation.NONE)
         .texOffs(0, 29).addBox(-4.5F, -12F, -4.5F, 9F, 3F, 9F, CubeDeformation.NONE)
         .texOffs(0, 42).addBox(-3.5F, -15F, -3.5F, 7F, 3F, 7F, CubeDeformation.NONE)
         .texOffs(29, 42).addBox(-2.5F, -18F, -2.5F, 5F, 3F, 5F, CubeDeformation.NONE)
         .texOffs(0, 16).addBox(-4.9F, -10.6F, -4.9F, 9.8F, 1.6F, 9.8F, CubeDeformation.NONE)
         .texOffs(14, 53).addBox(-1.3F, -10.5F, -5.4F, 2.6F, 1.4F, 0.6F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
      PartDefinition p_tip = root.addOrReplaceChild("tip", CubeListBuilder.create()
         .texOffs(50, 42).addBox(-1.6F, -3F, -1.6F, 3.2F, 3F, 3.2F, CubeDeformation.NONE)
         .texOffs(0, 53).addBox(-0.9F, -5.6F, -0.9F, 1.8F, 2.6F, 1.8F, CubeDeformation.NONE)
         .texOffs(9, 53).addBox(-0.5F, -7.2F, -0.5F, 1F, 1.6F, 1F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(0F, -18F, 0F, 0F, 0F, 0F));
      return LayerDefinition.create(mesh, 64, 64);
   }

   private static LayerDefinition hat_viking() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.getRoot();
      PartDefinition p_helm = root.addOrReplaceChild("helm", CubeListBuilder.create()
         .texOffs(0, 0).addBox(-4.6F, -10.5F, -4.6F, 9.2F, 3F, 9.2F, CubeDeformation.NONE)
         .texOffs(0, 14).addBox(-4.9F, -8.7F, -4.9F, 9.8F, 1.2F, 9.8F, CubeDeformation.NONE)
         .texOffs(25, 26).addBox(-0.8F, -8F, -5.2F, 1.6F, 4.5F, 0.8F, CubeDeformation.NONE)
         .texOffs(0, 26).addBox(-1F, -10.8F, -4.9F, 2F, 1F, 9.8F, CubeDeformation.NONE)
         .texOffs(17, 38).addBox(4.6F, -9.5F, -1F, 2F, 2F, 2F, CubeDeformation.NONE)
         .texOffs(40, 26).addBox(6.1F, -11.5F, -1F, 2F, 3F, 2F, CubeDeformation.NONE)
         .texOffs(0, 38).addBox(7.3F, -14.5F, -0.8F, 1.6F, 3.4F, 1.6F, CubeDeformation.NONE)
         .texOffs(8, 38).addBox(-6.6F, -9.5F, -1F, 2F, 2F, 2F, CubeDeformation.NONE)
         .texOffs(31, 26).addBox(-8.1F, -11.5F, -1F, 2F, 3F, 2F, CubeDeformation.NONE)
         .texOffs(49, 26).addBox(-8.9F, -14.5F, -0.8F, 1.6F, 3.4F, 1.6F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
      return LayerDefinition.create(mesh, 64, 64);
   }

   private static LayerDefinition hat_halo() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.getRoot();
      PartDefinition p_halo = root.addOrReplaceChild("halo", CubeListBuilder.create()
         .texOffs(11, 10).addBox(3.8F, -0.45F, -1.2F, 2.4F, 0.9F, 2.4F, CubeDeformation.NONE)
         .texOffs(0, 10).addBox(3.13F, -0.45F, 1.3F, 2.4F, 0.9F, 2.4F, CubeDeformation.NONE)
         .texOffs(44, 5).addBox(1.3F, -0.45F, 3.13F, 2.4F, 0.9F, 2.4F, CubeDeformation.NONE)
         .texOffs(33, 5).addBox(-1.2F, -0.45F, 3.8F, 2.4F, 0.9F, 2.4F, CubeDeformation.NONE)
         .texOffs(22, 5).addBox(-3.7F, -0.45F, 3.13F, 2.4F, 0.9F, 2.4F, CubeDeformation.NONE)
         .texOffs(11, 5).addBox(-5.53F, -0.45F, 1.3F, 2.4F, 0.9F, 2.4F, CubeDeformation.NONE)
         .texOffs(0, 5).addBox(-6.2F, -0.45F, -1.2F, 2.4F, 0.9F, 2.4F, CubeDeformation.NONE)
         .texOffs(44, 0).addBox(-5.53F, -0.45F, -3.7F, 2.4F, 0.9F, 2.4F, CubeDeformation.NONE)
         .texOffs(33, 0).addBox(-3.7F, -0.45F, -5.53F, 2.4F, 0.9F, 2.4F, CubeDeformation.NONE)
         .texOffs(22, 0).addBox(-1.2F, -0.45F, -6.2F, 2.4F, 0.9F, 2.4F, CubeDeformation.NONE)
         .texOffs(11, 0).addBox(1.3F, -0.45F, -5.53F, 2.4F, 0.9F, 2.4F, CubeDeformation.NONE)
         .texOffs(0, 0).addBox(3.13F, -0.45F, -3.7F, 2.4F, 0.9F, 2.4F, CubeDeformation.NONE)
         .texOffs(37, 10).addBox(-6F, -1.6F, 0F, 0.8F, 0.8F, 0.8F, CubeDeformation.NONE)
         .texOffs(32, 10).addBox(5.2F, -1.6F, 0F, 0.8F, 0.8F, 0.8F, CubeDeformation.NONE)
         .texOffs(27, 10).addBox(0F, -1.6F, -6F, 0.8F, 0.8F, 0.8F, CubeDeformation.NONE)
         .texOffs(22, 10).addBox(0F, -1.6F, 5.2F, 0.8F, 0.8F, 0.8F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(0F, -13F, 0F, 0F, 0F, 0F));
      return LayerDefinition.create(mesh, 64, 64);
   }

   private static LayerDefinition hat_tophat() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.getRoot();
      PartDefinition p_hat = root.addOrReplaceChild("hat", CubeListBuilder.create()
         .texOffs(0, 18).addBox(-6F, -9F, -6F, 12F, 1F, 12F, CubeDeformation.NONE)
         .texOffs(0, 0).addBox(-4.5F, -17F, -4.5F, 9F, 8F, 9F, CubeDeformation.NONE)
         .texOffs(0, 32).addBox(-4.7F, -11F, -4.7F, 9.4F, 2F, 9.4F, CubeDeformation.NONE)
         .texOffs(42, 45).addBox(-1F, -10.6F, -5.2F, 2F, 1.4F, 0.5F, CubeDeformation.NONE)
         .texOffs(38, 45).addBox(-2.6F, -16.4F, -4.8F, 1.2F, 5F, 0.3F, CubeDeformation.NONE)
         .texOffs(0, 45).addBox(-4.6F, -17.6F, -4.6F, 9.2F, 0.7F, 9.2F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
      return LayerDefinition.create(mesh, 64, 64);
   }

   private static LayerDefinition hat_leaf() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.getRoot();
      PartDefinition p_wreath = root.addOrReplaceChild("wreath", CubeListBuilder.create()
         .texOffs(0, 0).addBox(-4.8F, -9.6F, -4.8F, 9.6F, 1.2F, 9.6F, CubeDeformation.NONE)
         .texOffs(6, 18).addBox(-4.6F, -12.8F, -5.4F, 1.5F, 3.2F, 0.6F, CubeDeformation.NONE)
         .texOffs(0, 18).addBox(-4.6F, -12.8F, 4.8F, 1.5F, 3.2F, 0.6F, CubeDeformation.NONE)
         .texOffs(30, 12).addBox(-2.3F, -13.7F, -5.4F, 1.5F, 4.1F, 0.6F, CubeDeformation.NONE)
         .texOffs(24, 12).addBox(-2.3F, -13.7F, 4.8F, 1.5F, 4.1F, 0.6F, CubeDeformation.NONE)
         .texOffs(58, 0).addBox(0F, -14.6F, -5.4F, 1.5F, 5F, 0.6F, CubeDeformation.NONE)
         .texOffs(52, 0).addBox(0F, -14.6F, 4.8F, 1.5F, 5F, 0.6F, CubeDeformation.NONE)
         .texOffs(54, 12).addBox(2.3F, -12.8F, -5.4F, 1.5F, 3.2F, 0.6F, CubeDeformation.NONE)
         .texOffs(48, 12).addBox(2.3F, -12.8F, 4.8F, 1.5F, 3.2F, 0.6F, CubeDeformation.NONE)
         .texOffs(18, 12).addBox(4F, -13.7F, -5.4F, 1.5F, 4.1F, 0.6F, CubeDeformation.NONE)
         .texOffs(12, 12).addBox(4F, -13.7F, 4.8F, 1.5F, 4.1F, 0.6F, CubeDeformation.NONE)
         .texOffs(46, 0).addBox(-5.4F, -13.2F, -3.2F, 0.6F, 3.6F, 1.5F, CubeDeformation.NONE)
         .texOffs(40, 0).addBox(4.8F, -13.2F, -3.2F, 0.6F, 3.6F, 1.5F, CubeDeformation.NONE)
         .texOffs(6, 12).addBox(-5.4F, -12.6F, -0.8F, 0.6F, 3F, 1.5F, CubeDeformation.NONE)
         .texOffs(0, 12).addBox(4.8F, -12.6F, -0.8F, 0.6F, 3F, 1.5F, CubeDeformation.NONE)
         .texOffs(42, 12).addBox(-5.4F, -12F, 1.6F, 0.6F, 2.4F, 1.5F, CubeDeformation.NONE)
         .texOffs(36, 12).addBox(4.8F, -12F, 1.6F, 0.6F, 2.4F, 1.5F, CubeDeformation.NONE)
         .texOffs(12, 18).addBox(-0.8F, -13F, -5.8F, 1.6F, 1.6F, 0.8F, CubeDeformation.NONE)
         .texOffs(23, 18).addBox(3F, -11.8F, -5.8F, 1.2F, 1.2F, 0.8F, CubeDeformation.NONE)
         .texOffs(18, 18).addBox(-4.2F, -11.8F, -5.8F, 1.2F, 1.2F, 0.8F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
      return LayerDefinition.create(mesh, 64, 64);
   }

   private static LayerDefinition hat_pirate() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.getRoot();
      PartDefinition p_hat = root.addOrReplaceChild("hat", CubeListBuilder.create()
         .texOffs(0, 14).addBox(-4.7F, -11F, -4.7F, 9.4F, 2.6F, 9.4F, CubeDeformation.NONE)
         .texOffs(28, 27).addBox(-6F, -12.6F, -6F, 12F, 3F, 1.4F, CubeDeformation.NONE)
         .texOffs(0, 27).addBox(-6F, -12.6F, 4.6F, 12F, 3F, 1.4F, CubeDeformation.NONE)
         .texOffs(23, 0).addBox(-6F, -12.6F, -4.6F, 1.4F, 3F, 9.2F, CubeDeformation.NONE)
         .texOffs(0, 0).addBox(4.6F, -12.6F, -4.6F, 1.4F, 3F, 9.2F, CubeDeformation.NONE)
         .texOffs(29, 33).addBox(-6.1F, -12.9F, -6.1F, 12.2F, 0.5F, 1.6F, CubeDeformation.NONE)
         .texOffs(0, 33).addBox(-6.1F, -12.9F, 4.5F, 12.2F, 0.5F, 1.6F, CubeDeformation.NONE)
         .texOffs(0, 37).addBox(-1.8F, -12.4F, -6.5F, 3.6F, 2.4F, 0.5F, CubeDeformation.NONE)
         .texOffs(18, 37).addBox(-1.2F, -11.8F, -6.6F, 0.9F, 0.9F, 0.3F, CubeDeformation.NONE)
         .texOffs(14, 37).addBox(0.3F, -11.8F, -6.6F, 0.9F, 0.9F, 0.3F, CubeDeformation.NONE)
         .texOffs(10, 37).addBox(-0.5F, -10.7F, -6.6F, 1F, 0.8F, 0.3F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
      return LayerDefinition.create(mesh, 64, 64);
   }

   private static LayerDefinition cape_flame() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.getRoot();
      PartDefinition p_seg1 = root.addOrReplaceChild("seg1", CubeListBuilder.create()
         .texOffs(0, 25).addBox(-5F, 0F, 0.85F, 3.283F, 4F, 1F, CubeDeformation.NONE)
         .texOffs(48, 10).addBox(-1.667F, 0F, 0.1F, 3.283F, 4F, 1.05F, CubeDeformation.NONE)
         .texOffs(45, 18).addBox(1.667F, 0F, 0.85F, 3.333F, 4F, 1F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(0F, 0.3F, 2.15F, 0.1F, 0F, 0F));
      PartDefinition p_seg2 = p_seg1.addOrReplaceChild("seg2", CubeListBuilder.create()
         .texOffs(35, 18).addBox(-5F, 0F, 0.35F, 3.283F, 4F, 1F, CubeDeformation.NONE)
         .texOffs(38, 10).addBox(-1.667F, 0F, 0F, 3.283F, 4F, 1.05F, CubeDeformation.NONE)
         .texOffs(25, 18).addBox(1.667F, 0F, 0.35F, 3.333F, 4F, 1F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(0F, 4F, 0F, 0.07F, 0F, 0F));
      PartDefinition p_seg3 = p_seg2.addOrReplaceChild("seg3", CubeListBuilder.create()
         .texOffs(37, 25).addBox(-4.5F, 0F, 0.85F, 2.95F, 4F, 1F, CubeDeformation.NONE)
         .texOffs(9, 18).addBox(-1.5F, 0F, 0.1F, 2.95F, 4F, 1.05F, CubeDeformation.NONE)
         .texOffs(28, 25).addBox(1.5F, 0F, 0.85F, 3F, 4F, 1F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(0F, 4F, 0F, 0.07F, 0F, 0F));
      PartDefinition p_seg4 = p_seg3.addOrReplaceChild("seg4", CubeListBuilder.create()
         .texOffs(19, 25).addBox(-4F, 0F, 0.35F, 2.617F, 4F, 1F, CubeDeformation.NONE)
         .texOffs(0, 18).addBox(-1.333F, 0F, 0F, 2.617F, 4F, 1.05F, CubeDeformation.NONE)
         .texOffs(10, 25).addBox(1.333F, 0F, 0.35F, 2.667F, 4F, 1F, CubeDeformation.NONE)
         .texOffs(0, 31).addBox(-4F, 3.2F, -0.05F, 8F, 0.8F, 1.25F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(0F, 4F, 0F, 0.07F, 0F, 0F));
      PartDefinition p_tail0 = p_seg4.addOrReplaceChild("tail0", CubeListBuilder.create()
         .texOffs(53, 25).addBox(-2.6F, 0F, 0.1F, 1.9F, 3F, 1F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(0F, 4F, 0F, 0.06F, 0F, 0F));
      PartDefinition p_tail1 = p_seg4.addOrReplaceChild("tail1", CubeListBuilder.create()
         .texOffs(18, 18).addBox(-0.8F, 0F, 0.1F, 1.9F, 5F, 1F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(0F, 4F, 0F, 0.12F, 0F, 0F));
      PartDefinition p_tail2 = p_seg4.addOrReplaceChild("tail2", CubeListBuilder.create()
         .texOffs(46, 25).addBox(1F, 0F, 0.1F, 1.9F, 3.5F, 1F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(0F, 4F, 0F, 0.18F, 0F, 0F));
      PartDefinition p_collar = root.addOrReplaceChild("collar", CubeListBuilder.create()
         .texOffs(0, 0).addBox(-6F, -0.7F, -3F, 12F, 2.2F, 6F, new CubeDeformation(0.05F))
         .texOffs(0, 10).addBox(-6.1F, 1.1F, -3.1F, 12.2F, 0.5F, 6.2F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
      PartDefinition p_brooch = root.addOrReplaceChild("brooch", CubeListBuilder.create()
         .texOffs(20, 31).addBox(-1.4F, 0.2F, -3.5F, 2.8F, 2.2F, 0.6F, CubeDeformation.NONE)
         .texOffs(28, 31).addBox(-0.6F, 0.6F, -3.55F, 1.2F, 1.2F, 0.5F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
      return LayerDefinition.create(mesh, 64, 64);
   }

   private static LayerDefinition cape_royal() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.getRoot();
      PartDefinition p_seg1 = root.addOrReplaceChild("seg1", CubeListBuilder.create()
         .texOffs(30, 25).addBox(-5F, 0F, 0.85F, 3.283F, 4F, 1F, CubeDeformation.NONE)
         .texOffs(10, 18).addBox(-1.667F, 0F, 0.1F, 3.283F, 4F, 1.05F, CubeDeformation.NONE)
         .texOffs(20, 25).addBox(1.667F, 0F, 0.85F, 3.333F, 4F, 1F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(0F, 0.3F, 2.15F, 0.1F, 0F, 0F));
      PartDefinition p_seg2 = p_seg1.addOrReplaceChild("seg2", CubeListBuilder.create()
         .texOffs(10, 25).addBox(-5F, 0F, 0.35F, 3.283F, 4F, 1F, CubeDeformation.NONE)
         .texOffs(0, 18).addBox(-1.667F, 0F, 0F, 3.283F, 4F, 1.05F, CubeDeformation.NONE)
         .texOffs(0, 25).addBox(1.667F, 0F, 0.35F, 3.333F, 4F, 1F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(0F, 4F, 0F, 0.07F, 0F, 0F));
      PartDefinition p_seg3 = p_seg2.addOrReplaceChild("seg3", CubeListBuilder.create()
         .texOffs(50, 18).addBox(-5F, 0F, 0.85F, 3.283F, 4F, 1F, CubeDeformation.NONE)
         .texOffs(48, 10).addBox(-1.667F, 0F, 0.1F, 3.283F, 4F, 1.05F, CubeDeformation.NONE)
         .texOffs(40, 18).addBox(1.667F, 0F, 0.85F, 3.333F, 4F, 1F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(0F, 4F, 0F, 0.07F, 0F, 0F));
      PartDefinition p_seg4 = p_seg3.addOrReplaceChild("seg4", CubeListBuilder.create()
         .texOffs(30, 18).addBox(-5F, 0F, 0.35F, 3.283F, 4F, 1F, CubeDeformation.NONE)
         .texOffs(38, 10).addBox(-1.667F, 0F, 0F, 3.283F, 4F, 1.05F, CubeDeformation.NONE)
         .texOffs(20, 18).addBox(1.667F, 0F, 0.35F, 3.333F, 4F, 1F, CubeDeformation.NONE)
         .texOffs(40, 25).addBox(-5F, 3.2F, -0.05F, 10F, 0.8F, 1.25F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(0F, 4F, 0F, 0.07F, 0F, 0F));
      PartDefinition p_collar = root.addOrReplaceChild("collar", CubeListBuilder.create()
         .texOffs(0, 0).addBox(-6F, -0.7F, -3F, 12F, 2.2F, 6F, new CubeDeformation(0.05F))
         .texOffs(0, 10).addBox(-6.1F, 1.1F, -3.1F, 12.2F, 0.5F, 6.2F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
      PartDefinition p_brooch = root.addOrReplaceChild("brooch", CubeListBuilder.create()
         .texOffs(6, 31).addBox(-2.6F, 0.3F, -3.5F, 1.5F, 1.5F, 0.6F, CubeDeformation.NONE)
         .texOffs(0, 31).addBox(1.1F, 0.3F, -3.5F, 1.5F, 1.5F, 0.6F, CubeDeformation.NONE)
         .texOffs(17, 31).addBox(-1.8F, 0.7F, -3.4F, 3.6F, 0.4F, 0.3F, CubeDeformation.NONE)
         .texOffs(12, 31).addBox(-0.6F, 0F, -3.7F, 1.2F, 1.2F, 0.5F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
      return LayerDefinition.create(mesh, 64, 64);
   }

   private static LayerDefinition cape_cosmos() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.getRoot();
      PartDefinition p_seg1 = root.addOrReplaceChild("seg1", CubeListBuilder.create()
         .texOffs(54, 18).addBox(-5F, 0F, 0.85F, 3.283F, 4F, 1F, CubeDeformation.NONE)
         .texOffs(48, 10).addBox(-1.667F, 0F, 0.1F, 3.283F, 4F, 1.05F, CubeDeformation.NONE)
         .texOffs(44, 18).addBox(1.667F, 0F, 0.85F, 3.333F, 4F, 1F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(0F, 0.3F, 2.15F, 0.1F, 0F, 0F));
      PartDefinition p_seg2 = p_seg1.addOrReplaceChild("seg2", CubeListBuilder.create()
         .texOffs(34, 18).addBox(-5F, 0F, 0.35F, 3.283F, 4F, 1F, CubeDeformation.NONE)
         .texOffs(38, 10).addBox(-1.667F, 0F, 0F, 3.283F, 4F, 1.05F, CubeDeformation.NONE)
         .texOffs(24, 18).addBox(1.667F, 0F, 0.35F, 3.333F, 4F, 1F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(0F, 4F, 0F, 0.07F, 0F, 0F));
      PartDefinition p_seg3 = p_seg2.addOrReplaceChild("seg3", CubeListBuilder.create()
         .texOffs(9, 25).addBox(-4.5F, 0F, 0.85F, 2.95F, 4F, 1F, CubeDeformation.NONE)
         .texOffs(0, 18).addBox(-1.5F, 0F, 0.1F, 2.95F, 4F, 1.05F, CubeDeformation.NONE)
         .texOffs(0, 25).addBox(1.5F, 0F, 0.85F, 3F, 4F, 1F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(0F, 4F, 0F, 0.07F, 0F, 0F));
      PartDefinition p_seg4 = p_seg3.addOrReplaceChild("seg4", CubeListBuilder.create()
         .texOffs(26, 25).addBox(-3.5F, 0F, 0.35F, 2.283F, 4F, 1F, CubeDeformation.NONE)
         .texOffs(9, 18).addBox(-1.167F, 0F, 0F, 2.283F, 4F, 1.05F, CubeDeformation.NONE)
         .texOffs(18, 25).addBox(1.167F, 0F, 0.35F, 2.333F, 4F, 1F, CubeDeformation.NONE)
         .texOffs(0, 31).addBox(-3.5F, 3.2F, -0.05F, 7F, 0.8F, 1.25F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(0F, 4F, 0F, 0.07F, 0F, 0F));
      PartDefinition p_tail0 = p_seg4.addOrReplaceChild("tail0", CubeListBuilder.create()
         .texOffs(41, 25).addBox(-2.6F, 0F, 0.1F, 1.9F, 3F, 1F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(0F, 4F, 0F, 0.06F, 0F, 0F));
      PartDefinition p_tail1 = p_seg4.addOrReplaceChild("tail1", CubeListBuilder.create()
         .texOffs(17, 18).addBox(-0.8F, 0F, 0.1F, 1.9F, 5F, 1F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(0F, 4F, 0F, 0.12F, 0F, 0F));
      PartDefinition p_tail2 = p_seg4.addOrReplaceChild("tail2", CubeListBuilder.create()
         .texOffs(34, 25).addBox(1F, 0F, 0.1F, 1.9F, 3.5F, 1F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(0F, 4F, 0F, 0.18F, 0F, 0F));
      PartDefinition p_collar = root.addOrReplaceChild("collar", CubeListBuilder.create()
         .texOffs(0, 0).addBox(-6F, -0.7F, -3F, 12F, 2.2F, 6F, new CubeDeformation(0.05F))
         .texOffs(0, 10).addBox(-6.1F, 1.1F, -3.1F, 12.2F, 0.5F, 6.2F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
      PartDefinition p_brooch = root.addOrReplaceChild("brooch", CubeListBuilder.create()
         .texOffs(18, 31).addBox(2.6F, 0.1F, -3.5F, 2F, 2F, 0.6F, CubeDeformation.NONE)
         .texOffs(25, 31).addBox(2.2F, 0.9F, -3.55F, 3.2F, 0.5F, 0.5F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
      return LayerDefinition.create(mesh, 64, 64);
   }

   private static LayerDefinition back_bat() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.getRoot();
      PartDefinition p_wingL = root.addOrReplaceChild("wingL", CubeListBuilder.create()
         .texOffs(20, 21).addBox(0F, -0.6F, -0.6F, 8F, 1.2F, 1.2F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(2.2F, 1.5F, 2.6F, 0F, 0.55F, -0.18F));
      PartDefinition p_fL0 = p_wingL.addOrReplaceChild("fL0", CubeListBuilder.create()
         .texOffs(54, 0).addBox(-0.9F, 0F, -0.3F, 1.8F, 6F, 0.6F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(1.2F, 0.2F, 0F, 0F, 0F, -0.1F));
      PartDefinition p_cL0 = p_wingL.addOrReplaceChild("cL0", CubeListBuilder.create()
         .texOffs(54, 14).addBox(-0.8F, 0F, -0.2F, 1.6F, 2.7F, 0.5F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(1.2F, 0.1F, -0.5F, 0F, 0F, -0.09F));
      PartDefinition p_fL1 = p_wingL.addOrReplaceChild("fL1", CubeListBuilder.create()
         .texOffs(30, 0).addBox(-0.9F, 0F, -0.3F, 1.8F, 9.5F, 0.6F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(2.9F, 0.2F, 0F, 0F, 0F, -0.24F));
      PartDefinition p_cL1 = p_wingL.addOrReplaceChild("cL1", CubeListBuilder.create()
         .texOffs(30, 14).addBox(-0.8F, 0F, -0.2F, 1.6F, 4.275F, 0.5F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(2.9F, 0.1F, -0.5F, 0F, 0F, -0.216F));
      PartDefinition p_fL2 = p_wingL.addOrReplaceChild("fL2", CubeListBuilder.create()
         .texOffs(6, 0).addBox(-0.9F, 0F, -0.3F, 1.8F, 11.5F, 0.6F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(4.6F, 0.2F, 0F, 0F, 0F, -0.38F));
      PartDefinition p_cL2 = p_wingL.addOrReplaceChild("cL2", CubeListBuilder.create()
         .texOffs(6, 14).addBox(-0.8F, 0F, -0.2F, 1.6F, 5.175F, 0.5F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(4.6F, 0.1F, -0.5F, 0F, 0F, -0.342F));
      PartDefinition p_fL3 = p_wingL.addOrReplaceChild("fL3", CubeListBuilder.create()
         .texOffs(24, 0).addBox(-0.9F, 0F, -0.3F, 1.8F, 9.5F, 0.6F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(6.3F, 0.2F, 0F, 0F, 0F, -0.52F));
      PartDefinition p_cL3 = p_wingL.addOrReplaceChild("cL3", CubeListBuilder.create()
         .texOffs(24, 14).addBox(-0.8F, 0F, -0.2F, 1.6F, 4.275F, 0.5F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(6.3F, 0.1F, -0.5F, 0F, 0F, -0.468F));
      PartDefinition p_fL4 = p_wingL.addOrReplaceChild("fL4", CubeListBuilder.create()
         .texOffs(48, 0).addBox(-0.9F, 0F, -0.3F, 1.8F, 6F, 0.6F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(8F, 0.2F, 0F, 0F, 0F, -0.66F));
      PartDefinition p_cL4 = p_wingL.addOrReplaceChild("cL4", CubeListBuilder.create()
         .texOffs(48, 14).addBox(-0.8F, 0F, -0.2F, 1.6F, 2.7F, 0.5F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(8F, 0.1F, -0.5F, 0F, 0F, -0.594F));
      PartDefinition p_wingR = root.addOrReplaceChild("wingR", CubeListBuilder.create()
         .texOffs(0, 21).addBox(-8F, -0.6F, -0.6F, 8F, 1.2F, 1.2F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(-2.2F, 1.5F, 2.6F, 0F, -0.55F, 0.18F));
      PartDefinition p_fR0 = p_wingR.addOrReplaceChild("fR0", CubeListBuilder.create()
         .texOffs(42, 0).addBox(-0.9F, 0F, -0.3F, 1.8F, 6F, 0.6F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(-1.2F, 0.2F, 0F, 0F, 0F, 0.1F));
      PartDefinition p_cR0 = p_wingR.addOrReplaceChild("cR0", CubeListBuilder.create()
         .texOffs(42, 14).addBox(-0.8F, 0F, -0.2F, 1.6F, 2.7F, 0.5F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(-1.2F, 0.1F, -0.5F, 0F, 0F, 0.09F));
      PartDefinition p_fR1 = p_wingR.addOrReplaceChild("fR1", CubeListBuilder.create()
         .texOffs(18, 0).addBox(-0.9F, 0F, -0.3F, 1.8F, 9.5F, 0.6F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(-2.9F, 0.2F, 0F, 0F, 0F, 0.24F));
      PartDefinition p_cR1 = p_wingR.addOrReplaceChild("cR1", CubeListBuilder.create()
         .texOffs(18, 14).addBox(-0.8F, 0F, -0.2F, 1.6F, 4.275F, 0.5F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(-2.9F, 0.1F, -0.5F, 0F, 0F, 0.216F));
      PartDefinition p_fR2 = p_wingR.addOrReplaceChild("fR2", CubeListBuilder.create()
         .texOffs(0, 0).addBox(-0.9F, 0F, -0.3F, 1.8F, 11.5F, 0.6F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(-4.6F, 0.2F, 0F, 0F, 0F, 0.38F));
      PartDefinition p_cR2 = p_wingR.addOrReplaceChild("cR2", CubeListBuilder.create()
         .texOffs(0, 14).addBox(-0.8F, 0F, -0.2F, 1.6F, 5.175F, 0.5F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(-4.6F, 0.1F, -0.5F, 0F, 0F, 0.342F));
      PartDefinition p_fR3 = p_wingR.addOrReplaceChild("fR3", CubeListBuilder.create()
         .texOffs(12, 0).addBox(-0.9F, 0F, -0.3F, 1.8F, 9.5F, 0.6F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(-6.3F, 0.2F, 0F, 0F, 0F, 0.52F));
      PartDefinition p_cR3 = p_wingR.addOrReplaceChild("cR3", CubeListBuilder.create()
         .texOffs(12, 14).addBox(-0.8F, 0F, -0.2F, 1.6F, 4.275F, 0.5F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(-6.3F, 0.1F, -0.5F, 0F, 0F, 0.468F));
      PartDefinition p_fR4 = p_wingR.addOrReplaceChild("fR4", CubeListBuilder.create()
         .texOffs(36, 0).addBox(-0.9F, 0F, -0.3F, 1.8F, 6F, 0.6F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(-8F, 0.2F, 0F, 0F, 0F, 0.66F));
      PartDefinition p_cR4 = p_wingR.addOrReplaceChild("cR4", CubeListBuilder.create()
         .texOffs(36, 14).addBox(-0.8F, 0F, -0.2F, 1.6F, 2.7F, 0.5F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(-8F, 0.1F, -0.5F, 0F, 0F, 0.594F));
      return LayerDefinition.create(mesh, 64, 64);
   }

   private static LayerDefinition back_dragon() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.getRoot();
      PartDefinition p_wingL = root.addOrReplaceChild("wingL", CubeListBuilder.create()
         .texOffs(33, 27).addBox(0F, -0.9F, -0.9F, 11F, 1.8F, 1.8F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(2.2F, 1.5F, 2.6F, 0F, 0.62F, -0.18F));
      PartDefinition p_fL0 = p_wingL.addOrReplaceChild("fL0", CubeListBuilder.create()
         .texOffs(49, 0).addBox(-1F, 0F, -0.3F, 2F, 9F, 0.6F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(1.2F, 0.2F, 0F, 0F, 0F, -0.1F));
      PartDefinition p_cL0 = p_wingL.addOrReplaceChild("cL0", CubeListBuilder.create()
         .texOffs(0, 27).addBox(-0.9F, 0F, -0.2F, 1.8F, 4.05F, 0.5F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(1.2F, 0.1F, -0.5F, 0F, 0F, -0.09F));
      PartDefinition p_fL1 = p_wingL.addOrReplaceChild("fL1", CubeListBuilder.create()
         .texOffs(35, 0).addBox(-1F, 0F, -0.3F, 2F, 12F, 0.6F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(3.4F, 0.2F, 0F, 0F, 0F, -0.24F));
      PartDefinition p_cL1 = p_wingL.addOrReplaceChild("cL1", CubeListBuilder.create()
         .texOffs(37, 17).addBox(-0.9F, 0F, -0.2F, 1.8F, 5.4F, 0.5F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(3.4F, 0.1F, -0.5F, 0F, 0F, -0.216F));
      PartDefinition p_fL2 = p_wingL.addOrReplaceChild("fL2", CubeListBuilder.create()
         .texOffs(7, 0).addBox(-1F, 0F, -0.3F, 2F, 14.5F, 0.6F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(5.6F, 0.2F, 0F, 0F, 0F, -0.38F));
      PartDefinition p_cL2 = p_wingL.addOrReplaceChild("cL2", CubeListBuilder.create()
         .texOffs(13, 17).addBox(-0.9F, 0F, -0.2F, 1.8F, 6.525F, 0.5F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(5.6F, 0.1F, -0.5F, 0F, 0F, -0.342F));
      PartDefinition p_fL3 = p_wingL.addOrReplaceChild("fL3", CubeListBuilder.create()
         .texOffs(28, 0).addBox(-1F, 0F, -0.3F, 2F, 12F, 0.6F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(7.8F, 0.2F, 0F, 0F, 0F, -0.52F));
      PartDefinition p_cL3 = p_wingL.addOrReplaceChild("cL3", CubeListBuilder.create()
         .texOffs(31, 17).addBox(-0.9F, 0F, -0.2F, 1.8F, 5.4F, 0.5F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(7.8F, 0.1F, -0.5F, 0F, 0F, -0.468F));
      PartDefinition p_fL4 = p_wingL.addOrReplaceChild("fL4", CubeListBuilder.create()
         .texOffs(0, 17).addBox(-1F, 0F, -0.3F, 2F, 8F, 0.6F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(10F, 0.2F, 0F, 0F, 0F, -0.66F));
      PartDefinition p_cL4 = p_wingL.addOrReplaceChild("cL4", CubeListBuilder.create()
         .texOffs(55, 17).addBox(-0.9F, 0F, -0.2F, 1.8F, 3.6F, 0.5F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(10F, 0.1F, -0.5F, 0F, 0F, -0.594F));
      PartDefinition p_wingR = root.addOrReplaceChild("wingR", CubeListBuilder.create()
         .texOffs(6, 27).addBox(-11F, -0.9F, -0.9F, 11F, 1.8F, 1.8F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(-2.2F, 1.5F, 2.6F, 0F, -0.62F, 0.18F));
      PartDefinition p_fR0 = p_wingR.addOrReplaceChild("fR0", CubeListBuilder.create()
         .texOffs(42, 0).addBox(-1F, 0F, -0.3F, 2F, 9F, 0.6F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(-1.2F, 0.2F, 0F, 0F, 0F, 0.1F));
      PartDefinition p_cR0 = p_wingR.addOrReplaceChild("cR0", CubeListBuilder.create()
         .texOffs(49, 17).addBox(-0.9F, 0F, -0.2F, 1.8F, 4.05F, 0.5F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(-1.2F, 0.1F, -0.5F, 0F, 0F, 0.09F));
      PartDefinition p_fR1 = p_wingR.addOrReplaceChild("fR1", CubeListBuilder.create()
         .texOffs(21, 0).addBox(-1F, 0F, -0.3F, 2F, 12F, 0.6F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(-3.4F, 0.2F, 0F, 0F, 0F, 0.24F));
      PartDefinition p_cR1 = p_wingR.addOrReplaceChild("cR1", CubeListBuilder.create()
         .texOffs(25, 17).addBox(-0.9F, 0F, -0.2F, 1.8F, 5.4F, 0.5F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(-3.4F, 0.1F, -0.5F, 0F, 0F, 0.216F));
      PartDefinition p_fR2 = p_wingR.addOrReplaceChild("fR2", CubeListBuilder.create()
         .texOffs(0, 0).addBox(-1F, 0F, -0.3F, 2F, 14.5F, 0.6F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(-5.6F, 0.2F, 0F, 0F, 0F, 0.38F));
      PartDefinition p_cR2 = p_wingR.addOrReplaceChild("cR2", CubeListBuilder.create()
         .texOffs(7, 17).addBox(-0.9F, 0F, -0.2F, 1.8F, 6.525F, 0.5F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(-5.6F, 0.1F, -0.5F, 0F, 0F, 0.342F));
      PartDefinition p_fR3 = p_wingR.addOrReplaceChild("fR3", CubeListBuilder.create()
         .texOffs(14, 0).addBox(-1F, 0F, -0.3F, 2F, 12F, 0.6F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(-7.8F, 0.2F, 0F, 0F, 0F, 0.52F));
      PartDefinition p_cR3 = p_wingR.addOrReplaceChild("cR3", CubeListBuilder.create()
         .texOffs(19, 17).addBox(-0.9F, 0F, -0.2F, 1.8F, 5.4F, 0.5F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(-7.8F, 0.1F, -0.5F, 0F, 0F, 0.468F));
      PartDefinition p_fR4 = p_wingR.addOrReplaceChild("fR4", CubeListBuilder.create()
         .texOffs(56, 0).addBox(-1F, 0F, -0.3F, 2F, 8F, 0.6F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(-10F, 0.2F, 0F, 0F, 0F, 0.66F));
      PartDefinition p_cR4 = p_wingR.addOrReplaceChild("cR4", CubeListBuilder.create()
         .texOffs(43, 17).addBox(-0.9F, 0F, -0.2F, 1.8F, 3.6F, 0.5F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(-10F, 0.1F, -0.5F, 0F, 0F, 0.594F));
      return LayerDefinition.create(mesh, 64, 64);
   }

   private static LayerDefinition back_jetpack() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.getRoot();
      PartDefinition p_tanks = root.addOrReplaceChild("tanks", CubeListBuilder.create()
         .texOffs(16, 0).addBox(-4.2F, 1F, 2.2F, 3.6F, 9F, 3.6F, CubeDeformation.NONE)
         .texOffs(0, 0).addBox(0.6F, 1F, 2.2F, 3.6F, 9F, 3.6F, CubeDeformation.NONE)
         .texOffs(43, 14).addBox(-4.4F, 0.4F, 2F, 4F, 1.4F, 4F, CubeDeformation.NONE)
         .texOffs(26, 14).addBox(0.4F, 0.4F, 2F, 4F, 1.4F, 4F, CubeDeformation.NONE)
         .texOffs(9, 28).addBox(-3.2F, 10F, 2.9F, 2F, 1.6F, 2F, CubeDeformation.NONE)
         .texOffs(0, 28).addBox(1.2F, 10F, 2.9F, 2F, 1.6F, 2F, CubeDeformation.NONE)
         .texOffs(0, 14).addBox(-4.2F, 4.4F, 2F, 8.4F, 1.2F, 4F, CubeDeformation.NONE)
         .texOffs(44, 21).addBox(-1.2F, 3F, 5.7F, 2.4F, 4F, 0.8F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
      PartDefinition p_straps = root.addOrReplaceChild("straps", CubeListBuilder.create()
         .texOffs(57, 21).addBox(-3.4F, 0F, 2F, 1.2F, 4F, 0.4F, CubeDeformation.NONE)
         .texOffs(52, 21).addBox(2.2F, 0F, 2F, 1.2F, 4F, 0.4F, CubeDeformation.NONE)
         .texOffs(13, 21).addBox(-3.4F, -0.4F, -2.4F, 1.2F, 0.4F, 4.8F, CubeDeformation.NONE)
         .texOffs(0, 21).addBox(2.2F, -0.4F, -2.4F, 1.2F, 0.4F, 4.8F, CubeDeformation.NONE)
         .texOffs(37, 0).addBox(-3.4F, 0F, -2.4F, 1.2F, 8F, 0.4F, CubeDeformation.NONE)
         .texOffs(32, 0).addBox(2.2F, 0F, -2.4F, 1.2F, 8F, 0.4F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
      PartDefinition p_flameL = root.addOrReplaceChild("flameL", CubeListBuilder.create()
         .texOffs(35, 21).addBox(-0.9F, 0F, -0.9F, 1.8F, 2.6F, 1.8F, CubeDeformation.NONE)
         .texOffs(23, 28).addBox(-0.5F, 2.4F, -0.5F, 1F, 1.6F, 1F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(-2.2F, 11.6F, 3.9F, 0F, 0F, 0F));
      PartDefinition p_flameR = root.addOrReplaceChild("flameR", CubeListBuilder.create()
         .texOffs(26, 21).addBox(-0.9F, 0F, -0.9F, 1.8F, 2.6F, 1.8F, CubeDeformation.NONE)
         .texOffs(18, 28).addBox(-0.5F, 2.4F, -0.5F, 1F, 1.6F, 1F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(2.2F, 11.6F, 3.9F, 0F, 0F, 0F));
      return LayerDefinition.create(mesh, 64, 64);
   }

   private static LayerDefinition back_quiver() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.getRoot();
      PartDefinition p_quiver = root.addOrReplaceChild("quiver", CubeListBuilder.create()
         .texOffs(0, 0).addBox(0F, -0.2F, 2.4F, 4.6F, 10.5F, 3.2F, CubeDeformation.NONE)
         .texOffs(8, 15).addBox(-0.2F, -0.6F, 2.2F, 5F, 1.1F, 3.6F, CubeDeformation.NONE)
         .texOffs(0, 22).addBox(0.3F, 4.5F, 5.5F, 4F, 1.2F, 0.5F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
      PartDefinition p_arrow0 = root.addOrReplaceChild("arrow0", CubeListBuilder.create()
         .texOffs(4, 15).addBox(0.5F, -5.6F, 3F, 0.6F, 5F, 0.6F, CubeDeformation.NONE)
         .texOffs(55, 15).addBox(0.2F, -5.8F, 2.8F, 1.2F, 1.6F, 1F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
      PartDefinition p_arrow1 = root.addOrReplaceChild("arrow1", CubeListBuilder.create()
         .texOffs(31, 0).addBox(1.6F, -6.8F, 3.6F, 0.6F, 6.2F, 0.6F, CubeDeformation.NONE)
         .texOffs(49, 15).addBox(1.3F, -7F, 3.4F, 1.2F, 1.6F, 1F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
      PartDefinition p_arrow2 = root.addOrReplaceChild("arrow2", CubeListBuilder.create()
         .texOffs(0, 15).addBox(2.7F, -5.2F, 3F, 0.6F, 4.6F, 0.6F, CubeDeformation.NONE)
         .texOffs(43, 15).addBox(2.4F, -5.4F, 2.8F, 1.2F, 1.6F, 1F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
      PartDefinition p_arrow3 = root.addOrReplaceChild("arrow3", CubeListBuilder.create()
         .texOffs(27, 0).addBox(3.5F, -6.2F, 3.9F, 0.6F, 5.6F, 0.6F, CubeDeformation.NONE)
         .texOffs(37, 15).addBox(3.2F, -6.4F, 3.7F, 1.2F, 1.6F, 1F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
      PartDefinition p_straps = root.addOrReplaceChild("straps", CubeListBuilder.create()
         .texOffs(32, 15).addBox(-3.4F, 0F, 2F, 1.2F, 4F, 0.4F, CubeDeformation.NONE)
         .texOffs(27, 15).addBox(2.2F, 0F, 2F, 1.2F, 4F, 0.4F, CubeDeformation.NONE)
         .texOffs(48, 0).addBox(-3.4F, -0.4F, -2.4F, 1.2F, 0.4F, 4.8F, CubeDeformation.NONE)
         .texOffs(35, 0).addBox(2.2F, -0.4F, -2.4F, 1.2F, 0.4F, 4.8F, CubeDeformation.NONE)
         .texOffs(22, 0).addBox(-3.4F, 0F, -2.4F, 1.2F, 8F, 0.4F, CubeDeformation.NONE)
         .texOffs(17, 0).addBox(2.2F, 0F, -2.4F, 1.2F, 8F, 0.4F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
      return LayerDefinition.create(mesh, 64, 64);
   }

   private static LayerDefinition back_miner() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.getRoot();
      PartDefinition p_pack = root.addOrReplaceChild("pack", CubeListBuilder.create()
         .texOffs(0, 0).addBox(-4.2F, 2F, 2.2F, 8.4F, 9.5F, 3.4F, CubeDeformation.NONE)
         .texOffs(26, 14).addBox(-4.4F, 1.6F, 4.9F, 8.8F, 3.4F, 0.9F, CubeDeformation.NONE)
         .texOffs(40, 21).addBox(-1F, 3.6F, 5.7F, 2F, 1.6F, 0.5F, CubeDeformation.NONE)
         .texOffs(48, 0).addBox(-4.9F, 6.5F, 3F, 0.8F, 4F, 2.4F, CubeDeformation.NONE)
         .texOffs(40, 0).addBox(4.1F, 6.5F, 3F, 0.8F, 4F, 2.4F, CubeDeformation.NONE)
         .texOffs(25, 0).addBox(3.2F, -4.2F, 5.4F, 0.9F, 12F, 0.9F, CubeDeformation.NONE)
         .texOffs(5, 21).addBox(1.4F, -4.6F, 5.2F, 4.6F, 1.3F, 1.3F, CubeDeformation.NONE)
         .texOffs(51, 21).addBox(0.8F, -4.4F, 5.3F, 1F, 1F, 1F, CubeDeformation.NONE)
         .texOffs(46, 21).addBox(5.6F, -4.4F, 5.3F, 1F, 1F, 1F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
      PartDefinition p_lamp = root.addOrReplaceChild("lamp", CubeListBuilder.create()
         .texOffs(47, 14).addBox(-1F, -2.4F, -1F, 2F, 2.4F, 2F, CubeDeformation.NONE)
         .texOffs(29, 21).addBox(-1.2F, -2.8F, -1.2F, 2.4F, 0.5F, 2.4F, CubeDeformation.NONE)
         .texOffs(18, 21).addBox(-1.2F, -0.2F, -1.2F, 2.4F, 0.5F, 2.4F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(-2F, 0.4F, 3.8F, 0F, 0F, 0F));
      PartDefinition p_straps = root.addOrReplaceChild("straps", CubeListBuilder.create()
         .texOffs(0, 21).addBox(-3.4F, 0F, 2F, 1.2F, 4F, 0.4F, CubeDeformation.NONE)
         .texOffs(56, 14).addBox(2.2F, 0F, 2F, 1.2F, 4F, 0.4F, CubeDeformation.NONE)
         .texOffs(13, 14).addBox(-3.4F, -0.4F, -2.4F, 1.2F, 0.4F, 4.8F, CubeDeformation.NONE)
         .texOffs(0, 14).addBox(2.2F, -0.4F, -2.4F, 1.2F, 0.4F, 4.8F, CubeDeformation.NONE)
         .texOffs(35, 0).addBox(-3.4F, 0F, -2.4F, 1.2F, 8F, 0.4F, CubeDeformation.NONE)
         .texOffs(30, 0).addBox(2.2F, 0F, -2.4F, 1.2F, 8F, 0.4F, CubeDeformation.NONE),
         PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
      return LayerDefinition.create(mesh, 64, 64);
   }

}
