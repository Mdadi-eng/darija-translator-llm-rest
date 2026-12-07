package ma.aui.translator;

import ma.aui.translator.resource.HealthResource;
import ma.aui.translator.resource.TranslatorResource;
import ma.aui.translator.security.BasicAuthFilter;
import ma.aui.translator.security.CorsFilter;
import org.glassfish.jersey.jackson.JacksonFeature;
import org.glassfish.jersey.server.ResourceConfig;
import org.glassfish.jersey.server.filter.RolesAllowedDynamicFeature;

/** JAX-RS application configuration (resources, providers, security features). */
public class AppConfig extends ResourceConfig {
    public AppConfig() {
        register(TranslatorResource.class);
        register(HealthResource.class);
        register(BasicAuthFilter.class);
        register(CorsFilter.class);
        register(RolesAllowedDynamicFeature.class); // enforces @RolesAllowed / @PermitAll
        register(JacksonFeature.class);
    }
}
