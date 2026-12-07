package emero;

import java.util.UUID;

public final class Loan {
   public long id;
   public long principal;
   public long principalRemaining;
   public long interestRemaining;
   public long interestPaid;
   public long penalties;
   public long paidTotal;
   public long installmentAmt;
   public long startMs;
   public long intervalMs;
   public int installments;
   public int penalizedUpTo;
   /** Horodatage du passage en retard (0 si à jour). Ajouté en 1.1.0 pour déclencher la faillite. */
   public long lateSince;
   public UUID owner;
   public Loan.Status status = Loan.Status.ACTIVE;

   public long owed() {
      return Math.addExact(this.principalRemaining, this.interestRemaining);
   }

   public long owedTotal() {
      return Math.addExact(this.paidTotal, this.owed());
   }

   public long expected(int k) {
      return k >= this.installments ? this.owedTotal() : Math.min(this.owedTotal(), Math.multiplyExact(this.installmentAmt, (long)k));
   }

   public static enum Status {
      ACTIVE,
      LATE,
      PAID;
   }
}
