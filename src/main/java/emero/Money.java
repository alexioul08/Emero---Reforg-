package emero;

/**
 * Montants : l'unité de compte est l'Émero. Les soldes sont stockés en centièmes d'Émero
 * (comme des centimes) : 100 centièmes = 1 Émero. La valeur de change d'une émeraude flotte autour
 * de la parité nominale (1,00 Émero) selon l'indice pondéré du marché.
 */
public final class Money {
   private Money() {
   }

   /** 12550 -> "125,50" ; 1200 -> "12" (espaces fines entre les milliers). */
   public static String number(long cents) {
      boolean neg = cents < 0L;
      long a = Math.abs(cents);
      long whole = a / 100L;
      long frac = a % 100L;
      String w = Long.toString(whole);
      StringBuilder sb = new StringBuilder();

      for (int i = 0; i < w.length(); i++) {
         if (i > 0 && (w.length() - i) % 3 == 0) {
            sb.append(' ');
         }

         sb.append(w.charAt(i));
      }

      String out = sb.toString();
      if (frac != 0L) {
         out = out + "," + (frac < 10L ? "0" : "") + frac;
      }

      return neg ? "-" + out : out;
   }

   public static String format(long cents, String symbol) {
      return number(cents) + " " + symbol;
   }

   /** Saisie : "12", "12,5", "12.50" -> centièmes. Lève IllegalArgumentException si invalide. */
   public static long parse(String s) {
      String t = s.trim().replace(',', '.').replace(" ", "").replace(" ", "");
      if (t.isEmpty() || t.equals(".")) {
         throw new IllegalArgumentException("montant vide");
      }

      int dot = t.indexOf(46);
      String whole = dot < 0 ? t : t.substring(0, dot);
      String frac = dot < 0 ? "" : t.substring(dot + 1);
      if (frac.length() > 2) {
         frac = frac.substring(0, 2);
      }

      while (frac.length() < 2) {
         frac = frac + "0";
      }

      long w = whole.isEmpty() ? 0L : Long.parseLong(whole);
      long f = Long.parseLong(frac);
      if (w < 0L || f < 0L || w > 90000000000000L) {
         throw new IllegalArgumentException("montant invalide");
      }

      return w * 100L + f;
   }

   /** Comme {@link #parse} mais renvoie 0 si la saisie est invalide. */
   public static long parseOrZero(String s) {
      try {
         return parse(s);
      } catch (RuntimeException e) {
         return 0L;
      }
   }
}
