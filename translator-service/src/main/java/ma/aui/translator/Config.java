package ma.aui.translator;

/** Runtime configuration read from environment variables. */
public final class Config {
    private Config() {}

    private static String env(String key, String def) {
        String v = System.getenv(key);
        return (v == null || v.isBlank()) ? def : v.trim();
    }

    public static int port() { return Integer.parseInt(env("PORT", "8080")); }
    public static String geminiApiKey() { return env("GEMINI_API_KEY", ""); }
    public static String geminiModel() { return env("GEMINI_MODEL", "gemini-2.5-flash"); }
    public static String geminiBaseUrl() { return env("GEMINI_BASE_URL", "https://generativelanguage.googleapis.com/v1beta"); }
    public static String authUser() { return env("API_USER", "admin"); }
    public static String authPassword() { return env("API_PASSWORD", "admin123"); }
}
