package emero;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** Hachage des mots de passe bancaires : PBKDF2-HMAC-SHA256, sel aléatoire par joueur. */
public final class Passwords {
   private static final int ITERATIONS = 60000;
   private static final SecureRandom RNG = new SecureRandom();

   private Passwords() {
   }

   public static String newSalt() {
      byte[] b = new byte[16];
      RNG.nextBytes(b);
      return Base64.getEncoder().encodeToString(b);
   }

   public static String hash(String password, String saltB64) {
      try {
         byte[] salt = Base64.getDecoder().decode(saltB64);
         PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, ITERATIONS, 256);
         byte[] h = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
         spec.clearPassword();
         return Base64.getEncoder().encodeToString(h);
      } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
         throw new IllegalStateException("Hachage indisponible", e);
      }
   }

   public static boolean verify(String password, String saltB64, String expectedHashB64) {
      if (saltB64 == null || saltB64.isEmpty() || expectedHashB64 == null || expectedHashB64.isEmpty()) {
         return false;
      }

      byte[] a = hash(password, saltB64).getBytes(StandardCharsets.UTF_8);
      byte[] b = expectedHashB64.getBytes(StandardCharsets.UTF_8);
      return MessageDigest.isEqual(a, b);
   }
}
