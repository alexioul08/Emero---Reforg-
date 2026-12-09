package fr.emero.mod;

import java.util.Arrays;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class Net {
   /** Nombre de champs d'une requête : action, s, a, b, req, graphe, période, x, y. */
   static final int FIELDS = 9;

   private Net() {
   }

   static void register(RegisterPayloadHandlersEvent event) {
      PayloadRegistrar r = event.registrar("2");
      r.playToServer(Net.Request.TYPE, Net.Request.CODEC, Net::onRequest);
      r.playToClient(Net.State.TYPE, Net.State.CODEC, ClientHandler::onState);
      r.playToClient(Net.Hud.TYPE, Net.Hud.CODEC, ClientHandler::onHud);
      r.playToClient(Net.Reforge.TYPE, Net.Reforge.CODEC, ClientHandler::onReforge);
      r.playToClient(Net.Emote.TYPE, Net.Emote.CODEC, ClientHandler::onEmote);
      r.playToClient(Net.Pins.TYPE, Net.Pins.CODEC, ClientHandler::onPins);
      r.playToClient(Net.Cosmetics.TYPE, Net.Cosmetics.CODEC, ClientHandler::onCosmetics);
   }

   private static void onRequest(Net.Request req, IPayloadContext ctx) {
      if (ctx.player() instanceof ServerPlayer p && Service.eco != null && req.raw().length() <= 1024) {
         String[] r = Arrays.copyOf(req.raw().split("\u001f", -1), FIELDS);

         for (int i = 0; i < r.length; i++) {
            if (r[i] == null) {
               r[i] = "";
            }
         }

         if (r[5].isEmpty()) {
            r[5] = "index";
         }

         // Hub Reforgé (quêtes, saisons, progression) : traité par le pont, jamais par l'économie.
         if (r[0].startsWith("rf_")) {
            ReforgedBridge.handleRequest(p, r);
            return;
         }

         String msg = Service.act(p, r);
         PacketDistributor.sendToPlayer(
            p,
            new Net.State(r[0].equals("open"), (r[0].equals("open") && !r[1].isEmpty() ? "O\t" + r[1] + "\n" : "") + Service.snapshot(p, r, msg)),
            new CustomPacketPayload[0]
         );
      }
   }

   static void open(ServerPlayer p, int tab) {
      String[] r = new String[]{"open", "", "0", "0", "", "index", "0", "", ""};
      PacketDistributor.sendToPlayer(p, new Net.State(true, "O\t" + tab + "\n" + Service.snapshot(p, r, "")), new CustomPacketPayload[0]);
   }

   public record Request(String raw) implements CustomPacketPayload {
      public static final Type<Net.Request> TYPE = new Type(Identifier.fromNamespaceAndPath("emero", "request"));
      public static final StreamCodec<RegistryFriendlyByteBuf, Net.Request> CODEC = StreamCodec.composite(
         ByteBufCodecs.STRING_UTF8, Net.Request::raw, Net.Request::new
      );

      public Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   /** Gain d'XP : alimente le HUD animé du client (champs séparés par des tabulations). */
   public record Hud(String data) implements CustomPacketPayload {
      public static final Type<Net.Hud> TYPE = new Type(Identifier.fromNamespaceAndPath("emero", "hud"));
      public static final StreamCodec<RegistryFriendlyByteBuf, Net.Hud> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Net.Hud::data, Net.Hud::new);

      public Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   /** Instantané du hub Reforgé (quêtes, Pass, progression) et notifications ; format : emero.ReforgedView. */
   public record Reforge(boolean open, String data) implements CustomPacketPayload {
      public static final Type<Net.Reforge> TYPE = new Type(Identifier.fromNamespaceAndPath("emero", "reforge"));
      public static final StreamCodec<RegistryFriendlyByteBuf, Net.Reforge> CODEC = StreamCodec.composite(
         ByteBufCodecs.BOOL, Net.Reforge::open, ByteBufCodecs.STRING_UTF8, Net.Reforge::data, Net.Reforge::new
      );

      public Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   /** Cosmétiques équipés de tous les joueurs en ligne : lignes « uuid \t EMPLACEMENT \t identifiant ». */
   public record Cosmetics(String data) implements CustomPacketPayload {
      public static final Type<Net.Cosmetics> TYPE = new Type(Identifier.fromNamespaceAndPath("emero", "cosmetics"));
      public static final StreamCodec<RegistryFriendlyByteBuf, Net.Cosmetics> CODEC = StreamCodec.composite(
         ByteBufCodecs.STRING_UTF8, Net.Cosmetics::data, Net.Cosmetics::new
      );

      public Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   /** Un joueur joue son emote : identifiant du joueur et de l'emote. */
   public record Emote(String player, String id) implements CustomPacketPayload {
      public static final Type<Net.Emote> TYPE = new Type(Identifier.fromNamespaceAndPath("emero", "emote"));
      public static final StreamCodec<RegistryFriendlyByteBuf, Net.Emote> CODEC = StreamCodec.composite(
         ByteBufCodecs.STRING_UTF8, Net.Emote::player, ByteBufCodecs.STRING_UTF8, Net.Emote::id, Net.Emote::new
      );

      public Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   /** Quêtes épinglées du joueur : lignes « id \t titre \t progression \t requis \t état ». */
   public record Pins(String data) implements CustomPacketPayload {
      public static final Type<Net.Pins> TYPE = new Type(Identifier.fromNamespaceAndPath("emero", "pins"));
      public static final StreamCodec<RegistryFriendlyByteBuf, Net.Pins> CODEC = StreamCodec.composite(
         ByteBufCodecs.STRING_UTF8, Net.Pins::data, Net.Pins::new
      );

      public Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public record State(boolean open, String data) implements CustomPacketPayload {
      public static final Type<Net.State> TYPE = new Type(Identifier.fromNamespaceAndPath("emero", "state"));
      public static final StreamCodec<RegistryFriendlyByteBuf, Net.State> CODEC = StreamCodec.composite(
         ByteBufCodecs.BOOL, Net.State::open, ByteBufCodecs.STRING_UTF8, Net.State::data, Net.State::new
      );

      public Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }
}
