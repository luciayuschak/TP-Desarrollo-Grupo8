package dao;

import java.net.URI;
import java.util.Hashtable;
import javax.naming.AuthenticationException;
import javax.naming.Context;
import javax.naming.NamingException;
import javax.naming.directory.InitialDirContext;
import javax.naming.ldap.LdapName;
import javax.naming.ldap.Rdn;

public class DirectorioConsultoresLdap implements DirectorioConsultores {
    private final String url;
    private final LdapName baseConsultores;
    private final String atributoUsuario;

    public DirectorioConsultoresLdap(String url, String baseConsultores, String atributoUsuario) {
        URI destino = URI.create(url);
        if (destino.getHost() == null || destino.getUserInfo() != null
                || destino.getRawQuery() != null || destino.getRawFragment() != null
                || !(destino.getPath().isEmpty() || destino.getPath().equals("/"))
                || !("ldaps".equalsIgnoreCase(destino.getScheme())
                || ("ldap".equalsIgnoreCase(destino.getScheme()) && "127.0.0.1".equals(destino.getHost()))))
            throw new IllegalArgumentException("LDAP requiere LDAPS o LDAP local de demostración.");
        if (atributoUsuario == null || !atributoUsuario.matches("[a-zA-Z][a-zA-Z0-9-]*"))
            throw new IllegalArgumentException("Atributo LDAP inválido.");
        try {
            this.baseConsultores = new LdapName(baseConsultores);
            if (this.baseConsultores.isEmpty()) throw new IllegalArgumentException("Definí la base LDAP de consultores.");
        } catch (NamingException e) {
            throw new IllegalArgumentException("Base LDAP de consultores inválida.", e);
        }
        this.url = url;
        this.atributoUsuario = atributoUsuario;
    }

    @Override
    public boolean autenticar(String usuario, String contrasena) {
        if (usuario == null || usuario.isBlank() || contrasena == null || contrasena.isEmpty()) return false;
        InitialDirContext conexion = null;
        try {
            LdapName dn = (LdapName) baseConsultores.clone();
            dn.add(new Rdn(atributoUsuario, usuario));
            Hashtable<String, Object> entorno = new Hashtable<>();
            entorno.put(Context.INITIAL_CONTEXT_FACTORY, "com.sun.jndi.ldap.LdapCtxFactory");
            entorno.put(Context.PROVIDER_URL, url);
            entorno.put(Context.SECURITY_AUTHENTICATION, "simple");
            entorno.put(Context.SECURITY_PRINCIPAL, dn.toString());
            entorno.put(Context.SECURITY_CREDENTIALS, contrasena);
            entorno.put(Context.REFERRAL, "throw");
            entorno.put("com.sun.jndi.ldap.connect.timeout", "3000");
            entorno.put("com.sun.jndi.ldap.read.timeout", "3000");
            conexion = new InitialDirContext(entorno);
            return true;
        } catch (AuthenticationException e) {
            return false;
        } catch (NamingException e) {
            throw new IllegalStateException("No se pudo acceder al directorio de la organización.");
        } finally {
            if (conexion != null) {
                try { conexion.close(); } catch (NamingException ignored) { }
            }
        }
    }
}
