package domain;



public class Usuario {
    private Long id_usuario;
    private String nombre;
    private String apellido;
    private String documento;
    private Enum_tipo_documento tipo_documento;

    public Usuario() {}
    public Usuario(String nombre, String apellido, String documento, Enum_tipo_documento tipo_documento) {
        this.nombre = nombre;
        this.apellido = apellido;
        this.documento = documento;
        this.tipo_documento = tipo_documento;
    }
    public String getNombre() { return nombre; }
    public String getApellido() { return apellido; }
    public String getDocumento() { return documento; }
    public Enum_tipo_documento getTipo_documento() { return tipo_documento; }
}
