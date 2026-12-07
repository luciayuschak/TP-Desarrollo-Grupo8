package domain;

public record RegistroAuditoria(String usuario, String accion, String entidadAfectada, Long idEntidad) {}
