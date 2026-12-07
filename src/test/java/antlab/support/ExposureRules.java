package antlab.support;

import antlab.agent.AgentPartDto;
import antlab.agent.RejectDto;
import antlab.agent.decision.DecisionResultDto;
import antlab.common.exposure.ExposedFrom;
import antlab.leaderboard.ManagerLeaderboardDto;
import antlab.scoring.SeasonAnalysisDto;
import antlab.scoring.SeasonReportDto;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.RecordComponent;
import java.lang.reflect.Type;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 응답 record 가 노출 상한을 지키는지 검사한다: 모든 구성 요소가 {@code @ExposedFrom} 으로 원천 열을 밝히고,
 * 그 열의 태그가 {@code [노출]} 이거나 식별자 허용 목록에 있어야 한다. 날짜 순서 키는 영구 금지다.
 * 중첩 record·목록은 그 record 를 다시 검사한다. 위반은 사람이 읽는 문장 목록으로 돌려준다.
 *
 * <p>예외(P0-32): {@code local} 프로필에서만 열리는 개발 엔드포인트(수동 대사)의 응답은 검사 대상이 아니다 —
 * 코드·상태·건수·시도 번호({@code [내부]} 열)를 내지만 공개 계약이 아닌 개발 도구이고, 기대·실제·차이·detail 값은 내지 않는다.
 */
public final class ExposureRules {

    /**
     * 식별자 허용 목록. 식별자 열(id·*_id)은 태그와 무관하게 이 목록으로만 통과한다. 이후 기능이 더한다.
     * asset.asset_group_id 는 부모 asset_group.id([내부])와 같은 값이지만 그룹 코드 순 적재라 날짜 단서가 없다.
     * season.id 는 시즌 생성 순서라 역사 날짜와 무관하다. turn_price.asset_id 는 이미 허용된 asset.id 와 같은 값이다. turn_feed.asset_id 도 같은 값이다(MVP-11).
     * orders.id 는 시즌 안의 주문 생성 순서일 뿐 역사 달과 무관하다. orders.formation_change_id 는 시즌 안의 전술 변경 순서로,
     * 주문이 어느 변경에 묶였는지만 알려 주고 역사 날짜 단서가 없다(P0-31).
     * member.id is signup order with no history-date clue; returned only to the member who just signed up.
     * lineup.asset_id is the same value as the already allowed asset.id (MVP-14).
     * league_entry.league_id and league.id are the creation order of a league, with no history-date clue (AG-04 C2, PR D).
     * season_asset_label.public_id is a random per-season id of a blind season, with no order and no history-date clue (INT-01).
     */
    public static final Set<String> IDENTIFIER_ALLOWED = Set.of("asset.id", "asset.asset_group_id", "season.id",
            "turn_price.asset_id", "turn_feed.asset_id", "orders.id", "orders.formation_change_id", "member.id", "lineup.asset_id", "league_entry.league_id", "league.id", "season_asset_label.public_id");

    /**
     * Identifiers only a review handler may expose. In season, a feed item with neither asset nor group is an event card,
     * so turn_feed.asset_group_id must not reach any in-season response.
     */
    public static final Set<String> REVIEW_IDENTIFIER_ALLOWED = Set.of("turn_feed.asset_group_id");

    /** 영구 금지: 적재 순서가 달 순서라 번호 자체가 날짜 단서다(erd §2, SPRING_JPA §4.6). */
    public static final Set<String> FORBIDDEN = Set.of("month_block.id", "month_event.id", "turn_feed.month_event_id");

