package ma.dentalsoft.domain.enums;

public enum Sexe {
    Homme, Femme;

    public static Sexe fromString(String val) {
        if (val == null) return null;
        for (Sexe s : values()) {
            if (s.name().equalsIgnoreCase(val)) return s;
        }
        return null;
    }
}
