package api;

import dao.DirectorioConsultores;
import dao.DirectorioConsultoresLdap;
import dao.DirectorioLdapDemo;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ConfiguracionLdap {
    @Bean(destroyMethod = "close")
    @ConditionalOnProperty(name = "autenticacion.ldap.demo", havingValue = "true", matchIfMissing = true)
    DirectorioLdapDemo directorioDemo() throws Exception {
        return new DirectorioLdapDemo();
    }

    @Bean
    @ConditionalOnProperty(name = "autenticacion.ldap.demo", havingValue = "false")
    DirectorioConsultores directorioOrganizacion(@Value("${autenticacion.ldap.url}") String url,
            @Value("${autenticacion.ldap.base-consultores}") String base,
            @Value("${autenticacion.ldap.atributo-usuario}") String atributo) {
        if (!url.startsWith("ldaps://")) throw new IllegalArgumentException("Configurá LDAP_URL con ldaps://.");
        return new DirectorioConsultoresLdap(url, base, atributo);
    }
}
