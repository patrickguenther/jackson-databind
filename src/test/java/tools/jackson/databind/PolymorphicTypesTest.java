package tools.jackson.databind;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import tools.jackson.core.type.TypeReference;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static tools.jackson.databind.testutil.DatabindTestUtil.newJsonMapper;

public class PolymorphicTypesTest {

    private final ObjectMapper MAPPER = newJsonMapper();

    @JsonTypeInfo(use = JsonTypeInfo.Id.NAME, include = JsonTypeInfo.As.PROPERTY, property = "type")
    @JsonSubTypes({
          @JsonSubTypes.Type(value = ImplA.class, name = "A"),
          @JsonSubTypes.Type(value = ImplB.class, name = "B")
    })
    interface PolyBase {
    }

    record ImplA(int value) implements PolyBase {
    }

    record ImplB(int b) implements PolyBase {
    }

    record Box<T>(T item) {
    }

    record ImplBBox(ImplB item) {
    }

    record BaseBox(PolyBase item) {
    }

    public static Stream<Scenario<?>> getTestScenarios() {
        return Stream.of(
              new Scenario<>(
                    "1: ImplB with Base typeRef",
                    new TypeReference<PolyBase>() {}, new ImplB(1), "{\"type\":\"B\",\"b\":1}"
              ),
              new Scenario<>(
                    "2: ImplB with ImplB typeRef",
                    new TypeReference<ImplB>() {}, new ImplB(1), "{\"type\":\"B\",\"b\":1}"
              ),
              new Scenario<>(
                    "3: Boxed ImplB with Boxed Base typeRef",
                    new TypeReference<Box<PolyBase>>() {}, new Box<>(new ImplB(1)), "{\"item\":{\"type\":\"B\",\"b\":1}}"
              ),
              new Scenario<>(
                    "4: Boxed ImplB with Boxed ImplB typeRef",
                    new TypeReference<Box<ImplB>>() {}, new Box<>(new ImplB(1)), "{\"item\":{\"type\":\"B\",\"b\":1}}"
              ),
              new Scenario<>(
                    "5: Non-generic ImplBBox",
                    new TypeReference<ImplBBox>() {}, new ImplBBox(new ImplB(1)), "{\"item\":{\"type\":\"B\",\"b\":1}}"
              ),
              new Scenario<>(
                    "6: Non-generic BaseBox",
                    new TypeReference<BaseBox>() {}, new BaseBox(new ImplB(1)), "{\"item\":{\"type\":\"B\",\"b\":1}}"
              )
        );
    }

    @ParameterizedTest(name = "${0}")
    @MethodSource("getTestScenarios")
    public void shouldSerializePolymorphicType(Scenario<?> scenario) {
        final String json = MAPPER.writerFor(scenario.typeRef()).writeValueAsString(scenario.object());
        assertEquals(scenario.json(), json);
    }

    @ParameterizedTest
    @MethodSource("getTestScenarios")
    public void shouldDeserializePolymorphicType(Scenario<?> scenario) {
        final Object deserialized = MAPPER.readValue(scenario.json(), scenario.typeRef());
        assertEquals(scenario.object(), deserialized);
    }

    @Test
    public void shouldDeserializeImplTypeFromJsonWithoutTypeIdUsingTypeRef() {
        Exception ex = null;
        try {
            MAPPER.readValue("{\"b\":1}", new TypeReference<ImplB>() {});
        } catch (Exception e) {
            ex = e;
        }
        assertNotNull(ex, "Expected exception to be caught.");
        assertTrue(ex.getMessage().contains("missing type id property 'type'"), "Should not succeed without type id.");
    }

    @Test
    public void shouldDeserializeImplTypeFromJsonWithoutTypeIdUsingClass() {
        Exception ex = null;
        try {
            MAPPER.readValue("{\"b\":1}", ImplB.class);
        } catch (Exception e) {
            ex = e;
        }
        assertNotNull(ex, "Expected exception to be caught.");
        assertTrue(ex.getMessage().contains("missing type id property 'type'"), "Should not succeed without type id.");
    }

    public record Scenario<T>(String description, TypeReference<T> typeRef, T object, String json) {

        public String toString() {
            return "Scenario(" + description + ")";
        }
    }

}
