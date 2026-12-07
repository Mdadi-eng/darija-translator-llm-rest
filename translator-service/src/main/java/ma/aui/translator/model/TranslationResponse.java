package ma.aui.translator.model;

public record TranslationResponse(String translation, String sourceLanguage, String targetLanguage,
                                  String script, String model) {}
