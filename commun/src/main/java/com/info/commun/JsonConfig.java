package com.info.commun;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;

import javax.ws.rs.ext.ContextResolver;
import javax.ws.rs.ext.Provider;

import org.codehaus.jackson.JsonGenerator;
import org.codehaus.jackson.JsonParser;
import org.codehaus.jackson.Version;
import org.codehaus.jackson.map.DeserializationConfig;
import org.codehaus.jackson.map.DeserializationContext;
import org.codehaus.jackson.map.JsonDeserializer;
import org.codehaus.jackson.map.JsonSerializer;
import org.codehaus.jackson.map.ObjectMapper;
import org.codehaus.jackson.map.SerializerProvider;
import org.codehaus.jackson.map.annotate.JsonSerialize;
import org.codehaus.jackson.map.module.SimpleModule;

/** Format JSON commun : dates au format 2027-03-20, champs vides omis. */
@Provider
public class JsonConfig implements ContextResolver<ObjectMapper> {

    private static final ObjectMapper MAPPER = creer();

    @Override
    public ObjectMapper getContext(Class<?> type) {
        return MAPPER;
    }

    public static ObjectMapper mapper() {
        return MAPPER;
    }

    private static ObjectMapper creer() {
        SimpleModule dates = new SimpleModule("dates", new Version(1, 0, 0, null));
        dates.addSerializer(LocalDate.class, new JsonSerializer<LocalDate>() {
            @Override
            public void serialize(LocalDate d, JsonGenerator g, SerializerProvider p) throws IOException {
                g.writeString(d.toString());
            }
        });
        dates.addSerializer(LocalDateTime.class, new JsonSerializer<LocalDateTime>() {
            @Override
            public void serialize(LocalDateTime d, JsonGenerator g, SerializerProvider p) throws IOException {
                g.writeString(d.truncatedTo(ChronoUnit.SECONDS).toString());
            }
        });
        dates.addDeserializer(LocalDate.class, new JsonDeserializer<LocalDate>() {
            @Override
            public LocalDate deserialize(JsonParser p, DeserializationContext c) throws IOException {
                return lireDate(p.getText());
            }
        });
        dates.addDeserializer(LocalDateTime.class, new JsonDeserializer<LocalDateTime>() {
            @Override
            public LocalDateTime deserialize(JsonParser p, DeserializationContext c) throws IOException {
                return LocalDateTime.parse(p.getText());
            }
        });

        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(dates);
        mapper.setSerializationInclusion(JsonSerialize.Inclusion.NON_NULL);
        // Un service peut ajouter un champ a son JSON sans casser les autres
        mapper.configure(DeserializationConfig.Feature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        return mapper;
    }

    /** Lit une date ; une date absente ou illisible donne une erreur 400. */
    public static LocalDate lireDate(String texte) {
        try {
            return LocalDate.parse(texte);
        } catch (DateTimeParseException | NullPointerException e) {
            throw MetierException.invalide("Date invalide : " + texte + ". Format attendu : 2027-03-20.");
        }
    }
}
