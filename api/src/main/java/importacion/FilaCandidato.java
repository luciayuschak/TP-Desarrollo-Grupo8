package importacion;

import java.util.List;

public record FilaCandidato(int numeroFila, List<String> campos) {
    public FilaCandidato {
        campos = List.copyOf(campos);
    }
}
