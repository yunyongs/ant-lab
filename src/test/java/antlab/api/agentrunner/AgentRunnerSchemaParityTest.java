package antlab.api.agentrunner;

import static org.assertj.core.api.Assertions.assertThat;

import antlab.agent.AgentDto;
import antlab.agent.AgentPartDto;
import antlab.agent.AgentSeasonConfigRequest;
import antlab.agent.RecentTradeDto;
import antlab.agent.RegisterAgentRequest;
import antlab.agent.RejectDto;
import antlab.agent.StartAgentSeasonRequest;
import antlab.agent.AgentCallStatus;
import antlab.agent.AgentTurnViewDto;
import antlab.agent.DecisionOutcome;
import antlab.agent.decision.CallRecordRequest;
import antlab.agent.decision.CallsRequest;
import antlab.agent.decision.DecisionRejectCode;
import antlab.agent.decision.DecisionRequest;
import antlab.agent.decision.DecisionResultDto;
import antlab.agent.decision.UnitStatus;
import antlab.api.config.OpenApiConfig;
import antlab.common.error.ErrorCode;
import antlab.support.OpenApiNormalizer;
import java.lang.reflect.RecordComponent;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

/** docs/api/agent-runner.yaml against the DTO records, the public contract and the error codes (no Spring context). */
class AgentRunnerSchemaParityTest {

    private static final Path RUNNER = Path.of("docs/api/agent-runner.yaml");
    private static final Path PUBLIC = Path.of("docs/api/openapi.yaml");

    private static JsonNode schemas(Path file) throws Exception {
        return OpenApiNormalizer.fromYaml(Files.readString(file)).path("components").path("schemas");
    }

    /** The runner file writes an enum inline where the public file refers to a named one; both mean the same values. */
    private static JsonNode inlineEnums(JsonNode properties, JsonNode schemas) {
        ObjectNode copy = ((ObjectNode) properties).deepCopy();
        for (String name : keys(properties)) {
            String ref = properties.path(name).path("$ref").asString("");
            JsonNode target = schemas.path(ref.substring(ref.lastIndexOf('/') + 1));
            if (target.has("enum")) {
                copy.set(name, target);
            }
        }
        return copy;
    }

    /** The shapes must be equal; the prose may differ. */
    private static JsonNode withoutDescriptions(JsonNode node) {
        JsonNode copy = node.deepCopy();
        strip(copy);
        return copy;
    }

    private static void strip(JsonNode node) {
        if (node instanceof ObjectNode object) {
            object.remove("description");
            object.forEach(AgentRunnerSchemaParityTest::strip);
        } else if (node.isArray()) {
            node.forEach(AgentRunnerSchemaParityTest::strip);
        }
    }

    private static Set<String> names(JsonNode array) {
        Set<String> out = new TreeSet<>();
        array.forEach(n -> out.add(n.asString()));
        return out;
    }

    private static Set<String> keys(JsonNode object) {
        Set<String> out = new TreeSet<>();
        object.propertyNames().forEach(out::add);
        return out;
    }

    private static Set<String> components(Class<? extends Record> type) {
        Set<String> out = new TreeSet<>();
        Arrays.stream(type.getRecordComponents()).map(RecordComponent::getName).forEach(out::add);
        return out;
    }

    private static void assertSchemaMatches(String schema, Class<? extends Record> type) throws Exception {
        JsonNode node = schemas(RUNNER).path(schema);
        assertThat(node.isMissingNode()).as(schema).isFalse();
        assertThat(keys(node.path("properties"))).as(schema + " properties").isEqualTo(components(type));
        assertThat(keys(node.path("properties"))).as(schema + " required is within properties")
                .containsAll(names(node.path("required")));
    }

