package tn.iit.gestionstages.web.rest.dto.request;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;

class DateHeureLocaleDeserializer extends JsonDeserializer<LocalDateTime> {
    @Override
    public LocalDateTime deserialize(JsonParser parser, DeserializationContext contexte) throws IOException {
        if (!parser.hasToken(JsonToken.VALUE_STRING)) {
            return contexte.reportInputMismatch(LocalDateTime.class, "Une date et heure locale ISO est requise.");
        }
        String valeur = parser.getText();
        try {
            return LocalDateTime.parse(valeur);
        } catch (DateTimeParseException exception) {
            throw contexte.weirdStringException(valeur, LocalDateTime.class, "Date et heure locale ISO invalide.");
        }
    }
}
