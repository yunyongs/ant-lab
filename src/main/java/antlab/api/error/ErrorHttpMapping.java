package antlab.api.error;

import antlab.common.error.ErrorCode;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;

/**
 * {@link ErrorCode} ↔ HTTP 상태. switch 식에 default 를 두지 않아,
 * 코드를 더하면 매핑을 빠뜨릴 수 없다(컴파일 오류).
 */
public final class ErrorHttpMapping {

    private ErrorHttpMapping() {
    }

    public static HttpStatus status(ErrorCode code) {
        return switch (code) {
            case INVALID_ARGUMENT -> HttpStatus.BAD_REQUEST;
            case NOT_FOUND -> HttpStatus.NOT_FOUND;
            case METHOD_NOT_ALLOWED -> HttpStatus.METHOD_NOT_ALLOWED;
            case NOT_ACCEPTABLE -> HttpStatus.NOT_ACCEPTABLE;
            case UNSUPPORTED_MEDIA_TYPE -> HttpStatus.UNSUPPORTED_MEDIA_TYPE;
            case MALFORMED_REQUEST -> HttpStatus.BAD_REQUEST;
            case INTERNAL_ERROR -> HttpStatus.INTERNAL_SERVER_ERROR;
            case POOL_NOT_LOADED -> HttpStatus.CONFLICT;
            case POOL_NOT_JUDGED -> HttpStatus.CONFLICT;
            case PATH_TOO_LONG -> HttpStatus.UNPROCESSABLE_ENTITY;
            case ENGINE_UNAVAILABLE -> HttpStatus.SERVICE_UNAVAILABLE;
            case SEASON_LIMIT -> HttpStatus.CONFLICT;
            case TURN_NOT_REACHED -> HttpStatus.CONFLICT;
            case SEASON_NOT_ACTIVE -> HttpStatus.CONFLICT;
            case SEASON_NOT_FINISHED -> HttpStatus.CONFLICT;
            case TURN_MISMATCH -> HttpStatus.CONFLICT;
            case LEDGER_MISMATCH -> HttpStatus.CONFLICT;
            case LINEUP_MISMATCH -> HttpStatus.CONFLICT;
            case ASSET_NOT_IN_POOL -> HttpStatus.UNPROCESSABLE_ENTITY;
            case SOURCE_NOT_VISIBLE -> HttpStatus.UNPROCESSABLE_ENTITY;
            case INSUFFICIENT_CASH -> HttpStatus.UNPROCESSABLE_ENTITY;
            case INSUFFICIENT_HOLDING -> HttpStatus.UNPROCESSABLE_ENTITY;
            case POSITION_CONFLICT -> HttpStatus.UNPROCESSABLE_ENTITY;
            case POSITION_REQUIRED -> HttpStatus.UNPROCESSABLE_ENTITY;
            case INVALID_FORMATION -> HttpStatus.CONFLICT;
            case EVENT_TIME_CONFLICT -> HttpStatus.CONFLICT;
            case RECONCILIATION_FAILED -> HttpStatus.CONFLICT;
            case SEASON_HALTED -> HttpStatus.CONFLICT;
            case FORBIDDEN -> HttpStatus.FORBIDDEN;
            case EMAIL_TAKEN -> HttpStatus.CONFLICT;
            case UNAUTHENTICATED -> HttpStatus.UNAUTHORIZED;
            case INVALID_CREDENTIALS -> HttpStatus.UNAUTHORIZED;
            case AGENT_RETIRED -> HttpStatus.CONFLICT;
            case DECISION_CONFLICT -> HttpStatus.CONFLICT;
            case DECISION_MISSING -> HttpStatus.CONFLICT;
            case PERSONA_VERSION_CONFLICT -> HttpStatus.CONFLICT;
            case PERSONA_VERSION_STALE -> HttpStatus.CONFLICT;
            case LEAGUE_NOT_SETTLED, LEAGUE_CLOSED, LEAGUE_SEAT_TAKEN, LEAGUE_FULL, LEAGUE_STALE, LEAGUE_OPEN,
                    MEMORY_VERSION_UNKNOWN, MEMORY_DONE, MEMORY_ORDER, MEMORY_NOT_ELIGIBLE, MEMORY_BASE_STALE -> HttpStatus.CONFLICT;
            case MEMORY_LEAK, MEMORY_SCHEMA_INVALID, NAME_MODE_NOT_ALLOWED -> HttpStatus.UNPROCESSABLE_ENTITY;
            case SCORE_PENDING -> HttpStatus.SERVICE_UNAVAILABLE;
            case DETECTION_CONFLICT -> HttpStatus.CONFLICT;
        };
    }

    /** 상태 → 코드. 목록에 없는 4xx 는 INVALID_ARGUMENT, 5xx 는 INTERNAL_ERROR 로 접는다. */
    public static ErrorCode code(HttpStatusCode status) {
        return switch (status.value()) {
            case 401 -> ErrorCode.UNAUTHENTICATED;
            case 403 -> ErrorCode.FORBIDDEN;
            case 404 -> ErrorCode.NOT_FOUND;
            case 405 -> ErrorCode.METHOD_NOT_ALLOWED;
            case 406 -> ErrorCode.NOT_ACCEPTABLE;
            case 415 -> ErrorCode.UNSUPPORTED_MEDIA_TYPE;
            default -> status.is5xxServerError() ? ErrorCode.INTERNAL_ERROR : ErrorCode.INVALID_ARGUMENT;
        };
    }
}
