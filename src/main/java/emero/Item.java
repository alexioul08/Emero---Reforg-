package emero;

import java.util.ArrayList;
import java.util.List;

public final class Item {
   public final String id;
   public final String name;
   public final String category;
   public long base;
   public long min;
   public long max;
   public long target;
   public long stockSensBps = 5000L;
   public long demandSensBps = 1000L;
   public long weight;
   public long stock;
   public long mid;
   public long midMilli;
   public long flow;
   public final List<long[]> hist = new ArrayList<>();

   public void setMid(long v) {
      this.mid = v;
      this.midMilli = v * 1000L;
   }

   public Item(String id, String name, String category, long base, long target, long weight) {
      this.id = id;
      this.name = name;
      this.category = category;
      this.base = base;
      this.min = Math.max(1L, base / 3L);
      this.max = base * 3L;
      this.target = target;
      this.stock = target;
      this.mid = base;
      this.midMilli = base * 1000L;
      this.weight = weight;
   }
}
