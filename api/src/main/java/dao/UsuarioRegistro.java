package dao;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import domain.Enum_tipo_documento;
import domain.Usuario;

@Entity
@Table(name = "usuario_sistema")
public class UsuarioRegistro {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_usuario")
    private Long id;
    @Column(name = "nombre")
    private String nombre;
    @Column(name = "apellido")
    private String apellido;
    @Column(name = "documento")
    private String documento;
    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_documento")
    private Enum_tipo_documento tipoDocumento;
    protected UsuarioRegistro() {}
    public Usuario dominio() { return new Usuario(nombre, apellido, documento, tipoDocumento); }
}
