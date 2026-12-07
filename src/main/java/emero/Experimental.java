package emero;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;

/** Fonctions expérimentales (désactivées par défaut) : événements de marché et épargne à intérêts. */
public final class Experimental {
   /** id, titre, catégorie ("*" = tout), facteur de prix en bps (10000 = normal). */
   public record Event(String id, String title, String category, long bps) {
   }

   public static final Event[] EVENTS = new Event[]{
      new Event("famine", "Famine : la nourriture se raréfie", "Nourriture", 16000L),
      new Event("recolte", "Récolte exceptionnelle : les cultures s'effondrent", "Cultures", 6500L),
      new Event("chantier", "Boom de la construction", "Construction", 14000L),
      new Event("minerais", "Nouvelle veine : les minerais baissent", "Pierres", 7000L),
      new Event("rare", "Fièvre des collectionneurs : objets rares très chers", "Rare", 18000L),
      new Event("soldes", "Grandes soldes : tout est moins cher", "*", 8500L),
      new Event("pic", "Flambée générale des prix", "*", 12000L)
   };

   private Experimental() {
   }

   /** Facteur de prix (bps) appliqué à un objet par l'événement en cours. */
   public static long eventBps(Economy e, Item i) {
      Event ev = e.event;
      if (ev == null || !e.cfg.expEvents()) {
         return 10000L;
      }

      return ev.category().equals("*") || ev.category().equalsIgnoreCase(i.category) ? ev.bps() : 10000L;
   }

   /** Appelé périodiquement. Renvoie les annonces à diffuser dans le chat. */
   public static synchronized List<String> tick(Economy e, long now, Random rnd) {
      List<String> out = new ArrayList<>();
      Config c = e.cfg;
      if (c.expEvents()) {
         if (e.event != null && now >= e.eventUntil) {
            out.add("[Émero] Fin de l'événement : « " + e.event.title() + " ». Les prix reviennent à la normale.");
            e.event = null;
            e.nextEventMs = now + jitter(c.expEventEveryMs, rnd);
         } else if (e.event == null) {
            if (e.nextEventMs == 0L) {
               e.nextEventMs = now + jitter(c.expEventEveryMs, rnd);
            } else if (now >= e.nextEventMs) {
               e.event = EVENTS[rnd.nextInt(EVENTS.length)];
               e.eventUntil = now + Math.max(1000L, c.expEventForMs);
               out.add("[Émero] ÉVÉNEMENT : " + e.event.title() + " (prix x" + String.format("%.2f", e.event.bps() / 10000.0) + " sur " + (e.event.category().equals("*") ? "tout le marché" : e.event.category()) + ").");
            }
         }
      } else if (e.event != null) {
         e.event = null;
      }

      savings(e, now);
      return out;
   }

   /** Lance un événement précis (admin). */
   public static synchronized String start(Economy e, String id, long now) {
      for (Event ev : EVENTS) {
         if (ev.id().equals(id)) {
            e.event = ev;
            e.eventUntil = now + Math.max(1000L, e.cfg.expEventForMs);
            return "[Émero] ÉVÉNEMENT : " + ev.title() + ".";
         }
      }

      throw new EmeroException("Événement inconnu : " + id + ".");
   }

   private static long jitter(long every, Random rnd) {
      long b = Math.max(1000L, every);
      return b / 2L + (long)(rnd.nextDouble() * b);
   }

   // ------------------------------------------------------------------ épargne

   /** Intérêts versés par le trésor de la banque quand elle est stable. Conserve l'invariant monétaire. */
   static void savings(Economy e, long now) {
      Config c = e.cfg;
      if (!c.expSavingsOn()) {
         return;
      }

      if (e.lastSavingsMs == 0L) {
         e.lastSavingsMs = now;
         return;
      }

      long iv = Math.max(1000L, c.expSavingsEveryMs);
      long periods = Math.min(24L, (now - e.lastSavingsMs) / iv);
      if (periods <= 0L) {
         return;
      }

      e.lastSavingsMs = (now - e.lastSavingsMs) / iv > 24L ? now : e.lastSavingsMs + periods * iv;
      if (e.bankState != 0) {
         return;
      }

      for (long k = 0; k < periods; k++) {
         for (UUID p : new ArrayList<>(e.accounts.keySet())) {
            long bal = e.balance(p);
            long cap = Math.max(0L, c.expSavingsCap);
            long interest = Math.min(bal, cap) * Math.max(0L, c.expSavingsBps) / 10000L;
            interest = Math.min(interest, e.bankFunds / 2L);
            if (interest > 0L) {
               e.bankFunds -= interest;
               e.credit(p, interest, now);
               e.rec(now, "INTEREST", p, null, interest, "épargne");
            }
         }
      }
   }
}
