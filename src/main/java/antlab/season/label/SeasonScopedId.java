package antlab.season.label;

/** The one description of a season-scoped asset id, shared by every schema that carries one (docs/api/openapi.yaml has the same text). */
public final class SeasonScopedId {

    public static final String DESCRIPTION = "Season-scoped asset id: in a REAL season the pool asset id, in a BLIND season a "
            + "per-season id (1,000,000 or more) that only /api/v1/seasons/{seasonId}/pool resolves / 시즌 범위 종목 번호: 실명 "
            + "시즌은 풀 종목 번호, 블라인드 시즌은 시즌마다 다른 번호(1,000,000 이상)이며 /api/v1/seasons/{seasonId}/pool만 풀어 준다";

    private SeasonScopedId() {
    }
}