    /**
     * 끝난 시즌 전용 원천(P0-38): 경로의 달 순서로 잰 집계 값(역할 수행)이 나오는 열. 이 열을 쓰는 응답은 핸들러에
     * {@code @FinishedSeasonOnly} 가 있어야 하고(진행 중 시즌은 409), 다른 핸들러는 여전히 영구 금지다. 구성 요소는 ① 형이
     * {@code BigDecimal}·{@code Integer}·{@code int} 이고 ② 같은 {@code @ExposedFrom} 에 이 목록 밖의 원천이 하나 이상이어야 한다 —
     * 경로 순서는 집계의 입력일 뿐 단독 값이 아니다(블록 번호 그대로의 노출은 SPRING_JPA §4.6 의 영구 금지). P0-39 복기가 같은 장치를 넓혀 쓴다. MVP-19: the feed's kind and direction ([복기 전용] and [내부]) enter the noise-reaction share the same way, as numbers aggregated with other sources; the review handler stays the only one that returns them as values.
     */
    public static final Set<String> FINISHED_ONLY_ALLOWED = Set.of("season_path.month_block_id", "turn_feed.kind",
            "turn_feed.direction");

    /**
     * 건수 전용 원천(P0-38): 대사 로그의 상태·턴·시도는 [내부]이지만 성적표는 행·묶음 <b>개수</b>만 낸다(값·detail 없음).
     * 이 열을 쓰는 구성 요소는 형이 {@code Integer}(또는 {@code int})여야 하고, 핸들러에 {@code @FinishedSeasonOnly} 가 있어야 한다.
     */
    public static final Set<String> COUNT_ONLY_ALLOWED = Set.of("reconciliation_log.status", "reconciliation_log.turn_no",
            "reconciliation_log.attempt_no", "orders.turn_feed_id");

    /**
     * Reproducibility triple of a season. Tagged {@code [내부]} in the DB (true while the season runs) but allowed on the
     * one handler that carries both {@code @FinishedSeasonOnly} and {@code @ReviewReveal}.
     */
    public static final Set<String> REVIEW_INTERNAL_ALLOWED = Set.of("season.seed", "season.engine_version",
            "season.data_snapshot_date");

