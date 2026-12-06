package antlab.season;

import antlab.common.error.DomainException;
import antlab.asset.Asset;
import antlab.asset.AssetRepository;
import antlab.asset.Position;
import antlab.common.error.ErrorCode;
import antlab.league.LeagueEntryRepository;
import antlab.member.CurrentMember;
import antlab.scoring.SeasonMeasuredPositions;
import antlab.scoring.SeasonReportSources.AssetKey;
import antlab.season.label.RevealedAssetLabelRow;
import antlab.season.label.SeasonAssetLabelRepository;
import antlab.season.label.SeasonAssetNames;
import antlab.season.label.SeasonNameView;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.math.BigDecimal;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Season review: the real month and events of each turn of a finished season (P0-39). Read-only, no locks; the path,
 * month blocks and events of a finished season never change, so the default isolation is enough.
 * Check order: member → season (another member's season is 404) → status (409) → league hold (409) → the three reveal queries. No reveal
 * value is read before the status check. The statement count does not depend on the number of turns.
 */
@Service
public class SeasonReviewService {

    // "uuuu" (proleptic year), not "yyyy" (year of era)
    private static final DateTimeFormatter YEAR_MONTH = DateTimeFormatter.ofPattern("uuuu-MM");

    private final CurrentMember currentMember;
    private final SeasonRepository seasons;
    private final SeasonPathRepository paths;
    private final FormationChangeRepository changes;
    private final TurnFeedRepository feeds;
    private final LeagueEntryRepository leagueEntries;
    private final SeasonAssetNames assetNames;
    private final SeasonAssetLabelRepository labels;
    private final AssetRepository assets;

    public SeasonReviewService(CurrentMember currentMember, SeasonRepository seasons, SeasonPathRepository paths,
            FormationChangeRepository changes, TurnFeedRepository feeds,
            LeagueEntryRepository leagueEntries, SeasonAssetNames assetNames,
            SeasonAssetLabelRepository labels, AssetRepository assets) {
        this.currentMember = currentMember;
        this.seasons = seasons;
        this.paths = paths;
        this.changes = changes;
        this.feeds = feeds;
        this.leagueEntries = leagueEntries;
        this.assetNames = assetNames;
        this.labels = labels;
        this.assets = assets;
    }

    @Transactional(readOnly = true)
    public SeasonReviewDto get(Long seasonId) {
        Long memberId = currentMember.existingId()
                .orElseThrow(() -> new DomainException(ErrorCode.NOT_FOUND, "시즌을 찾을 수 없다"));
        Season season = seasons.findByIdAndMemberId(seasonId, memberId)
                .orElseThrow(() -> new DomainException(ErrorCode.NOT_FOUND, "시즌을 찾을 수 없다"));
        if (season.getStatus() != SeasonStatus.FINISHED) {
            throw new DomainException(ErrorCode.SEASON_NOT_FINISHED, "끝난 시즌만 복기를 볼 수 있다");
        }
        long id = season.getId();
        // The review shows the real months and the seed; while seats of the same league still play the same path, it would
        // tell them what comes. Held until the league closes (PLAN §4.1-6 for league seasons only).
        if (leagueEntries.existsOpenLeagueForSeason(id)) {
            throw new DomainException(ErrorCode.LEAGUE_OPEN, "리그가 닫힐 때까지 이 시즌의 복기는 볼 수 없다");
        }
        List<RevealedMonthRow> months = paths.findRevealedMonths(id);
        requireContiguous(months, season.getPathLength());
        Map<Integer, List<ReviewEventDto>> eventsByTurn = new TreeMap<>();
        for (RevealedEventRow e : paths.findRevealedEvents(id)) {
            eventsByTurn.computeIfAbsent(e.turnNo(), t -> new ArrayList<>()).add(ReviewEventDto.from(e));
        }
        SeasonNameView names = assetNames.forSeason(season);
        Map<Integer, List<ReviewFeedItemDto>> feedByTurn = new TreeMap<>();
        for (RevealedFeedRow f : feeds.findRevealedFeed(id)) {
            feedByTurn.computeIfAbsent(f.turnNo(), t -> new ArrayList<>()).add(ReviewFeedItemDto.from(f, names));
        }
        List<ReviewTurnDto> turns = months.stream()
                .map(m -> new ReviewTurnDto(m.turnNo(), YEAR_MONTH.format(m.monthStart()), m.eventSummary(),
                        eventsByTurn.getOrDefault(m.turnNo(), List.of()),
                        feedByTurn.getOrDefault(m.turnNo(), List.of())))
                .toList();
        List<FormationChangeDto> formationChanges = changes.findAllBySeasonId(id).stream()
                .map(FormationChangeDto::from).toList();
        return new SeasonReviewDto(season.getStatus(), season.getPathLength(), season.getAbandonedTurnNo(),
                Long.toString(season.getSeed()), season.getEngineVersion(), season.getDataSnapshotDate().toString(),
                turns, formationChanges, reveal(season));
    }

    /** The reveal of a finished blind season (the season is FINISHED here: the 409 above comes first); null for a real-name season. */
    private List<AssetRevealDto> reveal(Season season) {
        if (season.getNameMode() != NameMode.BLIND) {
            return null;
        }
        List<RevealedAssetLabelRow> rows = labels.findRevealedAssetLabels(season.getId());
        Map<AssetKey, Position> measured = seasonMeasured(season);
        return rows.stream().sorted(Comparator.comparing(RevealedAssetLabelRow::label))
                .map(r -> AssetRevealDto.from(r, measured.get(new AssetKey(r.market().name(), r.ticker())))).toList();
    }

    /**
     * The season-measured position of the whole pool, by the same rule and the same two reads as the report. The review turn is the
     * report turn: the season's current turn.
     */
    private Map<AssetKey, Position> seasonMeasured(Season season) {
        int t = season.getCurrentTurnNo();
        if (t < 1) {
            return Map.of();
        }
        Map<Long, List<BigDecimal>> returnsByAsset = SeasonPathReturns.byAsset(paths.findTurnFactors(season.getId(), t), t);
        Map<Long, AssetKey> keys = new HashMap<>();
        for (Asset a : assets.findAllById(returnsByAsset.keySet())) {
            keys.put(a.getId(), new AssetKey(a.getMarket().name(), a.getTicker()));
        }
        Map<AssetKey, List<BigDecimal>> poolReturns = new LinkedHashMap<>();
        returnsByAsset.forEach((assetId, list) -> {
            AssetKey key = keys.get(assetId);
            if (key == null) {
                throw new IllegalStateException("복기 원천이 모순이다: 종목을 찾을 수 없다");
            }
            poolReturns.put(key, list);
        });
        return SeasonMeasuredPositions.measure(poolReturns, t);
    }

    /** Turn numbers must run 1..pathLength without a gap; anything else is a contradictory source (common 500). */
    private static void requireContiguous(List<RevealedMonthRow> months, int pathLength) {
        boolean ok = months.size() == pathLength;
        for (int i = 0; ok && i < months.size(); i++) {
            ok = months.get(i).turnNo() == i + 1;
        }
        if (!ok) {
            throw new IllegalStateException("복기 원천이 모순이다: 경로가 1턴부터 끝 턴까지 이어지지 않는다");
        }
    }
}
