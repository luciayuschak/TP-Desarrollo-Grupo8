package gestores;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public abstract class PlantillaAlta<D, R> {
    protected final R ejecutarAlta(D datos) {
        var errores = new ArrayList<String>();
        validar(datos, errores);
        if (!errores.isEmpty()) throw new IllegalArgumentException(String.join("\n", errores));
        var duplicados = new ArrayList<String>();
        verificarDuplicados(datos, duplicados);
        if (!duplicados.isEmpty()) throw new IllegalStateException(String.join("\n", duplicados));
        return registrar(datos);
    }

    protected abstract void validar(D datos, List<String> errores);
    protected abstract void verificarDuplicados(D datos, List<String> duplicados);
    protected abstract R registrar(D datos);

    protected static boolean vacio(String dato) { return dato == null || dato.isBlank(); }
    protected static String normalizar(String dato) { return dato.strip().toUpperCase(Locale.ROOT); }
}
