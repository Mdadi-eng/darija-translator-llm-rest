package ma.aui.translator.resource;

import jakarta.annotation.security.RolesAllowed;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import ma.aui.translator.Config;
import ma.aui.translator.model.ErrorResponse;
import ma.aui.translator.model.TranslationRequest;
import ma.aui.translator.model.TranslationResponse;
import ma.aui.translator.security.BasicAuthFilter;
import ma.aui.translator.service.GeminiException;
import ma.aui.translator.service.GeminiService;

/** RESTful endpoint translating text to Moroccan Arabic (Darija) with an LLM. */
@Path("/translate")
@RolesAllowed(BasicAuthFilter.ROLE)
public class TranslatorResource {
    static final int MAX_LENGTH = 5000;

    private final GeminiService gemini = GeminiService.getInstance();

    /** POST /api/translate  {"text":"Hello","sourceLanguage":"English","script":"arabic"} */
    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response translate(TranslationRequest request) {
        if (request == null) {
            return error(Response.Status.BAD_REQUEST, "Request body is required");
        }
        return doTranslate(request.text(), request.sourceLanguage(), request.script());
    }

    /** GET /api/translate?text=Hello  (convenience for quick tests) */
    @GET
    @Produces(MediaType.APPLICATION_JSON)
    public Response translateGet(@QueryParam("text") String text,
                                 @QueryParam("sourceLanguage") String sourceLanguage,
                                 @QueryParam("script") String script) {
        return doTranslate(text, sourceLanguage, script);
    }

    private Response doTranslate(String text, String sourceLanguage, String script) {
        if (text == null || text.isBlank()) {
            return error(Response.Status.BAD_REQUEST, "Field 'text' is required");
        }
        if (text.length() > MAX_LENGTH) {
            return error(Response.Status.BAD_REQUEST, "Text too long (max " + MAX_LENGTH + " characters)");
        }
        try {
            String result = gemini.translate(text, sourceLanguage, script);
            return Response.ok(new TranslationResponse(result,
                    sourceLanguage == null || sourceLanguage.isBlank() ? "auto" : sourceLanguage,
                    "Moroccan Arabic (Darija)", GeminiService.normalizeScript(script),
                    Config.geminiModel())).build();
        } catch (GeminiException e) {
            return error(Response.Status.BAD_GATEWAY, e.getMessage());
        }
    }

    private static Response error(Response.Status status, String message) {
        return Response.status(status).type(MediaType.APPLICATION_JSON).entity(new ErrorResponse(message)).build();
    }
}