    @Test
    void the_request_and_response_schemas_have_the_properties_of_their_records() throws Exception {
        assertSchemaMatches("RegisterAgentRequest", RegisterAgentRequest.class);
        assertSchemaMatches("AgentDto", AgentDto.class);
        assertThat(names(schemas(RUNNER).path("AgentDto").path("required"))).contains("ownerMemberId");
        JsonNode owner = schemas(RUNNER).path("AgentDto").path("properties").path("ownerMemberId");
        assertThat(owner.path("type").isString()).as("a type array such as [integer, null] would allow null").isTrue();
        assertThat(owner.path("type").asString()).isEqualTo("integer");
        assertThat(owner.path("format").asString()).isEqualTo("int64");
        assertThat(Arrays.stream(AgentDto.class.getRecordComponents()).filter(c -> c.getName().equals("ownerMemberId"))
                .map(RecordComponent::getType).toList()).containsExactly(long.class);
        assertSchemaMatches("StartAgentSeasonRequest", StartAgentSeasonRequest.class);
        assertSchemaMatches("AgentSeasonConfig", AgentSeasonConfigRequest.class);
        assertSchemaMatches("AgentTurnViewDto", AgentTurnViewDto.class);
        assertSchemaMatches("AgentPartDto", AgentPartDto.class);
        assertSchemaMatches("RecentTradeDto", RecentTradeDto.class);
        assertSchemaMatches("RejectDto", RejectDto.class);
        assertSchemaMatches("AgentMemoryStateDto", antlab.agent.memory.AgentMemoryStateDto.class);
        assertSchemaMatches("AgentMemoryDto", antlab.agent.memory.AgentMemoryDto.class);
        assertSchemaMatches("AgentMemoryVersionDto", antlab.agent.memory.AgentMemoryVersionDto.class);
        assertSchemaMatches("ReflectionViewDto", antlab.agent.memory.ReflectionViewDto.class);
        assertSchemaMatches("ReflectionTurnDto", antlab.agent.memory.ReflectionViewDto.Turn.class);
        assertSchemaMatches("ReflectionFillDto", antlab.agent.memory.ReflectionViewDto.Fill.class);
        assertSchemaMatches("ReflectionCitedDto", antlab.agent.memory.ReflectionViewDto.Cited.class);
        assertSchemaMatches("SubmitSeasonMemoryRequest", antlab.agent.memory.SubmitSeasonMemoryRequest.class);
        assertSchemaMatches("SubmitSeasonMemoryResultDto", antlab.agent.memory.SubmitSeasonMemoryResultDto.class);
        assertSchemaMatches("MemoryComparisonDto", antlab.agent.memory.MemoryComparisonDto.class);
        assertSchemaMatches("MemoryComparisonGroupDto", antlab.agent.memory.MemoryComparisonDto.Group.class);
        assertSchemaMatches("MemoryComparisonSideDto", antlab.agent.memory.MemoryComparisonDto.Side.class);
        assertSchemaMatches("MemoryComparisonSummaryDto", antlab.agent.memory.MemoryComparisonDto.Summary.class);
        assertSchemaMatches("MemoryComparisonMeanDiffDto", antlab.agent.memory.MemoryComparisonDto.MeanDiff.class);
        assertSchemaMatches("CreateLeagueRequest", antlab.league.CreateLeagueRequest.class);
        assertSchemaMatches("LeagueDto", antlab.league.LeagueDto.class);
        assertSchemaMatches("LeagueEntryDto", antlab.league.LeagueEntryDto.class);
        assertThat(names(schemas(RUNNER).path("LeagueDto").path("required"))).isEqualTo(components(antlab.league.LeagueDto.class));
        assertThat(names(schemas(RUNNER).path("LeagueEntryDto").path("required")))
                .isEqualTo(components(antlab.league.LeagueEntryDto.class));
    }

    @ParameterizedTest
    @ValueSource(strings = {"SeasonDto", "FormationDto", "TurnResultDto", "HoldingsDto", "BalanceDto", "HoldingDto", "TurnPricesDto",
            "TurnPriceDto", "PoolAssetDto", "FeedItemDto", "MacroDto", "MacroAxesDto", "MacroAxisDto", "RegimeProbabilitiesDto",
            "SeasonReportDto", "SeasonScoreDto", "SeasonScoreItemsDto"})
    void the_shared_schemas_equal_the_public_ones(String schema) throws Exception {
        JsonNode runnerSchemas = schemas(RUNNER);
        JsonNode openSchemas = schemas(PUBLIC);
        JsonNode runner = runnerSchemas.path(schema);
        JsonNode open = openSchemas.path(schema);
        assertThat(runner.isMissingNode()).isFalse();
        assertThat(withoutDescriptions(inlineEnums(runner.path("properties"), runnerSchemas)))
                .isEqualTo(withoutDescriptions(inlineEnums(open.path("properties"), openSchemas)));
        assertThat(names(runner.path("required"))).isEqualTo(names(open.path("required")));
    }

