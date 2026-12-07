package antlab.season;

import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema.RequiredMode;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

/**
 * 시즌 시작 요청. 초기 자금·요율·시드 같은 설정은 요청에서 받지 않는다(서버 설정이 이긴다).
 * 경로 길이는 선택이며 생략하면 12다. 12·24·60 판정은 경로 출처가 한다(여기서 목록으로 막지 않는다).
 */
@Schema(description = "Initial capital, rates and the seed are not taken from the request (server "
        + "configuration). The 12/24/60 check on pathLength is a server rule\n"
        + "\n"
        + "초기 자금·요율·시드는 요청에서 받지 않는다(서버 설정). pathLength 의 12·24·60 판정은 서버 규칙이다")
public record StartSeasonRequest(
        @Schema(requiredMode = RequiredMode.REQUIRED,
                description = "Risk limit (the maximum drawdown the player accepts): one of -0.10, -0.20, -0.30, "
                        + "-0.40 / 위험 선언(감수할 최대 낙폭): -0.10, -0.20, -0.30, -0.40 중 하나")
        @NotNull @Digits(integer = 1, fraction = 8) @AllowedRiskLimit
        BigDecimal riskLimit,
        @Schema(requiredMode = RequiredMode.REQUIRED)
        @NotNull @Valid
        FormationDto formation,
        @Schema(requiredMode = RequiredMode.NOT_REQUIRED, defaultValue = "12",
                description = "Path length (number of turns): 12, 24 or 60. 12 when omitted / 경로 길이(턴 수) 12, 24, "
                        + "60. 생략하면 12")
        Integer pathLength,
        @Schema(requiredMode = RequiredMode.NOT_REQUIRED,
                description = "Enter this league (only its owner and the owner's agents may). The league fixes the "
                        + "path; pathLength must then be omitted or equal the league's / 이 리그에 참가한다(리그 소유자와 "
                        + "소유자의 에이전트만). 경로는 리그가 정하므로 pathLength 는 생략하거나 리그와 같아야 한다")
        Long leagueId,
        @Schema(requiredMode = RequiredMode.NOT_REQUIRED, defaultValue = "REAL",
                description = "Name mode of the season, fixed at start. BLIND hides the names and codes of individual "
                        + "stocks until the review. Not allowed for an agent or together with leagueId / 시즌의 이름 방식, "
                        + "시작 때 고정. BLIND는 개별 주식의 이름과 코드를 복기까지 가린다. 에이전트나 leagueId와 함께는 쓸 수 없다")
        NameMode nameMode) {

    static final int DEFAULT_PATH_LENGTH = 12;

    /** REAL when omitted. */
    public NameMode nameModeOrDefault() {
        return nameMode == null ? NameMode.REAL : nameMode;
    }

    int pathLengthOrDefault() {
        return pathLength == null ? DEFAULT_PATH_LENGTH : pathLength;
    }
}
