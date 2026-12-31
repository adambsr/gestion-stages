package tn.iit.gestionstages.metier.exception;

import java.util.Map;

public class ValidationMetierException extends RuntimeException {

    private final Map<String, String> champs;

    public ValidationMetierException(String message) {
        this(message, Map.of());
    }

    public ValidationMetierException(String message, Map<String, String> champs) {
        super(message);
        this.champs = Map.copyOf(champs);
    }

    public Map<String, String> getChamps() {
        return champs;
    }
}