    @Test
    void the_rating_exclusion_enum_is_the_java_one_in_both_contracts() throws Exception {
        Set<String> java = enumNames(antlab.scoring.RatingExclusion.class);
        assertThat(names(schemas(RUNNER).path("RatingExclusion").path("enum"))).isEqualTo(java);
        assertThat(names(schemas(PUBLIC).path("RatingExclusion").path("enum"))).isEqualTo(java);
    }

    @Test
    void the_axis_direction_enum_is_the_java_one_in_both_contracts() throws Exception {
        Set<String> java = new TreeSet<>();
        Arrays.stream(antlab.history.AxisDirection.values()).map(Enum::name).forEach(java::add);
        assertThat(names(schemas(RUNNER).path("AxisDirection").path("enum"))).isEqualTo(java);
        assertThat(names(schemas(PUBLIC).path("AxisDirection").path("enum"))).isEqualTo(java);
    }

    @Test
    void the_runner_contract_uses_the_3_1_null_syntax() throws Exception {
        assertThat(Files.readString(RUNNER)).doesNotContain("nullable");
        assertThat(schemas(RUNNER).path("AgentSeasonConfig").path("properties").path("modelSeed").path("type"))
                .isEqualTo(OpenApiNormalizer.fromYaml("t: [integer, 'null']").path("t"));
    }

    @Test
    void the_error_code_enums_follow_the_java_enum_and_the_runner_only_set() throws Exception {
        Set<String> all = new TreeSet<>();
        Arrays.stream(ErrorCode.values()).map(Enum::name).forEach(all::add);
        Set<String> runner = names(schemas(RUNNER).path("ErrorCode").path("enum"));
        Set<String> open = names(schemas(PUBLIC).path("ErrorCode").path("enum"));

        assertThat(runner).isEqualTo(all);
        Set<String> runnerOnly = new TreeSet<>(runner);
        runnerOnly.removeAll(open);
        assertThat(OpenApiConfig.RUNNER_ONLY_CODES).isEqualTo(runnerOnly);
        assertThat(open).doesNotContainAnyElementsOf(OpenApiConfig.RUNNER_ONLY_CODES);
    }

    @ParameterizedTest
    @ValueSource(strings = {"AgentTurnViewDto", "AgentPartDto", "RecentTradeDto", "RejectDto"})
    void every_component_of_an_agent_response_schema_is_required(String schema) throws Exception {
        Class<? extends Record> type = switch (schema) {
            case "AgentTurnViewDto" -> AgentTurnViewDto.class;
            case "AgentPartDto" -> AgentPartDto.class;
            case "RecentTradeDto" -> RecentTradeDto.class;
            default -> RejectDto.class;
        };
        assertThat(names(schemas(RUNNER).path(schema).path("required"))).isEqualTo(components(type));
    }

    @Test
    void the_nullable_parts_and_the_pool_errors_of_the_turn_view_are_written_down() throws Exception {
        JsonNode s = schemas(RUNNER);
        assertThat(s.path("AgentTurnViewDto").path("properties").path("lastTurn").path("oneOf"))
                .isEqualTo(OpenApiNormalizer.fromYaml("t: [{$ref: '#/components/schemas/TurnResultDto'}, {type: 'null'}]").path("t"));
        assertThat(s.path("AgentPartDto").path("properties").path("memory").path("oneOf")).isEqualTo(
                OpenApiNormalizer.fromYaml("t: [{$ref: '#/components/schemas/AgentMemoryDto'}, {type: 'null'}]").path("t"));
        assertThat(s.path("RejectDto").path("properties").path("index").path("type"))
                .isEqualTo(OpenApiNormalizer.fromYaml("t: [integer, 'null']").path("t"));
        JsonNode doc = OpenApiNormalizer.fromYaml(Files.readString(RUNNER));
        JsonNode codes = doc.path("paths").path("/internal/agent-runner/v1/agents/{agentId}/seasons/{seasonId}/turn-view")
                .path("get").path("responses").path("409").path("x-error-codes");
        assertThat(names(codes)).containsExactlyInAnyOrder("POOL_NOT_LOADED", "POOL_NOT_JUDGED");
    }

