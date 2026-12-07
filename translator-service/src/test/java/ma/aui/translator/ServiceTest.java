package ma.aui.translator;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Base64;
import ma.aui.translator.security.BasicAuthFilter;
import ma.aui.translator.service.GeminiException;
import ma.aui.translator.service.GeminiService;
import org.junit.jupiter.api.Test;

class ServiceTest {

    @Test
    void parsesBasicCredentials() {
        String h = "Basic " + Base64.getEncoder().encodeToString("admin:p:ss".getBytes());
        String[] c = BasicAuthFilter.parseCredentials(h);
        assertNotNull(c);
        assertEquals("admin", c[0]);
        assertEquals("p:ss", c[1]);
    }

    @Test
    void rejectsMalformedHeaders() {
        assertNull(BasicAuthFilter.parseCredentials(null));
        assertNull(BasicAuthFilter.parseCredentials("Bearer abc"));
        assertNull(BasicAuthFilter.parseCredentials("Basic !!!notbase64"));
        assertNull(BasicAuthFilter.parseCredentials("Basic " + Base64.getEncoder().encodeToString("nocolon".getBytes())));
    }

    @Test
    void extractsGeminiText() throws Exception {
        String json = "{\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"salam\"}]}}]}";
        assertEquals("salam", GeminiService.extractText(json));
    }

    @Test
    void emptyGeminiAnswerFails() {
        assertThrows(GeminiException.class, () -> GeminiService.extractText("{\"candidates\":[]}"));
    }

    @Test
    void scriptNormalisation() {
        assertEquals("latin", GeminiService.normalizeScript("LATIN"));
        assertEquals("arabic", GeminiService.normalizeScript(null));
    }
}