    /**
     * Components that name no column because they are constants of the agent turn view (the reply format name). Matched
     * by class, not by name: a record of another package with the same simple name gets nothing from this list. Any
     * other empty {@code @ExposedFrom} is a violation.
     */
    public static final Map<Class<?>, Set<String>> CONSTANT_COMPONENTS = Map.ofEntries(
            Map.entry(AgentPartDto.class, Set.of("schema")),
            Map.entry(DecisionResultDto.class, Set.of("turnNo", "outcome", "replayed")),
            Map.entry(DecisionResultDto.FormationResultDto.class, Set.of("status")),
            Map.entry(DecisionResultDto.OrderUnitResultDto.class, Set.of("index", "status")),
            Map.entry(DecisionResultDto.ThesesResultDto.class, Set.of("status")),
            Map.entry(DecisionResultDto.SchemaViolationDto.class, Set.of("pointer", "keyword")),
            Map.entry(SeasonAnalysisDto.class, Set.of("analysisVersion", "representativeVersion")),
            Map.entry(SeasonAnalysisDto.BaselineDto.class, Set.of("key")),
            Map.entry(SeasonAnalysisDto.LegDto.class, Set.of("slot", "sharePercent")),
            Map.entry(SeasonAnalysisDto.AttentionFollowingDto.class, Set.of("windowTurns")),
            // static text of masters/quotes.csv; no column is read
            Map.entry(antlab.quote.QuoteDto.class, Set.of("id", "kind", "text", "speaker")),
            // the assumed inflation rate is a rule constant (inf-v1), not a column
            Map.entry(antlab.season.TurnSummaryListDto.class, Set.of("inflationAnnualRate")),
            Map.entry(SeasonReportDto.class, Set.of("inflationAnnualRate")),
            // the stress line's assumed market move is a rule constant of the balance indicator, not a column
            Map.entry(antlab.account.HoldingsDto.BalanceDto.class, Set.of("stressMarketReturn")),
            Map.entry(antlab.season.AbandonResultDto.class, Set.of("advancedTurns")),
            Map.entry(antlab.season.LineupChangeDto.class, Set.of("changed")),
            Map.entry(antlab.agent.memory.ReflectionViewDto.Turn.class, Set.of("label")),
            // the comparison names groups by an opaque label and counts them; no column is read for these
            Map.entry(antlab.agent.memory.MemoryComparisonDto.class, Set.of("versionA", "versionB")),
            Map.entry(antlab.agent.memory.MemoryComparisonDto.Group.class, Set.of("groupLabel")),
            Map.entry(antlab.agent.memory.MemoryComparisonDto.Side.class, Set.of("experiencedSeed")),
            Map.entry(antlab.agent.memory.MemoryComparisonDto.Summary.class, Set.of("groups", "bWins", "anecdotal")),
            // the admin import answers what it did with the posted document; it reads no column back
            Map.entry(antlab.agent.detection.DetectionImportDto.class, Set.of("created", "windows")),
            // the admin parts run answers counts of what it did; no column value is read back
            Map.entry(antlab.leaderboard.ManagerPartsRunDto.class,
                    Set.of("status", "ranked", "excluded", "alreadyStored", "failed", "pending")),
            // the leaderboard echoes the requested filter and counts the parts queue
            Map.entry(ManagerLeaderboardDto.class, Set.of("kind", "pendingSeasons")),
            // rank and seasonsUsed are positions and counts over the response's own rows; me and ownedByMe compare with the token
            Map.entry(ManagerLeaderboardDto.Row.class, Set.of("rank", "me", "ownedByMe", "seasonsUsed")),
            // every bucket is a count of the member's seasons; no column value is shown
            Map.entry(ManagerLeaderboardDto.Counts.class, Set.of("counted", "voided", "unfinished", "awaitingLeagueClose",
                    "pending", "notStarted", "mismatch", "noReference", "blind")),
            // no outlook record exists before AG-07: always null
            Map.entry(ManagerLeaderboardDto.Agent.class, Set.of("outlook")),
            // whether any detection row exists for the model
            Map.entry(ManagerLeaderboardDto.Detection.class, Set.of("status")),
            // member counts below the minimum
            Map.entry(ManagerLeaderboardDto.Unranked.class, Set.of("humans", "agents")),
            // counts, the fixed minimum per kind and the viewer's position in the response's own rows
            Map.entry(ManagerLeaderboardDto.Me.class, Set.of("counted", "minimum", "ranked", "rank")),
            // the viewer's own ordinal in finish order and whether L uses the season
            Map.entry(ManagerLeaderboardDto.MySeason.class, Set.of("seasonNo", "used")));

    /**
     * The engine's own record of what it rejected in the previous decision: {@code [내부]} in the DB, but the agent is
     * told the unit, index, code and pointer on purpose. Allowed only in this one record, by class.
     */
    public static final String ENGINE_REJECT_SOURCE = "agent_call.rejects";
    public static final Set<Class<?>> ENGINE_REJECT_RECORDS = Set.of(RejectDto.class,
            DecisionResultDto.FormationResultDto.class, DecisionResultDto.OrderUnitResultDto.class,
            DecisionResultDto.ThesesResultDto.class);

    /**
     * Columns tagged {@code [내부]} that the owner-only agent responses show on purpose (AG-04 PR D): the agent identity, the
     * persona version pin, the memory version and the member kind. Allowed in these records only, matched by class, so no
     * other response gets them. The final-call outcome is shown only as a count.
     */
    public static final Set<String> OWNER_AGENT_SOURCES = Set.of("member.kind", "agent_profile.persona_key",
            "agent_profile.model_route", "agent_profile.model_id", "agent_profile.status",
            "season_agent_config.persona_version", "season_agent_config.memory_version", "persona_version.version",
            "agent_call.outcome");
    public static final Set<Class<?>> OWNER_AGENT_RECORDS = Set.of(antlab.agent.AgentSummaryDto.class,
            antlab.league.LeagueTableAiDto.class, antlab.league.LeagueTableEntryDto.class);