    @Test
    void the_decision_schemas_have_the_properties_and_requirements_of_their_records() throws Exception {
        assertSchemaMatches("DecisionRequest", DecisionRequest.class);
        assertSchemaMatches("CallRecordRequest", CallRecordRequest.class);
        assertSchemaMatches("CallsRequest", CallsRequest.class);
        assertSchemaMatches("DecisionResultDto", DecisionResultDto.class);
        assertSchemaMatches("FormationResultDto", DecisionResultDto.FormationResultDto.class);
        assertSchemaMatches("OrderUnitResultDto", DecisionResultDto.OrderUnitResultDto.class);
        assertSchemaMatches("ThesesResultDto", DecisionResultDto.ThesesResultDto.class);
        assertSchemaMatches("SchemaViolationDto", DecisionResultDto.SchemaViolationDto.class);
        JsonNode s = schemas(RUNNER);
        for (String response : new String[] {"DecisionResultDto", "FormationResultDto", "OrderUnitResultDto",
                "ThesesResultDto", "SchemaViolationDto"}) {
            Class<? extends Record> type = switch (response) {
                case "DecisionResultDto" -> DecisionResultDto.class;
                case "FormationResultDto" -> DecisionResultDto.FormationResultDto.class;
                case "OrderUnitResultDto" -> DecisionResultDto.OrderUnitResultDto.class;
                case "ThesesResultDto" -> DecisionResultDto.ThesesResultDto.class;
                default -> DecisionResultDto.SchemaViolationDto.class;
            };
            assertThat(names(s.path(response).path("required"))).as(response).isEqualTo(components(type));
        }
        assertThat(names(s.path("CallRecordRequest").path("required")))
                .containsExactlyInAnyOrder("attemptNo", "kind", "status", "modelRequested", "requestText", "latencyMs");
    }

    @Test
    void the_memory_submit_enums_and_vocabulary_are_the_java_ones() throws Exception {
        JsonNode s = schemas(RUNNER);
        assertThat(names(s.path("ReflectionOutcome").path("enum"))).isEqualTo(enumNames(antlab.agent.ReflectionOutcome.class));
        assertThat(names(s.path("MemoryDiscardCode").path("enum")))
                .isEqualTo(enumNames(antlab.agent.memory.MemoryDiscardCode.class));
        assertThat(names(s.path("CallRecordRequest").path("properties").path("kind").path("enum")))
                .isEqualTo(enumNames(antlab.agent.AgentCallKind.class));
        Set<String> leakCodes = enumNames(antlab.agent.memory.MemoryLeakFilter.Code.class);
        leakCodes.add("OVERSIZE");
        assertThat(names(s.path("MemoryLeakDto").path("properties").path("code").path("enum"))).isEqualTo(leakCodes);
        assertThat(enumNames(antlab.agent.memory.MemoryDiscardCode.class)).containsAll(leakCodes);
        assertThat(names(s.path("MemoryViolationDto").path("properties").path("keyword").path("enum")))
                .containsExactlyInAnyOrder("type", "required", "additionalProperties", "const", "enum", "minLength",
                        "maxLength", "minItems", "maxItems", "encoding");
        assertThat(names(s.path("MemoryViolationDto").path("required"))).containsExactlyInAnyOrder("pointer", "keyword");
        assertThat(names(s.path("MemoryLeakDto").path("required"))).containsExactlyInAnyOrder("pointer", "code");
        assertThat(names(s.path("SubmitSeasonMemoryRequest").path("required")))
                .containsExactlyInAnyOrder("baseVersion", "outcome", "calls");
        assertThat(names(s.path("SubmitSeasonMemoryResultDto").path("required")))
                .isEqualTo(components(antlab.agent.memory.SubmitSeasonMemoryResultDto.class));
        JsonNode paths = OpenApiNormalizer.fromYaml(Files.readString(RUNNER)).path("paths");
        JsonNode responses = paths.path("/internal/agent-runner/v1/agents/{agentId}/seasons/{seasonId}/memory").path("post")
                .path("responses");
        assertThat(names(responses.path("409").path("x-error-codes"))).containsExactlyInAnyOrder("SEASON_NOT_FINISHED",
                "MEMORY_NOT_ELIGIBLE", "MEMORY_DONE", "LEAGUE_OPEN", "MEMORY_ORDER", "MEMORY_BASE_STALE", "POOL_NOT_LOADED");
        assertThat(names(responses.path("422").path("x-error-codes")))
                .containsExactlyInAnyOrder("MEMORY_SCHEMA_INVALID", "MEMORY_LEAK");
    }

