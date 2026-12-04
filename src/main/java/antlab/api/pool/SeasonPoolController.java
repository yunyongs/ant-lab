package antlab.api.pool;

import antlab.api.error.ApiProblem;
import antlab.season.SeasonPoolDto;
import antlab.season.SeasonPoolService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "pool")
public class SeasonPoolController {

    private static final String PROBLEM = "application/problem+json";

    private final SeasonPoolService pools;

    public SeasonPoolController(SeasonPoolService pools) {
        this.pools = pools;
    }

    @GetMapping(value = "/api/v1/seasons/{seasonId}/pool", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(operationId = "getSeasonPool", summary = "Asset pool of a season / 시즌의 종목 풀",
            description = "Returns the pool of the season's reference date under the season's names, ordered like the "
                    + "season-less pool in a REAL season and by market, group name, position and label in a BLIND "
                    + "season. A season screen uses this route and never the season-less pool. In a BLIND season a masked "
                    + "stock has a label as its name, no ticker and a season-scoped id, and its indicators are rounded to "
                    + "2 decimal places (still sent with 8).\n"
                    + "\n"
                    + "시즌 기준일의 풀을 그 시즌의 이름으로 준다. 실명 시즌은 시즌 없는 풀과 같은 순서, 블라인드 시즌은 시장·그룹 이름·포지션·이름표 "
                    + "순서다. 시즌 화면은 이 경로를 쓰고 시즌 없는 풀은 쓰지 않는다. 블라인드 시즌에서 가린 주식은 이름 자리에 이름표가 있고 코드가 "
                    + "없으며 시즌 범위 번호를 쓰고, 지표는 소수 2자리로 반올림해(8자리로 보낸다) 준다.")
    @ApiResponse(responseCode = "200", description = "Pool of the season / 시즌의 풀")
    @ApiResponse(responseCode = "400", description = "The season number is not a number — INVALID_ARGUMENT / 시즌 "
            + "번호가 숫자가 아니다 — INVALID_ARGUMENT",
            content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ApiProblem.class)))
    @ApiResponse(responseCode = "404", description = "The season does not exist — NOT_FOUND / 시즌이 없다 — NOT_FOUND",
            content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ApiProblem.class)))
    @ApiResponse(responseCode = "409",
            description = "The pool is not ready — POOL_NOT_LOADED (no rows), POOL_NOT_JUDGED (some assets have "
                    + "no judgment)\n"
                    + "\n"
                    + "풀이 준비되지 않았다 — POOL_NOT_LOADED(행 없음), POOL_NOT_JUDGED(판정 빈 종목 있음)",
            content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ApiProblem.class)))
    public SeasonPoolDto pool(@PathVariable Long seasonId) {
        return pools.pool(seasonId);
    }
}
