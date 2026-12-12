package ma.dentalsoft.domain.printing;

public record PrintDocument(String title, String html) {
    public PrintDocument {
        if (title == null || title.isBlank()) throw new IllegalArgumentException("Le titre du document est obligatoire");
        if (html == null || html.isBlank()) throw new IllegalArgumentException("Le contenu HTML du document est obligatoire");
    }
}
