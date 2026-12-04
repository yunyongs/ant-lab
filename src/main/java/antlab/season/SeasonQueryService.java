package antlab.season;

import antlab.account.CashAccount;
import antlab.account.CashAccountRepository;
import antlab.common.error.DomainException;
import antlab.common.error.ErrorCode;
import antlab.league.LeagueEntry;
import antlab.league.LeagueEntryRepository;
import antlab.member.CurrentMember;
import antlab.member.MemberKind;
import antlab.member.MemberRepository;
import antlab.season.label.SeasonAssetNames;
import antlab.season.label.SeasonNameView;
import java.time.Clock;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 시즌 조회 — 읽기 전용. 회원을 만들지 않고, 다른 회원의 시즌은 없는 것과 같게 404 로 답한다. */
@Service
public class SeasonQueryService {

    private final CurrentMember currentMember;
    private final SeasonRepository seasons;
    private final CashAccountRepository accounts;
    private final TurnPriceRepository turnPrices;
    private final TurnRepository turns;
    private final MemberRepository members;
    private final LeagueEntryRepository leagueEntries;
    private final Clock clock;
    private final SeasonAssetNames assetNames;

    public SeasonQueryService(CurrentMember currentMember, SeasonRepository seasons, CashAccountRepository accounts,
            TurnPriceRepository turnPrices, TurnRepository turns, MemberRepository members,
            LeagueEntryRepository leagueEntries, Clock clock, SeasonAssetNames assetNames) {
        this.currentMember = currentMember;
        this.seasons = seasons;
        this.accounts = accounts;
        this.turnPrices = turnPrices;
        this.turns = turns;
        this.members = members;
        this.leagueEntries = leagueEntries;
        this.clock = clock;
        this.assetNames = assetNames;
    }

    @Transactional(readOnly = true)
    public SeasonListDto list() {
        Optional<Long> memberId = currentMember.existingId();
        if (memberId.isEmpty()) {
            return new SeasonListDto(List.of());
        }
        MemberKind kind = kindOf(memberId.get());
        Instant now = clock.instant();
        return new SeasonListDto(seasons.findWithBalanceByMemberId(memberId.get()).stream()
                .map(r -> SeasonDto.from(r.season(), r.balance(), kind, now, r.leagueId(), r.latestTotalValue()))
                .toList());
    }

    @Transactional(readOnly = true)
    public SeasonDto get(Long seasonId) {
        Season season = find(seasonId);
        CashAccount account = accounts.findById(season.getId())
                .orElseThrow(() -> new IllegalStateException("시즌에 현금 계좌가 없다"));
        return SeasonDto.from(season, account.getBalance(), kindOf(season.getMemberId()), clock.instant(),
                leagueEntries.findBySeasonId(season.getId()).map(LeagueEntry::getLeagueId).orElse(null),
                turns.findCurrentTotalValue(season));
    }

    /** One read per request, never per row: the kind decides the derived notStarted flag. */
    private MemberKind kindOf(long memberId) {
        return members.existsByIdAndKind(memberId, MemberKind.AGENT) ? MemberKind.AGENT : MemberKind.HUMAN;
    }

    /** turnNo 를 생략하면 현재 턴. 아직 진행하지 않은 턴은 409. */
    @Transactional(readOnly = true)
    public TurnPricesDto prices(Long seasonId, Integer turnNo) {
        Season season = find(seasonId);
        int turn = turnNo == null ? season.getCurrentTurnNo() : turnNo;
        if (turn > season.getCurrentTurnNo()) {
            throw new DomainException(ErrorCode.TURN_NOT_REACHED, "아직 진행하지 않은 턴이다");
        }
        SeasonNameView names = assetNames.forSeason(season);
        Stream<TurnPriceDto> prices = turnPrices.findBySeasonIdAndTurnNoOrderByAssetIdAsc(season.getId(), turn)
                .stream().map(p -> TurnPriceDto.from(p, names));
        // A blind season is listed by season-scoped id: the order of the real ids would be a clue of its own.
        return new TurnPricesDto(turn, (names.mode() == NameMode.REAL ? prices
                : prices.sorted(Comparator.comparing(TurnPriceDto::assetId))).toList());
    }

    /** The season of the current member; another member's season is the same 404 as a missing one. */
    Season find(Long seasonId) {
        Long memberId = currentMember.existingId()
                .orElseThrow(() -> new DomainException(ErrorCode.NOT_FOUND, "시즌을 찾을 수 없다"));
        return seasons.findByIdAndMemberId(seasonId, memberId)
                .orElseThrow(() -> new DomainException(ErrorCode.NOT_FOUND, "시즌을 찾을 수 없다"));
    }
}
