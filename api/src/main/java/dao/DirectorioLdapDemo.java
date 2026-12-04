package dao;

import com.unboundid.ldap.listener.InMemoryDirectoryServer;
import com.unboundid.ldap.listener.InMemoryDirectoryServerConfig;
import com.unboundid.ldap.listener.InMemoryListenerConfig;
import com.unboundid.ldap.sdk.Entry;
import com.unboundid.ldap.sdk.LDAPException;
import java.net.InetAddress;
import java.net.UnknownHostException;

public class DirectorioLdapDemo implements DirectorioConsultores, AutoCloseable {
    private final InMemoryDirectoryServer servidor;
    private final DirectorioConsultoresLdap directorio;

    public DirectorioLdapDemo() throws LDAPException, UnknownHostException {
        String base = "dc=capitalhumano,dc=test";
        String consultores = "ou=consultores," + base;
        InMemoryDirectoryServerConfig config = new InMemoryDirectoryServerConfig(base);
        config.setListenerConfigs(InMemoryListenerConfig.createLDAPConfig("demo", InetAddress.getByName("127.0.0.1"), 0, null));
        servidor = new InMemoryDirectoryServer(config);
        try {
            Entry raiz = new Entry(base);
            raiz.addAttribute("objectClass", "top", "domain");
            raiz.addAttribute("dc", "capitalhumano");
            servidor.add(raiz);
            Entry unidad = new Entry(consultores);
            unidad.addAttribute("objectClass", "top", "organizationalUnit");
            unidad.addAttribute("ou", "consultores");
            servidor.add(unidad);
            Entry usuario = new Entry("uid=CONSULTOR," + consultores);
            usuario.addAttribute("objectClass", "top", "person", "organizationalPerson", "inetOrgPerson");
            usuario.addAttribute("uid", "CONSULTOR");
            usuario.addAttribute("cn", "Consultor de demostración");
            usuario.addAttribute("sn", "Demo");
            usuario.addAttribute("userPassword", "Demo2026!");
            servidor.add(usuario);
            servidor.startListening();
            directorio = new DirectorioConsultoresLdap("ldap://127.0.0.1:" + servidor.getListenPort(), consultores, "uid");
        } catch (LDAPException | RuntimeException e) {
            servidor.shutDown(true);
            throw e;
        }
    }

    @Override
    public boolean autenticar(String usuario, String contrasena) {
        return directorio.autenticar(usuario, contrasena);
    }

    @Override
    public void close() {
        servidor.shutDown(true);
    }
}
