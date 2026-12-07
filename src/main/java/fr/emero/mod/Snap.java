package fr.emero.mod;

import java.util.ArrayList;
import java.util.List;

/** Instantané de l'état serveur, tel que reçu par le client (voir Service.snapshot). */
final class Snap {
   long balance;
   long parity = 100L;
   long rateBps;
   long capacity;
   long index = 10000L;
   long indexChange;
   boolean admin;
   int maxInst = 10;
   long refreshSec = 60L;
   int openTab = -1;
   String singular = "Émero";
   String plural = "Émeri";
   String symbol = "Ɇ";
   String msg = "";
   String graphLabel1 = "";
   String graphLabel2 = "";
   long in;
   long out;
   long dep;
   long wd;
   // E : cours de l'émeraude / santé de la banque
   long emSell;
   long emBuy;
   long emMid;
   long emChange;
   long saleFeeBps;
   long mobileCap;
   long mobileLeft;
   int bankState;
   long coverage;
   long defaultPct;
   long bankFunds;
   long crisisLimit;
   long inflationBps;
   // V : provenance des émeraudes
   long minedAvailable;
   long minedTotal;
   boolean minedOnly = true;
   // B : session de terminal
   boolean inTerminal;
   boolean hasPass;
   boolean unlocked;
   long lockSec;
   long attemptsLeft;
   long sessionLeft;
   int passMin = 4;
   // X : niveau
   long level;
   long xp;
   long xpStart;
   long xpNext;
   long maxLevel = 100L;
   long nextReward;
   long rewardFactor = 10000L;
   // Q : propriété
   long landPrice;
   long landMarket;
   long taxPerChunk;
   long taxDue;
   long nextTaxMs;
   long owned;
   long maxOwned;
   long arrears;
   long missed;
   long demandBps;
   long buyRadius = 4L;
   long sellBack;
   long seizeAfter;
   long landReq;
   // R : faillite
   boolean bankrupt;
   long bankruptUntil;
   long owed;
   long netWorth;
   long bankruptCount;
   long writtenOff;
   // M : carte
   String dim = "";
   int pcx;
   int pcz;
   String grid = "";
   String hereOwner = "";
   final List<String[]> claims = new ArrayList<>();
   final List<String[]> tx = new ArrayList<>();
   final List<String[]> loans = new ArrayList<>();
   final List<String[]> items = new ArrayList<>();
   final List<String[]> jobs = new ArrayList<>();
   final List<String[]> reqs = new ArrayList<>();
   final List<String[]> players = new ArrayList<>();
   final List<long[]> g1 = new ArrayList<>();
   final List<long[]> g2 = new ArrayList<>();
   String[] adminInfo;
   // Assurance et entreprises (interface 3.1+)
   boolean insuranceEnabled;
   int insurancePlan;
   long[] insuranceCosts = new long[4];
   long[] insuranceCoverage = new long[4];
   boolean companiesEnabled;
   long maxCompanyEmployees = 10L;
   long maxCompaniesPerOwner = 2L;
   long companyCreateFee;
   final List<String[]> companies = new ArrayList<>();
   final List<String[]> companyEmployees = new ArrayList<>();

   static long n(String s) {
      try {
         return Long.parseLong(s.trim());
      } catch (RuntimeException e) {
         return 0L;
      }
   }

   private static String f(String[] f, int i) {
      return i < f.length ? f[i] : "";
   }