    @Test
    void the_decision_enums_and_reject_codes_of_the_contract_are_the_java_ones() throws Exception {
        JsonNode s = schemas(RUNNER);
        assertThat(names(s.path("DecisionOutcome").path("enum"))).isEqualTo(enumNames(DecisionOutcome.class));
        assertThat(names(s.path("UnitStatus").path("enum"))).isEqualTo(enumNames(UnitStatus.class));
        assertThat(names(s.path("AgentCallStatus").path("enum"))).isEqualTo(enumNames(AgentCallStatus.class));
        Set<String> listed = new TreeSet<>();
        for (String schema : new String[] {"FormationResultDto", "OrderUnitResultDto", "ThesesResultDto"}) {
            names(s.path(schema).path("properties").path("code").path("enum")).stream().filter(c -> !c.isEmpty())
                    .forEach(listed::add);
        }
        // every unit-level reject code is listed in exactly the unit that can produce it; SCHEMA_INVALID is a unit of its own
        Set<String> all = enumNames(DecisionRejectCode.class);
        all.remove("SCHEMA_INVALID");
        assertThat(listed).isEqualTo(all);
        assertThat(names(s.path("SchemaViolationDto").path("properties").path("keyword").path("enum")))
                .containsExactlyInAnyOrder("type", "required", "additionalProperties", "const", "enum", "pattern",
                        "maxLength", "maxItems", "minimum", "maximum");
    }

    @Test
    void the_decision_operations_list_the_codes_they_answer() throws Exception {
        JsonNode paths = OpenApiNormalizer.fromYaml(Files.readString(RUNNER)).path("paths");
        String turn = "/internal/agent-runner/v1/agents/{agentId}/seasons/{seasonId}/turns";
        assertThat(names(paths.path(turn + "/{turnNo}/decision").path("post").path("responses").path("409")
                .path("x-error-codes"))).containsExactlyInAnyOrder("TURN_MISMATCH", "SEASON_NOT_ACTIVE", "DECISION_CONFLICT",
                "LEDGER_MISMATCH", "LINEUP_MISMATCH", "INVALID_FORMATION", "EVENT_TIME_CONFLICT");
        assertThat(names(paths.path(turn).path("post").path("responses").path("409").path("x-error-codes")))
                .containsExactlyInAnyOrder("SEASON_NOT_ACTIVE", "SEASON_HALTED", "TURN_MISMATCH", "RECONCILIATION_FAILED",
                        "DECISION_MISSING");
        assertThat(names(paths.path(turn + "/{turnNo}/calls").path("post").path("responses").path("409").path("x-error-codes")))
                .containsExactlyInAnyOrder("SEASON_NOT_ACTIVE", "TURN_MISMATCH", "DECISION_CONFLICT");
        assertThat(names(paths.path(turn + "/{turnNo}/decision").path("get").path("responses").path("409")
                .path("x-error-codes"))).containsExactly("TURN_NOT_REACHED");
    }

    @Test
    void the_enums_of_the_turn_view_follow_the_java_enums() throws Exception {
        JsonNode s = schemas(RUNNER);
        assertThat(names(s.path("OrderSource").path("enum")))
                .isEqualTo(enumNames(antlab.account.OrderSource.class));
        assertThat(names(s.path("OrderSide").path("enum"))).isEqualTo(enumNames(antlab.account.OrderSide.class));
    }

    @Test
    void the_reject_schema_states_both_forms_and_the_vocabulary() throws Exception {
        JsonNode reject = schemas(RUNNER).path("RejectDto").path("properties");
        assertThat(reject.path("unit").path("type")).isEqualTo(OpenApiNormalizer.fromYaml("t: [string, 'null']").path("t"));
        assertThat(reject.path("unit").path("enum")).isEqualTo(
                OpenApiNormalizer.fromYaml("t: [FORMATION, ORDER, THESES, null]").path("t"));
        assertThat(reject.path("pointer").path("type")).isEqualTo(
                OpenApiNormalizer.fromYaml("t: [string, 'null']").path("t"));
        assertThat(reject.path("index").path("maximum").asInt()).isEqualTo(39);
        assertThat(reject.path("code").path("pattern").asString()).isEqualTo("^[A-Z][A-Z_]{0,39}$");
    }

    private static <E extends Enum<E>> Set<String> enumNames(Class<E> type) {
        Set<String> out = new TreeSet<>();
        Arrays.stream(type.getEnumConstants()).map(Enum::name).forEach(out::add);
        return out;
    }
}
