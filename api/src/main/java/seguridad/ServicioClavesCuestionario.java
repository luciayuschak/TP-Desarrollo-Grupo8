package seguridad;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public final class ServicioClavesCuestionario {
    private static final String ALFANUMERICO = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
    private static final String LETRAS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";
    private static final String DIGITOS = "0123456789";
    private static final SecureRandom ALEATORIO = new SecureRandom();
    private static final int ITERACIONES_CLAVE = 160_000;

    private ServicioClavesCuestionario() {}

    public static boolean tieneFormatoValido(String clave) {
        return clave != null && clave.length() == 8 && clave.matches("[A-Z0-9]{8}")
                && clave.chars().anyMatch(Character::isLetter)
                && clave.chars().anyMatch(Character::isDigit);
    }

    public static String generarClave() {
        char[] caracteres = new char[8];
        caracteres[0] = LETRAS.charAt(ALEATORIO.nextInt(LETRAS.length()));
        caracteres[1] = DIGITOS.charAt(ALEATORIO.nextInt(DIGITOS.length()));
        for (int i = 2; i < caracteres.length; i++)
            caracteres[i] = ALFANUMERICO.charAt(ALEATORIO.nextInt(ALFANUMERICO.length()));
        for (int i = caracteres.length - 1; i > 0; i--) {
            int j = ALEATORIO.nextInt(i + 1);
            char aux = caracteres[i]; caracteres[i] = caracteres[j]; caracteres[j] = aux;
        }
        return new String(caracteres);
    }

    public static String calcularHash(String clave) {
        byte[] sal = new byte[16];
        ALEATORIO.nextBytes(sal);
        var especificacion = new PBEKeySpec(clave.toCharArray(), sal, ITERACIONES_CLAVE, 256);
        try {
            byte[] hash = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(especificacion).getEncoded();
            return "PBKDF2WithHmacSHA256:" + ITERACIONES_CLAVE + ":"
                    + Base64.getEncoder().encodeToString(sal) + ":"
                    + Base64.getEncoder().encodeToString(hash);
        } catch (Exception e) {
            throw new IllegalStateException("No fue posible proteger la clave de ingreso.", e);
        } finally {
            especificacion.clearPassword();
        }
    }
    public static boolean verificarClave(String clave, String almacenada) {
        if (clave == null || almacenada == null) return false;
        try {
            String[] partes = almacenada.split(":", -1);
            if (partes.length != 4 || !"PBKDF2WithHmacSHA256".equals(partes[0])) return false;
            int iteraciones = Integer.parseInt(partes[1]);
            if (iteraciones < 100_000 || iteraciones > 1_000_000) return false;
            byte[] sal = Base64.getDecoder().decode(partes[2]);
            byte[] hash = Base64.getDecoder().decode(partes[3]);
            if (sal.length < 16 || hash.length != 32) return false;
            PBEKeySpec especificacion = new PBEKeySpec(clave.toCharArray(), sal, iteraciones, 256);
            try {
                byte[] calculado = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                        .generateSecret(especificacion).getEncoded();
                return MessageDigest.isEqual(hash, calculado);
            } finally {
                especificacion.clearPassword();
            }
        } catch (Exception e) {
            return false;
        }
    }
}
