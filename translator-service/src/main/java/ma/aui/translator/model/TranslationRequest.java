package ma.aui.translator.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * @param text           text to translate (required)
 * @param sourceLanguage source language name/code, default "auto"
 * @param script         "arabic" (default) or "latin" (Arabizi) for the Darija output
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record TranslationRequest(String text, String sourceLanguage, String script) {}