    /**
     * Columns tagged {@code [내부]} that the manager leaderboard shows every signed-in member on purpose (AG-06 G2, D13): the
     * member kind, an agent's persona name, persona and memory version pins and model id, and the final-call outcome as a
     * failed-turn count. Each source is allowed in its own record only, matched by class, so no other response gets them.
     */
    public static final Map<Class<?>, Set<String>> LEADERBOARD_ALLOWED = Map.of(
            ManagerLeaderboardDto.Row.class, Set.of("member.kind", "persona_version.display_name", "agent_profile.model_id"),
            ManagerLeaderboardDto.Agent.class, Set.of("persona_version.display_name", "season_agent_config.persona_version",
                    "season_agent_config.memory_version", "agent_profile.model_id", "agent_call.outcome"),
            ManagerLeaderboardDto.Me.class, Set.of("member.kind"));

    /**
     * Columns tagged {@code [내부]} that the runner's memory answers show the agent on purpose (AG-05 C1, C2): how a memory
     * version was written and when, the agent's own stated reason of a turn, and the outcome of its own memory step. Each
     * source is allowed in its own record only, matched by class, so no other response (the memory answers included) gets
     * a memory field it does not own.
     */
    public static final Map<Class<?>, Set<String>> MEMORY_AGENT_ALLOWED = Map.of(
            antlab.agent.memory.AgentMemoryVersionDto.class, Set.of("agent_memory.playbook_carried", "agent_memory.created_at"),
            antlab.agent.memory.ReflectionViewDto.Turn.class, Set.of("agent_call.parsed"),
            antlab.agent.memory.SubmitSeasonMemoryResultDto.class, Set.of("agent_reflection.outcome"),
            antlab.agent.memory.MemoryComparisonDto.Side.class,
            Set.of("season_agent_config.memory_version", "season_agent_config.persona_version", "agent_call.outcome"));

    private ExposureRules() {
    }

    /**
     * The review-only sources (tagged {@code [복기 전용]}, or the finished-season and review allowances) that a response record
     * reaches through its {@code @ExposedFrom} annotations, nested records included. A handler checked with
     * {@code reviewReveal = true} accepts all of them, so a record that must reach only a few pins this set.
     */
    public static java.util.TreeSet<String> reviewOnlySources(Class<?> record, ExposureCatalog catalog) {
        java.util.TreeSet<String> out = new java.util.TreeSet<>();
        collectReviewOnly(record, catalog, new HashSet<>(), out);
        return out;
    }

    private static void collectReviewOnly(Class<?> record, ExposureCatalog catalog, Set<Class<?>> seen,
            java.util.TreeSet<String> out) {
        if (!seen.add(record)) {
            return;
        }
        for (RecordComponent rc : record.getRecordComponents()) {
            ExposedFrom from = rc.getAnnotation(ExposedFrom.class);
            if (from != null) {
                for (String source : from.value()) {
                    if (FINISHED_ONLY_ALLOWED.contains(source) || REVIEW_INTERNAL_ALLOWED.contains(source)
                            || REVIEW_IDENTIFIER_ALLOWED.contains(source)
                            || (catalog.has(source) && ExposureCatalog.REVEAL_ONLY.equals(catalog.tag(source)))) {
                        out.add(source);
                    }
                }
            }
            Class<?> nested = nestedRecord(rc.getGenericType());
            if (nested != null) {
                collectReviewOnly(nested, catalog, seen, out);
            }
        }
    }

    /** 명시 목록, 모든 month_block_id 열, 그리고 month_block_id 열이 있는 표(달 순서로 적재됨)의 id. */
    static boolean forbidden(String source, ExposureCatalog catalog) {
        if (FORBIDDEN.contains(source) || source.endsWith(".month_block_id")) {
            return true;
        }
        return source.endsWith(".id") && catalog.has(table(source) + ".month_block_id");
    }

