package br.edu.ufape.hvu.sfar.shared.config;

import java.io.IOException;
import java.util.Collection;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.Set;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.BeanDescription;
import com.fasterxml.jackson.databind.DeserializationConfig;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.Module;
import com.fasterxml.jackson.databind.deser.BeanDeserializerModifier;
import com.fasterxml.jackson.databind.deser.std.DelegatingDeserializer;
import com.fasterxml.jackson.databind.exc.UnrecognizedPropertyException;
import com.fasterxml.jackson.databind.introspect.BeanPropertyDefinition;
import com.fasterxml.jackson.databind.module.SimpleModule;

@Configuration
public class SfarJacksonConfig {

    private static final String SFAR_PACKAGE_PREFIX = "br.edu.ufape.hvu.sfar.";

    @Bean
    public Module sfarStrictUnknownPropertiesModule() {
        SimpleModule module = new SimpleModule("sfar-strict-unknown-properties");
        module.setDeserializerModifier(new BeanDeserializerModifier() {
            @Override
            public JsonDeserializer<?> modifyDeserializer(
                    DeserializationConfig config,
                    BeanDescription beanDesc,
                    JsonDeserializer<?> deserializer) {
                Class<?> beanClass = beanDesc.getBeanClass();
                if (!beanClass.getName().startsWith(SFAR_PACKAGE_PREFIX)) {
                    return deserializer;
                }
                JsonIgnoreProperties annotation = beanClass.getAnnotation(JsonIgnoreProperties.class);
                if (annotation == null || annotation.ignoreUnknown()) {
                    return deserializer;
                }
                Set<String> allowedFields = new LinkedHashSet<>();
                for (BeanPropertyDefinition prop : beanDesc.findProperties()) {
                    allowedFields.add(prop.getName());
                }
                return new StrictUnknownPropertyDeserializer(deserializer, beanClass, allowedFields);
            }
        });
        return module;
    }

    private static final class StrictUnknownPropertyDeserializer extends DelegatingDeserializer {

        private final Class<?> targetClass;
        private final Set<String> allowedFields;

        private StrictUnknownPropertyDeserializer(
                JsonDeserializer<?> delegate,
                Class<?> targetClass,
                Set<String> allowedFields) {
            super(delegate);
            this.targetClass = targetClass;
            this.allowedFields = allowedFields;
        }

        @Override
        protected JsonDeserializer<?> newDelegatingInstance(JsonDeserializer<?> newDelegatee) {
            return new StrictUnknownPropertyDeserializer(newDelegatee, targetClass, allowedFields);
        }

        @Override
        public Object deserialize(JsonParser parser, DeserializationContext ctxt) throws IOException {
            JsonNode tree = parser.readValueAsTree();
            if (tree != null && tree.isObject()) {
                Iterator<String> fieldNames = tree.fieldNames();
                while (fieldNames.hasNext()) {
                    String fieldName = fieldNames.next();
                    if (!allowedFields.contains(fieldName)) {
                        Collection<Object> known = Set.copyOf(allowedFields);
                        throw UnrecognizedPropertyException.from(parser, targetClass, fieldName, known);
                    }
                }
            }
            try (JsonParser treeParser = parser.getCodec().treeAsTokens(tree)) {
                treeParser.nextToken();
                return _delegatee.deserialize(treeParser, ctxt);
            }
        }
    }
}
