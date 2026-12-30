package tn.iit.gestionstages.web.rest.config;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.cfg.CoercionAction;
import com.fasterxml.jackson.databind.cfg.CoercionInputShape;
import com.fasterxml.jackson.databind.type.LogicalType;
import java.util.List;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import tn.iit.gestionstages.web.rest.admin.AdministrationRestController;
import tn.iit.gestionstages.web.rest.admin.EnseignantAdminRestController;
import tn.iit.gestionstages.web.rest.admin.EntrepriseAdminRestController;
import tn.iit.gestionstages.web.rest.admin.EtudiantAdminRestController;
import tn.iit.gestionstages.web.rest.admin.StageAdminRestController;
import tn.iit.gestionstages.web.rest.dto.request.AvancementRequest;
import tn.iit.gestionstages.web.rest.dto.request.LivrableRequest;
import tn.iit.gestionstages.web.rest.dto.request.ObservationRequest;
import tn.iit.gestionstages.web.rest.dto.request.ReunionRequest;
import tn.iit.gestionstages.web.rest.dto.request.ValidationRequest;

@Configuration
class ConfigurationJsonRest implements WebMvcConfigurer {
    private final ObjectMapper jsonRequetes;

    ConfigurationJsonRest(ObjectMapper objectMapper) {
        jsonRequetes = objectMapper.copy().enable(
                DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES,
                DeserializationFeature.FAIL_ON_NUMBERS_FOR_ENUMS,
                DeserializationFeature.FAIL_ON_TRAILING_TOKENS);
        jsonRequetes.coercionConfigFor(LogicalType.Integer)
                .setCoercion(CoercionInputShape.Float, CoercionAction.Fail)
                .setCoercion(CoercionInputShape.String, CoercionAction.Fail);
        jsonRequetes.coercionConfigFor(LogicalType.Textual)
                .setCoercion(CoercionInputShape.Integer, CoercionAction.Fail)
                .setCoercion(CoercionInputShape.Float, CoercionAction.Fail)
                .setCoercion(CoercionInputShape.Boolean, CoercionAction.Fail);
        jsonRequetes.coercionConfigFor(LogicalType.Boolean)
                .setCoercion(CoercionInputShape.Integer, CoercionAction.Fail)
                .setCoercion(CoercionInputShape.String, CoercionAction.Fail);
    }

    @Override
    public void extendMessageConverters(List<HttpMessageConverter<?>> convertisseurs) {
        for (HttpMessageConverter<?> convertisseur : convertisseurs) {
            if (convertisseur instanceof MappingJackson2HttpMessageConverter jackson) {
                for (Class<?> type : List.of(ReunionRequest.class, ObservationRequest.class,
                        AvancementRequest.class, ValidationRequest.class, LivrableRequest.class,
                        EtudiantAdminRestController.Creation.class, EtudiantAdminRestController.Modification.class,
                        EnseignantAdminRestController.Creation.class, EnseignantAdminRestController.Modification.class,
                        EntrepriseAdminRestController.Modification.class, StageAdminRestController.Requete.class,
                        StageAdminRestController.Affectation.class, AdministrationRestController.Activation.class)) {
                    jackson.registerObjectMappersForType(type,
                            mappings -> mappings.put(MediaType.APPLICATION_JSON, jsonRequetes));
                }
            }
        }
    }
}