    private static String table(String source) {
        return source.substring(0, source.indexOf('.'));
    }

    private static boolean identifierColumn(String source) {
        String column = source.substring(source.indexOf('.') + 1);
        return column.equals("id") || column.endsWith("_id");
    }

    /** 표지 없는 핸들러의 응답 검사 — 끝난 시즌 전용·건수 전용 원천은 허용되지 않는다. */
    public static List<String> check(Class<?> record, ExposureCatalog catalog) {
        return check(record, catalog, false);
    }

    /** {@code finishedSeasonOnly} 는 핸들러에 {@code @FinishedSeasonOnly} 가 있는지다. */
    public static List<String> check(Class<?> record, ExposureCatalog catalog, boolean finishedSeasonOnly) {
        return check(record, catalog, finishedSeasonOnly, false);
    }

    /** {@code reviewReveal} is whether the handler also has {@code @ReviewReveal}; it only counts together with {@code finishedSeasonOnly}. */
    public static List<String> check(Class<?> record, ExposureCatalog catalog, boolean finishedSeasonOnly,
            boolean reviewReveal) {
        List<String> out = new ArrayList<>();
        walk(record, catalog, finishedSeasonOnly, reviewReveal, new HashSet<>(), out);
        return out;
    }

    private static void walk(Class<?> record, ExposureCatalog catalog, boolean finishedSeasonOnly, boolean reviewReveal,
            Set<Class<?>> seen, List<String> out) {
        if (!seen.add(record)) {
            return;
        }
        for (RecordComponent rc : record.getRecordComponents()) {
            String where = record.getSimpleName() + "." + rc.getName();
            Class<?> nested = nestedRecord(rc.getGenericType());
            ExposedFrom from = rc.getAnnotation(ExposedFrom.class);
            if (from == null) {
                // A Void component can only ever be null; when its type changes, this branch stops applying.
                if (nested == null && rc.getType() != Void.class) {
                    out.add(where + " — @ExposedFrom 없음");
                }
            } else if (from.value().length == 0) {
                if (!CONSTANT_COMPONENTS.getOrDefault(record, Set.of()).contains(rc.getName())) {
                    out.add(where + " — @ExposedFrom 에 원천이 없음 (상수 허용 목록에도 없음)");
                }
            } else {
                for (String source : from.value()) {
                    if (source.equals(ENGINE_REJECT_SOURCE) && ENGINE_REJECT_RECORDS.contains(record)
                            && catalog.has(source)) {
                        continue;
                    }
                    if (OWNER_AGENT_RECORDS.contains(record) && OWNER_AGENT_SOURCES.contains(source)
                            && catalog.has(source)) {
                        continue;
                    }
                    if (MEMORY_AGENT_ALLOWED.getOrDefault(record, Set.of()).contains(source) && catalog.has(source)) {
                        continue;
                    }
                    if (LEADERBOARD_ALLOWED.getOrDefault(record, Set.of()).contains(source) && catalog.has(source)) {
                        continue;
                    }
                    out.addAll(checkRestricted(where, source, from.value(), rc.getType(), catalog, finishedSeasonOnly,
                            reviewReveal));
                }
            }
            if (nested != null) {
                walk(nested, catalog, finishedSeasonOnly, reviewReveal, seen, out);
            }
        }
    }

