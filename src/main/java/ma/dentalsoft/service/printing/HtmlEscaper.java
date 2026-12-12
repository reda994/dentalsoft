package ma.dentalsoft.service.printing;

public final class HtmlEscaper {
    private HtmlEscaper() {}

    public static String escapeText(String value) {
        if (value == null) return "";
        return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