   static Snap parse(String data) {
      Snap s = new Snap();

      for (String line : data.split("\n")) {
         String[] f = line.split("\t", -1);
         if (f.length < 2) {
            continue;
         }

         switch (f[0]) {
            case "O":
               s.openTab = (int)n(f[1]);
               break;
            case "H":
               s.balance = n(f[1]);
               s.admin = f[2].equals("1");
               s.singular = f[3];
               s.plural = f[4];
               s.symbol = f[5];
               s.parity = n(f[6]);
               s.rateBps = n(f[7]);
               s.maxInst = (int)n(f[8]);
               s.capacity = n(f[9]);
               s.index = n(f[10]);
               s.indexChange = n(f[11]);
               s.msg = f(f, 12);
               if (f.length > 13) {
                  s.refreshSec = n(f[13]);
               }
               break;
            case "S":
               s.in = n(f[1]);
               s.out = n(f[2]);
               s.dep = n(f[3]);
               s.wd = n(f[4]);
               break;
            case "E":
               s.emSell = n(f[1]);
               s.emBuy = n(f[2]);
               s.emMid = n(f[3]);
               s.emChange = n(f[4]);
               s.saleFeeBps = n(f[5]);
               s.mobileCap = n(f[6]);
               s.mobileLeft = n(f[7]);
               s.bankState = (int)n(f[8]);
               s.coverage = n(f[9]);
               s.defaultPct = n(f[10]);
               s.bankFunds = n(f[11]);
               s.crisisLimit = n(f[12]);
               s.inflationBps = n(f[13]);
               break;
            case "V":
               s.minedAvailable = n(f[1]);
               s.minedTotal = n(f[2]);
               s.minedOnly = !f(f, 3).equals("0");
               break;
            case "B":
               s.inTerminal = f[1].equals("1");
               s.hasPass = f[2].equals("1");
               s.unlocked = s.inTerminal && f[3].equals("1");
               s.lockSec = n(f[4]);
               s.attemptsLeft = n(f[5]);
               s.sessionLeft = n(f[6]);
               s.passMin = (int)n(f[7]);
               break;
            case "X":
               s.level = n(f[1]);
               s.xp = n(f[2]);
               s.xpStart = n(f[3]);
               s.xpNext = n(f[4]);
               s.maxLevel = n(f[5]);
               s.nextReward = n(f[6]);
               s.rewardFactor = n(f[7]);
               break;
            case "Q":
               s.landPrice = n(f[1]);
               s.landMarket = n(f[2]);
               s.taxPerChunk = n(f[3]);
               s.taxDue = n(f[4]);
               s.nextTaxMs = n(f[5]);
               s.owned = n(f[6]);
               s.maxOwned = n(f[7]);
               s.arrears = n(f[8]);
               s.missed = n(f[9]);
               s.demandBps = n(f[10]);
               s.buyRadius = n(f[11]);
               s.sellBack = n(f[12]);
               s.seizeAfter = n(f[13]);
               s.landReq = n(f[14]);
               break;
            case "R":
               s.bankrupt = f[1].equals("1");
               s.bankruptUntil = n(f[2]);
               s.owed = n(f[3]);
               s.netWorth = n(f[4]);
               s.bankruptCount = n(f[5]);
               s.writtenOff = n(f[6]);
               break;
            case "C":
               s.claims.add(f);
               break;
            case "M":
               s.dim = f[1];
               s.pcx = (int)n(f[2]);
               s.pcz = (int)n(f[3]);
               s.grid = f(f, 4);
               s.hereOwner = f(f, 5);
               break;
            case "J":
               s.jobs.add(f);
               break;
            case "U":
               s.reqs.add(f);
               break;
            case "N":
               s.players.add(f);
               break;
            case "T":
               s.tx.add(f);
               break;
            case "L":
               s.loans.add(f);
               break;
            case "P":
               s.items.add(f);
               break;
            case "G":
               s.graphLabel1 = f[1];
               pts(f[2], s.g1);
               s.graphLabel2 = f(f, 3);
               pts(f(f, 4), s.g2);
               break;
            case "A":
               s.adminInfo = f;
               break;
            case "I":
               s.insuranceEnabled = n(f(f, 1)) == 1L;
               s.insurancePlan = (int)n(f(f, 2));
               for (int i = 0; i < 3; i++) {
                  s.insuranceCosts[i + 1] = n(f(f, 3 + i * 2));
                  s.insuranceCoverage[i + 1] = n(f(f, 4 + i * 2));
               }
               break;
            case "Y":
               s.companies.add(f);
               break;
            case "EY":
               s.companyEmployees.add(f);
               break;
            case "YC":
               s.companiesEnabled = n(f(f, 1)) == 1L;
               s.maxCompanyEmployees = n(f(f, 2));
               s.maxCompaniesPerOwner = n(f(f, 3));
               s.companyCreateFee = n(f(f, 4));
               break;
            default:
               break;
         }
      }

      return s;
   }

   /** La ligne C (chunk à moi) correspondant à une clé "dim|x|z", ou null. */
   String[] claim(String key) {
      for (String[] c : this.claims) {
         if (c[1].equals(key)) {
            return c;
         }
      }

      return null;
   }

   private static void pts(String raw, List<long[]> dst) {
      for (String p : raw.split(";")) {
         String[] v = p.split(",");
         if (v.length == 2) {
            dst.add(new long[]{n(v[0]), n(v[1])});
         }
      }
   }

   String fmt(long a) {
      return emero.Money.format(a, this.symbol);
   }

   static String pct(long bps) {
      return String.format("%+.1f %%", bps / 100.0);
   }
}