    /** 끝난 시즌 전용·건수 전용 원천은 표지와 형 조건으로만 통과시키고, 나머지는 {@link #checkSource} 로 보낸다. */
    static List<String> checkRestricted(String where, String source, String[] sources, Class<?> type, ExposureCatalog catalog,
            boolean finishedSeasonOnly, boolean reviewReveal) {
        if (finishedSeasonOnly && reviewReveal
                && (revealed(source, catalog) || (REVIEW_IDENTIFIER_ALLOWED.contains(source) && catalog.has(source)))) {
            return List.of();
        }
        boolean finishedOnly = FINISHED_ONLY_ALLOWED.contains(source);
        boolean countOnly = COUNT_ONLY_ALLOWED.contains(source);
        if (!finishedOnly && !countOnly) {
            return checkSource(where, source, catalog);
        }
        List<String> out = new ArrayList<>();
        if (!catalog.has(source)) {
            out.add(where + " — 원천 열 " + source + " 이(가) DB 에 없음");
        } else if (!finishedSeasonOnly) {
            out.add(where + " — " + (finishedOnly ? "끝난 시즌 전용" : "건수 전용") + " 원천 " + source
                    + " 은(는) @FinishedSeasonOnly 핸들러에서만 쓸 수 있음");
        } else if (countOnly && type != Integer.class && type != int.class) {
            out.add(where + " — 건수 전용 원천 " + source + " 의 구성 요소 형이 Integer 가 아님 (" + type.getSimpleName() + ")");
        } else if (finishedOnly && !aggregateOfOthers(type, sources)) {
            out.add(where + " — 끝난 시즌 전용 원천 " + source + " 은(는) 다른 원천과 함께 집계한 BigDecimal·Integer 값에만 쓸 수 있음 ("
                    + type.getSimpleName() + ")");
        }
        return out;
    }

    /**
     * Sources a review handler may expose: the reproducibility triple and non-identifier {@code [복기 전용]} value columns.
     * Identifier columns (block and event ids, join keys) never pass here, so the permanent bans still fire.
     */
    private static boolean revealed(String source, ExposureCatalog catalog) {
        if (!catalog.has(source)) {
            return false;
        }
        if (REVIEW_INTERNAL_ALLOWED.contains(source)) {
            return true;
        }
        return ExposureCatalog.REVEAL_ONLY.equals(catalog.tag(source)) && !identifierColumn(source)
                && !forbidden(source, catalog);
    }

    /** 끝난 시즌 전용 원천의 조건: 형이 BigDecimal·Integer·int 이고, 같은 {@code @ExposedFrom} 에 전용 목록 밖의 원천이 하나 이상이다. */
    private static boolean aggregateOfOthers(Class<?> type, String[] sources) {
        boolean numeric = type == BigDecimal.class || type == Integer.class || type == int.class;
        boolean mixed = Arrays.stream(sources).anyMatch(s -> !FINISHED_ONLY_ALLOWED.contains(s));
        return numeric && mixed;
    }

    static List<String> checkSource(String where, String source, ExposureCatalog catalog) {
        List<String> out = new ArrayList<>();
        if (forbidden(source, catalog)) {
            out.add(where + " — 영구 금지 원천 " + source);
        } else if (!catalog.has(source)) {
            out.add(where + " — 원천 열 " + source + " 이(가) DB 에 없음");
        } else {
            String tag = catalog.tag(source);
            if (identifierColumn(source)) {
                if (!IDENTIFIER_ALLOWED.contains(source)) {
                    out.add(where + " — 식별자 열 " + source + " 이(가) 식별자 허용 목록에 없음 (태그 [" + tag + "] 와 무관)");
                }
            } else if (!ExposureCatalog.EXPOSED.equals(tag)) {
                out.add(where + " — 원천 " + source + " 의 태그가 [" + tag + "] (허용: [노출] 또는 식별자 허용 목록)");
            }
        }
        return out;
    }

    /** 구성 요소가 record 이거나 record 의 목록이면 그 record, 아니면 null. */
    static Class<?> nestedRecord(Type type) {
        if (type instanceof Class<?> c && c.isRecord() && c.getName().startsWith("antlab.")) {
            return c;
        }
        if (type instanceof ParameterizedType p) {
            for (Type arg : p.getActualTypeArguments()) {
                Class<?> found = nestedRecord(arg);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }
}
