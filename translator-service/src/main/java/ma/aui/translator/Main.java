package ma.aui.translator;

import java.net.URI;
import java.util.logging.Logger;
import org.glassfish.grizzly.http.server.HttpServer;
import org.glassfish.jersey.grizzly2.httpserver.GrizzlyHttpServerFactory;

/** Entry point: starts the embedded Grizzly container hosting the JAX-RS application. */
public class Main {
    private static final Logger LOG = Logger.getLogger(Main.class.getName());

    public static void main(String[] args) throws InterruptedException {
        URI baseUri = URI.create("http://0.0.0.0:" + Config.port() + "/api/");
        HttpServer server = GrizzlyHttpServerFactory.createHttpServer(baseUri, new AppConfig());
        Runtime.getRuntime().addShutdownHook(new Thread(server::shutdownNow));
        LOG.info("Darija Translator service started at " + baseUri + "  (model: " + Config.geminiModel() + ")");
        if (Config.geminiApiKey().isEmpty()) {
            LOG.warning("GEMINI_API_KEY is not set - /translate will answer 502 until it is configured.");
        }
        if ("admin123".equals(Config.authPassword())) {
            LOG.warning("Default API password in use - set API_PASSWORD for anything other than local tests.");
        }
        Thread.currentThread().join();
    }
}
