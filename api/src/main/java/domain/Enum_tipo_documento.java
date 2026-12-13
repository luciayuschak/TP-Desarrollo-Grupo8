package domain;

public enum Enum_tipo_documento {
    DNI,
    LE,
    LC,
    PP;

    public boolean documentoValido(String documento) {
        if (documento == null || documento.length() > 30) return false;
        return documento.matches(this == PP ? "[A-Za-z0-9]+" : "[0-9]+");
    }
}
