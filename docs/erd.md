# antlab — 도메인 ERD (v2)

## 1. 머리말

[PLAN.md §5](PLAN.md#5-도메인과-회계-규칙)의 테이블을 컬럼·타입·키·관계·제약까지 그린 논리/물리 설계이다. 이 문서는 PostgreSQL 17 기준 v2이며, v1(MVP 8테이블, MySQL)은 커밋 `ecb10d9`에 있다. DDL(`db/` 아래 SQL)과 검증 쿼리가 이 문서의 표를 그대로 옮겨 쓴다.

이 문서에서 v1·v2는 erd 문서의 판이며 릴리스([PLAN §1.2](PLAN.md#12-릴리스--v01v1v2v3))가 아니다. 단계 이름은 PLAN v3.1에서 바뀌었다(V2 → EXT, V3 → APP, V4 → AI, V5 → OPS, 첫 규칙 집합 V1 → MVP).

**진행 상태:** 이 문서는 한 번에 쓰지 않고 두 번에 나눠 제자리에서 다시 썼다. 두 번 모두 끝났다.

| 기능 | 이 문서에서 하는 일 | 상태 |
|---|---|---|
| P0-03 | 공통 규칙, 전체 관계도, 설계 질문 답, **역사 데이터와 종목 풀** 8개 테이블의 확정 정의서 | 완료 |
| P0-04 | **회원·시즌·피드·대사** 9개(6절)와 **시즌 계좌** 5개(7절) 정의서, 대사 규칙의 v2 이전, v1 계좌 정의를 v2로 바꾸고 부록 삭제 | 완료 |
| SEC-01 | Authentication schema: `member.role` and `refresh_token` (Flyway V4). / 인증 스키마: `member.role`과 `refresh_token`(Flyway V4). | 완료 |
| M1-05 | Collected data: `job_run` and `asset_daily_price` (Flyway V5); the macro tables were a sketch until M1-07. / 수집 데이터: `job_run`과 `asset_daily_price`(Flyway V5), 거시 표는 M1-07까지 스케치. | 완료 |
| M1-07 | Macro series: `series` and `series_observation` (Flyway V12, the number is final at merge) in 10.6. / 거시 시계열: `series`와 `series_observation`(Flyway V12, 번호는 머지 때 확정), 10.6절. | 스키마 완료 |
| M1-08 | ECOS collector rows in the same tables (no schema change): `available_on` is always set, rule C13 (10.6.4), decision D49. / 같은 표에 ECOS 수집기 행(스키마 변경 없음): `available_on`은 항상 채우고, 규칙 C13(10.6.4), 결정 D49. | 완료 |
| MVP-18 | Season score and rating: `season_score` and `rating_history` (Flyway V8, the number is final at merge) in 11. / 시즌 점수와 레이팅: `season_score`와 `rating_history`(Flyway V8, 번호는 머지 때 확정), 11절. | 스키마 완료 |
| AG-04 C1 | Manual same-seed group: `league` and `league_entry` (Flyway V16, the number is final at merge) in 14. / 수동 같은 시드 묶음: `league`와 `league_entry`(Flyway V16, 번호는 머지 때 확정), 14절. | 스키마 완료 |
| AG-04 C2 | League entry, review hold and the column-level UPDATE of `league`: no migration; rules L4–L7 in 14.5. / 리그 참가, 복기 보류, `league`의 열 단위 UPDATE: 마이그레이션 없음, 14.5절 규칙 L4–L7. | 규칙 완료 |
| AG-05 B | Agent memory: `agent_reflection` and `agent_memory` (Flyway V18, the number is final at merge), the memory pin on `season_agent_config`, two `agent_call` kinds and `league.seed_league_id` in 15. / 에이전트 기억: `agent_reflection`과 `agent_memory`(Flyway V18, 번호는 머지 때 확정), `season_agent_config`의 메모리 고정, `agent_call` 종류 둘, `league.seed_league_id`, 15절. | 스키마 완료 |
| M2-06 | Projection: `projection` (Flyway V9, the number is final at merge) in 12. / 예상 분포: `projection`(Flyway V9, 번호는 머지 때 확정), 12절. | 스키마 완료 |
| AG-06 G3 | Detection test: `detection_test` and `detection_metric` (Flyway V20, the number is final at merge) in 16. / 탐지 시험: `detection_test`와 `detection_metric`(Flyway V20, 번호는 머지 때 확정), 16절. | 스키마 완료 |
| AG-06 G1 | Manager score: `manager_score_formula` (seed `s69-v1`, provisional) and `season_manager_parts` (Flyway V21, the number is final at merge) in 17. / 종합 매니저 점수: `manager_score_formula`(씨앗 `s69-v1`, 잠정)와 `season_manager_parts`(Flyway V21, 번호는 머지 때 확정), 17절. | 스키마 완료 |
| INT-01 G | Blind season: `season.name_mode`, `season.label_rule_version`, `season_asset_label`, `ck_asset_id_below_public` and `BLIND` in two exclusion checks (Flyway V22, the number is final at merge) in 18. / 블라인드 시즌: `season.name_mode`, `season.label_rule_version`, `season_asset_label`, `ck_asset_id_below_public`, 두 제외 CHECK의 `BLIND`(Flyway V22, 번호는 머지 때 확정), 18절. | 스키마 완료 |

**정본 규칙:** 타입·키·제약 이름·구분값은 이 문서가 정본이다. [PLAN.md](PLAN.md)나 [SPRING_JPA.md](SPRING_JPA.md)와 어긋나면 이 문서를 따르고, 어긋난 문서를 같은 PR에서 고친다(PLAN §12).

**표기(D10):** 소유자의 ERDCloud 노트 형식을 따른다. 약어: PK(Primary Key, 기본 키), FK(Foreign Key, 외래 키), UK(Unique Key, 유일 키), NN(NOT NULL, 빈 값 불가). 엔티티는 `논리명 (물리명)`, 컬럼은 `타입 물리명 키 "논리명 | NN | 기본값"`. 선에 붙은 기호는 최소(`o` 선택, `|` 필수), 엔티티 쪽 기호는 최대(`|` 1, `{` N)이고, `--`은 식별 관계, `..`은 비식별 관계이다. Mermaid는 선 모양이 키 구성과 맞는지 검사하지 않으므로 표로 따로 확인한다.

**문서 구성:** 2 공통 규칙 → 3 전체 관계도 → 4 설계 질문 답 → 5 역사 데이터와 종목 풀 → 6 회원·시즌·피드·대사 → 7 시즌 계좌 → 8 설계 결정 → 9 하류 기능 약속 → 10 수집 데이터(M1) → 11 시즌 점수와 레이팅(MVP-18) → 12 예상 분포(M2-06) → 13 페르소나 버전(AG-04 B) → 14 리그(AG-04 C) → 15 에이전트 기억(AG-05 B) → 16 탐지 시험(AG-06 G3) → 17 종합 매니저 점수(AG-06 G1) → 18 블라인드 시즌 이름표(INT-01). 부록은 없다 — v1 계좌 정의는 7절로 옮겨 v2로 바꿨고 v1과의 대응은 7.6에 있다.

## 2. 공통 규칙 (PostgreSQL 17)

The rules of this section apply to every confirmed table (22 through P0-04, 23 from SEC-01 / Flyway V4, 25 from M1-05 / Flyway V5, 28 from AG-02 / Flyway V6, 30 from MVP-18 / Flyway V8, 31 from M2-06 / Flyway V9, 33 from M1-07 / Flyway V12, 34 from AG-04 PR B / Flyway V15, 36 from AG-04 PR C1 / Flyway V16). / 이 절의 규칙은 확정 테이블 모두(P0-04까지 22개, SEC-01(Flyway V4)부터 23개, M1-05(Flyway V5)부터 25개, AG-02(Flyway V6)부터 28개, MVP-18(Flyway V8)부터 30개, M2-06(Flyway V9)부터 31개, M1-07(Flyway V12)부터 33개, AG-04 PR B(Flyway V15)부터 34개, AG-04 PR C1(Flyway V16)부터 36개)에 적용된다. 6절·7절의 정의서도 같은 규칙을 쓴다.

- **DB:** PostgreSQL 17, 스키마는 `public` 하나(D21). DB는 `ENCODING 'UTF8'`로 만든다(구체 명령은 DDL 기능의 `db/README.md`).
- **Schema `obs` (OBS-01, Flyway V13):** it holds read-only views for Grafana and adds no table; the 33 tables stay in `public`. Views read `public` tables and never expose prompt or reply text, free-text error details, member credentials or season-path dates (see `db/README.md`). / **`obs` 스키마(OBS-01, Flyway V13):** Grafana용 읽기 전용 뷰만 두며 테이블을 더하지 않는다. 33개 테이블은 `public`에 그대로 있다. 뷰는 `public` 테이블을 읽고 프롬프트·응답 원문, 자유 서술 오류 내용, 회원 인증 정보, 시즌 경로의 날짜를 내보내지 않는다(`db/README.md`).
- **키:** 모든 테이블은 대리 키 `id BIGINT GENERATED ALWAYS AS IDENTITY`를 쓰고 PK 이름은 `pk_{테이블}`이다. 자연 키(적재에 쓰는 코드)는 `UNIQUE`로만 둔다. 예외는 `cash_account`(7.3, PK = `season_id`, 식별 1:1)이다(D12, v1 D6).
- **금액:** `NUMERIC(19,4)`(가격·현금·대금·평가액·원장·환율 수준). 원 단위 정수 CHECK(`col = ROUND(col, 0)`, v1 D1)는 **원화 금액**에만 건다(6절·7절의 테이블, 단 `holding.avg_price`·`execution.realized_pnl`은 소수 4자리를 저장하므로 제외). PostgreSQL `NUMERIC`은 `'NaN'`을 받고 NaN은 자기와 같고 어떤 수보다도 크게 비교되므로, 5·6·7절의 `NUMERIC` 컬럼(금액·비율·대사 값)은 NaN을 거부한다 — 값 CHECK에 `col <> 'NaN'::numeric`을 함께 두고, 값 CHECK가 없는 컬럼은 테이블마다 NaN 전용 CHECK 하나를 둔다(D32). 상한이 있는 `BETWEEN`·`< 1`·`IN` 목록 CHECK는 NaN에서 거짓이라 그대로 둔다. 무한대는 정밀도 지정 `NUMERIC`이 22003으로 거부한다. 5절의 8개 테이블에서 금액은 `asset_position.base_price`(현지 통화라 원 단위 CHECK 없음)와 `base_fx_rate` 둘이다.
- **비율:** 수익률·환율 변화·변동성·최대 낙폭·참여율·z-score·강도처럼 **금액이 아닌 비율은 모두 `NUMERIC(12,8)`** 하나다(D20). 확률만 `NUMERIC(5,4)`, 포메이션 비중은 `SMALLINT`(6.3 `season`)이다. 엔진 메모리에서 비율을 `float64`로 다루는 것은 PLAN §5.2의 "금지의 범위"에 따르며, 저장값은 이 타입이다. 정수 4자리를 넘는 값은 22003으로 거부된다 — 분모가 0에 가까운 계산은 계산 기능이 처리 규칙을 정한다(임의 0 대입·무통보 절단 금지). NaN 거부는 금액과 같다(D32).
- **금지 타입:** `DOUBLE PRECISION`, `REAL`, `FLOAT`를 컬럼 타입으로 쓰지 않는다(금액은 PLAN §5.2, 비율은 저장값을 정확한 소수로 두기 위해).
- **정수:** 작은 수(순위·개월 수·연속 수·강도 단계)는 `SMALLINT`, 수량은 `INTEGER`(7.3), 키는 `BIGINT`.
- **문자열:** 모두 `VARCHAR(n)`. 고정 길이 `CHAR` 타입은 쓰지 않는다 — PostgreSQL의 `CHAR`는 뒤 공백을 채우고 비교에서 무시한다(PostgreSQL 17.11에서 확인). Hibernate `validate`가 `bpchar`를 `varchar`와 다른 타입으로 보고 시작을 거부한다는 부분만 **실행 확인 필요** — MVP. 비교는 DB 기본(결정적) 콜레이션이라 대소문자·뒤 공백을 구분하므로 별도 콜레이션을 지정하지 않는다.
- **UUID:** random identifiers generated by the application use `UUID` (Java `java.util.UUID`), not a string type — only `refresh_token.family_id` (D39). / **UUID:** 앱이 만드는 무작위 식별자는 문자열이 아니라 `UUID`(Java `java.util.UUID`)를 쓴다 — `refresh_token.family_id` 하나다(D39).
- **대소문자 무시 유일성:** 필요한 곳만 `lower(col)` 표현식 UNIQUE 인덱스를 쓴다(`uq_` 접두. 제약이 아니라 인덱스로 존재하므로 `pg_constraint`가 아니라 `pg_indexes`(뷰, 기반 카탈로그 `pg_index`)에 있다). 6.3의 `member.email`에 적용해 v1 동작("`a@x.com` = `A@X.COM`")을 유지한다. 코드값은 대문자 CHECK(`col = UPPER(col)` 또는 목록 CHECK)로 막는다.
- **구분값:** `VARCHAR(n)` + `CHECK (col IN (...))`. PostgreSQL `ENUM` 타입과 코드 테이블은 쓰지 않는다(D8). 값은 대문자 영문과 `_`, 폭은 가장 긴 값. JPA `@Enumerated(EnumType.STRING)`의 enum 상수와 CHECK 목록은 글자 단위로 같아야 한다.
- **날짜·시각:** 달·기준일·상장일 같은 날짜는 `DATE`. 시각(`created_at` 등)은 `TIMESTAMPTZ`(기본값 `now()`, Java `Instant`)이다(D11). DB `timezone = 'Asia/Seoul'`은 표시와 `::date` 변환용이다.
- **감사 컬럼:** 모든 테이블에 `created_at TIMESTAMPTZ NOT NULL DEFAULT now()`. `updated_at`은 가변 엔티티(`member`, `season`, `lineup`, `cash_account`, `holding`, `refresh_token`)에만.
- **외래 키:** 모두 `ON DELETE RESTRICT ON UPDATE RESTRICT`를 DDL에 명시한다. 이유: ① 추가 전용·이력 데이터의 부모가 지워지거나 바뀌며 자식이 따라 사라지면 안 된다. ② `DEFERRABLE`로 선언해도 `RESTRICT`는 즉시 검사한다(`NO ACTION`만 커밋까지 지연된다) — 의도를 정확히 드러낸다. `ON DELETE CASCADE`는 ①의 이유로 쓰지 않는다.
- **FK 인덱스:** PostgreSQL은 FK 컬럼에 인덱스를 자동으로 만들지 않는다. 다른 인덱스·UNIQUE의 **앞 컬럼이 아닌** FK에는 `idx_` 인덱스를 만든다.
- **CHECK:** 모두 컬럼 목록 뒤에 `CONSTRAINT ck_… CHECK (…)` 테이블 제약으로 쓰고 이름을 붙인다(컬럼 CHECK와 위치를 통일). CHECK 식의 결과가 NULL이면 **통과**한다(3값 논리) — NULL을 막는 것은 `NOT NULL`의 일이다.
- **포함 관계 CHECK:** 다른 CHECK에 논리적으로 포함되는 CHECK도 일부러 둔다. 도메인 규칙이 이름 붙은 제약으로 독립해 읽히고, 포함하는 CHECK를 고칠 때 함께 풀리는 실수를 막는 보호막이 된다. 한 행이 CHECK를 여러 개 어기면 PostgreSQL은 NOT NULL 다음에 CHECK를 이름의 알파벳 순으로 검사해 **첫 위반 하나만** 보고한다(PostgreSQL 17.11에서 확인). 검사는 생성 순서가 아니라 제약 이름의 알파벳 순이며 NOT NULL(23502)이 CHECK보다 먼저이다 — 보고된 이름이 원인의 전부라고 가정하지 않는다. 이 문서의 예: `ck_asset_market_currency` ⊇ `ck_asset_market`·`ck_asset_currency`.
- **이름:** 소문자 `snake_case`, 따옴표 없음. 제약·인덱스 이름은 `pk_{t}`, `uq_{t}_{cols}`, `fk_{t}_{부모 또는 컬럼}`, `ck_{t}_{규칙}`, `idx_{t}_{cols}`이며 **63바이트 이하**다(PostgreSQL은 넘는 이름을 NOTICE만 내고 잘라 쓰므로 잘린 이름끼리 충돌할 수 있다). 예약어·함수 이름과 겹치는 컬럼 이름은 피한다(`window` → `window_start`/`window_end`, `position` → `system_position`). `orders`는 `ORDER`가 예약어라 복수형을 유지한다(7.3).
- **숫자 대입:** `NUMERIC(p,s)`에 소수 자리가 더 많은 값을 넣으면 경고 없이 s자리로 반올림되고, 정수 자리가 넘치면 SQLSTATE 22003으로 거부된다(PostgreSQL 17.11에서 확인: 0.5는 0에서 먼 쪽으로 반올림 — 0.123456785 → 0.12345679, −0.123456785 → −0.12345679). 그래서 입력 원본의 소수 거부는 DB에 넣기 전에 코드가 맡는다.
- **노출 구분:** 정의서 코멘트 앞머리에 `[노출]`(시즌 중 화면·피드에 값이 나갈 수 있음), `[복기 전용]`(시즌 종료 전에는 어디에도 나가지 않음 — 날짜·실제 이름·출처·사후 평가), `[내부]`(사용자에게 나가지 않는 키·관리 컬럼)를 붙인다(PLAN §2 안티목표, §4.2·§4.11, SPRING_JPA §4.6). 단서: PK `id`는 화면에 표시하지 않지만 API 식별자로는 SPRING_JPA §4.6의 식별자 허용 목록(`asset.id`·`asset.asset_group_id` …)에 있는 값만 내보낸다 — FK 식별자 열도 태그와 무관하게 허용 목록으로만 내보낸다. 적재 순서가 달 순서인 표(`month_block`·`month_event`, 그리고 `month_block_id` 열이 있는 `asset_month_return`·`fx_month`·`asset_month_attention`)의 id는 내보내지 않는다 — 적재 순서가 날짜 순서인 표의 식별자도 내보내지 않는다.

### v1에서 바뀐 점

이 표와 7.6의 v1 열만 v1(MySQL) 토큰을 적는다.

| 항목 | v1 (`ecb10d9`) | v2 |
|---|---|---|
| 엔진·문자셋 | MySQL 8.4, InnoDB, `utf8mb4` | PostgreSQL 17, `UTF8` |
| 테이블 옵션 | `ENGINE=InnoDB` | 없음 |
| 금액 타입 | `DECIMAL(19,4)` | `NUMERIC(19,4)` |
| 키 생성 | `BIGINT … AUTO_INCREMENT` | `BIGINT GENERATED ALWAYS AS IDENTITY` |
| 시각 | `DATETIME(6)`에 KST 저장 + 서버 `time_zone` 전제 | `TIMESTAMPTZ`(순간을 저장, 시간대 규칙 불필요) |
| 작은 정수 | `TINYINT` | `SMALLINT` |
| 콜레이션 | `utf8mb4_0900_ai_ci`/`utf8mb4_0900_bin` 지정(P0-02 수정안) | 지정 없음 — 기본 비교가 대소문자·뒤 공백을 구분 |
| CHECK 위반·참조 오류 | ERROR 3819, 3813(컬럼 CHECK의 타 컬럼 참조 거부), 3823(CHECK 컬럼의 FK 동작 제한) | SQLSTATE 23514(check_violation), 23503(foreign_key_violation), 23505(unique_violation). 3813·3823 근거는 삭제 |
| 소수 초과 대입 | 경고 Note 1265 후 반올림 | 경고 없이 반올림, 정수 자리 초과는 22003 |
| FK 인덱스 | 자동 생성 | 자동이 아님 — `idx_`를 직접 만든다 |
| CHECK 다중 위반 | 이름 순 첫 하나 보고 | 알파벳 순 첫 하나 보고(PostgreSQL 17.11에서 확인) |

## 3. 전체 관계도

확정 테이블은 3.1에, EXT 이후 스케치 16개와 에이전트 스케치(PLAN v3) 6개는 3.2에 따로 그린다. Each diagram has at most 26 entities, so it stays readable. / 한 그림이 26개 이하라 읽히고, 확정과 스케치가 그림 단위로 구분된다. 같은 엔티티 이름이 여러 그림에 나오는 것은 앵커이다.

### 3.1 확정 테이블

컬럼 없이 이름과 관계선만 그린다(컬럼은 5절·6절·7절). R1–R8은 5절에서, R9–R22는 6절에서, R23–R32는 7절에서 확정한 관계이다. R33–R34 in §6 (SEC-01). / R33–R34는 6절(SEC-01)에서, R37–R39는 11절(MVP-18)에서, R40은 12절(M2-06)에서 확정한 관계이다. 바뀌면 이 그림과 4절 표를 같은 PR에서 고친다. MVP 스케치는 라벨에 "(스케치)"를 붙이며 MVP에서 컬럼을 확정한다.

```mermaid
erDiagram
    ASSET_GROUP["종목 그룹 (asset_group)"]
    ASSET["종목 (asset)"]
    ASSET_POSITION["종목 기준일 (asset_position)"]
    MONTH_BLOCK["월 블록 (month_block)"]
    ASSET_MONTH_RETURN["종목 달 수익률 (asset_month_return)"]
    FX_MONTH["달 환율 변화 (fx_month)"]
    MONTH_EVENT["달 사건 태그 (month_event)"]
    ASSET_MONTH_ATTENTION["종목 달 관심 지수 (asset_month_attention)"]
    MEMBER["회원 (member)"]
    REFRESH_TOKEN["갱신 토큰 (refresh_token)"]
    SEASON["시즌 (season)"]
    SEASON_PATH["시즌 경로 (season_path)"]
    TURN["턴 (turn)"]
    TURN_PRICE["턴 가격 (turn_price)"]
    LINEUP["라인업 (lineup)"]
    FORMATION_CHANGE["포메이션 변경 (formation_change)"]
    TURN_FEED["턴 피드 (turn_feed)"]
    RECONCILIATION_LOG["대사 기록 (reconciliation_log)"]
    CASH_ACCOUNT["현금 계좌 (cash_account)"]
    ORDERS["주문 (orders)"]
    EXECUTION["체결 (execution)"]
    HOLDING["보유 (holding)"]
    CASH_LEDGER["현금 원장 (cash_ledger)"]
    SEASON_SCORE["시즌 점수 (season_score)"]
    PROJECTION["예상 분포 (projection)"]
    RATING_HISTORY["레이팅 이력 (rating_history)"]
    ASSET_GROUP ||..o{ ASSET : "R1 분류한다"
    ASSET ||..o{ ASSET_POSITION : "R2 기준일마다 판정된다"
    ASSET ||..o{ ASSET_MONTH_RETURN : "R3 달마다 수익률을 갖는다"
    MONTH_BLOCK ||..o{ ASSET_MONTH_RETURN : "R4 달의 수익률이다"
    MONTH_BLOCK ||..o{ FX_MONTH : "R5 달의 환율 변화이다"
    MONTH_BLOCK ||..o{ MONTH_EVENT : "R6 달의 사건이다"
    ASSET ||..o{ ASSET_MONTH_ATTENTION : "R7 달마다 관심을 받는다"
    MONTH_BLOCK ||..o{ ASSET_MONTH_ATTENTION : "R8 달의 관심 지수이다"
    MEMBER ||..o{ SEASON : "R9 시즌을 연다"
    SEASON ||..|{ SEASON_PATH : "R10 경로를 갖는다"
    MONTH_BLOCK ||..o{ SEASON_PATH : "R11 턴에 배정된다"
    SEASON ||..o{ TURN : "R12 턴이 쌓인다"
    SEASON ||..o{ TURN_PRICE : "R13 가격이 기록된다"
    ASSET ||..o{ TURN_PRICE : "R14 턴마다 가격을 갖는다"
    SEASON ||..o{ LINEUP : "R15 라인업을 갖는다"
    ASSET ||..o{ LINEUP : "R16 포지션이 선언된다"
    SEASON ||..o{ FORMATION_CHANGE : "R17 전술을 바꾼다"
    SEASON ||..o{ TURN_FEED : "R18 피드를 본다"
    MONTH_EVENT |o..o{ TURN_FEED : "R19 사건 피드가 된다"
    ASSET |o..o{ TURN_FEED : "R20 종목 피드이다"
    ASSET_GROUP |o..o{ TURN_FEED : "R21 그룹 피드이다"
    SEASON ||..o{ RECONCILIATION_LOG : "R22 대사된다"
    SEASON ||--|| CASH_ACCOUNT : "R23 계좌를 가진다"
    SEASON ||..o{ ORDERS : "R24 주문한다"
    ASSET ||..o{ ORDERS : "R25 주문 대상이다"
    FORMATION_CHANGE |o..o{ ORDERS : "R26 변경에 묶인다"
    TURN_FEED |o..o{ ORDERS : "R27 피드에서 출발한다"
    ORDERS ||..o{ EXECUTION : "R28 체결된다"
    SEASON ||..o{ HOLDING : "R29 보유한다"
    ASSET ||..o{ HOLDING : "R30 보유된다"
    CASH_ACCOUNT ||..|{ CASH_LEDGER : "R31 원장에 기록된다"
    ORDERS |o..o{ CASH_LEDGER : "R32 원장을 만든다"
    MEMBER ||..o{ REFRESH_TOKEN : "R33 토큰을 발급받는다"
    REFRESH_TOKEN |o..o| REFRESH_TOKEN : "R34 다음 토큰으로 회전한다"
    SEASON ||--o| SEASON_SCORE : "R37 점수를 받는다"
    SEASON ||..o{ PROJECTION : "R40 예상 분포를 남긴다"
    MEMBER ||..o{ RATING_HISTORY : "R38 레이팅을 갖는다"
    SEASON_SCORE ||..o| RATING_HISTORY : "R39 레이팅을 만든다"
```

R9–R22와 R33–R34의 관계 요약은 6.2에, R23–R32는 7.2에, R37–R39는 11.2에, R40은 12.2에 있다. `projection`은 M2-06(Flyway V9)에서 컬럼과 함께 확정했다 — Confirmed with its columns in M2-06 (Flyway V9). `persona_version` (R43) is confirmed in section 13 (AG-04 PR B, Flyway V15) and is not drawn here. / `persona_version`(R43)은 13절(AG-04 PR B, Flyway V15)에서 확정했고 이 그림에는 그리지 않는다.

### 3.2 EXT 이후 스케치 관계도

이름과 관계선만 있고 정의서는 없다(PLAN §5.1). 앵커(`member`, `season`, `asset`, `lineup`, `turn_feed`)는 이름만 다시 쓴다. **초안 — 확정 단계에 해당 기능이 컬럼을 정한다.**

```mermaid
erDiagram
    MEMBER["회원 (member)"]
    SEASON["시즌 (season)"]
    ASSET["종목 (asset)"]
    LINEUP["라인업 (lineup)"]
    TURN_FEED["턴 피드 (turn_feed)"]
    FEED_MARK["신호 소음 표시 (feed_mark) (스케치)"]
    MEMBER_WALLET["게임 머니 (member_wallet) (스케치)"]
    CASE_STUDY["케이스 (case_study) (스케치)"]
    CASE_CANDIDATE["케이스 후보 (case_candidate) (스케치)"]
    CASE_CANDIDATE_YEAR["후보 연도 (case_candidate_year) (스케치)"]
    CASE_PLAY["케이스 플레이 (case_play) (스케치)"]
    MASTER["대가 (master) (스케치)"]
    MASTER_RULE["대가 원칙 (master_rule) (스케치)"]
    ASSET_FUNDAMENTAL["종목 재무 (asset_fundamental) (스케치)"]
    LINEUP_CHECK["라인업 점검 (lineup_check) (스케치)"]
    THESIS["논제 (thesis) (스케치)"]
    THESIS_VERDICT["논제 판정 (thesis_verdict) (스케치)"]
    MEMBER_ATTRIBUTE["속성 프로필 (member_attribute) (스케치)"]
    HALL_OF_FAME["명예의 전당 (hall_of_fame) (스케치)"]
    TURN_FEED ||..o{ FEED_MARK : "표시된다"
    MEMBER ||..o| MEMBER_WALLET : "게임 머니를 갖는다"
    CASE_STUDY ||..o{ CASE_CANDIDATE : "후보를 갖는다"
    CASE_CANDIDATE ||..o{ CASE_CANDIDATE_YEAR : "연도별 숫자를 갖는다"
    MEMBER ||..o{ CASE_PLAY : "플레이한다"
    CASE_STUDY ||..o{ CASE_PLAY : "플레이된다"
    MASTER ||..o{ MASTER_RULE : "원칙을 갖는다"
    ASSET ||..o{ ASSET_FUNDAMENTAL : "기준일 재무를 갖는다"
    LINEUP ||..o{ LINEUP_CHECK : "점검된다"
    MASTER_RULE ||..o{ LINEUP_CHECK : "기준이 된다"
    SEASON ||..o{ THESIS : "논제를 남긴다"
    ASSET ||..o{ THESIS : "논제 대상이다"
    THESIS ||..o{ THESIS_VERDICT : "판정된다"
    MEMBER ||..o{ MEMBER_ATTRIBUTE : "속성을 쌓는다"
    MEMBER ||..o{ HALL_OF_FAME : "등재된다"
```

| 이름 | 키(초안) | 관계(초안) | 확정 단계 |
|---|---|---|---|
| `feed_mark` | `id`, UNIQUE (`turn_feed_id`) | `turn_feed` 1 : 0..1 — 사용자의 신호/소음 표시 | EXT |
| `member_wallet` | `id`, UNIQUE (`member_id`) | `member` 1 : 0..1 — 게임 머니(시즌 자금과 별개, PLAN §6.6) | EXT |
| `case_study` | `id`, UNIQUE (코드) | `case_candidate`·`case_play`의 부모 — 전환기, 기간, 턴 수 | EXT 데이터, APP 화면 |
| `case_candidate` | `id`, UNIQUE (`case_study_id`, 후보 코드) | `case_study` 1 : 0..N — 가린 이름, 실제 이름, 승자 여부 | EXT 데이터, APP 화면 |
| `case_candidate_year` | `id`, UNIQUE (`case_candidate_id`, 연도) | `case_candidate` 1 : 0..N — 재무·서사·수익률, 출처 | EXT 데이터, APP 화면 |
| `case_play` | `id` | `member` 1 : 0..N, `case_study` 1 : 0..N — 턴별 배분, 선별 점수 | EXT 데이터, APP 화면 |
| `master` | `id`, UNIQUE (코드) | `master_rule`의 부모 — 대가, 요약, 출처 | EXT |
| `master_rule` | `id`, UNIQUE (`master_id`, 규칙 키) | `master` 1 : 0..N — 측정식 또는 질문, 선호 포메이션, 행동 규칙 | EXT |
| `asset_fundamental` | `id`, UNIQUE (`asset_id`, 기준일) | `asset` 1 : 0..N — 종목 × 기준일 재무 | EXT |
| `lineup_check` | `id`, UNIQUE (`lineup_id`, `master_rule_id`) | `lineup` 1 : 0..N, `master_rule` 1 : 0..N — 체크 결과 | EXT |
| `league` | `id` | `league_entry`의 부모 — **확정: 14절(AG-04 PR C1, Flyway V16)**, 수동 같은 시드 묶음. 주 단위 리그 동작은 APP | AG-04 (확정), APP (주간 리그) |
| `league_entry` | PK (`league_id`, `season_id`) | `league` 1 : 0..N, `season` 1 : 0..1 — **확정: 14절** | AG-04 (확정) |
| `thesis` | `id` | `season` 1 : 0..N, `asset` 1 : 0..N — 주장·수치·기한·기록 시각, 수정 불가 | M4 |
| `thesis_verdict` | `id` | `thesis` 1 : 0..N — 판정, 근거, 판정자, 이의 | M4 |
| `member_attribute` | `id`, UNIQUE (`member_id`, 속성 코드) | `member` 1 : 0..N — 속성 × 누적 점수·표본 수 | M4 |
| `hall_of_fame` | `id` | `member` 1 : 0..N — 기둥 또는 종합, 기수, 등재 시점 스냅샷, 공개 동의 | M4 (API), APP (화면) |
| `agent_profile` | `member_id` PK·FK(에이전트 회원만 — FK만으로는 강제되지 않으므로 강제 방식은 AG-02, 예: `orders`의 복합 FK 패턴 D29) | `member` 1 : 0..1 — 소유자, 페르소나 키, 모델 경로·id, 상태 (PLAN §4.16) | AG-02 |
| `season_agent_config` | `season_id` PK·FK | `season` 1 : 0..1 — 시즌 시작 때 한 번 남기는 불변 설정(페르소나 버전·해시, 모델, 온도, 시드, 프롬프트·러너 버전, 메모리 버전) | AG-02 |
| `agent_call` | `id`, UNIQUE (`season_id`, 턴 번호, 시도 번호, 호출 종류) | `season` 1 : 0..N — 요청·응답 원문, 파싱 결과, 거부 목록, 실제 모델, 토큰, 비용(`NUMERIC`), 지연. 불변·추가 전용(기록 재생의 재료) | AG-02 |
| `agent_memory` | PK (`member_id`, `version`) | `member` 1 : 0..N — 운용 노트의 불변 버전, 출처 복기 — **확정: 15절(AG-05 PR B, Flyway V18)**. 시즌 복기는 `agent_reflection`(15절)에 따로 둔다 | AG-05 (확정) |
| `detection_test`·`detection_metric` | `id`; PK (`test_id`, `metric`) | 시험(모델 × 판 × 표본 층 × 창) 1 : 1..N 지표 — **확정: 16절(AG-06 G3, Flyway V20)**. 보고 전용. 스케치의 달별 결과 `detection_result`는 두지 않는다(AG-01의 git 무시 파일에만 남는다) | AG-01 (파일), AG-06 (확정) |

에이전트 펀드 매니저(PLAN v3, §4.16)의 스케치는 따로 그린다. 앵커는 `member`와 `season` 둘이다. **초안 — AG-02 이후 확정 단계에 해당 기능이 컬럼을 정한다.**

```mermaid
erDiagram
    MEMBER["회원 (member)"]
    SEASON["시즌 (season)"]
    AGENT_PROFILE["에이전트 프로필 (agent_profile) (스케치)"]
    SEASON_AGENT_CONFIG["시즌 에이전트 설정 (season_agent_config) (스케치)"]
    AGENT_CALL["에이전트 호출 (agent_call) (스케치)"]
    AGENT_MEMORY["에이전트 메모리 (agent_memory) (15절에서 확정)"]
    DETECTION_TEST["탐지 시험 (detection_test) (16절에서 확정)"]
    DETECTION_METRIC["탐지 시험 지표 (detection_metric) (16절에서 확정)"]
    MEMBER ||..o| AGENT_PROFILE : "에이전트이면 프로필을 갖는다 (kind = AGENT)"
    SEASON ||..o| SEASON_AGENT_CONFIG : "에이전트 시즌이면 설정을 남긴다"
    SEASON ||..o{ AGENT_CALL : "호출을 기록한다"
    MEMBER ||..o{ AGENT_MEMORY : "메모리를 쌓는다"
    DETECTION_TEST ||--|{ DETECTION_METRIC : "지표 다섯을 갖는다"
```

위 표의 에이전트 6개 행(`agent_profile` ~ `detection_test`·`detection_metric`)이 이 그림의 정의다. 탐지 시험은 모델 id로 값을 맞춰 읽으므로 `season_agent_config`와 선을 긋지 않는다(16.2). 종목 가명 매핑 테이블은 두지 않는다 — 에이전트도 감독 모드에서 사람과 같은 실명을 본다(PLAN §4.16).

테이블이 아닌 컬럼 스케치 셋: `season.mode`(감독/전망, M4), `season.style_master_id`(선택, FK → `master.id`, EXT), `member.kind`(`HUMAN`/`AGENT`, AG-02 — 에이전트 펀드 매니저도 `member`의 한 종류라 `season.member_id` 이하 하류 테이블이 그대로다; 사람만 `email`·`password`를 가지므로 두 컬럼이 NULL 허용으로 바뀌고 CHECK 둘이 붙는다: `kind IN ('HUMAN','AGENT')`, `(kind = 'HUMAN' AND email IS NOT NULL AND password IS NOT NULL) OR (kind = 'AGENT' AND email IS NULL AND password IS NULL)`. 이름은 AG-02에서 6.4 규칙(`ck_member_…`)으로 정한다. PLAN v3). 셋 다 `season`·`member`의 정의서(6.3)에는 넣지 않고 해당 단계가 `ALTER TABLE`로 더한다. `orders.source`에 `AGENT`를 넣지 않는다 — 주문의 출발점과 주체는 다른 축이다(8절 "MVP에서 다시 볼 것").

## 4. 설계 질문 답

PLAN §5.3의 질문 1–7과 Phase 0 기능 표의 질문 Q8–Q13에 대한 답이다. "반영 위치"는 답이 구체화되는 곳이다.

| # | 답 | 반영 위치 | 바뀐 점 |
|---|---|---|---|
| 1 | `cash_account`의 PK = `season_id`(식별 1:1). `member` 1 : `season` 0..N. "진행 중 최대 3개"는 행 집합 규칙이라 서비스 검증이 맡는다(**P0-30 구현:** `FINISHED`가 아닌 시즌 수 — `ABANDONING` 포함 — 를 `member` 행 잠금 아래에서 센다) | 7.3 `cash_account`, 6.3 `season`, 6.5 서비스 규칙 | — |
| 2 | `season_path`는 시즌 시작 때 전부 저장하고 `UNIQUE (season_id, turn_no)`. 시즌에 시드·엔진 버전·데이터 스냅샷 날짜(PLAN §4.2)와 **기준일**(어느 `asset_position` 스냅샷을 쓰는지)을 둔다 | 6.3 `season`·`season_path`, 검증 규칙 S1·S2 | 기준일 컬럼 추가(D14에서 생김). `base_date`는 FK 대상이 없어 검증 규칙 S2가 본다 |
| 3 | 원화 단일 계좌, 체결 시 환산. 수익률은 현지 통화(`asset_month_return`), 환율 변화는 `fx_month`, 원화 가격은 `turn_price`를 만들 때 결합한다 | 5.3 `asset_month_return`·`fx_month`, 6.3 `turn_price` | — |
| 4 | `projection`은 시즌 시작·종료 시점 것만 저장한다. Phase 0은 스케치, M2-06에서 확정. Answered (M2-06): only START and END are stored; the current team's projection is computed on request. / 답(M2-06): START와 END만 저장하고, 현재 팀의 예상 분포는 요청 때 계산한다. | 3.1, 12절 | `projection` 확정(Flyway V9) |
| 5 | 축 4개의 방향·강도와 국면 확률 4개는 `month_block` 컬럼(NULL 허용), 지표 14개 변환값은 MVP 데이터 준비 때 컬럼 vs JSONB를 정한다(PLAN §5.3 질문 5 현재 문구와 같음). Decided (M2-08): the regime label is a column and the 14 transformed values are one JSONB column. / 결정(M2-08): 국면 라벨도 컬럼, 지표 14개 변환값은 JSONB 열 하나. | 5.3 `month_block` | `regime_label`·`indicator_z` 추가(Flyway V11) |
| 6 | `lineup`(보유 구간마다 한 행, 끝 턴 NULL = 보유 중). **같은 종목의 열린 구간 1개는 부분 유일 인덱스**(`CREATE UNIQUE INDEX … ON lineup (season_id, asset_id) WHERE end_turn IS NULL`)로 DDL이 막고, 나머지 겹침(열린 구간과 닫힌 구간, 닫힌 구간끼리)은 검증 쿼리가 본다 | 6.3 `lineup`, 대사 규칙 17·18 | 대사 → **DDL 강제**로 바뀜(문법 제한이 없어지고 PostgreSQL 부분 인덱스를 쓸 수 있게 됨). 구간은 반열림이고, 부분 인덱스는 FK 인덱스를 겸하지 못해 전체 인덱스 `idx_lineup_season_asset`를 따로 둔다(D26). 규칙 18이 열린 구간을 포함하도록 넓어짐 |
| 7 | `season`에 시작 4개 + 현재 4개(`SMALLINT`), 합 100·범위 0–100·골키퍼 ≥ 1 CHECK를 시작·현재 각각, `formation_change` 이력. 현재 = 마지막 변경의 이후 값은 대사 항목 | 6.3 `season`·`formation_change`, 대사 규칙 15 | 비중 타입이 `SMALLINT`로 정해짐(v1에서 바뀐 점 참고). 범위 CHECK 2개 추가 — 합 100만으로는 −10·110을 못 막는다 |
| Q8 | 기준일 가격(현지 통화)·기준일 환율은 `asset_position`에 둔다. 0턴 원화 가격 = round(`base_price` × `base_fx_rate`), t턴 가격 = round(0턴 원화 가격 × Π(1+r현지)(1+r환율)) — PLAN §5.2 문자 그대로(누적 곱은 정확한 소수로 두고 가격마다 반올림은 한 번) | 5.3 `asset_position`, 6.3 `turn_price`, 대사 규칙 12 | 위치 확정, 공식은 PLAN §5.2 |
| Q9 | `CHECK (path_length > 0)`, 길이 목록은 서비스 규칙(Phase 0 SQL은 10, Phase 0 API는 12·24·60, 120은 전체 적재 뒤 MVP) | 6.3 `season` | — |
| Q10 | `turn_feed`에 템플릿 id + 변수 값 + 렌더된 문장을 저장한다. 템플릿은 `feed/` 파일이고 id는 바꾸지 않는다 | 6.3 `turn_feed` | 변수 값은 JSONB(D27) |
| Q11 | `asset`이 그룹 하나를 FK로 가지고(`asset_group_id`), 시장은 `asset.market`. 다대다(테마)는 EXT 매핑 테이블 | 5.3 `asset_group`·`asset` | — |
| Q12 | 시가총액 **시장 내 순위**를 `asset_position.market_cap_rank`에 둔다(표본은 손으로 채움, ETF는 NULL) | 5.3 `asset_position` | `asset` → `asset_position`(기준일 값이므로) |
| Q13 | `orders`에 `turn_no` | 7.3 `orders` | — |

## 5. 역사 데이터와 종목 풀

PLAN §5.1의 "종목 풀"(`asset_group`, `asset`, `asset_position`)과 "역사 데이터"(`month_block`, `asset_month_return`, `fx_month`, `month_event`, `asset_month_attention`) 8개 테이블을 확정한다. 모두 **적재 전용**이다 — 게임(시즌)은 읽기만 한다. Load-side writes are INSERT and three UPDATEs: the position verdicts of `asset_position` (P0-10), `month_block.events_reviewed` from FALSE to TRUE (P0-09, never reverted) and, new in M2-08, the regime columns of `month_block` (axes, probabilities, `regime_label`, `indicator_z`), which the regime label job fills from NULL, once. / 적재 쪽 쓰기는 INSERT와 세 가지 UPDATE뿐이다 — `asset_position` 판정을 채우는 한 번(P0-10), `month_block.events_reviewed`를 FALSE에서 TRUE로만 바꾸는 한 번(P0-09, 되돌리지 않는다), 그리고 국면 라벨 잡(M2-08)이 `month_block`의 국면 열(축, 확률, `regime_label`, `indicator_z`)을 NULL에서 한 번 채우는 것. 시즌이 참조한 뒤의 정정 정책은 MVP 데이터 준비에서 정한다 — 지난 시즌의 금액·피드는 `turn_price`·`turn_feed` 스냅샷이 정본이라 역사 행 정정에 바뀌지 않는다. 6절의 시즌 영역 테이블이 이 8개를 FK로 가리킨다.

### 5.1 관계도

```mermaid
erDiagram
    ASSET_GROUP["종목 그룹 (asset_group)"] {
        BIGINT id PK "그룹번호 | NN | IDENTITY"
        VARCHAR(30) code UK "그룹코드 | NN"
        VARCHAR(50) name "그룹명 | NN"
        VARCHAR(11) kind "그룹 구분 | NN"
        TIMESTAMPTZ created_at "생성일시 | NN | now()"
    }
    ASSET["종목 (asset)"] {
        BIGINT id PK "종목번호 | NN | IDENTITY"
        VARCHAR(2) market UK "시장 | NN"
        VARCHAR(12) ticker UK "종목코드 | NN"
        VARCHAR(100) name "종목명 | NN"
        VARCHAR(5) asset_type "종목 유형 | NN"
        VARCHAR(3) currency "거래 통화 | NN"
        BIGINT asset_group_id FK "그룹번호 | NN"
        DATE listed_on "상장일 | NN"
        VARCHAR(5) return_basis "수익률 기준 | NN"
        VARCHAR(100) proxy_index_name "대체 지수명 | NULL"
        TIMESTAMPTZ created_at "생성일시 | NN | now()"
    }
    ASSET_POSITION["종목 기준일 (asset_position)"] {
        BIGINT id PK "기준일 종목번호 | NN | IDENTITY"
        BIGINT asset_id FK "종목번호 | NN"
        DATE base_date "기준일 | NN"
        NUMERIC(19,4) base_price "기준일 가격 (현지 통화) | NN"
        NUMERIC(19,4) base_fx_rate "기준일 환율 | NN"
        SMALLINT market_cap_rank "시가총액 순위 (시장 내) | NULL"
        DATE window_start "판정 창 첫 달 | NULL"
        DATE window_end "판정 창 마지막 달 | NULL"
        SMALLINT months_used "사용한 달 수 | NULL"
        NUMERIC(12,8) up_participation "상승장 참여율 | NULL"
        NUMERIC(12,8) down_participation "하락장 참여율 | NULL"
        NUMERIC(12,8) volatility "변동성 | NULL"
        NUMERIC(12,8) max_drawdown "최대 낙폭 | NULL"
        VARCHAR(17) system_position "시스템 판정 포지션 | NULL"
        TIMESTAMPTZ created_at "생성일시 | NN | now()"
    }
    MONTH_BLOCK["월 블록 (month_block)"] {
        BIGINT id PK "월 블록번호 | NN | IDENTITY"
        DATE month_start UK "월 시작일 | NN"
        VARCHAR(7) rate_dir "금리 방향 | NULL"
        VARCHAR(7) growth_dir "성장 방향 | NULL"
        VARCHAR(7) fx_dir "환율 방향 | NULL"
        VARCHAR(7) sentiment_dir "심리 방향 | NULL"
        NUMERIC(12,8) rate_strength "금리 강도 | NULL"
        NUMERIC(12,8) growth_strength "성장 강도 | NULL"
        NUMERIC(12,8) fx_strength "환율 강도 | NULL"
        NUMERIC(12,8) sentiment_strength "심리 강도 | NULL"
        NUMERIC(5,4) prob_p1 "침체 확률 | NULL"
        NUMERIC(5,4) prob_p2 "골디락스 확률 | NULL"
        NUMERIC(5,4) prob_p3 "리플레이션 확률 | NULL"
        NUMERIC(5,4) prob_p4 "스태그플레이션 확률 | NULL"
        VARCHAR(200) event_summary "사건 요약 | NULL"
        BOOLEAN events_reviewed "사건 태그 편집 완료 | NN | FALSE"
        TIMESTAMPTZ created_at "생성일시 | NN | now()"
    }
    ASSET_MONTH_RETURN["종목 달 수익률 (asset_month_return)"] {
        BIGINT id PK "수익률번호 | NN | IDENTITY"
        BIGINT asset_id FK "종목번호 | NN"
        BIGINT month_block_id FK "월 블록번호 | NN"
        NUMERIC(12,8) local_return "현지 통화 월 수익률 | NN"
        VARCHAR(11) return_kind "수익률 종류 | NN | ACTUAL"
        TIMESTAMPTZ created_at "생성일시 | NN | now()"
    }
    FX_MONTH["달 환율 변화 (fx_month)"] {
        BIGINT id PK "환율번호 | NN | IDENTITY"
        BIGINT month_block_id FK "월 블록번호 | NN"
        VARCHAR(3) currency "통화 | NN"
        NUMERIC(12,8) fx_change "환율 변화율 | NN"
        TIMESTAMPTZ created_at "생성일시 | NN | now()"
    }
    MONTH_EVENT["달 사건 태그 (month_event)"] {
        BIGINT id PK "사건번호 | NN | IDENTITY"
        VARCHAR(40) event_key UK "사건 키 | NN"
        BIGINT month_block_id FK "월 블록번호 | NN"
        VARCHAR(12) category "범주 | NN"
        VARCHAR(30) event_type "사건 유형 | NN"
        VARCHAR(7) phase "단계 | NN"
        VARCHAR(20) outcome "결과 | NULL"
        VARCHAR(4) direction "방향 | NULL"
        SMALLINT strength "강도 단계 | NN"
        NUMERIC(12,8) reaction_change "반응 변화율 | NULL"
        VARCHAR(100) title "실제 이름 | NN"
        VARCHAR(500) source "출처 | NN"
        VARCHAR(300) hindsight "사후 평가 | NULL"
        TIMESTAMPTZ created_at "생성일시 | NN | now()"
    }
    ASSET_MONTH_ATTENTION["종목 달 관심 지수 (asset_month_attention)"] {
        BIGINT id PK "관심번호 | NN | IDENTITY"
        BIGINT asset_id FK "종목번호 | NN"
        BIGINT month_block_id FK "월 블록번호 | NN"
        SMALLINT window_months "z-score 창 달 수 | NN"
        NUMERIC(12,8) attention_z "수익률 크기 z-score | NULL"
        SMALLINT streak "연속 방향 달 수 | NN"
        NUMERIC(12,8) attention_index "관심 지수 | NULL"
        TIMESTAMPTZ created_at "생성일시 | NN | now()"
    }
    ASSET_GROUP ||..o{ ASSET : "R1 분류한다"
    ASSET ||..o{ ASSET_POSITION : "R2 기준일마다 판정된다"
    ASSET ||..o{ ASSET_MONTH_RETURN : "R3 달마다 수익률을 갖는다"
    MONTH_BLOCK ||..o{ ASSET_MONTH_RETURN : "R4 달의 수익률이다"
    MONTH_BLOCK ||..o{ FX_MONTH : "R5 달의 환율 변화이다"
    MONTH_BLOCK ||..o{ MONTH_EVENT : "R6 달의 사건이다"
    ASSET ||..o{ ASSET_MONTH_ATTENTION : "R7 달마다 관심을 받는다"
    MONTH_BLOCK ||..o{ ASSET_MONTH_ATTENTION : "R8 달의 관심 지수이다"
```

### 5.2 관계 요약

모두 비식별 `..`이다 — 자식의 PK가 대리 키 `id`라서 부모 키를 PK에 넣지 않는다(v1 D6의 방침). 자식의 UNIQUE가 (부모, 부모) 쌍의 중복을 막는다.

| # | 부모 → 자식 | 카디널리티 | 선 | 근거 |
|---|---|---|---|---|
| R1 | `asset_group` → `asset` | 1 : 0..N | 비식별 `..` | 종목은 그룹 하나에 속한다(Q11). 그룹은 시장을 가로지른다 |
| R2 | `asset` → `asset_position` | 1 : 0..N | 비식별 `..` | 종목 × 기준일. 한 종목이 여러 기준일의 풀에 들 수 있다 |
| R3 | `asset` → `asset_month_return` | 1 : 0..N | 비식별 `..` | 종목 × 달 |
| R4 | `month_block` → `asset_month_return` | 1 : 0..N | 비식별 `..` | "빈 칸 0"은 검증 규칙 H3 |
| R5 | `month_block` → `fx_month` | 1 : 0..N | 비식별 `..` | 달마다 USD 1행은 검증 규칙 H4 |
| R6 | `month_block` → `month_event` | 1 : 0..N | 비식별 `..` | 0건 = 사건 없음(`events_reviewed`가 `TRUE`일 때) |
| R7 | `asset` → `asset_month_attention` | 1 : 0..N | 비식별 `..` | 종목 × 달 |
| R8 | `month_block` → `asset_month_attention` | 1 : 0..N | 비식별 `..` | |

### 5.3 엔티티 정의서

노출 구분(`[노출]`/`[복기 전용]`/`[내부]`)은 코멘트 앞머리에 붙는다. 같은 컬럼이 값에 따라 노출되는 경우(예: 가격이 0턴 가격으로 나감)는 `[노출]` 뒤에 쓰임을 적는다. 시각 `created_at`은 8개 모두 `TIMESTAMPTZ`, NN, 기본값 `now()`, `[내부]`이다.

#### 종목 그룹 (asset_group)

| 키 | 논리명 | 물리명 | 타입 | NULL | 기본값 | 코멘트 |
| --- | --- | --- | --- | --- | --- | --- |
| PK | 그룹번호 | id | BIGINT | NN | IDENTITY | `[내부]` `pk_asset_group` |
| UK | 그룹코드 | code | VARCHAR(30) | NN | | `[내부]` `uq_asset_group_code`. 적재 자연 키(예: `SEMICONDUCTOR`, `BOND_LONG`, `GOLD`, `USD`, `EQUITY_INDEX`). `ck_asset_group_code_format`: `code ~ '^[A-Z][A-Z0-9_]*$'` |
| | 그룹명 | name | VARCHAR(50) | NN | | `[노출]` 표시 이름("반도체"). "확대" 피드 문장에 들어간다(PLAN §4.13) — 연도·날짜·풀 밖 고유명사 금지(P0-13 검사 대상) |
| | 그룹 구분 | kind | VARCHAR(11) | NN | | `[노출]` `ck_asset_group_kind`: `kind IN ('SECTOR','ASSET_CLASS')` — 업종 vs 자산군(주식 지수·채권·금·달러·현금성) |
| | 생성일시 | created_at | TIMESTAMPTZ | NN | now() | `[내부]` |

- 시장(국내·미국)은 그룹이 아니라 `asset.market`이다(Q11). 그룹은 시장을 가로지른다(국내 반도체 + 미국 반도체 = `SEMICONDUCTOR`). 시장별 그룹 관심 지수가 필요하면 조회에서 `market`으로 나눈다.
- 다대다(테마)는 EXT 매핑 테이블로 푼다. 이번 스케치에는 넣지 않는다(PLAN §5.1에 없음).

#### 종목 (asset)

| 키 | 논리명 | 물리명 | 타입 | NULL | 기본값 | 코멘트 |
| --- | --- | --- | --- | --- | --- | --- |
| PK | 종목번호 | id | BIGINT | NN | IDENTITY | `[내부]` `pk_asset`. `ck_asset_id_below_public`: `id < 1000000` (V22) — season-local asset ids of blind seasons start at 1,000,000, so the two never meet. / 블라인드 시즌의 시즌별 종목 번호는 1,000,000부터라 서로 겹치지 않는다. |
| UK | 시장 | market | VARCHAR(2) | NN | | `[노출]` `uq_asset_market_ticker (market, ticker)`의 앞 컬럼. `ck_asset_market`: `market IN ('KR','US')`. 국가 시장 — 거래소 구분은 MVP에 필요 없다(수수료·세금·통화가 국가 단위, PLAN §4.6·§9) |
| UK | 종목코드 | ticker | VARCHAR(12) | NN | | `[노출]` 적재 자연 키(`market`과 함께 UNIQUE). `ck_asset_ticker_upper`: `ticker = UPPER(ticker)` — 대소문자만 다른 중복을 막는다(PostgreSQL 비교는 대소문자를 구분). 예 `005930`, `069500`, `AAPL`, `BRK.B`. 숫자 전용 CHECK는 없다(영문이 섞인 코드가 있음) |
| | 종목명 | name | VARCHAR(100) | NN | | `[노출]` 종목 풀의 이름은 피드에 나와도 된다(PLAN §4.13이 금지하는 것은 "종목 풀의 이름 외의 고유명사") |
| | 종목 유형 | asset_type | VARCHAR(5) | NN | | `[노출]` `ck_asset_asset_type`: `asset_type IN ('STOCK','ETF')` — 국내 주식·국내 ETF·미국 주식·미국 ETF를 `market` × `asset_type`으로 구분 |
| | 거래 통화 | currency | VARCHAR(3) | NN | | `[내부]` `ck_asset_currency`: `currency IN ('KRW','USD')`. `ck_asset_market_currency`: `market`과 `currency`의 짝(KR-KRW, US-USD). **의도적 중복** — `market`에서 `currency`가 정해지는 함수 종속(3NF 위반)을 CHECK로 묶어 두고, `fx_month.currency`와 바로 조인한다 |
| FK | 그룹번호 | asset_group_id | BIGINT | NN | | `[노출]` (그룹 이름으로) → asset_group.id (R1). `fk_asset_asset_group`, `idx_asset_asset_group` |
| | 상장일 | listed_on | DATE | NN | | `[복기 전용]` 실제 날짜라 시즌 중에는 나가지 않는다. 쓰임: 풀 선정(MVP 개별 주식은 2007-01 이전 상장만 — PLAN §4.7, DDL로 강제하지 않는다)과 검증 규칙 H7의 상장월 경계 |
| | 수익률 기준 | return_basis | VARCHAR(5) | NN | | `[노출]` `ck_asset_return_basis`: `return_basis IN ('PRICE','TOTAL')` — MVP 국내는 가격 수익률, 미국은 총수익률(PLAN §4.6). 성적표의 "국내 종목은 배당 제외" 공개 문구의 근거. `market`과의 짝(KR → `PRICE`, US → `TOTAL`)은 **의도적 중복**이며 국내 총수익률 도입(M1 배당 파이프라인) 때 풀리므로 CHECK가 아니라 검증 규칙 H7이 본다 |
| | 대체 지수명 | proxy_index_name | VARCHAR(100) | NULL | | `[노출]` 실제 수익률이 없는 달(상장 전, 출처에 시세가 없는 달, 그런 달의 다음 달)을 채우는 대체 지수의 일반 이름(PLAN §4.7). ETF와 개별 주식 모두 가질 수 있고 대체 달이 하나라도 있는 종목에서만 채운다. 이름만 담는다 — 달마다 어느 시계열을 썼는지는 `db/full/proxy_map.csv`와 `lineage.csv`가 정본이다(D-7, 새 테이블 없음). Phase 0에서는 `ck_asset_proxy_etf`(`proxy_index_name IS NULL OR asset_type = 'ETF'`)가 ETF로 제한했고 MVP-03(Flyway `V17`)이 이 제약을 지웠다(§9 MVP) |
| | 생성일시 | created_at | TIMESTAMPTZ | NN | now() | `[내부]` |

- **기준일은 `asset`에 두지 않는다.** 풀은 연 1회 갱신되고(PLAN §7) 같은 종목이 여러 기준일의 풀에 들 수 있으므로, 기준일은 "종목 × 기준일" 행(`asset_position`)의 키이다. 기준일 시점의 풀 구성 = 그 기준일의 `asset_position` 행 집합(D14).
- PLAN §5.1 종목 풀 행의 "상장일·통화·대체 지수는 `asset`, 기준일 속성은 `asset_position`"과 일치한다.

#### 종목 기준일 (asset_position)

| 키 | 논리명 | 물리명 | 타입 | NULL | 기본값 | 코멘트 |
| --- | --- | --- | --- | --- | --- | --- |
| PK | 기준일 종목번호 | id | BIGINT | NN | IDENTITY | `[내부]` `pk_asset_position` |
| FK | 종목번호 | asset_id | BIGINT | NN | | `[내부]` → asset.id (R2). `fk_asset_position_asset`. `uq_asset_position_asset_base_date (asset_id, base_date)`의 앞 컬럼이라 FK 인덱스를 겸한다 |
| | 기준일 | base_date | DATE | NN | | `[내부]` 매년 1월 첫 거래일(PLAN §7). `idx_asset_position_base_date (base_date)` — 기준일의 풀 전체 조회 |
| | 기준일 가격 | base_price | NUMERIC(19,4) | NN | | `[노출]` (0턴 가격으로) 기준일 실제 종가, **현지 통화**(Q8). `ck_asset_position_base_price`: `base_price > 0 AND base_price <> 'NaN'::numeric`. 원 단위 CHECK는 없다(달러 가격은 센트 단위) |
| | 기준일 환율 | base_fx_rate | NUMERIC(19,4) | NN | | `[내부]` 기준일 환율(현지 통화 1단위당 원). KRW 종목은 1. `ck_asset_position_base_fx_rate`: `base_fx_rate > 0 AND base_fx_rate <> 'NaN'::numeric`. 같은 기준일·통화의 행끼리 같아야 한다는 규칙은 DDL로 못 막는다 → 검증 규칙 H1 |
| | 시가총액 순위 | market_cap_rank | SMALLINT | NULL | | `[내부]` 기준일 시가총액의 **시장 내** 순위(Q12). **포지션 판정에는 쓰지 않는다**(PLAN §4.10, 2026-11-08 — D15) — 화면 참고 정보이고 표본에서는 비어 있어도 된다. ETF는 NULL. `ck_asset_position_market_cap_rank`: `market_cap_rank IS NULL OR market_cap_rank > 0` |
| | 판정 창 첫 달 | window_start | DATE | NULL | | `[내부]` 판정에 쓴 창의 첫 달(달의 1일) = `window_end` − 35개월. 달력 경계이며 데이터가 없는 달도 창에 속한다(D35) |
| | 판정 창 마지막 달 | window_end | DATE | NULL | | `[내부]` 판정 창의 마지막 달(달의 1일). `ck_asset_position_window`: `window_start <= window_end AND window_end < date_trunc('month', base_date::timestamp)::date` — 마지막 달이 기준일이 속한 달보다 앞이어야 한다(기준일 달의 수익률은 기준일 이후 정보를 포함하므로 사후 정보 배제, PLAN §4.5). `::timestamp` 캐스트는 시간대에 따라 결과가 달라지는 `timestamptz` 오버로드 대신 IMMUTABLE 오버로드를 고르게 한다. 기준일 바로 전 달인지는 CHECK가 아니라 검증 규칙 H2가 본다. `ck_asset_position_window_month_start`: 두 값 모두 달의 1일. 판정이 채운 값은 기준일이 속한 달 − 1개월이다(D35) |
| | 사용한 달 수 | months_used | SMALLINT | NULL | | `[내부]` 창 안에서 종목 수익률과 시장 수익률이 둘 다 있는 달 수(창은 달력 36개월, 수익률이 없는 달은 세지 않는다 — D35). 24 미만이거나 오른 달·빠진 달이 5 미만이면 판정하지 않는다(8컬럼 NULL). `ck_asset_position_months_used`: `months_used > 0` |
| | 상승장 참여율 | up_participation | NUMERIC(12,8) | NULL | | `[노출]` 시장이 오른 달(r시장 ≥ +1%, 경계 포함)의 종목 평균 수익률 ÷ 시장 평균 수익률(같은 달 집합이라 합의 비와 같은 값이고, 분자를 소수 40자리로 올려 한 번 나눈 뒤 소수 8자리로 한 번 반올림). **시장 = PLAN §6.1 시장 지수의 Phase 0 대용 — 국내 `069500` 50% + 미국 `SPY` 50%, 원화, 매달 50/50**(MVP 데이터 준비가 실제 지수 시리즈로 바꾼다, D35). **원화 기준** — 미국 종목은 (1+r현지)(1+r환율) − 1로 계산한다(PLAN §4.10 "시장 지수, 원화"). `ck_asset_position_participation_not_nan`: `up_participation <> 'NaN'::numeric AND down_participation <> 'NaN'::numeric`(NULL 통과, D32) |
| | 하락장 참여율 | down_participation | NUMERIC(12,8) | NULL | | `[노출]` 시장이 빠진 달(r시장 ≤ −1%, 경계 포함)에 같은 방식으로 계산한다. 음수는 시장이 빠질 때 올랐다는 뜻이고 그대로 저장한다(NaN은 위 CHECK, D35) |
| | 변동성 | volatility | NUMERIC(12,8) | NULL | | `[노출]` 월 수익률의 표본 표준편차(`stddev_samp`, n − 1, 원화 기준, 월 단위, 연율화하지 않음, 소수 8자리 한 번 반올림 — D35). `ck_asset_position_volatility`: `volatility >= 0 AND volatility <> 'NaN'::numeric` |
| | 최대 낙폭 | max_drawdown | NUMERIC(12,8) | NULL | | `[노출]` 창 안 최대 낙폭, **0 이하 소수**(−0.35 = −35%). 부 지수 W₀ = 1에서 달마다 (1 + 원화 수익률)을 곱하고(정확한 소수, 재귀 CTE), 낙폭 = 최솟값(W ÷ (W₀를 포함한 지금까지의 최고점) − 1), 소수 8자리 한 번 반올림(D35). `ck_asset_position_max_drawdown`: `max_drawdown BETWEEN -1 AND 0` |
| | 시스템 판정 포지션 | system_position | VARCHAR(17) | NULL | | `[노출]` `ck_asset_position_system_position`: `IN ('GOALKEEPER','DEFENDER','MIDFIELDER','FORWARD_TARGET','FORWARD_BREAKOUT','FORWARD_DEFENSIVE')`. **6.3 `lineup` 선언 포지션과 글자 단위로 같은 목록**(SPRING_JPA §4.1). 포메이션 4분류는 `FORWARD_*`를 공격으로 묶는다. 판정 순서와 문턱은 D35 |
| | 생성일시 | created_at | TIMESTAMPTZ | NN | now() | `[내부]` |

- `ck_asset_position_judgment_all_or_none`: 판정 8컬럼(`window_start`, `window_end`, `months_used`, `up_participation`, `down_participation`, `volatility`, `max_drawdown`, `system_position`)은 **모두 NULL이거나 모두 NOT NULL**이다. 행은 P0-08이 기준일 가격과 함께 만들고, 판정은 P0-10이 계산해 채운다(적재 순서). 시즌 시작(P0-14) 전에 판정이 모두 채워졌는지는 검증 규칙 H2가 본다.
- 0턴 원화 가격 = `round(base_price × base_fx_rate, 0)`이다(P0-14, Q8).
- "변동성 상위 20%"(돌파형과 타겟형이 갈리는 기준)·"하위 20%"(골키퍼)는 같은 기준일 풀(판정 가능 행) 안의 상대 순위라 저장하지 않고 P0-10이 조회로 계산한다(판정 결과만 저장). 풀 크기 N에서 k = CEIL(0.2 × N), `RANK()` ≤ k이고 경계 동률은 모두 포함하며, 저장되는 반올림 변동성으로 순위를 매긴다. N이 2 이하이면 상위와 하위가 같은 종목을 함께 고르지만 판정 순서상 골키퍼가 먼저다(D35).

#### 월 블록 (month_block)

| 키 | 논리명 | 물리명 | 타입 | NULL | 기본값 | 코멘트 |
| --- | --- | --- | --- | --- | --- | --- |
| PK | 월 블록번호 | id | BIGINT | NN | IDENTITY | `[내부]` `pk_month_block` |
| UK | 월 시작일 | month_start | DATE | NN | | `[복기 전용]` 그 달의 1일. `uq_month_block_month_start`(적재 자연 키). `ck_month_block_month_start`: `EXTRACT(DAY FROM month_start) = 1` |
| | 금리 방향 | rate_dir | VARCHAR(7) | NULL | | `[노출]` 축(금리·성장·환율·심리, PLAN §4.4)의 방향. `ck_month_block_rate_dir`: `rate_dir IN ('UP','DOWN','NEUTRAL')` |
| | 성장 방향 | growth_dir | VARCHAR(7) | NULL | | `[노출]` `ck_month_block_growth_dir`: 같은 목록 |
| | 환율 방향 | fx_dir | VARCHAR(7) | NULL | | `[노출]` `ck_month_block_fx_dir`: 같은 목록 |
| | 심리 방향 | sentiment_dir | VARCHAR(7) | NULL | | `[노출]` `ck_month_block_sentiment_dir`: 같은 목록 |
| | 금리 강도 | rate_strength | NUMERIC(12,8) | NULL | | `[노출]` 이동 z-score의 절댓값(PLAN §4.4 "변환값만"). `ck_month_block_rate_pair`: 방향과 강도는 함께 NULL이거나 함께 값이 있고 강도 ≥ 0이고 NaN 아님(D32) |
| | 성장 강도 | growth_strength | NUMERIC(12,8) | NULL | | `[노출]` `ck_month_block_growth_pair`: 같은 규칙 |
| | 환율 강도 | fx_strength | NUMERIC(12,8) | NULL | | `[노출]` `ck_month_block_fx_pair`: 같은 규칙 |
| | 심리 강도 | sentiment_strength | NUMERIC(12,8) | NULL | | `[노출]` `ck_month_block_sentiment_pair`: 같은 규칙 |
| | 침체 확률 | prob_p1 | NUMERIC(5,4) | NULL | | `[노출]` 국면 P1 침체의 확률(MACRO_ETF §2.1). **M2부터 채운다**(PLAN §4.4, §11 MVP "국면 확률은 없음") |
| | 골디락스 확률 | prob_p2 | NUMERIC(5,4) | NULL | | `[노출]` P2 골디락스 |
| | 리플레이션 확률 | prob_p3 | NUMERIC(5,4) | NULL | | `[노출]` P3 리플레이션 |
| | 스태그플레이션 확률 | prob_p4 | NUMERIC(5,4) | NULL | | `[노출]` P4 스태그플레이션. 확률 4개의 제약: `ck_month_block_prob_range`(각각 0 이상 1 이하), `ck_month_block_prob_all_or_none`(넷 모두 NULL이거나 모두 값), `ck_month_block_prob_sum`(합과 1의 차이 ≤ 0.0002 — 소수 4자리 반올림 오차 4 × 0.00005) |
| | 사건 요약 | event_summary | VARCHAR(200) | NULL | | `[복기 전용]` 한 줄 요약("리먼 파산, 신용 경색", PLAN §4.4). 실제 이름이 들어간다 |
| | 사건 태그 편집 완료 | events_reviewed | BOOLEAN | NN | FALSE | `[내부]` 사건 태그 편집 완료(PLAN §4.11). `FALSE` = 아직 안 봄, `TRUE` + 태그 0건 = 사건 없음 |
| | 생성일시 | created_at | TIMESTAMPTZ | NN | now() | `[내부]` |
| | 국면 라벨 | regime_label | VARCHAR(2) | NULL | | `[내부]` `regime_label` is the hysteresis label P1–P4, stored because it cannot be derived from the probabilities (added by Flyway V11, the number is final at merge). / 히스테리시스 라벨 P1~P4. 확률에서 유도할 수 없어 저장한다(Flyway V11에서 더함, 번호는 머지 때 확정). `ck_month_block_regime_label`: `regime_label IN ('P1','P2','P3','P4')`, `ck_month_block_label_with_prob`: 라벨과 확률은 함께 NULL이거나 함께 값이 있다 |
| | 지표 변환값 | indicator_z | JSONB | NULL | | `[노출]` `indicator_z` holds the transformed indicator values, keys "1"–"14", "14US", "14KR", each a decimal number or null. / 지표 변환값, 키 "1"~"14", "14US", "14KR", 값은 십진 숫자 또는 null. `ck_month_block_indicator_z`: `jsonb_typeof(indicator_z) = 'object'` |

- 축 방향·강도는 Phase 0 표본에서 **NULL**이다(지표를 적재하지 않음). The regime label job (M2-08) fills them from the Python engine's answer; the turn result (MVP-16) reads them. / 국면 라벨 잡(M2-08)이 Python 엔진의 답으로 채우고, 턴 결과(MVP-16)가 읽는다. 방향과 강도는 따로 저장한다. 방향은 히스테리시스(데드밴드·연속 조건, MACRO_ETF §2.4) 때문에 z의 부호와 다를 수 있는 **별개 사실**이라 강도에서 유도되지 않고, 짝 CHECK가 둘의 NULL 상태를 묶는다.
  남는 위험은 `NEUTRAL`인데 강도가 큰 행 같은 의미 불일치이며, 경계값이 MVP 결정이라 지금은 막을 수 없다.
- Decided (M2-08): the 14 transformed indicator values are one JSONB column, `indicator_z` (PLAN §5.3 question 5). / 결정(M2-08): 지표 14개 변환값은 JSONB 열 하나(`indicator_z`)이다(PLAN §5.3 질문 5).
- Decided (M2-08): the regime label is stored. The hysteresis label is not the largest probability, so it cannot be derived from the stored probabilities (PLAN §3 "월 블록 … 국면 라벨"). / 결정(M2-08): 국면 라벨은 저장한다. 히스테리시스 라벨은 확률의 최댓값이 아니라서 저장된 확률에서 유도할 수 없다(PLAN §3 "월 블록 … 국면 라벨").
- The regime columns are written once, from NULL, by the regime label job (`antlab.regime.run-once=LABEL_MONTHS`): it refuses to change a stored value, and `antlab_app` may UPDATE only the 14 regime columns (column grant in `db/callback/afterMigrate.sql`). Only evaluated months are written: a `CARRIED` or `NO_DATA` month keeps all 14 columns NULL, so a later run with more data fills it. To relabel, the owner clears these columns with SQL first. A database that already holds probabilities without a label is refused by V11 (`ck_month_block_label_with_prob`). / 국면 라벨 잡(`antlab.regime.run-once=LABEL_MONTHS`)이 NULL에서 한 번만 쓴다. 저장된 값을 바꾸지 않으며, `antlab_app`은 국면 열 14개만 UPDATE할 수 있다(`db/callback/afterMigrate.sql`의 열 단위 권한). 평가된 달만 쓴다: `CARRIED`·`NO_DATA` 달은 14개 열을 모두 NULL로 두어, 자료가 늘어난 뒤의 실행이 채운다. 다시 붙이려면 소유자가 먼저 SQL로 이 열을 비운다. 확률만 있고 라벨이 없는 DB는 V11이 거부한다(`ck_month_block_label_with_prob`).
- 재생 표본 범위(PLAN §4.7: 확장 구간 1997-01부터 + 본 구간 2007-01부터 — Phase 0 표본은 2007-01부터)는 컬럼이 아니라 조회 조건이다. 준비 구간(PLAN §7)도 `month_block` 행이 되며(수익률 FK 때문) 재생 대상에서는 조건으로 뺀다.
- 연속성: 표본이 2012-04와 2023-01 사이에서 끊긴다. "직전 달" = `month_start - INTERVAL '1 month'`인 행이 **있을 때만** 연속으로 본다(P0-11·P0-14가 따른다).

#### 종목 달 수익률 (asset_month_return)

| 키 | 논리명 | 물리명 | 타입 | NULL | 기본값 | 코멘트 |
| --- | --- | --- | --- | --- | --- | --- |
| PK | 수익률번호 | id | BIGINT | NN | IDENTITY | `[내부]` `pk_asset_month_return` |
| FK | 종목번호 | asset_id | BIGINT | NN | | `[내부]` → asset.id (R3). `fk_asset_month_return_asset`. `uq_asset_month_return_asset_month (asset_id, month_block_id)`의 앞 컬럼이라 FK 인덱스를 겸한다(종목별 달 순서 조회) |
| FK | 월 블록번호 | month_block_id | BIGINT | NN | | `[내부]` → month_block.id (R4). `fk_asset_month_return_month_block`, `idx_asset_month_return_month_block (month_block_id)` — 턴 진행: 한 달의 풀 전체 |
| | 현지 통화 월 수익률 | local_return | NUMERIC(12,8) | NN | | `[노출]` (턴 결과로) **현지 통화** 월 수익률(Q3). 기준은 `asset.return_basis`. `ck_asset_month_return_local_return`: `local_return >= -1 AND local_return <> 'NaN'::numeric` |
| | 수익률 종류 | return_kind | VARCHAR(11) | NN | 'ACTUAL' | `[노출]` (이력 비율로) **턴별로 노출하지 않는다 — 종목 전체의 `ACTUAL` 비율만 나간다**(상장 전 달임이 곧 날짜 단서: ETF 상장일은 공개 정보라 "이번 달은 대체 지수"가 보이면 연도의 상한이 샌다). `ck_asset_month_return_return_kind`: `return_kind IN ('ACTUAL','PROXY_INDEX')`. `PROXY_INDEX` = 상장 전 달의 추종 지수 수익률에서 보수/12를 뺀 값(PLAN §4.6·§4.7 — Phase 0 정의, MVP 확장 구간에서 넓히는 뜻은 §9 MVP). EXT에 합성 대체 수익률 값을 더한다. "이력 62%" 표시(PLAN §4.7)의 근거 |
| | 생성일시 | created_at | TIMESTAMPTZ | NN | now() | `[내부]` |

- 원화 수익률은 저장하지 않는다. (1 + `local_return`)(1 + `fx_month.fx_change`) − 1을 조회에서 결합한다(Q3·Q8). 결합은 `asset.currency`로 `fx_month`에 LEFT JOIN하며, KRW는 `fx_change = 0`, USD는 그 달 행이 없으면 오류로 본다(H4) — 일괄 `COALESCE(…, 0)`은 USD 누락을 0%로 숨기므로 쓰지 않는다.

#### 달 환율 변화 (fx_month)

| 키 | 논리명 | 물리명 | 타입 | NULL | 기본값 | 코멘트 |
| --- | --- | --- | --- | --- | --- | --- |
| PK | 환율번호 | id | BIGINT | NN | IDENTITY | `[내부]` `pk_fx_month` |
| FK | 월 블록번호 | month_block_id | BIGINT | NN | | `[내부]` → month_block.id (R5). `fk_fx_month_month_block`. `uq_fx_month_month_block_currency (month_block_id, currency)`의 앞 컬럼이라 FK 인덱스를 겸한다 |
| | 통화 | currency | VARCHAR(3) | NN | | `[내부]` `ck_fx_month_currency`: `currency IN ('USD')` — MVP는 달러뿐이며 통화가 늘면 목록만 바꾼다. `asset.currency`와 같은 코드 |
| | 환율 변화율 | fx_change | NUMERIC(12,8) | NN | | `[노출]` (환율 축·통계 보드) 그 통화 1단위의 원화 가격 월말 대비 변화율(FRED `DEXKOUS` 월말 관측치, PLAN §7). `ck_fx_month_fx_change`: `fx_change > -1 AND fx_change <> 'NaN'::numeric` |
| | 생성일시 | created_at | TIMESTAMPTZ | NN | now() | `[내부]` |

- 환율 **수준**은 저장하지 않는다(저장소에는 파생 변화율만 둔다). 예외는 기준일 환율 하나(`asset_position.base_fx_rate`)이다.

#### 달 사건 태그 (month_event)

| 키 | 논리명 | 물리명 | 타입 | NULL | 기본값 | 코멘트 |
| --- | --- | --- | --- | --- | --- | --- |
| PK | 사건번호 | id | BIGINT | NN | IDENTITY | `[내부]` `pk_month_event`. 6.3 `turn_feed.month_event_id`의 FK 대상 |
| UK | 사건 키 | event_key | VARCHAR(40) | NN | | `[내부]` `events/` 파일의 태그 id, **바꾸지 않는다**(P0-13 템플릿 id와 같은 규칙). `uq_month_event_event_key`(적재 자연 키 — 다시 적재해도 같은 키의 행을 그대로 두므로 피드 참조가 유지된다(값이 다르면 적재가 멈춘다 — 정정 정책은 MVP). FK `RESTRICT`라 참조된 태그는 지울 수 없다) |
| FK | 월 블록번호 | month_block_id | BIGINT | NN | | `[내부]` → month_block.id (R6). `fk_month_event_month_block`, `idx_month_event_month_block (month_block_id)` |
| | 범주 | category | VARCHAR(12) | NN | | `[노출]` (유형 표본 수 3 이상일 때만) 대분류(PLAN §4.11의 7개). `ck_month_event_category`: `IN ('GEOPOLITICS','TRADE','POLITICS','SUPPLY_SHOCK','FINANCIAL','POLICY','HEALTH')` |
| | 사건 유형 | event_type | VARCHAR(30) | NN | | `[노출]` (유형 표본 수 3 이상일 때만) 세부 유형 코드(예: `US_PRESIDENTIAL_ELECTION`, `US_MIDTERM`, `ARMED_CONFLICT`, `TARIFF`, `OIL_SHOCK`, `BANK_FAILURE`, `PANDEMIC`). `ck_month_event_event_type_format`: `event_type ~ '^[A-Z][A-Z0-9_]*$'`. 목록은 `events/README.md`(P0-09). **"고유 사건 예외"(n < 3 → 범주를 말하지 않는 카드, PLAN §4.11)와 통계 보드 사건 조건의 단위**이다(D18) |
| | 단계 | phase | VARCHAR(7) | NN | | `[노출]` (유형 표본 수 3 이상일 때만) 시작·지속·종료(당시 인식 기준, PLAN §4.11). `ck_month_event_phase`: `phase IN ('START','ONGOING','END')` |
| | 결과 | outcome | VARCHAR(20) | NULL | | `[노출]` (유형 표본 수 3 이상일 때만) 결과 코드(정권 교체 `CHANGE`/유지 `KEEP`, 과반 상실 `MAJORITY_LOST`/유지 `MAJORITY_KEPT`, 관세 `IMPOSED`/`RETALIATED`/`AGREED`, 분쟁 `ESCALATED`/`CEASEFIRE` …). `ck_month_event_outcome_format`: `outcome IS NULL OR outcome ~ '^[A-Z][A-Z_]*$'`. 유형별 허용 값은 `events/README.md` |
| | 방향 | direction | VARCHAR(4) | NULL | | `[노출]` (유형 표본 수 3 이상일 때만) 대상의 방향(유가 +/−). `ck_month_event_direction`: `direction IN ('UP','DOWN')`(NULL 통과) |
| | 강도 단계 | strength | SMALLINT | NN | | `[노출]` 1–3단계(그 달의 시장 반응 변화율 기준, 절댓값 5%·10% 경계 — events/README.md, P0-09). `ck_month_event_strength`: `strength BETWEEN 1 AND 3` |
| | 반응 변화율 | reaction_change | NUMERIC(12,8) | NULL | | `[노출]` 카드에 보이는 변화율("이 달 유가 +28%" → 0.28, PLAN §4.11 "변화율은 보여 준다"). `ck_month_event_reaction_change`: `reaction_change IS NULL OR (reaction_change >= -1 AND reaction_change <> 'NaN'::numeric)` |
| | 실제 이름 | title | VARCHAR(100) | NN | | `[복기 전용]` 실제 이름("리먼 브러더스 파산") |
| | 출처 | source | VARCHAR(500) | NN | | `[복기 전용]` URL 또는 서지 |
| | 사후 평가 | hindsight | VARCHAR(300) | NULL | | `[복기 전용]` 나중에 붙은 이름·사후 평가("대침체", PLAN §4.11) |
| | 생성일시 | created_at | TIMESTAMPTZ | NN | now() | `[내부]` |

- 노출 컬럼(`category`~`reaction_change`)에는 연도·날짜·고유명사가 들어갈 수 없다. 코드값 CHECK가 대부분 막고, 남는 것은 P0-09의 검사 쿼리이다(검증 규칙 H5).
- **희소 사건 규칙:** 유형(`event_type`) 표본 수가 3 미만이면 카드에는 `strength`·`reaction_change`만 나가고 `category`·`event_type`·`phase`·`outcome`·`direction`은 복기 전까지 나가지 않는다. PLAN §4.11의 '범주'(고유 사건 예외)는 이 문서의 `event_type` 단위이다.
- 유형별 표본 수 n = 재생 표본의 달에 태그가 하나 이상 있는 **에피소드** 수이다(`event_key` 앞 6글자가 에피소드이고, 한 사건이 여러 달 이어져도 1회). 표본 밖에서 시작한 사건도 센다. 정본 쿼리는 `events/README.md`(P0-09 확정).

#### 종목 달 관심 지수 (asset_month_attention)

| 키 | 논리명 | 물리명 | 타입 | NULL | 기본값 | 코멘트 |
| --- | --- | --- | --- | --- | --- | --- |
| PK | 관심번호 | id | BIGINT | NN | IDENTITY | `[내부]` `pk_asset_month_attention` |
| FK | 종목번호 | asset_id | BIGINT | NN | | `[내부]` → asset.id (R7). `fk_asset_month_attention_asset`. `uq_asset_month_attention_asset_month (asset_id, month_block_id)`의 앞 컬럼이라 FK 인덱스를 겸한다 |
| FK | 월 블록번호 | month_block_id | BIGINT | NN | | `[내부]` → month_block.id (R8). `fk_asset_month_attention_month_block`. `idx_asset_month_attention_month_block (month_block_id)` — 한 달의 풀 전체 조회(랭킹 보드·피드의 입력) |
| | z-score 창 달 수 | window_months | SMALLINT | NN | | `[내부]` z-score에 쓴 직전 달 수(0–12, 표본이 끊긴 곳에서는 연속된 달만). `ck_asset_month_attention_window_months`: `window_months BETWEEN 0 AND 12` |
| | 수익률 크기 z-score | attention_z | NUMERIC(12,8) | NULL | | `[내부]` 그 달 수익률 절댓값의 이동 z-score(직전 12개월, 그 달 제외, 현지 통화 — PLAN §4.13). **창이 부족하면 NULL**. 창 2는 수학적 하한(표본 표준편차가 정의되는 값)일 뿐 안전하지 않다 — 실측 z = 35,354.63 → 22003, 직전 수익률이 모두 같은 값인 창 → division by zero. **확정(P0-11, D33):** 창이 12개월 꽉 찰 때만 계산하고(0–11개월 → NULL), 창의 표본 표준편차(n − 1)가 0.0001 미만이면 NULL, z를 ±3으로 자른 뒤 소수 8자리로 한 번 반올림한다. `ck_asset_month_attention_z_window`: `attention_z IS NULL OR window_months >= 2` |
| | 연속 방향 달 수 | streak | SMALLINT | NN | | `[노출]` 같은 방향이 이어진 달 수, 부호 있음(+3 = 3개월 연속 상승, −2 = 2개월 연속 하락, 수익률 0이면 0). 표본이 끊긴 뒤 첫 달은 ±1 |
| | 관심 지수 | attention_index | NUMERIC(12,8) | NULL | | `[노출]` (상대값으로) 관심 지수 = `attention_z` + 0.25 × (min(\|`streak`\|, 5) − 1) (`streak` 0이면 보너스 0, D33). `attention_z`가 NULL이면 NULL, 범위 [−3, 4]. `ck_asset_month_attention_index_needs_z`: `attention_z IS NOT NULL OR attention_index IS NULL` |
| | 생성일시 | created_at | TIMESTAMPTZ | NN | now() | `[내부]` |

- `attention_z`·`streak`·`attention_index`는 **종목 자신의 수익률만으로 계산한다(풀 구성과 무관)**. 순위는 저장하지 않는다 — 풀은 기준일마다 바뀌므로 순위는 풀 상대값이다("변동성 상위 20%"와 같은 원칙). 시즌 기준일의 `asset_position` 풀로 걸러 `RANK() OVER (PARTITION BY month_block_id ORDER BY attention_index DESC)`로 조회하고 동률 규칙은 아래 "확정 공식" 비고를 따른다.
- 사후 정보 배제(PLAN §4.5): 모든 값은 그 달까지의 수익률로만 계산한다(P0-11 테스트, 검증 규칙 H8). 그룹 관심 지수는 저장하지 않고 소속 종목 평균으로 조회한다(PLAN §4.13, §5.1 "통계 보드 테이블 없음"과 같은 방침). 거래량 z-score는 EXT 컬럼이다.
- **확정 공식(P0-11, D33).** 수익률 r = `asset_month_return.local_return`(현지 통화, `return_kind`와 무관), x = |r|. 계산식의 유일한 정의는 `db/13_calc_attention_def.sql`이다.
  - **구간·창:** 같은 종목의 직전 달 행이 있을 때만 이어지고, 끊긴 뒤 첫 달이 구간 시작이다(Phase 0 표본은 2007-01과 2023-01). 창 = 그 달 바로 앞의 연속 달 최대 12개(그 달은 넣지 않는다), `window_months` = 창의 달 수. 창과 연속 수는 구간을 넘지 않는다.
  - **z:** 창이 12개일 때만 (x − 평균) ÷ 표본 표준편차(n − 1)를 구한다. 표준편차(반올림 전)가 0.0001 미만이면 NULL(임의의 0을 넣지 않는다 — 2절). 값은 ±3으로 자른 뒤 소수 8자리로 한 번 반올림하고, 자른 건수(+3, −3)는 적재 스크립트가 보고한다(무통보 절단 금지). 하한과 절단은 표본에서 정한 값이 아니라 고정 상수다.
  - **streak:** r의 부호(+1, −1, 0)가 이어진 달 수에 부호를 곱한다. 0 수익률이면 0이고 연속을 끊는다(다음 달은 ±1부터). 12개월 창과 무관하게 구간 안에서 센다.
  - **지수:** 보너스 b = 0.25 × (min(|streak|, 5) − 1)(|streak| ≥ 1), streak 0이면 0. 즉 1개월 0, 2개월 0.25, 3개월 0.5, 4개월 0.75, 5개월 이상 1.0. 방향과 무관하다. 가중 0.25와 상한 5는 초안이며 M3에서 보정한다(PLAN §4.13). 반올림은 z에서 한 번뿐이고 b는 0.25의 배수라 더해도 새 반올림이 없다.
  - **NULL의 모양:** 풀 전체의 지수가 비는 달은 구간 시작 12개월(Phase 0: 2007년, 2023년 각 12개월)이다. 이 무늬가 달을 드러내므로 `window_months`는 `[내부]`이고, 화면·피드는 지수가 없는 종목을 "없음"으로 표시하지 않는다(P0-18).
  - **순위(조회, 저장하지 않음):** 시즌 기준일의 풀(`asset_position.base_date`) 중 `attention_index IS NOT NULL`인 행만 `RANK() OVER (PARTITION BY month_block_id ORDER BY attention_index DESC)`. 같은 지수는 같은 순위(절단 +3과 보너스가 겹치면 동률이 생긴다). 표시·목록 순서의 마지막 키는 `asset.market, asset.ticker` 오름차순(바이트 순서, 같은 시드 → 같은 피드). 상위 q(초안 10%) = 순위 ≤ CEIL(q × 그 달 순위 대상 수)이고 경계 동률은 모두 포함한다. NULL 행은 순위 대상이 아니다.
  - **그룹 관심 지수(조회, 저장하지 않음):** (그룹, 달)마다 풀 소속 종목 중 지수가 있는 종목의 평균(`ROUND(AVG(…), 8)` 한 번)과 `n_members`(평균에 들어간 수)·`n_pool`(그룹의 풀 종목 수). 지수 있는 종목이 0이면 NULL. 그룹은 `asset.asset_group_id`(D13)다.
  - Rank lookup R has one definition: `db/13_calc_attention_rank_def.sql`, the session temp view `attn_rank` (columns `base_date`, `month_block_id`, `month_start`, `asset_id`, `market`, `attention_index`, `attention_rank`, `n_ranked`, `is_top_q`; the constant q lives only there; it reads the month's own stored values, so it has no future column). The 13 check (section 6) reads that file with `\ir` and still verifies it against an independent count ("rows with a larger index + 1"); the display order and the group lookup stay as query text in section 6 (`zz_canon`). P0-12's `stat_peak` is this view plus the year cut only (D34). 순위 조회 R의 정의는 `db/13_calc_attention_rank_def.sql`(세션 임시 뷰 `attn_rank`) 한 곳이다(열: `base_date`, `month_block_id`, `month_start`, `asset_id`, `market`, `attention_index`, `attention_rank`, `n_ranked`, `is_top_q`. 상수 q는 이 파일에만 있고, 그 달의 저장값만 읽으므로 미래 열이 없다). 13 검증 6절이 이 파일을 `\ir`로 읽고 "나보다 지수가 큰 행 수 + 1"이라는 독립 계산으로 계속 대조하며, 표시 순서와 그룹 조회는 6절(`zz_canon`)의 쿼리 텍스트로 남는다. P0-12의 `stat_peak`은 이 뷰에 올해 제외만 더한 것이다(D34). 01 스키마는 P0-11에서 바꾸지 않았다(NaN 전용 CHECK는 #32) — |z| ≤ 3 CHECK, "z가 있으면 창 12" CHECK는 검증 규칙(`Z_RANGE`, `NULL_RULE`)으로만 둔다.
- `ck_asset_month_attention_not_nan`: `attention_z <> 'NaN'::numeric AND attention_index <> 'NaN'::numeric` — 두 값은 NaN이 아니다(NULL 통과, D32).

### 5.4 제약과 인덱스

한 행이 제약 하나이다. 이름은 DDL의 `CONSTRAINT`/`CREATE INDEX` 이름과 글자 단위로 같아야 하며, DDL 검증 쿼리가 `pg_constraint`·`pg_indexes`와 자동 대조한다. FK는 모두 `ON DELETE RESTRICT ON UPDATE RESTRICT`이다. 종류 `UQ`는 UNIQUE, `IDX`는 FK 인덱스나 조회 인덱스이다.

| 이름 | 종류 | 테이블 | 정의 |
|---|---|---|---|
| pk_asset_group | PK | asset_group | (id) |
| uq_asset_group_code | UQ | asset_group | (code) |
| ck_asset_group_code_format | CK | asset_group | code ~ '^[A-Z][A-Z0-9_]*$' |
| ck_asset_group_kind | CK | asset_group | kind IN ('SECTOR','ASSET_CLASS') |
| pk_asset | PK | asset | (id) |
| uq_asset_market_ticker | UQ | asset | (market, ticker) |
| fk_asset_asset_group | FK | asset | (asset_group_id) → asset_group.id (R1) |
| ck_asset_market | CK | asset | market IN ('KR','US') |
| ck_asset_ticker_upper | CK | asset | ticker = UPPER(ticker) |
| ck_asset_asset_type | CK | asset | asset_type IN ('STOCK','ETF') |
| ck_asset_currency | CK | asset | currency IN ('KRW','USD') |
| ck_asset_market_currency | CK | asset | (market = 'KR' AND currency = 'KRW') OR (market = 'US' AND currency = 'USD') |
| ck_asset_return_basis | CK | asset | return_basis IN ('PRICE','TOTAL') |
| ck_asset_id_below_public | CK | asset | id < 1000000 (V22) |
| ck_asset_proxy_etf | CK | asset | proxy_index_name IS NULL OR asset_type = 'ETF' — Phase 0 DDL(`db/01`, V1)에만 있다. Flyway `V17`(MVP-03)이 지웠으므로 현재 스키마에는 없다 |
| idx_asset_asset_group | IDX | asset | (asset_group_id) |
| pk_asset_position | PK | asset_position | (id) |
| uq_asset_position_asset_base_date | UQ | asset_position | (asset_id, base_date) |
| fk_asset_position_asset | FK | asset_position | (asset_id) → asset.id (R2) |
| ck_asset_position_base_price | CK | asset_position | base_price > 0 AND base_price <> 'NaN'::numeric |
| ck_asset_position_base_fx_rate | CK | asset_position | base_fx_rate > 0 AND base_fx_rate <> 'NaN'::numeric |
| ck_asset_position_market_cap_rank | CK | asset_position | market_cap_rank IS NULL OR market_cap_rank > 0 |
| ck_asset_position_window | CK | asset_position | window_start <= window_end AND window_end < date_trunc('month', base_date::timestamp)::date |
| ck_asset_position_window_month_start | CK | asset_position | EXTRACT(DAY FROM window_start) = 1 AND EXTRACT(DAY FROM window_end) = 1 |
| ck_asset_position_months_used | CK | asset_position | months_used > 0 |
| ck_asset_position_participation_not_nan | CK | asset_position | up_participation <> 'NaN'::numeric AND down_participation <> 'NaN'::numeric |
| ck_asset_position_volatility | CK | asset_position | volatility >= 0 AND volatility <> 'NaN'::numeric |
| ck_asset_position_max_drawdown | CK | asset_position | max_drawdown BETWEEN -1 AND 0 |
| ck_asset_position_system_position | CK | asset_position | system_position IN ('GOALKEEPER','DEFENDER','MIDFIELDER','FORWARD_TARGET','FORWARD_BREAKOUT','FORWARD_DEFENSIVE') |
| ck_asset_position_judgment_all_or_none | CK | asset_position | num_nulls(window_start, window_end, months_used, up_participation, down_participation, volatility, max_drawdown, system_position) IN (0, 8) |
| idx_asset_position_base_date | IDX | asset_position | (base_date) |
| pk_month_block | PK | month_block | (id) |
| uq_month_block_month_start | UQ | month_block | (month_start) |
| ck_month_block_month_start | CK | month_block | EXTRACT(DAY FROM month_start) = 1 |
| ck_month_block_rate_dir | CK | month_block | rate_dir IN ('UP','DOWN','NEUTRAL') |
| ck_month_block_growth_dir | CK | month_block | growth_dir IN ('UP','DOWN','NEUTRAL') |
| ck_month_block_fx_dir | CK | month_block | fx_dir IN ('UP','DOWN','NEUTRAL') |
| ck_month_block_sentiment_dir | CK | month_block | sentiment_dir IN ('UP','DOWN','NEUTRAL') |
| ck_month_block_rate_pair | CK | month_block | (rate_dir IS NULL) = (rate_strength IS NULL) AND (rate_strength IS NULL OR (rate_strength >= 0 AND rate_strength <> 'NaN'::numeric)) |
| ck_month_block_growth_pair | CK | month_block | (growth_dir IS NULL) = (growth_strength IS NULL) AND (growth_strength IS NULL OR (growth_strength >= 0 AND growth_strength <> 'NaN'::numeric)) |
| ck_month_block_fx_pair | CK | month_block | (fx_dir IS NULL) = (fx_strength IS NULL) AND (fx_strength IS NULL OR (fx_strength >= 0 AND fx_strength <> 'NaN'::numeric)) |
| ck_month_block_sentiment_pair | CK | month_block | (sentiment_dir IS NULL) = (sentiment_strength IS NULL) AND (sentiment_strength IS NULL OR (sentiment_strength >= 0 AND sentiment_strength <> 'NaN'::numeric)) |
| ck_month_block_prob_range | CK | month_block | prob_p1 BETWEEN 0 AND 1 AND prob_p2 BETWEEN 0 AND 1 AND prob_p3 BETWEEN 0 AND 1 AND prob_p4 BETWEEN 0 AND 1 |
| ck_month_block_prob_all_or_none | CK | month_block | num_nulls(prob_p1, prob_p2, prob_p3, prob_p4) IN (0, 4) |
| ck_month_block_prob_sum | CK | month_block | prob_p1 IS NULL OR ABS(prob_p1 + prob_p2 + prob_p3 + prob_p4 - 1) <= 0.0002 |
| ck_month_block_regime_label | CK | month_block | regime_label IN ('P1','P2','P3','P4') (added by Flyway V11, the number is final at merge / V11에서 더함, 번호는 머지 때 확정) |
| ck_month_block_label_with_prob | CK | month_block | (regime_label IS NULL) = (prob_p1 IS NULL) |
| ck_month_block_indicator_z | CK | month_block | jsonb_typeof(indicator_z) = 'object' |
| pk_asset_month_return | PK | asset_month_return | (id) |
| uq_asset_month_return_asset_month | UQ | asset_month_return | (asset_id, month_block_id) |
| fk_asset_month_return_asset | FK | asset_month_return | (asset_id) → asset.id (R3) |
| fk_asset_month_return_month_block | FK | asset_month_return | (month_block_id) → month_block.id (R4) |
| ck_asset_month_return_local_return | CK | asset_month_return | local_return >= -1 AND local_return <> 'NaN'::numeric |
| ck_asset_month_return_return_kind | CK | asset_month_return | return_kind IN ('ACTUAL','PROXY_INDEX') |
| idx_asset_month_return_month_block | IDX | asset_month_return | (month_block_id) |
| pk_fx_month | PK | fx_month | (id) |
| uq_fx_month_month_block_currency | UQ | fx_month | (month_block_id, currency) |
| fk_fx_month_month_block | FK | fx_month | (month_block_id) → month_block.id (R5) |
| ck_fx_month_currency | CK | fx_month | currency IN ('USD') |
| ck_fx_month_fx_change | CK | fx_month | fx_change > -1 AND fx_change <> 'NaN'::numeric |
| pk_month_event | PK | month_event | (id) |
| uq_month_event_event_key | UQ | month_event | (event_key) |
| fk_month_event_month_block | FK | month_event | (month_block_id) → month_block.id (R6) |
| ck_month_event_category | CK | month_event | category IN ('GEOPOLITICS','TRADE','POLITICS','SUPPLY_SHOCK','FINANCIAL','POLICY','HEALTH') |
| ck_month_event_event_type_format | CK | month_event | event_type ~ '^[A-Z][A-Z0-9_]*$' |
| ck_month_event_phase | CK | month_event | phase IN ('START','ONGOING','END') |
| ck_month_event_outcome_format | CK | month_event | outcome IS NULL OR outcome ~ '^[A-Z][A-Z_]*$' |
| ck_month_event_direction | CK | month_event | direction IN ('UP','DOWN') |
| ck_month_event_strength | CK | month_event | strength BETWEEN 1 AND 3 |
| ck_month_event_reaction_change | CK | month_event | reaction_change IS NULL OR (reaction_change >= -1 AND reaction_change <> 'NaN'::numeric) |
| idx_month_event_month_block | IDX | month_event | (month_block_id) |
| pk_asset_month_attention | PK | asset_month_attention | (id) |
| uq_asset_month_attention_asset_month | UQ | asset_month_attention | (asset_id, month_block_id) |
| fk_asset_month_attention_asset | FK | asset_month_attention | (asset_id) → asset.id (R7) |
| fk_asset_month_attention_month_block | FK | asset_month_attention | (month_block_id) → month_block.id (R8) |
| ck_asset_month_attention_window_months | CK | asset_month_attention | window_months BETWEEN 0 AND 12 |
| ck_asset_month_attention_z_window | CK | asset_month_attention | attention_z IS NULL OR window_months >= 2 |
| ck_asset_month_attention_index_needs_z | CK | asset_month_attention | attention_z IS NOT NULL OR attention_index IS NULL |
| ck_asset_month_attention_not_nan | CK | asset_month_attention | attention_z <> 'NaN'::numeric AND attention_index <> 'NaN'::numeric |
| idx_asset_month_attention_month_block | IDX | asset_month_attention | (month_block_id) |

정의 칸은 DDL에 그대로 들어가는 SQL 식이다. `num_nulls(…) IN (0, n)`은 n개 컬럼이 모두 NULL이거나 모두 NOT NULL이라는 뜻이고(카탈로그 표기는 `= ANY (ARRAY[0, n])`), `ck_month_block_prob_range`는 NULL이면 통과한다(3값 논리, 2절 CHECK). 카탈로그(`pg_get_constraintdef`)는 괄호·캐스트·`IN`·`BETWEEN`을 바꿔 적으므로 DDL 검증 쿼리는 이 칸의 식을 PostgreSQL에 다시 파싱시켜 비교한다(`db/01_schema_history_check.sql`).

**개수 (DDL 검증 쿼리의 `pg_catalog` 대조 숫자):**

| 테이블 | PK | UNIQUE | FK | CHECK | INDEX(`idx_`) |
|---|---|---|---|---|---|
| asset_group | 1 | 1 | 0 | 2 | 0 |
| asset | 1 | 1 | 1 | 7 | 1 |
| asset_position | 1 | 1 | 1 | 11 | 1 |
| month_block | 1 | 1 | 0 | 12 | 0 |
| asset_month_return | 1 | 1 | 2 | 2 | 1 |
| fx_month | 1 | 1 | 1 | 2 | 0 |
| month_event | 1 | 1 | 1 | 7 | 1 |
| asset_month_attention | 1 | 1 | 2 | 4 | 1 |
| **합** | **8** | **8** | **8** | **47** | **5** |

**V17(MVP-03) 이후:** V17이 `ck_asset_proxy_etf`를 지워 `asset`의 CHECK는 6개다. 위 표는 V1–V3 정의 기준이라 그대로 두며(5.4와 합치면 230, V17만 빼면 229), 현재 스키마(V17)의 확정 22개 테이블은 V4·V6·V11·V14가 더한 제약까지 CHECK 145, UNIQUE 19, 합계 242이고 위 8개 테이블의 CHECK는 49개다(임시 PostgreSQL 17에 V1–V17을 적용해 `pg_constraint`로 잰 값; V16 시점은 CHECK 146, 합계 243). 아래 "5.4와 합치면" 숫자는 `V1`–`V3`/`V6` 시점의 기록이라 그대로 둔다. FK 8개 = 5.2의 관계 R1–R8 = 5.1 관계선 8개이다. FK 컬럼 중 UNIQUE의 앞 컬럼이라 인덱스를 이미 갖는 것(`asset_position.asset_id`, `asset_month_return.asset_id`, `fx_month.month_block_id`, `asset_month_attention.asset_id`)에는 `idx_`를 만들지 않는다. `idx_` 5개는 FK 인덱스 4개(`asset.asset_group_id`, `asset_month_return.month_block_id`, `month_event.month_block_id`, `asset_month_attention.month_block_id`)와 조회 인덱스 1개(`asset_position.base_date`)이다. V22 (INT-01) adds `ck_asset_id_below_public` (`asset` CHECK 7) and two `season` CHECKs; the V17 figures above are not re-measured. / V22(INT-01)는 `ck_asset_id_below_public`(`asset`의 CHECK 7개)과 `season`의 CHECK 둘을 더한다. 위 V17 수치는 다시 재지 않았다.

### 5.5 DDL로 막지 못해 검증 쿼리가 검사할 규칙

`CHECK`는 한 행 안의 컬럼만 볼 수 있고 다른 행이나 다른 테이블은 보지 못한다. 아래는 DDL로 강제할 수 없어 검증 쿼리가 잡아야 하는 규칙이다.

| # | 규칙 | 검사하는 기능 |
|---|---|---|
| H1 | 같은 `base_date`의 USD 종목 행은 `base_fx_rate`가 모두 같고, KRW 종목은 1이다 | P0-05 검증 SQL 예시, P0-08 |
| H2 | 시즌이 쓰는 기준일의 `asset_position` 행은 판정 8컬럼이 모두 채워져 있고, `window_end` = 기준일 전달 1일이다(CHECK는 "기준일 달보다 앞"만 보장하므로 "바로 전 달"은 이 쿼리가 계속 검사) | P0-10, P0-14 전제 |
| H3 | 재생 표본의 모든 (풀 종목, 달)에 `asset_month_return` 행이 있다(빈 칸 0) | P0-08 |
| H4 | 표본 달마다 `fx_month`의 USD 행이 1개 있다 | P0-08 |
| H5 | `month_event`의 노출 컬럼에 연도·날짜·풀 밖 고유명사가 없다 | P0-09 |
| H6 | `event_type`·`outcome` 값이 `events/README.md` 목록 안에 있다 | P0-09 |
| H7 | 그 달의 실제 수익률이 없을 때만 `PROXY_INDEX`다(MVP 전체 이력의 달 단위 규칙): 상장월과 그 이전, 정본 출처에 그 달 월말 종가가 없는 달, 그런 달의 다음 달(직전 월말 종가가 없으므로). 나머지 달은 `ACTUAL`이고, 2007-01 이후 개별 주식의 달은 모두 `ACTUAL`이다(아니면 빌드가 멈춘다). `PROXY_INDEX` 달의 수익률은 `db/full/proxy_map.csv`에서 그 달을 가진 가장 낮은 `priority` 시리즈이고, 달마다 고른 시리즈는 `lineage.csv`(`return_kind`, `series_id`)가 기록한다. 보수/12 차감은 ETF의 대체 달에만 한다. `PROXY_INDEX` 달이 있는 종목만 `proxy_index_name`을 가진다. **Phase 0 표본(2007-01부터)의 경우:** ETF의 상장월 이전 달은 `PROXY_INDEX`, 이후는 `ACTUAL`이다(상장월 자체는 `PROXY_INDEX`, 다음 달부터 `ACTUAL` — P0-08에서 확정: 상장월에는 직전 월말 ETF 가격이 없어 한 달 전체의 실제 수익률을 만들 수 없기 때문이다. 검증 SQL은 `month_start <= date_trunc('month', listed_on)` ⇔ `PROXY_INDEX`로 본다)이고 개별 주식은 전부 `ACTUAL`이다 — `db/10_load_sample_check.sql`의 이 검사는 Phase 0 표본 전용이고 확장 구간 적재 검사(MVP-06)는 계보 규칙으로 본다. MVP: `market = 'KR'` → `return_basis = 'PRICE'`, `'US'` → `'TOTAL'` | P0-08, MVP-06 |
| H8 | `attention_index`(와 `attention_z`·`streak`)는 그 달까지의 종목 자신의 수익률로만 계산된다(뒤 달을 바꿔도 불변) | P0-11 (`db/13_calc_attention_check.sql` 5절) |
| H9 | 판정 8컬럼은 그 기준일이 속한 달 앞 36개월의 수익률로만 계산된다 — 기준일 달과 그 뒤의 수익률을 더하거나 바꿔도, 창 앞 달을 바꿔도 8컬럼이 같고, 창 안 달을 바꾸면 달라지며, 창 끝을 기준일 달로 민 정의는 이 시험에 걸린다 | P0-10 (`db/12_calc_position_check.sql` 5절) |

## 6. 회원·시즌·피드·대사

PLAN §5.1의 "사용자"(`member`)와 "시즌" 영역 9개 테이블을 확정한다. `season`이 중심이고 나머지 7개가 시즌에 매달린다(`member`는 시즌의 부모). 이 절의 테이블은 **게임 쪽 쓰기**가 있다 — 역사 데이터(5절)는 읽기만 하고 이 9개가 시즌 상태를 쌓는다. 시즌 안의 돈은 7절(`cash_account` 이하 5개)이 맡는다. SEC-01 adds a tenth table here, `refresh_token`, and one column, `member.role` (Flyway V4). / SEC-01이 이 절에 열 번째 테이블 `refresh_token`과 컬럼 `member.role`을 더한다(Flyway V4). 턴 번호의 뜻은 D23이다: `season.current_turn_no` = 마지막으로 적용된 턴(0 = 시즌 시작·팀 구성), 매매·전술 변경·포지션 지정 행의 `turn_no` = 그때의 `current_turn_no`, `turn`·`turn_feed` 행은 턴 1부터, `turn_price`는 0턴(기준일 가격)부터 있다.

### 6.1 관계도

관계선은 자식 테이블이 속한 절의 그림에 그린다. 앵커(`asset`, `month_block`, `month_event`, `asset_group`)는 다른 절의 부모라 컬럼 없이 이름만 그린다.

```mermaid
erDiagram
    MEMBER["회원 (member)"] {
        BIGINT id PK "회원번호 | NN | IDENTITY"
        VARCHAR(255) email UK "이메일 | NN"
        VARCHAR(50) name "이름 | NN"
        VARCHAR(255) password "비밀번호 해시 | NN"
        TIMESTAMPTZ created_at "가입일시 | NN | now()"
        TIMESTAMPTZ updated_at "수정일시 | NN | now()"
        VARCHAR(5) role "역할 | NN | USER"
    }
    REFRESH_TOKEN["갱신 토큰 (refresh_token)"] {
        BIGINT id PK "토큰번호 | NN | IDENTITY"
        BIGINT member_id FK "회원번호 | NN"
        UUID family_id "토큰 묶음 | NN"
        BIGINT parent_id FK "이전 토큰번호 | NULL"
        VARCHAR(64) token_hash UK "토큰 해시 | NN"
        TIMESTAMPTZ expires_at "만료일시 | NN"
        TIMESTAMPTZ revoked_at "폐기일시 | NULL"
        VARCHAR(14) revoked_reason "폐기 사유 | NULL"
        TIMESTAMPTZ created_at "발급일시 | NN | now()"
        TIMESTAMPTZ updated_at "수정일시 | NN | now()"
    }
    SEASON["시즌 (season)"] {
        BIGINT id PK "시즌번호 | NN | IDENTITY"
        BIGINT member_id FK "회원번호 | NN"
        VARCHAR(11) status "시즌 상태 | NN | IN_PROGRESS"
        SMALLINT path_length "경로 길이 | NN"
        SMALLINT current_turn_no "현재 턴 | NN | 0"
        SMALLINT abandoned_turn_no "포기 턴 | NULL"
        BIGINT seed "시드 | NN"
        VARCHAR(20) engine_version "엔진 버전 | NN"
        DATE data_snapshot_date "데이터 스냅샷 날짜 | NN"
        DATE base_date "기준일 | NN"
        NUMERIC(19,4) initial_cash "초기 자금 | NN"
        NUMERIC(12,8) fee_rate_kr "국내 수수료율 | NN"
        NUMERIC(12,8) fee_rate_us "미국 수수료율 | NN"
        NUMERIC(12,8) fx_spread_rate "환전 비용률 | NN"
        NUMERIC(12,8) risk_limit "위험 선언 | NN"
        SMALLINT start_goalkeeper "시작 골키퍼 비중 | NN"
        SMALLINT start_defender "시작 수비수 비중 | NN"
        SMALLINT start_midfielder "시작 미드필더 비중 | NN"
        SMALLINT start_forward "시작 공격수 비중 | NN"
        SMALLINT current_goalkeeper "현재 골키퍼 비중 | NN"
        SMALLINT current_defender "현재 수비수 비중 | NN"
        SMALLINT current_midfielder "현재 미드필더 비중 | NN"
        SMALLINT current_forward "현재 공격수 비중 | NN"
        BIGINT version "낙관적 락 버전 | NN | 0"
        TIMESTAMPTZ created_at "생성일시 | NN | now()"
        TIMESTAMPTZ updated_at "수정일시 | NN | now()"
    }
    SEASON_PATH["시즌 경로 (season_path)"] {
        BIGINT id PK "경로번호 | NN | IDENTITY"
        BIGINT season_id FK "시즌번호 | NN"
        SMALLINT turn_no "턴 번호 | NN"
        BIGINT month_block_id FK "월 블록번호 | NN"
        TIMESTAMPTZ created_at "생성일시 | NN | now()"
    }
    TURN["턴 스냅샷 (turn)"] {
        BIGINT id PK "턴 스냅샷번호 | NN | IDENTITY"
        BIGINT season_id FK "시즌번호 | NN"
        SMALLINT turn_no "턴 번호 | NN"
        NUMERIC(19,4) cash_balance "현금 잔액 | NN"
        NUMERIC(19,4) holdings_value "보유 평가액 | NN"
        NUMERIC(19,4) total_value "총 평가액 | NN"
        NUMERIC(19,4) goalkeeper_value "골키퍼 평가액 | NN"
        NUMERIC(19,4) defender_value "수비수 평가액 | NN"
        NUMERIC(19,4) midfielder_value "미드필더 평가액 | NN"
        NUMERIC(19,4) forward_value "공격수 평가액 | NN"
        NUMERIC(12,8) drawdown "누적 낙폭 | NN"
        TIMESTAMPTZ created_at "생성일시 | NN | now()"
    }
    TURN_PRICE["턴 가격 (turn_price)"] {
        BIGINT id PK "가격번호 | NN | IDENTITY"
        BIGINT season_id FK "시즌번호 | NN"
        SMALLINT turn_no "턴 번호 | NN"
        BIGINT asset_id FK "종목번호 | NN"
        NUMERIC(19,4) price "가격 | NN"
        TIMESTAMPTZ created_at "생성일시 | NN | now()"
    }
    LINEUP["라인업 (lineup)"] {
        BIGINT id PK "라인업번호 | NN | IDENTITY"
        BIGINT season_id FK "시즌번호 | NN"
        BIGINT asset_id FK "종목번호 | NN"
        VARCHAR(17) declared_position "선언 포지션 | NN"
        SMALLINT start_turn "시작 턴 | NN"
        SMALLINT end_turn "끝 턴 | NULL"
        TIMESTAMPTZ created_at "생성일시 | NN | now()"
        TIMESTAMPTZ updated_at "수정일시 | NN | now()"
    }
    FORMATION_CHANGE["포메이션 변경 (formation_change)"] {
        BIGINT id PK "변경번호 | NN | IDENTITY"
        BIGINT season_id FK "시즌번호 | NN"
        SMALLINT turn_no "턴 번호 | NN"
        SMALLINT before_goalkeeper "이전 골키퍼 비중 | NN"
        SMALLINT before_defender "이전 수비수 비중 | NN"
        SMALLINT before_midfielder "이전 미드필더 비중 | NN"
        SMALLINT before_forward "이전 공격수 비중 | NN"
        SMALLINT after_goalkeeper "이후 골키퍼 비중 | NN"
        SMALLINT after_defender "이후 수비수 비중 | NN"
        SMALLINT after_midfielder "이후 미드필더 비중 | NN"
        SMALLINT after_forward "이후 공격수 비중 | NN"
        VARCHAR(200) reason "사유 | NULL"
        TIMESTAMPTZ created_at "생성일시 | NN | now()"
    }
    TURN_FEED["턴 피드 (turn_feed)"] {
        BIGINT id PK "피드번호 | NN | IDENTITY"
        BIGINT season_id FK "시즌번호 | NN"
        SMALLINT turn_no "턴 번호 | NN"
        SMALLINT seq "표시 순서 | NN"
        VARCHAR(6) kind "종류 | NN"
        BIGINT asset_id FK "대상 종목번호 | NULL"
        BIGINT asset_group_id FK "대상 그룹번호 | NULL"
        BIGINT month_event_id FK "사건 태그번호 | NULL"
        BOOLEAN category_hidden "범주 비공개 여부 | NN | FALSE"
        VARCHAR(4) direction "방향 | NULL"
        SMALLINT strength "강도 | NULL"
        SMALLINT repeat_count "재생산 횟수 | NN | 0"
        VARCHAR(40) template_id "템플릿 id | NN"
        JSONB template_vars "템플릿 변수 | NN | 빈 객체"
        VARCHAR(300) body "문장 | NN"
        TIMESTAMPTZ created_at "생성일시 | NN | now()"
    }
    RECONCILIATION_LOG["대사 기록 (reconciliation_log)"] {
        BIGINT id PK "대사기록번호 | NN | IDENTITY"
        BIGINT season_id FK "시즌번호 | NN"
        SMALLINT turn_no "턴 번호 | NN"
        SMALLINT attempt_no "시도 번호 | NN"
        VARCHAR(20) check_code "검사 코드 | NN"
        VARCHAR(8) status "결과 | NN"
        NUMERIC(19,4) expected_value "기대값 | NULL"
        NUMERIC(19,4) actual_value "실제값 | NULL"
        NUMERIC(19,4) diff_value "차이 | NULL"
        INTEGER mismatch_count "불일치 수 | NN"
        VARCHAR(11) classification "분류 | NULL"
        JSONB detail "상세 | NULL"
        TIMESTAMPTZ created_at "생성일시 | NN | now()"
    }
    ASSET["종목 (asset)"]
    MONTH_BLOCK["월 블록 (month_block)"]
    MONTH_EVENT["달 사건 태그 (month_event)"]
    ASSET_GROUP["종목 그룹 (asset_group)"]
    MEMBER ||..o{ SEASON : "R9 시즌을 연다"
    SEASON ||..|{ SEASON_PATH : "R10 경로를 갖는다"
    MONTH_BLOCK ||..o{ SEASON_PATH : "R11 턴에 배정된다"
    SEASON ||..o{ TURN : "R12 턴이 쌓인다"
    SEASON ||..o{ TURN_PRICE : "R13 가격이 기록된다"
    ASSET ||..o{ TURN_PRICE : "R14 턴마다 가격을 갖는다"
    SEASON ||..o{ LINEUP : "R15 라인업을 갖는다"
    ASSET ||..o{ LINEUP : "R16 포지션이 선언된다"
    SEASON ||..o{ FORMATION_CHANGE : "R17 전술을 바꾼다"
    SEASON ||..o{ TURN_FEED : "R18 피드를 본다"
    MONTH_EVENT |o..o{ TURN_FEED : "R19 사건 피드가 된다"
    ASSET |o..o{ TURN_FEED : "R20 종목 피드이다"
    ASSET_GROUP |o..o{ TURN_FEED : "R21 그룹 피드이다"
    SEASON ||..o{ RECONCILIATION_LOG : "R22 대사된다"
    MEMBER ||..o{ REFRESH_TOKEN : "R33 토큰을 발급받는다"
    REFRESH_TOKEN |o..o| REFRESH_TOKEN : "R34 다음 토큰으로 회전한다"
```

### 6.2 관계 요약

R9–R22와 R33–R34는 3.1의 같은 번호와 같다. 모두 비식별 `..`이다 — 자식의 PK가 대리 키 `id`라서 부모 키를 PK에 넣지 않는다. FK가 없는 연결은 이유가 있다: `season.base_date` ↛ `asset_position`(UNIQUE가 `(asset_id, base_date)`라 단독 참조 불가 → 검증 규칙 S2), `turn_price` ↛ `turn`(R13의 근거), `turn` ↛ `season_path`(턴 번호만 같다).

| # | 부모 → 자식 | 카디널리티 | 선 | 근거 |
|---|---|---|---|---|
| R9 | `member` → `season` | 1 : 0..N | 비식별 `..` | 질문 1. 진행 중 시즌 최대 3개는 서비스 규칙(6.5) |
| R10 | `season` → `season_path` | 1 : 1..N | 비식별 `..` | 최소 1·개수 = `path_length`는 검증 규칙 S1(DDL은 부모를 먼저 INSERT하므로 최소를 못 막는다) |
| R11 | `month_block` → `season_path` | 1 : 0..N | 비식별 `..` | 턴마다 실제 달 하나. 같은 달이 여러 턴·시즌에 배정될 수 있다 |
| R12 | `season` → `turn` | 1 : 0..N | 비식별 `..` | 턴마다 한 행(`uq_turn_season_turn`). 0턴 행은 없다 |
| R13 | `season` → `turn_price` | 1 : 0..N | 비식별 `..` | `turn`을 부모로 두지 않는다 — 0턴 가격에는 `turn` 행이 없고 같은 트랜잭션에서 가격을 먼저 넣는다 |
| R14 | `asset` → `turn_price` | 1 : 0..N | 비식별 `..` | 시즌 기준일 풀의 모든 종목이 턴마다 한 행(대사 규칙 12, 검증 규칙 S3) |
| R15 | `season` → `lineup` | 1 : 0..N | 비식별 `..` | 보유 구간마다 한 행(질문 6) |
| R16 | `asset` → `lineup` | 1 : 0..N | 비식별 `..` |  |
| R17 | `season` → `formation_change` | 1 : 0..N | 비식별 `..` | 변경 이력(질문 7) |
| R18 | `season` → `turn_feed` | 1 : 0..N | 비식별 `..` | 턴마다 0개 이상, 순서 `seq` |
| R19 | `month_event` → `turn_feed` | 0..1 : 0..N | 비식별 `..` | `ck_turn_feed_event`: `kind = 'EVENT'`일 때만 있다 |
| R20 | `asset` → `turn_feed` | 0..1 : 0..N | 비식별 `..` | `ck_turn_feed_target_kind`가 종류별 대상을 정한다 |
| R21 | `asset_group` → `turn_feed` | 0..1 : 0..N | 비식별 `..` | `SPREAD`(확대)가 그룹을 가리킨다 |
| R22 | `season` → `reconciliation_log` | 1 : 0..N | 비식별 `..` | (시도, 규칙)마다 한 행 |
| R33 | `member` → `refresh_token` | 1 : 0..N | 비식별 `..` | `fk_refresh_token_member`. A member may hold several live families at once (one per login/device). / 회원은 살아 있는 묶음을 동시에 여럿 가질 수 있다(로그인·기기마다 하나) |
| R34 | `refresh_token` 부모 → 자식 | 0..1 : 0..1 | 비식별 `..` | 복합 FK `fk_refresh_token_parent (parent_id, member_id, family_id)` → `refresh_token (id, member_id, family_id)`(D29). The child is in the same family and of the same member; one child per parent. / 자식은 같은 묶음·같은 회원이고 부모마다 자식은 하나다 |

### 6.3 엔티티 정의서

노출 구분(`[노출]`/`[복기 전용]`/`[내부]`)은 코멘트 앞머리에 붙는다. 금액 `₩`는 `NUMERIC(19,4)` + 원 단위 CHECK이다. 포메이션 비중은 `SMALLINT` 정수 %이다. 가변 엔티티(`member`, `season`, `lineup`, `refresh_token`)만 `updated_at`을 갖는다. 모든 FK는 `ON DELETE RESTRICT ON UPDATE RESTRICT`이다(2절).

#### 회원 (member)

| 키 | 논리명 | 물리명 | 타입 | NULL | 기본값 | 코멘트 |
| --- | --- | --- | --- | --- | --- | --- |
| PK | 회원번호 | id | BIGINT | NN | IDENTITY | `[내부]` `pk_member` |
| UK | 이메일 | email | VARCHAR(255) | NN |  | `[내부]` `uq_member_email`: `CREATE UNIQUE INDEX uq_member_email ON member (lower(email))` — 표현식 유일 인덱스라 제약이 아니라 `pg_indexes`에 있다(2절). 일반 UNIQUE는 두지 않는다(`lower()` 유일이 포함). v1 동작 `a@x.com` = `A@X.COM`을 유지한다. 형식 검사는 DB가 아니라 MVP `@Valid`가 맡는다 |
|  | 이름 | name | VARCHAR(50) | NN |  | `[노출]` 표시 이름 |
|  | 비밀번호 해시 | password | VARCHAR(255) | NN |  | `[내부]` 해시만 저장(BCrypt 60자 수용), 평문 금지. 이름은 PLAN 용어를 유지한다(v1) |
|  | 가입일시 | created_at | TIMESTAMPTZ | NN | now() | `[내부]` |
|  | 수정일시 | updated_at | TIMESTAMPTZ | NN | now() | `[내부]` 가변 엔티티(D6) |
|  | 역할 | role | VARCHAR(5) | NN | 'USER' | `[내부]` `ck_member_role`: `role IN ('USER','ADMIN')`. Authorization role; ADMIN only guards local dev endpoints in v0.1 (SEC-04). Added by V4 as the last column. / 권한 역할. v0.1에서 ADMIN은 local 개발용 엔드포인트만 지킨다(SEC-04). V4가 마지막 열로 더한다 |

#### 갱신 토큰 (refresh_token)

One row per issued refresh token; only the SHA-256 hash is stored. A family is one login: a root row, then one child per rotation (D39). / 발급한 갱신 토큰마다 한 행, SHA-256 해시만 저장한다. 묶음은 로그인 한 번이다: 뿌리 행 하나, 회전마다 자식 하나(D39).

| 키 | 논리명 | 물리명 | 타입 | NULL | 기본값 | 코멘트 |
| --- | --- | --- | --- | --- | --- | --- |
| PK | 토큰번호 | id | BIGINT | NN | IDENTITY | `[내부]` `pk_refresh_token`. `uq_refresh_token_id_member_family (id, member_id, family_id)` is the target of the composite FK of R34 (D29). / R34 복합 FK의 대상이다(D29) |
| FK | 회원번호 | member_id | BIGINT | NN |  | `[내부]` → member.id (R33). `fk_refresh_token_member`, `idx_refresh_token_member`. The member who logged in. / 로그인한 회원 |
|  | 토큰 묶음 | family_id | UUID | NN |  | `[내부]` Random per login; every row of one family shares it (D39). / 로그인마다 무작위로 정하며 한 묶음의 모든 행이 같은 값을 갖는다(D39) |
| FK | 이전 토큰번호 | parent_id | BIGINT | NULL |  | `[내부]` → refresh_token.id (R34). `fk_refresh_token_parent`, `uq_refresh_token_parent_id`. NULL = root; set once at insert and never updated. `ck_refresh_token_parent_before`: `parent_id IS NULL OR parent_id < id`. / NULL이면 뿌리이고 INSERT 때 한 번만 정하며 바꾸지 않는다 |
|  | 토큰 해시 | token_hash | VARCHAR(64) | NN |  | `[내부]` `uq_refresh_token_token_hash`. Lowercase hex SHA-256 of the raw token value; the raw value is never stored. `ck_refresh_token_hash_format`: `token_hash ~ '^[0-9a-f]{64}$'`. / 원본 토큰 값의 SHA-256 16진수(소문자)이며 원본은 저장하지 않는다 |
|  | 만료일시 | expires_at | TIMESTAMPTZ | NN |  | `[내부]` `ck_refresh_token_expiry`: `expires_at > created_at`. The lifetime itself is configuration (SEC-03), not a CHECK. / 수명 자체는 설정(SEC-03)이지 CHECK가 아니다 |
|  | 폐기일시 | revoked_at | TIMESTAMPTZ | NULL |  | `[내부]` NULL = live. `ck_refresh_token_revoked_at`: `revoked_at IS NULL OR revoked_at >= created_at`. / NULL이면 살아 있다 |
|  | 폐기 사유 | revoked_reason | VARCHAR(14) | NULL |  | `[내부]` `ck_refresh_token_revoked_reason`: `revoked_reason IN ('ROTATED','LOGOUT','REUSE_DETECTED')`; `ck_refresh_token_revoked_pair`: `(revoked_at IS NULL) = (revoked_reason IS NULL)`. ROTATED = replaced by a child, LOGOUT = the member logged out, REUSE_DETECTED = a rotated token was presented again and the family was killed. / ROTATED는 자식으로 교체됨, LOGOUT은 로그아웃, REUSE_DETECTED는 이미 회전한 토큰이 다시 제시되어 묶음을 폐기함 |
|  | 발급일시 | created_at | TIMESTAMPTZ | NN | now() | `[내부]` |
|  | 수정일시 | updated_at | TIMESTAMPTZ | NN | now() | `[내부]` The revoke UPDATE is the only change after insert, so this is a mutable entity (D6). / 폐기 UPDATE가 INSERT 뒤의 유일한 변경이라 가변 엔티티이다(D6) |

- `uq_refresh_token_family_live`: `CREATE UNIQUE INDEX uq_refresh_token_family_live ON refresh_token (family_id) WHERE revoked_at IS NULL` — at most one live token per family, so a refresh race cannot fork a family. / 묶음마다 살아 있는 토큰은 최대 하나라 동시 갱신이 묶음을 갈라놓지 못한다.
- `uq_refresh_token_family_root`: `CREATE UNIQUE INDEX uq_refresh_token_family_root ON refresh_token (family_id) WHERE parent_id IS NULL` — one root per family. / 묶음마다 뿌리는 하나다.
- Rotation order: revoke the presented token (`ROTATED`) first, then insert the child — the live-family index rejects the reverse order (the same pattern as `uq_lineup_open`). / 회전 순서: 제시된 토큰을 먼저 폐기(`ROTATED`)하고 자식을 넣는다. 반대 순서는 살아 있는 묶음 인덱스가 거절한다(`uq_lineup_open`과 같은 방식).

#### 시즌 (season)

| 키 | 논리명 | 물리명 | 타입 | NULL | 기본값 | 코멘트 |
| --- | --- | --- | --- | --- | --- | --- |
| PK | 시즌번호 | id | BIGINT | NN | IDENTITY | `[내부]` `pk_season` |
| FK | 회원번호 | member_id | BIGINT | NN |  | `[내부]` → member.id (R9). `fk_season_member`, `idx_season_member`. "진행 중 시즌 최대 3개"는 행 집합 규칙이라 서비스가 검사한다(6.5의 서비스 규칙) |
|  | 시즌 상태 | status | VARCHAR(11) | NN | 'IN_PROGRESS' | `[노출]` `ck_season_status`: `status IN ('IN_PROGRESS','ABANDONING','FINISHED','HALTED','PAUSED','VOID')`. `ABANDONING` = 포기한 뒤 남은 턴을 자동 진행하는 중(SPRING_JPA §5.3). 포기한 시즌도 끝나면 `FINISHED`(PLAN §4.1-7). `HALTED` = stopped after repeated reconciliation failures of one turn (MVP-15, Flyway V7); resume restores `IN_PROGRESS`, or `ABANDONING` when `abandoned_turn_no` is set. / `HALTED` = 한 턴의 대사 실패가 거듭되어 멈춘 상태(MVP-15, Flyway V7). 재개하면 `IN_PROGRESS`로, `abandoned_turn_no`가 있으면 `ABANDONING`으로 돌아간다. `PAUSED` / `VOID` (AG-02 A5, Flyway V14, agent seasons only / 에이전트 시즌만): `PAUSED` = stopped at the current turn by the runner, resumes to `IN_PROGRESS` at the same turn; not resumed within 7 days it becomes `ABANDONING` at that turn (the stored row is converted lazily by the service from the clock at the season's next pause, resume, abandon or void attempt, no scheduler; a paused or abandoning season blocks a new season of the agent and an overdue pause cannot be voided; reads and the views `obs.agent_season` and `obs.season_summary` already show an overdue pause as `ABANDONING`) / 러너가 현재 턴에서 멈춘 상태, 재개하면 같은 턴의 `IN_PROGRESS`, 7일 안에 재개하지 않으면 그 턴에서 `ABANDONING`(스케줄러 없이 서비스가 시계로 적용). `VOID` = terminal, the turn stays; never scored, so ratings and `season_score` (which read `FINISHED` only) leave it out, and it is not counted in the 3 in-progress seasons / 끝 상태, 턴은 그대로. 채점하지 않으므로(레이팅·`season_score`는 `FINISHED`만 읽는다) 빠지고 진행 중 3개에 세지 않는다. 채점 단계 상태(`SCORING`)는 SPRING_JPA §12-1이 정해지면 목록에 더한다 |
|  | 일시 정지 시각 | paused_at | TIMESTAMPTZ | NULL |  | `[내부]` Start of the current pause; NULL unless `PAUSED`. `ck_season_paused_at`: `(status = 'PAUSED') = (paused_at IS NOT NULL)`. The 7 days run from it / 현재 일시 정지의 시작. `PAUSED`일 때만 값이 있다. 7일은 이 값에서 센다 (V14) |
|  | 무효 사유 | void_reason | VARCHAR(20) | NULL |  | `[내부]` `ck_season_void_reason`: `void_reason IN ('MODEL_GONE','ENGINE_DEFECT','RUNNER_DEFECT')`; `ck_season_void_status`: `(status = 'VOID') = (void_reason IS NOT NULL)` (V14) |
|  | 무효 메모 | void_note | VARCHAR(500) | NULL |  | `[내부]` Defect record, required with the reason, never blank, holds no key, prompt or reply. `ck_season_void_note`: `(void_reason IS NULL) = (void_note IS NULL) AND (void_note IS NULL OR btrim(void_note) <> '')` / 결함 기록. 사유와 함께 필수, 공백 불가, 키·프롬프트·응답을 싣지 않는다 (V14) |
|  | 경로 길이 | path_length | SMALLINT | NN |  | `[노출]` 총 턴 수. `ck_season_path_length`: `path_length > 0`(Q9 — 길이 목록은 서비스 규칙: Phase 0 SQL은 10, Phase 0 API는 12·24·60, 120은 전체 적재 뒤 MVP) |
|  | 현재 턴 | current_turn_no | SMALLINT | NN | 0 | `[노출]` 마지막으로 적용된 턴(0 = 시즌 시작·팀 구성 단계, D23). `ck_season_current_turn_no`: `current_turn_no BETWEEN 0 AND path_length`. `ck_season_finished_turn`: `status <> 'FINISHED' OR current_turn_no = path_length` |
|  | 포기 턴 | abandoned_turn_no | SMALLINT | NULL |  | `[노출]` 포기한 턴. NULL = 포기하지 않음. `ck_season_abandoned_turn_no`: `abandoned_turn_no IS NULL OR abandoned_turn_no BETWEEN 0 AND current_turn_no`. `ck_season_abandoning`: `status <> 'ABANDONING' OR abandoned_turn_no IS NOT NULL`. `ck_season_abandoned_status`: `status <> 'IN_PROGRESS' OR abandoned_turn_no IS NULL` — 진행 중인 시즌에 포기 턴이 있는 상태를 막는다(`FINISHED`는 양쪽 허용). "3턴 안에 포기 = 미시작"(PLAN §4.1-7)은 이 값에서 조회한다 Exposed on `SeasonDto` since MVP-14; "not started" = human member and value < 3, derived, not stored. / MVP-14부터 `SeasonDto`에 싣는다. '미시작' = 사람 회원이고 값 < 3, 저장하지 않고 계산한다. |
|  | 시드 | seed | BIGINT | NN |  | `[내부]` 경로·피드·예상 분포 난수의 원천(PLAN §4.2·§4.3·§4.13). 같은 시드 = 같은 경로라 시즌이 끝나기 전에는 어디에도 나가지 않는다 |
|  | 엔진 버전 | engine_version | VARCHAR(20) | NN |  | `[내부]` 재현성을 위한 값(PLAN §4.2). Phase 0의 값 예: `p0-sql`(손 경로), `p0-boot6-v1`(Java 단순 부트스트랩, P0-29), `m2-sb6-v1`(엔진 정상 블록 부트스트랩), `m2-sbc6-v1`(같은 규칙에 국면 전이 횟수로 블록 시작 국면을 고르는 판, M2-09). / Also `m2-sb6-v1` (engine stationary bootstrap) and `m2-sbc6-v1` (the same rule choosing each block's starting regime from transition counts, M2-09). |
|  | 데이터 스냅샷 날짜 | data_snapshot_date | DATE | NN |  | `[내부]` 역사 데이터를 고정한 날짜(PLAN §4.2) |
|  | 기준일 | base_date | DATE | NN |  | `[내부]` 이 시즌이 쓰는 `asset_position` 스냅샷의 기준일(Q2, D14). **FK 대상이 없다** — `asset_position`의 UNIQUE는 `(asset_id, base_date)`라 `base_date` 단독을 참조할 수 없다. 그 기준일의 풀이 있고 판정이 채워졌는지는 검증 규칙 S2가 본다 |
|  | 초기 자금 | initial_cash | NUMERIC(19,4) | NN |  | `[노출]` ₩. 초기 자금(기본 ₩100,000,000 — 2026-11-21에 ₩30,000,000에서 변경, PLAN §4.1-1; Phase 0 연습 시즌 SQL은 ₩30,000,000 유지). `ck_season_initial_cash_pos`: `initial_cash > 0`, `ck_season_initial_cash_won`: `initial_cash = ROUND(initial_cash, 0) AND initial_cash <> 'NaN'::numeric`. DB 기본값을 두지 않는다 — 시즌을 만들 때 값을 박아 재현성을 지킨다(D30). 첫 `DEPOSIT`의 금액과 같다(대사 규칙 1) |
|  | 국내 수수료율 | fee_rate_kr | NUMERIC(12,8) | NN |  | `[노출]` 국내(`asset.market = 'KR'`) 종목의 체결 수수료율, 매수·매도 같음(PLAN §4.6). 초안 0.00015000(0.015%, 국내 증권사 공개 요율 중앙값). `ck_season_fee_rate_kr`: `fee_rate_kr >= 0 AND fee_rate_kr < 1`. 시즌에 박아 두어야 요율이 바뀐 뒤에도 지난 시즌을 검산(대사 규칙 14)·재현할 수 있다(D30) |
|  | 미국 수수료율 | fee_rate_us | NUMERIC(12,8) | NN |  | `[노출]` 미국(`asset.market = 'US'`) 종목의 위탁 수수료율, 매수·매도 같음(PLAN §4.6). 초안 0.00250000(0.25%). `ck_season_fee_rate_us`: `fee_rate_us >= 0 AND fee_rate_us < 1`. 미국 종목의 체결 요율은 이 값에 `fx_spread_rate`를 더한 값이다(대사 규칙 14). 시즌에 박는 이유는 `fee_rate_kr`과 같다(D30) |
|  | 환전 비용률 | fx_spread_rate | NUMERIC(12,8) | NN |  | `[노출]` 미국 종목을 사고팔 때마다 붙는 환전 비용률(PLAN §4.6). 초안 0.00400000(0.40%, 소유자 결정 2026-11-08 — PLAN §13). `ck_season_fx_spread_rate`: `fx_spread_rate >= 0 AND fx_spread_rate < 1`. 국내 종목에는 붙지 않는다. 별도 원장 유형 없이 체결 수수료 한 값에 합쳐 `FEE` 한 행으로 남는다(D4). 시즌에 박는 이유는 `fee_rate_kr`과 같다(D30) |
|  | 위험 선언 | risk_limit | NUMERIC(12,8) | NN |  | `[노출]` 감수할 최대 낙폭, **0 이하 소수**(−0.20 = −20%, `asset_position.max_drawdown`·`turn.drawdown`과 같은 부호). `ck_season_risk_limit`: `risk_limit IN (-0.10, -0.20, -0.30, -0.40)`(PLAN §4.1-1). 시즌 내내 고정(PLAN §4.10) |
|  | 이름 방식 | name_mode | VARCHAR(5) | NN | 'REAL' | `[노출]` Name mode, fixed at start (PLAN §4.17, INT-01, Flyway V22). `ck_season_name_mode`: `name_mode IN ('REAL','BLIND')`. `BLIND` = individual stocks are shown under labels from `season_asset_label` until the review. / 시작 때 고정하는 이름 방식. `BLIND`이면 개별 주식을 복기 전까지 `season_asset_label`의 이름표로 보인다. |
|  | 이름표 규칙 판 | label_rule_version | VARCHAR(20) | NULL |  | `[내부]` Label rule of a blind season, e.g. `lbl-v1`. `ck_season_label_rule`: `(name_mode = 'BLIND') = (label_rule_version IS NOT NULL) AND (label_rule_version IS NULL OR label_rule_version ~ '^lbl-v[1-9][0-9]*$')` (V22). / 블라인드 시즌의 이름표 규칙, 예: `lbl-v1`. |
|  | 시작 골키퍼 비중 | start_goalkeeper | SMALLINT | NN |  | `[노출]` 시작 포메이션의 골키퍼(현금) 비중, 정수 %(PLAN §4.10, 질문 7). `ck_season_start_formation_sum`: 네 값의 합 = 100. `ck_season_start_formation_range`: 네 값 모두 `BETWEEN 0 AND 100`(합 100만으로는 −10·110을 못 막는다). `ck_season_start_goalkeeper_min`: `start_goalkeeper >= 1` — 현금은 골키퍼이고 0%이면 팀이 아니다 |
|  | 시작 수비수 비중 | start_defender | SMALLINT | NN |  | `[노출]` 시작 포메이션의 수비수 비중(위 CHECK 3개가 함께 건다) |
|  | 시작 미드필더 비중 | start_midfielder | SMALLINT | NN |  | `[노출]` 시작 포메이션의 미드필더 비중 |
|  | 시작 공격수 비중 | start_forward | SMALLINT | NN |  | `[노출]` 시작 포메이션의 공격수 비중(`FORWARD_*` 3종을 묶은 값, PLAN §4.10) |
|  | 현재 골키퍼 비중 | current_goalkeeper | SMALLINT | NN |  | `[노출]` 현재 포메이션 — **의도적 중복**(PLAN §5.3-7). `ck_season_current_formation_sum`, `ck_season_current_formation_range`, `ck_season_current_goalkeeper_min`이 시작 값과 같은 규칙을 건다. 마지막 `formation_change`의 이후 값과 같은지는 대사 규칙 15 |
|  | 현재 수비수 비중 | current_defender | SMALLINT | NN |  | `[노출]` 현재 포메이션의 수비수 비중 |
|  | 현재 미드필더 비중 | current_midfielder | SMALLINT | NN |  | `[노출]` 현재 포메이션의 미드필더 비중 |
|  | 현재 공격수 비중 | current_forward | SMALLINT | NN |  | `[노출]` 현재 포메이션의 공격수 비중 |
|  | 낙관적 락 버전 | version | BIGINT | NN | 0 | `[내부]` `@Version`(SPRING_JPA §4.1·§5.3) |
|  | 생성일시 | created_at | TIMESTAMPTZ | NN | now() | `[내부]` |
|  | 수정일시 | updated_at | TIMESTAMPTZ | NN | now() | `[내부]` 가변 엔티티 |

- `season`의 상태·포메이션·위험 선언은 PLAN §4.1·§4.10의 값이다. `mode`(감독/전망, M4)와 `style_master_id`(EXT)는 3.2의 컬럼 스케치이며 해당 단계가 `ALTER TABLE`로 더하므로 이 정의서에 넣지 않는다. 월 적립금·소음 수준은 EXT다.
- 시작·현재 포메이션 8개와 `current_turn_no`·`status`는 이력과 겹치는 **의도적 중복**이다(현재 포메이션 ↔ `formation_change`는 대사 규칙 15). 위험 선언은 시즌 내내 바뀌지 않는다.
- CHECK 21개: 상태 1, 턴 4(`path_length`, `current_turn_no`, `finished_turn`, `abandoned_turn_no`), 포기 2(`abandoning`, `abandoned_status`), 금액 2, 요율 3(`fee_rate_kr`, `fee_rate_us`, `fx_spread_rate`), 위험 1, 포메이션 6, 이름 방식 2(`name_mode`, `label_rule`, V22). 포함 관계 CHECK(`range` ⊇ `goalkeeper_min`의 일부)는 2절 규칙대로 일부러 둔다.

#### 시즌 경로 (season_path)

| 키 | 논리명 | 물리명 | 타입 | NULL | 기본값 | 코멘트 |
| --- | --- | --- | --- | --- | --- | --- |
| PK | 경로번호 | id | BIGINT | NN | IDENTITY | `[내부]` `pk_season_path` |
| FK | 시즌번호 | season_id | BIGINT | NN |  | `[내부]` → season.id (R10). `fk_season_path_season`. `uq_season_path_season_turn (season_id, turn_no)`의 앞 컬럼이라 FK 인덱스를 겸한다 |
|  | 턴 번호 | turn_no | SMALLINT | NN |  | `[노출]` `ck_season_path_turn_no`: `turn_no >= 1`(0턴은 기준일 — 블록이 없다). 상한과 빈틈 없음은 검증 규칙 S1 |
| FK | 월 블록번호 | month_block_id | BIGINT | NN |  | `[복기 전용]` 이 턴에 배정된 실제 달 → month_block.id (R11). `fk_season_path_month_block`, `idx_season_path_month_block` — 최근 시즌과 같은 블록의 반복을 피하는 조회(PLAN §4.2). 시즌 종료 전에는 어디에도 나가지 않는다 |
|  | 생성일시 | created_at | TIMESTAMPTZ | NN | now() | `[내부]` |

불변(SPRING_JPA §4.4). 시즌 시작 트랜잭션에서 전부 저장한다(SPRING_JPA §5.3). 시즌 종료 전에는 `month_block_id`가 어디에도 나가지 않는다 — 날짜와 사건이 곧 이 값이다.

#### 턴 스냅샷 (turn)

| 키 | 논리명 | 물리명 | 타입 | NULL | 기본값 | 코멘트 |
| --- | --- | --- | --- | --- | --- | --- |
| PK | 턴 스냅샷번호 | id | BIGINT | NN | IDENTITY | `[내부]` `pk_turn` |
| FK | 시즌번호 | season_id | BIGINT | NN |  | `[내부]` → season.id (R12). `fk_turn_season`. `uq_turn_season_turn (season_id, turn_no)`의 앞 컬럼 — "같은 턴 두 번"의 마지막 안전망(SPRING_JPA §5.3) |
|  | 턴 번호 | turn_no | SMALLINT | NN |  | `[노출]` `ck_turn_turn_no`: `turn_no >= 1`(0턴 행은 없다 — 0턴 값은 `turn_price`와 `cash_ledger`에 있다) |
|  | 현금 잔액 | cash_balance | NUMERIC(19,4) | NN |  | `[노출]` ₩. 스냅샷 시점의 `cash_account.balance` |
|  | 보유 평가액 | holdings_value | NUMERIC(19,4) | NN |  | `[노출]` ₩. Σ 보유 수량 × `turn_price(t)`(PLAN §5.2 평가액, 대사 규칙 11) |
|  | 총 평가액 | total_value | NUMERIC(19,4) | NN |  | `[노출]` ₩. `ck_turn_total_value`: `total_value = holdings_value + cash_balance`. SPRING_JPA §6이 이 이름을 쓴다 |
|  | 골키퍼 평가액 | goalkeeper_value | NUMERIC(19,4) | NN |  | `[노출]` ₩. 선언 포지션(`lineup`) 기준 포지션별 평가액, **현금은 골키퍼**에 들어간다(PLAN §4.10). `ck_turn_position_sum`: 네 값의 합 = `total_value`. `ck_turn_goalkeeper_cash`: `goalkeeper_value >= cash_balance`. 비중 = 값 ÷ `total_value`는 조회가 계산한다(D24) |
|  | 수비수 평가액 | defender_value | NUMERIC(19,4) | NN |  | `[노출]` ₩. `DEFENDER` 평가액 |
|  | 미드필더 평가액 | midfielder_value | NUMERIC(19,4) | NN |  | `[노출]` ₩. `MIDFIELDER` 평가액 |
|  | 공격수 평가액 | forward_value | NUMERIC(19,4) | NN |  | `[노출]` ₩. `FORWARD_TARGET`·`FORWARD_BREAKOUT`·`FORWARD_DEFENSIVE` 3종을 공격으로 묶은 평가액. 금액 7개(`cash_balance`~`forward_value`)에 `ck_turn_amounts_nonneg`(모두 `>= 0`)와 `ck_turn_amounts_won`(모두 원 단위이고 NaN 아님, D32)이 건다 |
|  | 누적 낙폭 | drawdown | NUMERIC(12,8) | NN |  | `[노출]` 0 이하. `total_value ÷ max(initial_cash, 1..t턴의 total_value) − 1` — 초기 자금을 시작 고점에 포함하므로 팀 구성 수수료도 손실로 반영한다(PLAN §4.6 "비용은 반드시 결과에"). `ck_turn_drawdown`: `drawdown BETWEEN -1 AND 0`. 8자리 반올림은 **정수 산술로 정확히 한 번**(HALF_UP, 0에서 먼 쪽)이다: 고점 − 총액 = n, 고점 = d일 때 −`div(2·n·10^8 + d, 2·d)` ÷ 10^8(나눗셈 결과를 유한 자릿수로 끊은 뒤 다시 대입 반올림하면 이론상 이중 반올림이라 정밀하게 바꿨다 — D37). 규칙 11이 `ROUND((총액 − 고점) ÷ 고점, 8)`로 다른 식에서 대조한다 |
|  | 생성일시 | created_at | TIMESTAMPTZ | NN | now() | `[내부]` |

- 공통 CHECK 2개: `ck_turn_amounts_nonneg`(금액 7개 모두 `>= 0`), `ck_turn_amounts_won`(7개 모두 원 단위이고 NaN 아님 — NaN끼리는 `total_value = holdings_value + cash_balance`도 참이 된다, D32). CHECK는 모두 7개다.
- **스냅샷 시점:** 턴 t를 적용하는 트랜잭션에서 `turn_price(t)` INSERT 뒤, 그 순간의 보유·현금·열린 `lineup`으로 만든다(SPRING_JPA §5.3 5 → 7단계). 불변이다. 기준 포트폴리오 4개의 턴별 값은 이 테이블에 두지 않는다(MVP에서 다시 볼 것, 8절).

#### 턴 가격 (turn_price)

| 키 | 논리명 | 물리명 | 타입 | NULL | 기본값 | 코멘트 |
| --- | --- | --- | --- | --- | --- | --- |
| PK | 가격번호 | id | BIGINT | NN | IDENTITY | `[내부]` `pk_turn_price` |
| FK | 시즌번호 | season_id | BIGINT | NN |  | `[내부]` → season.id (R13). `fk_turn_price_season`. `uq_turn_price_season_turn_asset (season_id, turn_no, asset_id)`의 앞 컬럼이라 FK 인덱스를 겸한다 |
|  | 턴 번호 | turn_no | SMALLINT | NN |  | `[노출]` `ck_turn_price_turn_no`: `turn_no >= 0`(0턴 = 기준일 가격) |
| FK | 종목번호 | asset_id | BIGINT | NN |  | `[내부]` → asset.id (R14). `fk_turn_price_asset`, `idx_turn_price_asset` |
|  | 가격 | price | NUMERIC(19,4) | NN |  | `[노출]` ₩, **원화 환산 포함**. `ck_turn_price_price_pos`: `price > 0`, `ck_turn_price_price_won`: `price = ROUND(price, 0) AND price <> 'NaN'::numeric`. 0턴 = `round(base_price × base_fx_rate, 0)`, t턴 = `round(0턴 가격 × Π(1+r현지)(1+r환율), 0)` — PLAN §5.2 문자 그대로(D16). 체결·평가의 **유일한** 가격이다(대사 규칙 13) |
|  | 생성일시 | created_at | TIMESTAMPTZ | NN | now() | `[내부]` |

- **행 집합:** 턴마다 **시즌 기준일 풀 전체**(`asset_position.base_date = season.base_date`의 종목) — SPRING_JPA §12-6의 초안. 완전성은 대사 규칙 12와 검증 규칙 S3가 본다.
- **누적 곱은 저장하지 않는다**(D25). `NUMERIC(12,8)`로 저장하면 그 순간 반올림돼 PLAN §5.2의 "정확한 소수 유지"가 깨지고, 정밀도 무제한 `NUMERIC`은 2절 타입 규칙 밖이다. 매 턴 `season_path`와 수익률에서 다시 곱한다(60턴 × 약 180종목, 무시할 비용).
- **시즌 중 종목 정보**로 나가는 것은 종목명·시장·유형·그룹·`turn_price`·시스템 판정·이력 비율이다. 나가지 않는 것은 `asset.listed_on`(복기 전용)과 턴별 `return_kind`다. 이력 비율(`ACTUAL` 비율)은 **재생 표본 전체**에서 계산하고 시즌 경로로 계산하지 않는다 — 경로 기준이면 턴이 지날수록 값이 바뀌어 단서가 된다.
- 지난 시즌의 금액은 이 스냅샷이 정본이라 역사 행(5절)을 정정해도 바뀌지 않는다.

#### 라인업 (lineup)

| 키 | 논리명 | 물리명 | 타입 | NULL | 기본값 | 코멘트 |
| --- | --- | --- | --- | --- | --- | --- |
| PK | 라인업번호 | id | BIGINT | NN | IDENTITY | `[내부]` `pk_lineup` |
| FK | 시즌번호 | season_id | BIGINT | NN |  | `[내부]` → season.id (R15). `fk_lineup_season`. `idx_lineup_season_asset (season_id, asset_id)`는 FK 인덱스를 겸하는 전체 인덱스이다 — `uq_lineup_open`은 열린 행만 담는 부분 인덱스라 FK 인덱스를 대신하지 못한다 |
| FK | 종목번호 | asset_id | BIGINT | NN |  | `[내부]` → asset.id (R16). `fk_lineup_asset`, `idx_lineup_asset` |
|  | 선언 포지션 | declared_position | VARCHAR(17) | NN |  | `[노출]` `ck_lineup_declared_position`: `declared_position IN ('GOALKEEPER','DEFENDER','MIDFIELDER','FORWARD_TARGET','FORWARD_BREAKOUT','FORWARD_DEFENSIVE')` — `ck_asset_position_system_position`과 글자 단위로 같은 목록(SPRING_JPA §4.1) |
|  | 시작 턴 | start_turn | SMALLINT | NN |  | `[노출]` 구간 시작(그 매수·지정의 `turn_no`) |
|  | 끝 턴 | end_turn | SMALLINT | NULL |  | `[노출]` 구간 끝. NULL = 보유 중. `ck_lineup_turns`: `start_turn >= 0 AND (end_turn IS NULL OR end_turn >= start_turn)` |
|  | 생성일시 | created_at | TIMESTAMPTZ | NN | now() | `[내부]` |
|  | 수정일시 | updated_at | TIMESTAMPTZ | NN | now() | `[내부]` 구간을 닫을 때 `end_turn`을 UPDATE하므로 가변 엔티티이다 |

- `uq_lineup_open`: `CREATE UNIQUE INDEX uq_lineup_open ON lineup (season_id, asset_id) WHERE end_turn IS NULL` — 같은 종목의 열린 구간 1개를 DDL이 강제한다(질문 6).
- 구간은 **반열림 [start_turn, end_turn)** 이다(D26). 턴 t에서 포지션을 바꾸면 이전 행의 `end_turn = t`, 새 행의 `start_turn = t`로 맞닿고 겹치지 않는다. `end_turn = start_turn`은 턴을 한 번도 겪지 않은 구간(같은 매매 구간 안에서 사고판 경우)으로 허용한다. 같은 종목의 모든 구간 쌍(열린 구간은 `end_turn` = +∞로 본다)이 겹치지 않음(`s1 < e2 AND s2 < e1`이면 겹침)은 대사 규칙 18이 본다.

#### 포메이션 변경 (formation_change)

| 키 | 논리명 | 물리명 | 타입 | NULL | 기본값 | 코멘트 |
| --- | --- | --- | --- | --- | --- | --- |
| PK | 변경번호 | id | BIGINT | NN | IDENTITY | `[내부]` `pk_formation_change`. 같은 턴의 여러 변경은 id 순(SPRING_JPA §5.4 "둘 다 기록") |
| FK | 시즌번호 | season_id | BIGINT | NN |  | `[내부]` → season.id (R17). `fk_formation_change_season`, `idx_formation_change_season_turn (season_id, turn_no)` |
|  | 턴 번호 | turn_no | SMALLINT | NN |  | `[노출]` 변경한 턴(그때의 `current_turn_no`). `ck_formation_change_turn_no`: `turn_no >= 0` |
|  | 이전 골키퍼 비중 | before_goalkeeper | SMALLINT | NN |  | `[노출]` 이전 포메이션 — 의도적 중복(직전 변경의 이후 값 또는 시작 값, 대사 규칙 15). `ck_formation_change_before_sum`: 합 = 100, `ck_formation_change_before_range`: 넷 모두 `BETWEEN 0 AND 100`, `ck_formation_change_before_goalkeeper_min`: `before_goalkeeper >= 1` |
|  | 이전 수비수 비중 | before_defender | SMALLINT | NN |  | `[노출]` 이전 수비수 비중 |
|  | 이전 미드필더 비중 | before_midfielder | SMALLINT | NN |  | `[노출]` 이전 미드필더 비중 |
|  | 이전 공격수 비중 | before_forward | SMALLINT | NN |  | `[노출]` 이전 공격수 비중 |
|  | 이후 골키퍼 비중 | after_goalkeeper | SMALLINT | NN |  | `[노출]` 이후 포메이션. `ck_formation_change_after_sum`, `ck_formation_change_after_range`, `ck_formation_change_after_goalkeeper_min`이 이전 값과 같은 규칙을 건다 |
|  | 이후 수비수 비중 | after_defender | SMALLINT | NN |  | `[노출]` 이후 수비수 비중 |
|  | 이후 미드필더 비중 | after_midfielder | SMALLINT | NN |  | `[노출]` 이후 미드필더 비중 |
|  | 이후 공격수 비중 | after_forward | SMALLINT | NN |  | `[노출]` 이후 공격수 비중 |
|  | 사유 | reason | VARCHAR(200) | NULL |  | `[노출]` 선택 한 줄 사유(PLAN §4.10). 복기에서 실제 사건 옆에 놓인다 |
|  | 생성일시 | created_at | TIMESTAMPTZ | NN | now() | `[내부]` |

- `ck_formation_change_changed`: 이전 4개와 이후 4개를 행 비교(`<>`)해 아무것도 바꾸지 않은 변경을 막는다(여덟 컬럼이 모두 NN이라 NULL 문제가 없다). CHECK는 8개다.
- `uq_formation_change_id_season_turn (id, season_id, turn_no)`은 `orders`의 복합 FK 대상이다(D29).
- **변경 비용은 저장하지 않는다**(D31): `formation_change_id`로 묶인 주문의 수수료·세금 합을 조회한다(PLAN §5.1 시즌 계좌 비고). 불변 엔티티라 나중에 비용을 채울 수 없다. 불변(SPRING_JPA §4.4).

#### 턴 피드 (turn_feed)

| 키 | 논리명 | 물리명 | 타입 | NULL | 기본값 | 코멘트 |
| --- | --- | --- | --- | --- | --- | --- |
| PK | 피드번호 | id | BIGINT | NN | IDENTITY | `[내부]` `pk_turn_feed`. `uq_turn_feed_id_season (id, season_id)` — `orders` 복합 FK의 대상(D29) |
| FK | 시즌번호 | season_id | BIGINT | NN |  | `[내부]` → season.id (R18). `fk_turn_feed_season`. `uq_turn_feed_season_turn_seq (season_id, turn_no, seq)`의 앞 컬럼이라 FK 인덱스를 겸한다 |
|  | 턴 번호 | turn_no | SMALLINT | NN |  | `[노출]` `ck_turn_feed_turn_no`: `turn_no >= 1` |
|  | 표시 순서 | seq | SMALLINT | NN |  | `[노출]` 그 턴 안의 표시 순서("보인 그대로"의 일부). `ck_turn_feed_seq`: `seq >= 1` |
|  | 종류 | kind | VARCHAR(6) | NN |  | `[복기 전용]` `ck_turn_feed_kind`: `kind IN ('RISE','FALL','ECHO','SPREAD','FADE','EVENT','NUDGE')` — 상승·하락·재생산·확대·소모·사건 카드·독려 알림(PLAN §4.13·§5.1). **시즌 중 DTO에 나가지 않는다**: `EVENT`가 보이면 "어느 항목이 신호였나"(복기에서 공개, PLAN §4.13)가 샌다. 화면 배치에 필요한 것은 `NUDGE` → 알림, 나머지 → 피드의 2분류뿐이며 DTO에서 파생한다. `kind`를 빼는 것만으로는 부족하다 — 피드 안에서 대상이 없는 항목은 `EVENT`뿐이므로(`ck_turn_feed_target_kind`) 시즌 중 DTO와 화면은 대상 유무·`template_id`·주문 동선으로 사건 카드를 가를 수 없게 만든다(MVP). **Done (MVP-12, alerts):** `NUDGE` rows are written by the turn advance after the feed rows; the turn result returns them in `alerts` and the others in `feed` (the only thing derived from `kind` during a season). **완료(MVP-12, 알림):** `NUDGE` 행은 턴 전환이 피드 행 뒤에 쓰고, 턴 결과는 이를 `alerts`로, 나머지를 `feed`로 돌려준다(시즌 중 `kind`에서 파생하는 것은 이 구분뿐이다) |
| FK | 대상 종목번호 | asset_id | BIGINT | NULL |  | `[노출]` 대상 종목 → asset.id (R20). `fk_turn_feed_asset`, `idx_turn_feed_asset`. 피드에서 주문으로 가는 동선의 출발점(`orders.source = 'FEED'`) |
| FK | 대상 그룹번호 | asset_group_id | BIGINT | NULL |  | `[노출]` 대상 그룹 → asset_group.id (R21). `fk_turn_feed_asset_group`, `idx_turn_feed_asset_group` |
| FK | 사건 태그번호 | month_event_id | BIGINT | NULL |  | `[복기 전용]` 사건 카드의 태그 → month_event.id (R19). `fk_turn_feed_month_event`, `idx_turn_feed_month_event`. 범주·유형은 **복사하지 않고** 이 id로만 가리킨다(D27) |
|  | 범주 비공개 여부 | category_hidden | BOOLEAN | NN | FALSE | `[내부]` 그 턴에 범주를 말하지 않는 카드(PLAN §4.11 고유 사건 예외 — 화면 문장은 소음과 같은 중립 문체, "범주 비공개" 글자는 내지 않는다)였는지(5.3 `month_event`의 희소 사건 규칙). 표본 수는 태그를 더 편집하면 바뀌므로 판정 결과를 저장해야 "보인 그대로"이다. `ck_turn_feed_category_hidden`: `NOT category_hidden OR kind = 'EVENT'` |
|  | 방향 | direction | VARCHAR(4) | NULL |  | `[내부]` `ck_turn_feed_direction`: `direction IN ('UP','DOWN')`(NULL 통과) — `month_event.direction`과 같은 코드. 문장에 반영된다 |
|  | 강도 | strength | SMALLINT | NULL |  | `[내부]` `ck_turn_feed_strength`: `strength BETWEEN 1 AND 3`(NULL 통과). 사건 카드는 `month_event.strength`, 소음은 관심 단계(P0-18) |
|  | 재생산 횟수 | repeat_count | SMALLINT | NN | 0 | `[내부]` `ck_turn_feed_repeat_count`: `repeat_count >= 0 AND (kind <> 'ECHO' OR repeat_count >= 1)` |
|  | 템플릿 id | template_id | VARCHAR(40) | NN |  | `[내부]` `feed/` 템플릿 id, **바꾸지 않는다** — 문장을 고치면 새 id(Q10) |
|  | 템플릿 변수 | template_vars | JSONB | NN | '{}' | `[내부]` 변수 값(종목명·그룹명·수익률·순위 …). `ck_turn_feed_template_vars`: `jsonb_typeof(template_vars) = 'object'`. 기본값은 빈 객체 |
|  | 문장 | body | VARCHAR(300) | NN |  | `[노출]` **렌더된 문장 — 사용자가 본 그대로**(Q10). 연도·날짜·풀 밖 고유명사·절대 수치 금지(P0-13 템플릿 검사, P0-18 생성 검사) |
|  | 생성일시 | created_at | TIMESTAMPTZ | NN | now() | `[내부]` |

- `ck_turn_feed_target_one`: `num_nonnulls(asset_id, asset_group_id) <= 1` — 종목과 그룹을 함께 가리키지 못한다.
- `ck_turn_feed_target_kind`: `(kind IN ('RISE','FALL','ECHO','FADE') AND num_nonnulls(asset_id, asset_group_id) = 1) OR (kind = 'SPREAD' AND asset_group_id IS NOT NULL) OR (kind = 'EVENT' AND asset_id IS NULL AND asset_group_id IS NULL) OR kind = 'NUDGE'` — 종류별로 대상이 정해진다(`NUDGE`는 대상 없음 가능).
- `ck_turn_feed_event`: `(kind = 'EVENT') = (month_event_id IS NOT NULL)`. CHECK는 11개다.
- 불변(SPRING_JPA §4.4). 사건 카드의 태그는 **그 턴 블록의 태그**여야 한다 → 검증 규칙 S5(다음 블록 참조 금지, PLAN §4.13). 지난 시즌의 피드는 이 스냅샷이 정본이라 사건 태그 정정에 바뀌지 않는다.

#### 대사 기록 (reconciliation_log)

| 키 | 논리명 | 물리명 | 타입 | NULL | 기본값 | 코멘트 |
| --- | --- | --- | --- | --- | --- | --- |
| PK | 대사기록번호 | id | BIGINT | NN | IDENTITY | `[내부]` `pk_reconciliation_log` |
| FK | 시즌번호 | season_id | BIGINT | NN |  | `[내부]` → season.id (R22). `fk_reconciliation_log_season`. `uq_reconciliation_log_season_turn_attempt_code (season_id, turn_no, attempt_no, check_code)`의 앞 컬럼이라 FK 인덱스를 겸한다 |
|  | 턴 번호 | turn_no | SMALLINT | NN |  | `[내부]` 검사한 턴. 턴 전환이면 **넘어가려던 턴**(t+1 — 롤백되면 `current_turn_no`보다 1 크다), 수동 검사(P0-16)면 현재 턴. `ck_reconciliation_log_turn_no`: `turn_no >= 0` |
|  | 시도 번호 | attempt_no | SMALLINT | NN |  | `[내부]` 같은 턴의 몇 번째 시도인지(롤백 뒤 재시도, 할당 규칙은 9절 P0-17). `ck_reconciliation_log_attempt_no`: `attempt_no >= 1` |
|  | 검사 코드 | check_code | VARCHAR(20) | NN |  | `[내부]` 대사 규칙 코드(7.5의 `check_code` 열과 1:1). `ck_reconciliation_log_check_code`: 17개 코드의 목록 CHECK(6.4 표) |
|  | 결과 | status | VARCHAR(8) | NN |  | `[내부]` `ck_reconciliation_log_status`: `status IN ('MATCH','MISMATCH')` |
|  | 기대값 | expected_value | NUMERIC(19,4) | NULL |  | `[내부]` 스칼라로 표현되는 항등식(현금 합, 평가액 …)의 기대값. 연속성처럼 스칼라가 아닌 규칙은 NULL. 수량 합도 담을 수 있어 원 단위 CHECK는 걸지 않는다. `ck_reconciliation_log_values`: `num_nulls(expected_value, actual_value, diff_value) IN (0, 3) AND (diff_value IS NULL OR diff_value = actual_value - expected_value) AND expected_value <> 'NaN'::numeric AND actual_value <> 'NaN'::numeric`. 차이의 NaN은 등식이 막는다(유한 − 유한은 NaN이 아니다) |
|  | 실제값 | actual_value | NUMERIC(19,4) | NULL |  | `[내부]` 실제 값(기대값과 같은 규칙 — 수량 합도 담아 원 단위 CHECK 없음) |
|  | 차이 | diff_value | NUMERIC(19,4) | NULL |  | `[내부]` 실제 − 기대(기대값과 같은 규칙 — 수량 합도 담아 원 단위 CHECK 없음). `ck_reconciliation_log_match_diff`: `status <> 'MATCH' OR diff_value IS NULL OR diff_value = 0` — 차이가 있는 일치를 막는다(역방향은 강제하지 않는다 — 항목별 상쇄) |
|  | 불일치 수 | mismatch_count | INTEGER | NN |  | `[내부]` 불일치 항목 수. `ck_reconciliation_log_mismatch`: `mismatch_count >= 0 AND (status = 'MATCH') = (mismatch_count = 0)` |
|  | 분류 | classification | VARCHAR(11) | NULL |  | `[내부]` 시차·조정·조사(PLAN §5.2 — MVP는 전부 `INVESTIGATE`). `ck_reconciliation_log_classification`: `classification IN ('TIMING','ADJUSTMENT','INVESTIGATE')`(NULL 통과). `ck_reconciliation_log_status_classification`: `(status = 'MATCH') = (classification IS NULL)` |
|  | 상세 | detail | JSONB | NULL |  | `[내부]` 불일치 항목 목록(주문 id·종목 id·행 id 등). 일치하면 NULL |
|  | 생성일시 | created_at | TIMESTAMPTZ | NN | now() | `[내부]` |

- `uq_reconciliation_log_season_turn_attempt_code`가 한 (시도, 규칙)당 한 행을 지킨다. CHECK는 9개다.
- **일치해도 기록한다**(PLAN §5.2). 성공한 턴은 턴 트랜잭션 안에서 함께 커밋되고, 실패한 턴은 롤백이 끝난 뒤 새 트랜잭션으로 기록된다(SPRING_JPA §6 `TurnFacade` — 락을 쥔 채 `REQUIRES_NEW`로 쓰면 기록기의 시즌 잠금(`attempt_no` 배정)이 그 락을 기다린다. FK 검사(`FOR KEY SHARE`)는 기다리지 않는다 — `TurnFacadeTransactionTest`). 불변(SPRING_JPA §4.4).

### 6.4 제약과 인덱스

한 행이 제약 하나다. 이름은 DDL의 `CONSTRAINT`/`CREATE INDEX` 이름과 글자 단위로 같아야 하며 DDL 검증 쿼리가 `pg_constraint`·`pg_indexes`와 자동 대조한다. 종류 `UQ`는 UNIQUE 제약, `UQI`는 UNIQUE **인덱스**(표현식·부분 — `pg_constraint`에 없고 `pg_indexes`에만 있다), `IDX`는 FK 인덱스나 조회 인덱스다. 표현식 유일 인덱스와 부분 유일 인덱스가 `pg_indexes`에 `uq_` 이름으로 나타나고 `pg_constraint`에는 없다(PostgreSQL 17.11에서 확인: `pg_indexes`의 정의는 `lower((email)::text)`와 `WHERE (end_turn IS NULL)`로 나온다). `jsonb_typeof`·`num_nonnulls`·`num_nulls`·`lower`·`ROUND(numeric, int)`는 모두 IMMUTABLE이라 CHECK·인덱스 식에 쓸 수 있고, 행 비교 `<>`도 CHECK에 쓸 수 있다. 행 비교에 NULL이 끼면 결과가 NULL이라 CHECK가 통과하므로 `ck_formation_change_changed`는 8개 컬럼이 모두 NN이어야 성립한다.

| 이름 | 종류 | 테이블 | 정의 |
|---|---|---|---|
| pk_member | PK | member | (id) |
| uq_member_email | UQI | member | (lower(email)) |
| ck_member_role | CK | member | role IN ('USER','ADMIN') |
| pk_refresh_token | PK | refresh_token | (id) |
| uq_refresh_token_token_hash | UQ | refresh_token | (token_hash) |
| uq_refresh_token_parent_id | UQ | refresh_token | (parent_id) |
| uq_refresh_token_id_member_family | UQ | refresh_token | (id, member_id, family_id) |
| uq_refresh_token_family_live | UQI | refresh_token | (family_id) WHERE revoked_at IS NULL |
| uq_refresh_token_family_root | UQI | refresh_token | (family_id) WHERE parent_id IS NULL |
| fk_refresh_token_member | FK | refresh_token | (member_id) → member.id (R33) |
| fk_refresh_token_parent | FK | refresh_token | (parent_id, member_id, family_id) → refresh_token (id, member_id, family_id) (R34) |
| ck_refresh_token_hash_format | CK | refresh_token | token_hash ~ '^[0-9a-f]{64}$' |
| ck_refresh_token_expiry | CK | refresh_token | expires_at > created_at |
| ck_refresh_token_revoked_at | CK | refresh_token | revoked_at IS NULL OR revoked_at >= created_at |
| ck_refresh_token_revoked_reason | CK | refresh_token | revoked_reason IN ('ROTATED','LOGOUT','REUSE_DETECTED') |
| ck_refresh_token_revoked_pair | CK | refresh_token | (revoked_at IS NULL) = (revoked_reason IS NULL) |
| ck_refresh_token_parent_before | CK | refresh_token | parent_id IS NULL OR parent_id < id |
| idx_refresh_token_member | IDX | refresh_token | (member_id) |
| pk_season | PK | season | (id) |
| fk_season_member | FK | season | (member_id) → member.id (R9) |
| ck_season_status | CK | season | status IN ('IN_PROGRESS','ABANDONING','FINISHED','HALTED','PAUSED','VOID') (V7 added `HALTED`, V14 `PAUSED`/`VOID`; `db/02` keeps the Phase 0 list / `db/02`는 Phase 0 목록 그대로) |
| ck_season_paused_at | CK | season | (status = 'PAUSED') = (paused_at IS NOT NULL) (V14) |
| ck_season_void_reason | CK | season | void_reason IN ('MODEL_GONE','ENGINE_DEFECT','RUNNER_DEFECT') (V14) |
| ck_season_void_status | CK | season | (status = 'VOID') = (void_reason IS NOT NULL) (V14) |
| ck_season_void_note | CK | season | (void_reason IS NULL) = (void_note IS NULL) AND (void_note IS NULL OR btrim(void_note) <> '') (V14) |
| ck_season_path_length | CK | season | path_length > 0 |
| ck_season_current_turn_no | CK | season | current_turn_no BETWEEN 0 AND path_length |
| ck_season_finished_turn | CK | season | status <> 'FINISHED' OR current_turn_no = path_length |
| ck_season_abandoned_turn_no | CK | season | abandoned_turn_no IS NULL OR abandoned_turn_no BETWEEN 0 AND current_turn_no |
| ck_season_abandoning | CK | season | status <> 'ABANDONING' OR abandoned_turn_no IS NOT NULL |
| ck_season_abandoned_status | CK | season | status <> 'IN_PROGRESS' OR abandoned_turn_no IS NULL |
| ck_season_initial_cash_pos | CK | season | initial_cash > 0 |
| ck_season_initial_cash_won | CK | season | initial_cash = ROUND(initial_cash, 0) AND initial_cash <> 'NaN'::numeric |
| ck_season_fee_rate_kr | CK | season | fee_rate_kr >= 0 AND fee_rate_kr < 1 |
| ck_season_fee_rate_us | CK | season | fee_rate_us >= 0 AND fee_rate_us < 1 |
| ck_season_fx_spread_rate | CK | season | fx_spread_rate >= 0 AND fx_spread_rate < 1 |
| ck_season_risk_limit | CK | season | risk_limit IN (-0.10, -0.20, -0.30, -0.40) |
| ck_season_name_mode | CK | season | name_mode IN ('REAL','BLIND') (V22) |
| ck_season_label_rule | CK | season | (name_mode = 'BLIND') = (label_rule_version IS NOT NULL) AND (label_rule_version IS NULL OR label_rule_version ~ '^lbl-v[1-9][0-9]*$') (V22) |
| ck_season_start_formation_sum | CK | season | start_goalkeeper + start_defender + start_midfielder + start_forward = 100 |
| ck_season_start_formation_range | CK | season | start_goalkeeper BETWEEN 0 AND 100 AND start_defender BETWEEN 0 AND 100 AND start_midfielder BETWEEN 0 AND 100 AND start_forward BETWEEN 0 AND 100 |
| ck_season_start_goalkeeper_min | CK | season | start_goalkeeper >= 1 |
| ck_season_current_formation_sum | CK | season | current_goalkeeper + current_defender + current_midfielder + current_forward = 100 |
| ck_season_current_formation_range | CK | season | current_goalkeeper BETWEEN 0 AND 100 AND current_defender BETWEEN 0 AND 100 AND current_midfielder BETWEEN 0 AND 100 AND current_forward BETWEEN 0 AND 100 |
| ck_season_current_goalkeeper_min | CK | season | current_goalkeeper >= 1 |
| idx_season_member | IDX | season | (member_id) |
| pk_season_path | PK | season_path | (id) |
| uq_season_path_season_turn | UQ | season_path | (season_id, turn_no) |
| fk_season_path_season | FK | season_path | (season_id) → season.id (R10) |
| fk_season_path_month_block | FK | season_path | (month_block_id) → month_block.id (R11) |
| ck_season_path_turn_no | CK | season_path | turn_no >= 1 |
| idx_season_path_month_block | IDX | season_path | (month_block_id) |
| pk_turn | PK | turn | (id) |
| uq_turn_season_turn | UQ | turn | (season_id, turn_no) |
| fk_turn_season | FK | turn | (season_id) → season.id (R12) |
| ck_turn_turn_no | CK | turn | turn_no >= 1 |
| ck_turn_total_value | CK | turn | total_value = holdings_value + cash_balance |
| ck_turn_position_sum | CK | turn | goalkeeper_value + defender_value + midfielder_value + forward_value = total_value |
| ck_turn_goalkeeper_cash | CK | turn | goalkeeper_value >= cash_balance |
| ck_turn_drawdown | CK | turn | drawdown BETWEEN -1 AND 0 |
| ck_turn_amounts_nonneg | CK | turn | cash_balance >= 0 AND holdings_value >= 0 AND total_value >= 0 AND goalkeeper_value >= 0 AND defender_value >= 0 AND midfielder_value >= 0 AND forward_value >= 0 |
| ck_turn_amounts_won | CK | turn | cash_balance = ROUND(cash_balance, 0) AND holdings_value = ROUND(holdings_value, 0) AND total_value = ROUND(total_value, 0) AND goalkeeper_value = ROUND(goalkeeper_value, 0) AND defender_value = ROUND(defender_value, 0) AND midfielder_value = ROUND(midfielder_value, 0) AND forward_value = ROUND(forward_value, 0) AND cash_balance <> 'NaN'::numeric AND holdings_value <> 'NaN'::numeric AND total_value <> 'NaN'::numeric AND goalkeeper_value <> 'NaN'::numeric AND defender_value <> 'NaN'::numeric AND midfielder_value <> 'NaN'::numeric AND forward_value <> 'NaN'::numeric |
| pk_turn_price | PK | turn_price | (id) |
| uq_turn_price_season_turn_asset | UQ | turn_price | (season_id, turn_no, asset_id) |
| fk_turn_price_season | FK | turn_price | (season_id) → season.id (R13) |
| fk_turn_price_asset | FK | turn_price | (asset_id) → asset.id (R14) |
| ck_turn_price_turn_no | CK | turn_price | turn_no >= 0 |
| ck_turn_price_price_pos | CK | turn_price | price > 0 |
| ck_turn_price_price_won | CK | turn_price | price = ROUND(price, 0) AND price <> 'NaN'::numeric |
| idx_turn_price_asset | IDX | turn_price | (asset_id) |
| pk_lineup | PK | lineup | (id) |
| uq_lineup_open | UQI | lineup | (season_id, asset_id) WHERE end_turn IS NULL |
| fk_lineup_season | FK | lineup | (season_id) → season.id (R15) |
| fk_lineup_asset | FK | lineup | (asset_id) → asset.id (R16) |
| ck_lineup_declared_position | CK | lineup | declared_position IN ('GOALKEEPER','DEFENDER','MIDFIELDER','FORWARD_TARGET','FORWARD_BREAKOUT','FORWARD_DEFENSIVE') |
| ck_lineup_turns | CK | lineup | start_turn >= 0 AND (end_turn IS NULL OR end_turn >= start_turn) |
| idx_lineup_season_asset | IDX | lineup | (season_id, asset_id) |
| idx_lineup_asset | IDX | lineup | (asset_id) |
| pk_formation_change | PK | formation_change | (id) |
| uq_formation_change_id_season_turn | UQ | formation_change | (id, season_id, turn_no) |
| fk_formation_change_season | FK | formation_change | (season_id) → season.id (R17) |
| ck_formation_change_turn_no | CK | formation_change | turn_no >= 0 |
| ck_formation_change_before_sum | CK | formation_change | before_goalkeeper + before_defender + before_midfielder + before_forward = 100 |
| ck_formation_change_before_range | CK | formation_change | before_goalkeeper BETWEEN 0 AND 100 AND before_defender BETWEEN 0 AND 100 AND before_midfielder BETWEEN 0 AND 100 AND before_forward BETWEEN 0 AND 100 |
| ck_formation_change_before_goalkeeper_min | CK | formation_change | before_goalkeeper >= 1 |
| ck_formation_change_after_sum | CK | formation_change | after_goalkeeper + after_defender + after_midfielder + after_forward = 100 |
| ck_formation_change_after_range | CK | formation_change | after_goalkeeper BETWEEN 0 AND 100 AND after_defender BETWEEN 0 AND 100 AND after_midfielder BETWEEN 0 AND 100 AND after_forward BETWEEN 0 AND 100 |
| ck_formation_change_after_goalkeeper_min | CK | formation_change | after_goalkeeper >= 1 |
| ck_formation_change_changed | CK | formation_change | (before_goalkeeper, before_defender, before_midfielder, before_forward) <> (after_goalkeeper, after_defender, after_midfielder, after_forward) |
| idx_formation_change_season_turn | IDX | formation_change | (season_id, turn_no) |
| pk_turn_feed | PK | turn_feed | (id) |
| uq_turn_feed_season_turn_seq | UQ | turn_feed | (season_id, turn_no, seq) |
| uq_turn_feed_id_season | UQ | turn_feed | (id, season_id) |
| fk_turn_feed_season | FK | turn_feed | (season_id) → season.id (R18) |
| fk_turn_feed_month_event | FK | turn_feed | (month_event_id) → month_event.id (R19) |
| fk_turn_feed_asset | FK | turn_feed | (asset_id) → asset.id (R20) |
| fk_turn_feed_asset_group | FK | turn_feed | (asset_group_id) → asset_group.id (R21) |
| ck_turn_feed_turn_no | CK | turn_feed | turn_no >= 1 |
| ck_turn_feed_seq | CK | turn_feed | seq >= 1 |
| ck_turn_feed_kind | CK | turn_feed | kind IN ('RISE','FALL','ECHO','SPREAD','FADE','EVENT','NUDGE') |
| ck_turn_feed_category_hidden | CK | turn_feed | NOT category_hidden OR kind = 'EVENT' |
| ck_turn_feed_direction | CK | turn_feed | direction IN ('UP','DOWN') |
| ck_turn_feed_strength | CK | turn_feed | strength BETWEEN 1 AND 3 |
| ck_turn_feed_repeat_count | CK | turn_feed | repeat_count >= 0 AND (kind <> 'ECHO' OR repeat_count >= 1) |
| ck_turn_feed_template_vars | CK | turn_feed | jsonb_typeof(template_vars) = 'object' |
| ck_turn_feed_target_one | CK | turn_feed | num_nonnulls(asset_id, asset_group_id) <= 1 |
| ck_turn_feed_target_kind | CK | turn_feed | (kind IN ('RISE','FALL','ECHO','FADE') AND num_nonnulls(asset_id, asset_group_id) = 1) OR (kind = 'SPREAD' AND asset_group_id IS NOT NULL) OR (kind = 'EVENT' AND asset_id IS NULL AND asset_group_id IS NULL) OR kind = 'NUDGE' |
| ck_turn_feed_event | CK | turn_feed | (kind = 'EVENT') = (month_event_id IS NOT NULL) |
| idx_turn_feed_asset | IDX | turn_feed | (asset_id) |
| idx_turn_feed_asset_group | IDX | turn_feed | (asset_group_id) |
| idx_turn_feed_month_event | IDX | turn_feed | (month_event_id) |
| pk_reconciliation_log | PK | reconciliation_log | (id) |
| uq_reconciliation_log_season_turn_attempt_code | UQ | reconciliation_log | (season_id, turn_no, attempt_no, check_code) |
| fk_reconciliation_log_season | FK | reconciliation_log | (season_id) → season.id (R22) |
| ck_reconciliation_log_turn_no | CK | reconciliation_log | turn_no >= 0 |
| ck_reconciliation_log_attempt_no | CK | reconciliation_log | attempt_no >= 1 |
| ck_reconciliation_log_check_code | CK | reconciliation_log | check_code IN ('ACCOUNT_OPENING','CASH_SUM','LEDGER_CHAIN','ORDER_LEDGER','HOLDING_QTY','ORDER_FILL','EXEC_VALUES','RESERVED_ZERO','VALUATION','TURN_PRICE','FILL_PRICE','FEE_RULE','FORMATION','FORMATION_BIND','LINEUP_HOLDING','LINEUP_OVERLAP','POSITION_VALUE') |
| ck_reconciliation_log_status | CK | reconciliation_log | status IN ('MATCH','MISMATCH') |
| ck_reconciliation_log_values | CK | reconciliation_log | num_nulls(expected_value, actual_value, diff_value) IN (0, 3) AND (diff_value IS NULL OR diff_value = actual_value - expected_value) AND expected_value <> 'NaN'::numeric AND actual_value <> 'NaN'::numeric |
| ck_reconciliation_log_match_diff | CK | reconciliation_log | status <> 'MATCH' OR diff_value IS NULL OR diff_value = 0 |
| ck_reconciliation_log_mismatch | CK | reconciliation_log | mismatch_count >= 0 AND (status = 'MATCH') = (mismatch_count = 0) |
| ck_reconciliation_log_classification | CK | reconciliation_log | classification IN ('TIMING','ADJUSTMENT','INVESTIGATE') |
| ck_reconciliation_log_status_classification | CK | reconciliation_log | (status = 'MATCH') = (classification IS NULL) |

정의 칸은 DDL에 그대로 들어가는 SQL 식이다. The cell of each `UQI` row is the part after `CREATE UNIQUE INDEX {name} ON {table}`. / `UQI` 행의 칸은 `CREATE UNIQUE INDEX {이름} ON {테이블}` 뒤에 오는 부분이다 — 표현식 유일 인덱스(`uq_member_email`)와 부분 유일 인덱스(`uq_lineup_open`, `uq_refresh_token_family_live`, `uq_refresh_token_family_root`)는 제약이 아니라 인덱스라 `pg_constraint`가 아니라 `pg_indexes`에 있다. `idx_lineup_season_asset`은 FK 인덱스를 겸하는 전체 인덱스이고, `uq_lineup_open`은 열린 행만 담는 부분 인덱스라 FK 인덱스를 대신하지 못한다. `uq_refresh_token_id_member_family` is the target of the composite FK `fk_refresh_token_parent` (D29); `uq_refresh_token_parent_id` is that FK's index. / `uq_refresh_token_id_member_family`는 복합 FK `fk_refresh_token_parent`의 대상이고(D29) `uq_refresh_token_parent_id`가 그 FK의 인덱스다. `uq_formation_change_id_season_turn`과 `uq_turn_feed_id_season`은 `orders` 복합 FK의 대상이다(D29). 카탈로그(`pg_get_constraintdef`·`pg_get_indexdef`)는 괄호·캐스트·`IN`·`BETWEEN`을 바꿔 적으므로(예: `lower((email)::text)`, `WHERE (end_turn IS NULL)`) DDL 검증 쿼리는 이 칸의 식을 PostgreSQL에 다시 파싱시켜 비교한다(`db/02_schema_season_check.sql`).

The `db/02_schema_season_check.sql` check covers the V2 state (it runs on a database migrated to V3); `ck_member_role` and the `refresh_token` rows are V4 and are checked by `AuthSchemaCatalogTest`. / `db/02_schema_season_check.sql`은 V2 상태를 검증한다(V3까지 적용한 DB에서 돈다). `ck_member_role`과 `refresh_token` 행은 V4이고 `AuthSchemaCatalogTest`가 검증한다.

**개수 (DDL 검증 쿼리의 `pg_catalog` 대조 숫자):**

| 테이블 | PK | UNIQUE(제약) | UNIQUE 인덱스(`uq_`) | FK | CHECK | INDEX(`idx_`) |
|---|---|---|---|---|---|---|
| member | 1 | 1 | 1 | 0 | 4 | 0 |
| refresh_token | 1 | 3 | 2 | 2 | 6 | 1 |
| season | 1 | 1 | 0 | 1 | 19 | 1 |
| season_path | 1 | 1 | 0 | 2 | 1 | 1 |
| turn | 1 | 1 | 0 | 1 | 7 | 0 |
| turn_price | 1 | 1 | 0 | 2 | 3 | 1 |
| lineup | 1 | 0 | 1 | 2 | 2 | 2 |
| formation_change | 1 | 1 | 0 | 1 | 8 | 1 |
| turn_feed | 1 | 2 | 0 | 4 | 11 | 3 |
| reconciliation_log | 1 | 1 | 0 | 1 | 9 | 0 |
| **§6 소계** | **10** | **12** | **4** | **16** | **70** | **10** |

FK 16 = R9–R22 + R33–R34 (V4) = the 16 relation lines of 6.1. / FK 16개 = R9–R22 + R33–R34(V4) = 6.1 관계선 16개다. FK 컬럼 중 UNIQUE의 앞 컬럼이라 인덱스를 이미 갖는 것(`season_path.season_id`, `turn.season_id`, `turn_price.season_id`, `turn_feed.season_id`, `reconciliation_log.season_id`)과 `idx_lineup_season_asset`·`idx_formation_change_season_turn`이 앞 컬럼으로 덮는 것(`lineup.season_id`, `formation_change.season_id`)에는 별도 `idx_`를 만들지 않는다. `idx_` 10개는 FK 인덱스 8개(`refresh_token.member_id`, `season.member_id`, `season_path.month_block_id`, `turn_price.asset_id`, `lineup.asset_id`, `turn_feed.asset_id`·`asset_group_id`·`month_event_id`)와 조회 인덱스 2개(`idx_lineup_season_asset`, `idx_formation_change_season_turn`)다.

### 6.5 DDL로 막지 못해 검증 쿼리가 검사할 규칙

`CHECK`는 한 행 안의 컬럼만 볼 수 있다. 아래는 DDL로 강제할 수 없어 시즌 시작·피드 생성·적재 뒤의 검증 쿼리가 잡아야 하는 규칙이다(5.5의 H1–H8과 같은 성격이며 `reconciliation_log`에는 기록하지 않는다. 턴마다 도는 규칙은 7.5의 대사 규칙이다).

| # | 규칙 | 검사하는 기능 |
|---|---|---|
| S1 | `season_path` 행 수 = `path_length`이고 `turn_no`가 1..`path_length`에 빈틈이 없고, 각 블록의 `month_start`가 재생 범위 안이다 — 재생 시작 이후이고 기준일이 속한 해의 1월 1일보다 앞(Phase 0은 날짜 조건, 준비 구간 표시 방법은 8절 첫 줄). 재생 시작은 MVP-06 B부터 한 설정 `antlab.history.replay-start`로만 정한다(그 전에는 코드의 2007-01): Phase 0 표본은 `2007-01`, MVP 전체 이력의 기본값은 적재 범위 보고서에서 정하며(예상 `1997-01-01`) SQL(`db/20`)도 같은 값을 psql 변수로 읽는다. 파이썬 엔진도 같은 환경 변수 `ANTLAB_HISTORY_REPLAY_START`를 읽고 `GET /v1/info`의 `replayStart`로 알리며, api는 경로·예상 분포·순위 호출마다 먼저 둘이 같은지 확인한다(다르면 호출이 내부 오류로 멈춘다). / The Python engine reads the same `ANTLAB_HISTORY_REPLAY_START`, reports it as `replayStart` in `GET /v1/info`, and the api compares the two before each path, projection or percentile call (a mismatch stops the call as an internal error). 시작 앞의 달은 준비 구간(창 계산 전용)이다 | P0-14 |
| S2 | `season.base_date`의 `asset_position` 행이 있고 판정이 모두 채워져 있다(H2의 연장 — FK가 없으므로) | P0-14 전제 |
| S3 | `turn_price`는 0..`current_turn_no`의 모든 턴에 풀 전체 행이 있고, `turn`은 1..`current_turn_no`에 빈틈이 없다 | P0-17 |
| S4 | 달력 정렬: 턴 k의 블록 월 = `((k − 1) % 12) + 1`(1년차 1월 = 실제 1월, PLAN §4.11). 블록 안 연속은 5.3 `month_block`의 "직전 달 행이 있을 때만" 규칙. ±1개월·조건 해제 예외(PLAN §4.11)는 엔진 단계이고 Phase 0 손 경로는 엄격하게 본다 | P0-14 |
| S5 | `turn_feed.month_event_id`의 `month_block` = `season_path(season, turn_no)`의 블록(**다음 블록 참조 금지**, PLAN §4.13). `category_hidden` = 그 시점 `event_type` 표본 수 < 3 | P0-18 |
| S6 | `orders.source = 'ALERT'`이면 참조 `turn_feed.kind = 'NUDGE'`, `'FEED'`이면 `kind <> 'NUDGE'`. 복합 FK `(turn_feed_id, season_id)`는 같은 시즌인지 여부만 보장하며, 피드가 이미 노출됐는지(`turn_feed.turn_no` ≤ 주문 턴)와 종류는 DDL만으로 막을 수 없다 — P0-19 함수(`tr_source`)와 검증(`SOURCE_FEED`)이 검사한다. **소유자 결정(2026-11-10, 이슈 #94): 이미 노출된 지난 턴 피드를 참조해 현재 턴 주문을 시작할 수 있다** — 주문 턴은 현재 턴으로 기록하고, 참조 피드는 원래 턴을 유지한다(미래 피드·다른 시즌·종류가 맞지 않는 피드는 거절). Java (MVP-13) checks S6 in `OrderService` before any write and answers `SOURCE_NOT_VISIBLE` (SQL: `INVALID_FEED_REFERENCE`). Java adds two rules SQL does not have: an item with an asset must match the order's asset, and `RANKING` needs the asset on that turn's board. / Java(MVP-13)는 쓰기 전에 `OrderService`에서 S6을 검사하고 `SOURCE_NOT_VISIBLE`로 답한다(SQL은 `INVALID_FEED_REFERENCE`). SQL에 없는 규칙 둘을 더한다: 종목이 적힌 항목은 주문 종목과 같아야 하고, `RANKING`은 그 턴 순위판에 그 종목이 있어야 한다. | P0-19 |
| S7 | `orders.turn_no` ≤ `season.current_turn_no`이고 `turn_no` < `path_length`(종료 뒤 매매 없음), 포기한 시즌은 `turn_no` ≤ `abandoned_turn_no`(포기한 턴 안에서 포기 뒤에 넣은 주문은 포기 시각을 저장하지 않아 사후에 볼 수 없다 — 작성 시 검사가 막는다). 작성 시 검사(지난 턴·종료 뒤 주문 거부)는 SPRING_JPA §5.2 1단계(락 아래 `status = IN_PROGRESS`·`currentTurnNo == expectedTurnNo`)가 맡는다 | P0-15·P0-19 |
| A1 | A token with `revoked_reason = 'ROTATED'` has exactly one child (`parent_id` = its id), and a token with a child is `ROTATED`. / `revoked_reason = 'ROTATED'`인 토큰은 자식이 정확히 하나이고, 자식이 있는 토큰은 `ROTATED`다. | SEC-03 (test query) |

**서비스 규칙(쿼리 대상이 아니다 — 서비스 검증, Phase 0 API P0-30부터):** 진행 중 시즌 최대 3개(PLAN §4.1-7, 질문 1), 시즌 길이 목록(Q9 — Phase 0 API는 12·24·60, 120은 MVP), 포메이션 프리셋(PLAN §4.10), 단일 종목 비중 한도(PLAN §7 예시 30% — 정해지면 `season` 컬럼 추가 여부를 그때 결정).

## 7. 시즌 계좌

PLAN §5.1의 "시즌 계좌" 5개 테이블이다. v1의 거래 모델(회원·현금·주문·체결·보유·원장)이 **시즌 안의 계좌**로 그대로 살아남는다 — 키가 `member_id` → `season_id`로 바뀌고(D6), 주문에 턴 번호·출발점·변경·피드 참조가, 계좌·보유에 감사 컬럼(`created_at`·`updated_at`)이 더해지고 체결의 `executed_at`은 `created_at`이 대신한다(7.6). 정의·CHECK의 v1 대응도 7.6에 있다.

### 7.1 관계도

관계선 R23–R32를 그린다. 앵커(`season`, `asset`, `formation_change`, `turn_feed`)는 다른 절의 부모라 컬럼 없이 이름만 그린다.

```mermaid
erDiagram
    CASH_ACCOUNT["현금 계좌 (cash_account)"] {
        BIGINT season_id PK, FK "시즌번호 | NN"
        NUMERIC(19,4) balance "잔액 | NN | 0"
        NUMERIC(19,4) reserved "예약금 | NN | 0"
        BIGINT version "낙관적 락 버전 | NN | 0"
        TIMESTAMPTZ created_at "생성일시 | NN | now()"
        TIMESTAMPTZ updated_at "수정일시 | NN | now()"
    }
    ORDERS["주문 (orders)"] {
        BIGINT id PK "주문번호 | NN | IDENTITY"
        BIGINT season_id FK "시즌번호 | NN"
        BIGINT asset_id FK "종목번호 | NN"
        SMALLINT turn_no "턴 번호 | NN"
        VARCHAR(4) side "매수매도 구분 | NN"
        VARCHAR(6) type "주문 유형 | NN | MARKET"
        INTEGER quantity "수량 | NN"
        NUMERIC(19,4) limit_price "지정가 | NULL"
        VARCHAR(10) status "주문 상태 | NN | PENDING"
        VARCHAR(7) source "출발점 | NN"
        BIGINT formation_change_id FK "전술 변경번호 | NULL"
        BIGINT turn_feed_id FK "피드 항목번호 | NULL"
        TIMESTAMPTZ created_at "주문일시 | NN | now()"
    }
    EXECUTION["체결 (execution)"] {
        BIGINT id PK "체결번호 | NN | IDENTITY"
        BIGINT order_id FK "주문번호 | NN"
        NUMERIC(19,4) fill_price "체결가 | NN"
        INTEGER quantity "체결 수량 | NN"
        NUMERIC(19,4) fee "수수료 | NN | 0"
        NUMERIC(19,4) tax "세금 | NN | 0"
        NUMERIC(19,4) realized_pnl "실현 손익 | NULL"
        TIMESTAMPTZ created_at "체결일시 | NN | now()"
    }
    HOLDING["보유 (holding)"] {
        BIGINT id PK "보유번호 | NN | IDENTITY"
        BIGINT season_id FK "시즌번호 | NN"
        BIGINT asset_id FK "종목번호 | NN"
        INTEGER quantity "보유 수량 | NN"
        NUMERIC(19,4) avg_price "평균단가 | NN | 0"
        TIMESTAMPTZ created_at "생성일시 | NN | now()"
        TIMESTAMPTZ updated_at "수정일시 | NN | now()"
    }
    CASH_LEDGER["현금 원장 (cash_ledger)"] {
        BIGINT id PK "원장번호 | NN | IDENTITY"
        BIGINT season_id FK "시즌번호 | NN"
        VARCHAR(12) type "원장 유형 | NN"
        NUMERIC(19,4) amount "부호 있는 금액 | NN"
        NUMERIC(19,4) balance_after "거래 후 잔액 | NN"
        BIGINT ref_order_id FK "참조 주문번호 | NULL"
        TIMESTAMPTZ created_at "기록일시 | NN | now()"
    }
    SEASON["시즌 (season)"]
    ASSET["종목 (asset)"]
    FORMATION_CHANGE["포메이션 변경 (formation_change)"]
    TURN_FEED["턴 피드 (turn_feed)"]
    SEASON ||--|| CASH_ACCOUNT : "R23 계좌를 가진다"
    SEASON ||..o{ ORDERS : "R24 주문한다"
    ASSET ||..o{ ORDERS : "R25 주문 대상이다"
    FORMATION_CHANGE |o..o{ ORDERS : "R26 변경에 묶인다"
    TURN_FEED |o..o{ ORDERS : "R27 피드에서 출발한다"
    ORDERS ||..o{ EXECUTION : "R28 체결된다"
    SEASON ||..o{ HOLDING : "R29 보유한다"
    ASSET ||..o{ HOLDING : "R30 보유된다"
    CASH_ACCOUNT ||..|{ CASH_LEDGER : "R31 원장에 기록된다"
    ORDERS |o..o{ CASH_LEDGER : "R32 원장을 만든다"
```

### 7.2 관계 요약

R23–R32는 3.1의 같은 번호와 같다. `cash_account`만 식별 `--`이고 나머지는 비식별 `..`이다. 복합 FK 3개(R26·R27·R32)는 자식 컬럼이 여러 개이며 선은 하나로 그린다.

| # | 부모 → 자식 | 카디널리티 | 선 | 근거 |
|---|---|---|---|---|
| R23 | `season` → `cash_account` | 1 : 1 | 식별 `--` | PK = FK. 계좌 쪽 최소 1(시즌마다 계좌가 있음)은 대사 규칙 1 |
| R24 | `season` → `orders` | 1 : 0..N | 비식별 `..` |  |
| R25 | `asset` → `orders` | 1 : 0..N | 비식별 `..` | 풀의 모든 종목이 대상이 될 수 있다 |
| R26 | `formation_change` → `orders` | 0..1 : 0..N | 비식별 `..` | 복합 FK `(formation_change_id, season_id, turn_no)` — 시즌·턴이 같은 변경에만 묶인다(D29) |
| R27 | `turn_feed` → `orders` | 0..1 : 0..N | 비식별 `..` | 복합 FK `(turn_feed_id, season_id)`(D29) |
| R28 | `orders` → `execution` | 1 : 0..N | 비식별 `..` | D3 |
| R29 | `season` → `holding` | 1 : 0..N | 비식별 `..` | (시즌, 종목)마다 한 행(`uq_holding_season_asset`) |
| R30 | `asset` → `holding` | 1 : 0..N | 비식별 `..` |  |
| R31 | `cash_account` → `cash_ledger` | 1 : 1..N | 비식별 `..` | 최소 1(`DEPOSIT`)은 대사 규칙 1. 원장은 계좌의 원장(D6) |
| R32 | `orders` → `cash_ledger` | 0..1 : 0..N | 비식별 `..` | 복합 FK `(ref_order_id, season_id)`(D29) |

### 7.3 엔티티 정의서

표기는 6.3과 같다. 가변 엔티티(`cash_account`, `holding`)만 `updated_at`을 갖는다. `orders`·`execution`·`cash_ledger`는 넣은 뒤 바뀌지 않아 `updated_at`이 없다(SPRING_JPA §4.5).

#### 현금 계좌 (cash_account)

| 키 | 논리명 | 물리명 | 타입 | NULL | 기본값 | 코멘트 |
| --- | --- | --- | --- | --- | --- | --- |
| PK, FK | 시즌번호 | season_id | BIGINT | NN |  | `[내부]` → season.id (R23). PK = FK(식별 1:1, D6). `pk_cash_account`, `fk_cash_account_season`. v1의 `member_id`가 `season_id`로 바뀐 것이다 |
|  | 잔액 | balance | NUMERIC(19,4) | NN | 0 | `[노출]` ₩. 신용 없음: `ck_cash_account_balance_nonneg`: `balance >= 0`. 원 단위 정수만 저장: `ck_cash_account_balance_won`: `balance = ROUND(balance, 0) AND balance <> 'NaN'::numeric` |
|  | 예약금 | reserved | NUMERIC(19,4) | NN | 0 | `[내부]` ₩. `ck_cash_account_reserved_range`: `reserved >= 0 AND reserved <= balance`, `ck_cash_account_reserved_won`: `reserved = ROUND(reserved, 0) AND reserved <> 'NaN'::numeric`. 주문 가능 금액 = balance − reserved. **v2는 지정가가 없어(PLAN §4.6) 항상 0**이다 → 대사 규칙 9. v1 구조를 그대로 둔다(D2) |
|  | 낙관적 락 버전 | version | BIGINT | NN | 0 | `[내부]` `@Version` |
|  | 생성일시 | created_at | TIMESTAMPTZ | NN | now() | `[내부]` v1에 없던 컬럼(2절 "모든 테이블") |
|  | 수정일시 | updated_at | TIMESTAMPTZ | NN | now() | `[내부]` 가변 엔티티. v1에 없던 컬럼 |

v1 CHECK 4개다(원 단위 2개에 NaN 거부를 더함, D32). `reserved`와 그 CHECK 2개는 지정가가 없는 v2에서도 유지한다(D2).

#### 주문 (orders)

| 키 | 논리명 | 물리명 | 타입 | NULL | 기본값 | 코멘트 |
| --- | --- | --- | --- | --- | --- | --- |
| PK | 주문번호 | id | BIGINT | NN | IDENTITY | `[내부]` `pk_orders`. `uq_orders_id_season (id, season_id)` — `cash_ledger` 복합 FK의 대상(D29) |
| FK | 시즌번호 | season_id | BIGINT | NN |  | `[내부]` → season.id (R24). `fk_orders_season`, `idx_orders_season_turn (season_id, turn_no)` — 턴별 매매 조회·회전율·변경 비용(v1의 `(member_id, created_at)` 대체) |
| FK | 종목번호 | asset_id | BIGINT | NN |  | `[내부]` → asset.id (R25, v1 `stock_id`). `fk_orders_asset`, `idx_orders_asset` |
|  | 턴 번호 | turn_no | SMALLINT | NN |  | `[노출]` 주문한 턴(Q13) — 그때의 `current_turn_no`(D23). `ck_orders_turn_no`: `turn_no >= 0`. 체결가 = `turn_price(turn_no)`(대사 규칙 13) |
|  | 매수매도 구분 | side | VARCHAR(4) | NN |  | `[노출]` `ck_orders_side`: `side IN ('BUY','SELL')` |
|  | 주문 유형 | type | VARCHAR(6) | NN | 'MARKET' | `[내부]` `ck_orders_type`: `type IN ('MARKET','LIMIT')`. **v2는 `MARKET`만 쓴다**(PLAN §4.6 — 지정가 없음). `LIMIT`은 v1 구조를 남긴 값이다(D2). `type`은 PostgreSQL의 비예약 키워드라 따옴표 없이 컬럼 이름으로 쓸 수 있다(PostgreSQL 17.11에서 확인: `pg_get_keywords()`에서 `type`은 비예약(`U`)이고 `orders.type`·`cash_ledger.type`을 따옴표 없이 생성·조회·INSERT했다) |
|  | 수량 | quantity | INTEGER | NN |  | `[노출]` `ck_orders_quantity_pos`: `quantity > 0` — 1주 단위 정수 |
|  | 지정가 | limit_price | NUMERIC(19,4) | NULL |  | `[내부]` ₩. `ck_orders_limit_price`: `(type = 'MARKET' AND limit_price IS NULL) OR (type = 'LIMIT' AND limit_price IS NOT NULL AND limit_price > 0)`, `ck_orders_limit_price_won`: `limit_price = ROUND(limit_price, 0) AND limit_price <> 'NaN'::numeric`(NULL이면 통과). v2에서는 항상 NULL |
|  | 주문 상태 | status | VARCHAR(10) | NN | 'PENDING' | `[내부]` `ck_orders_status`: `status IN ('PENDING','FILLED','CANCELED','REJECTED')`. v2 주문은 접수와 체결이 한 번이라 `FILLED`로 넣는다(SPRING_JPA §5.2 5단계). 검증 실패는 예외·롤백이라 `REJECTED` 행도 생기지 않는다 → 대사 규칙 7 |
|  | 출발점 | source | VARCHAR(7) | NN |  | `[노출]` 주문의 출발점(PLAN §4.13). `ck_orders_source`: `source IN ('RANKING','FEED','ALERT','BENCH','DIRECT')` — 랭킹 보드·피드 항목·알림·벤치·검색/직접. DB 기본값이 없다 — 서버가 반드시 기록한다(자기 신고가 아님). From MVP-13 the Java API records the route the client sends after checking it against the season's shown items (S6). / MVP-13부터 Java API는 클라이언트가 보낸 경로를 시즌에 보인 항목과 대조한 뒤 기록한다(S6). |
| FK | 전술 변경번호 | formation_change_id | BIGINT | NULL |  | `[내부]` 전술 변경에 따른 매매 → formation_change.id (R26). `fk_orders_formation_change`, `idx_orders_formation_change`. **복합 FK** `(formation_change_id, season_id, turn_no)` → `formation_change (id, season_id, turn_no)`(D29) — 다른 시즌·다른 턴의 변경에는 묶이지 못한다(PLAN §5.1 "같은 턴 안"). 변경 뒤 같은 턴의 주문이 **빠짐없이** 묶이는지는 대사 규칙 16 |
| FK | 피드 항목번호 | turn_feed_id | BIGINT | NULL |  | `[내부]` 출발한 피드·알림 항목 → turn_feed.id (R27). `fk_orders_turn_feed`, `idx_orders_turn_feed`. **복합 FK** `(turn_feed_id, season_id)` → `turn_feed (id, season_id)`(D29). `ck_orders_source_feed`: `(source IN ('FEED','ALERT')) = (turn_feed_id IS NOT NULL)`. `ALERT` ↔ `kind = 'NUDGE'`는 검증 규칙 S6 |
|  | 주문일시 | created_at | TIMESTAMPTZ | NN | now() | `[내부]` |

- **v2는 `MARKET`·`FILLED`만 쓴다**(PLAN §4.6). `type`·`limit_price`·`status` 목록과 그 CHECK는 v1을 그대로 둔다(D2). CHECK는 9개: v1 6개(`ck_orders_limit_price_won`에 NaN 거부를 더함, D32) + 새 3개(`ck_orders_turn_no`, `ck_orders_source`, `ck_orders_source_feed`).
- **복합 FK(MATCH SIMPLE)**: 자식 컬럼 중 하나라도 NULL이면 검사하지 않는다 — `formation_change_id`·`turn_feed_id`가 NULL인 주문(전술 변경과 무관한 주문, 피드 밖에서 시작한 주문)은 통과한다. 참조 대상의 UNIQUE가 정확히 같은 컬럼 목록이어야 하고 없으면 `CREATE TABLE`이 SQLSTATE 42830으로 실패한다(PostgreSQL 17.11에서 확인, `confmatchtype = 's'`). 한 컬럼이라도 NULL이면 부모를 전혀 검사하지 않으므로(`formation_change_id`만 NULL이어도 통과) 복합 FK의 나머지 컬럼(`season_id`·`turn_no`)이 NOT NULL이어야 NULL 우회가 하나뿐이다 — 이 문서의 3개는 모두 그렇다.
- `uq_orders_id_season (id, season_id)`는 `cash_ledger` 복합 FK의 대상이다(D29).

#### 체결 (execution)

| 키 | 논리명 | 물리명 | 타입 | NULL | 기본값 | 코멘트 |
| --- | --- | --- | --- | --- | --- | --- |
| PK | 체결번호 | id | BIGINT | NN | IDENTITY | `[내부]` `pk_execution` |
| FK | 주문번호 | order_id | BIGINT | NN |  | `[내부]` → orders.id (R28). UNIQUE 아님(주문 1 : 체결 0..N, D3). `fk_execution_order`, `idx_execution_order` |
|  | 체결가 | fill_price | NUMERIC(19,4) | NN |  | `[노출]` ₩. `ck_execution_fill_price_pos`: `fill_price > 0`, `ck_execution_fill_price_won`: `fill_price = ROUND(fill_price, 0) AND fill_price <> 'NaN'::numeric`. = `turn_price(orders.turn_no)`(대사 규칙 13). 체결 대금 = `fill_price × quantity`도 정수가 되어 원장 `amount`와 오차 없이 맞는다(대사 규칙 4) |
|  | 체결 수량 | quantity | INTEGER | NN |  | `[노출]` `ck_execution_quantity_pos`: `quantity > 0` |
|  | 수수료 | fee | NUMERIC(19,4) | NN | 0 | `[노출]` ₩. `ck_execution_fee_nonneg`: `fee >= 0`, `ck_execution_fee_won`: `fee = ROUND(fee, 0) AND fee <> 'NaN'::numeric`. = `round(fill_price × quantity × rate(asset.market), 0)`. rate(`KR`) = `season.fee_rate_kr`, rate(`US`) = `season.fee_rate_us + season.fx_spread_rate`(대사 규칙 14, 반올림은 코드 한 곳 — PLAN §5.2). 환전 비용도 이 값 안에 들어 있어 `FEE` 한 행으로 남는다(D4) |
|  | 세금 | tax | NUMERIC(19,4) | NN | 0 | `[노출]` ₩. `ck_execution_tax_nonneg`: `tax >= 0`, `ck_execution_tax_won`: `tax = ROUND(tax, 0) AND tax <> 'NaN'::numeric`. MVP는 항상 0(세금은 EXT, PLAN §4.6). 매수 체결의 0은 대사 규칙 8이 검사한다 |
|  | 실현 손익 | realized_pnl | NUMERIC(19,4) | NULL |  | `[노출]` ₩. 매도 체결만 값, 매수는 NULL. 소수 4자리까지 저장하며 원 단위 CHECK가 없다(D1·D9). `ck_execution_realized_pnl_not_nan`: `realized_pnl <> 'NaN'::numeric`(NULL이면 통과). `round_half_up((체결가 − 체결 직전 avg_price) × 매도 수량, 4)`, 수수료·세금은 빼지 않는다(D9) |
|  | 체결일시 | created_at | TIMESTAMPTZ | NN | now() | `[내부]` 체결 시각. v1의 `executed_at`을 이 컬럼이 대신한다 — 같은 순간을 두 번 저장하지 않는다 |

CHECK 8개(v1 7개에 NaN 전용 1개 추가, D32). 불변(SPRING_JPA §4.4). 주문 1 : 체결 1이 보통이나 1 : N 구조를 유지한다(D3).

#### 보유 (holding)

| 키 | 논리명 | 물리명 | 타입 | NULL | 기본값 | 코멘트 |
| --- | --- | --- | --- | --- | --- | --- |
| PK | 보유번호 | id | BIGINT | NN | IDENTITY | `[내부]` `pk_holding` |
| FK | 시즌번호 | season_id | BIGINT | NN |  | `[내부]` → season.id (R29). `fk_holding_season`. `uq_holding_season_asset (season_id, asset_id)`의 앞 컬럼이라 FK 인덱스를 겸한다(v1 `uq_holding_member_stock`) |
| FK | 종목번호 | asset_id | BIGINT | NN |  | `[내부]` → asset.id (R30). `fk_holding_asset`, `idx_holding_asset` |
|  | 보유 수량 | quantity | INTEGER | NN |  | `[노출]` 전량 매도 뒤에도 행을 유지하고 0으로 둔다(D7). 0 이상 규칙은 `avg_price` 행의 CHECK가 강제한다 |
|  | 평균단가 | avg_price | NUMERIC(19,4) | NN | 0 | `[노출]` 원화, 소수 4자리까지 저장(원 단위 CHECK 없음, D1). `ck_holding_quantity_avg_price`: `(quantity = 0 AND avg_price = 0) OR (quantity > 0 AND avg_price > 0 AND avg_price <> 'NaN'::numeric)`. 이동평균, 수수료 제외: 매수 때 `round_half_up((기존 수량 × 기존 평균 + 체결 수량 × 체결가) ÷ 새 수량, 4)`, 부분 매도는 평균 유지, 전량 매도 시 0(D9). 값 자체는 대사하지 않는다(체결 이력 재생이 필요) |
|  | 생성일시 | created_at | TIMESTAMPTZ | NN | now() | `[내부]` v1에 없던 컬럼 |
|  | 수정일시 | updated_at | TIMESTAMPTZ | NN | now() | `[내부]` 가변 엔티티. v1에 없던 컬럼 |

#### 현금 원장 (cash_ledger)

| 키 | 논리명 | 물리명 | 타입 | NULL | 기본값 | 코멘트 |
| --- | --- | --- | --- | --- | --- | --- |
| PK | 원장번호 | id | BIGINT | NN | IDENTITY | `[내부]` `pk_cash_ledger`. **잠금 전제:** 같은 시즌 안에서 기록 순서 = id 순서이려면, 원장 행을 넣는 모든 트랜잭션이 직전 `balance_after`를 읽기 **전에** 같은 트랜잭션에서 `season` → `cash_account` 순으로 `SELECT … FOR UPDATE`를 해야 한다(SPRING_JPA §5.2 락 순서). identity 값은 커밋 순서가 아니라 할당 순서이므로 이 직렬화가 있어야 성립한다. PostgreSQL 기본 격리 수준 READ COMMITTED는 문장마다 새 스냅샷을 쓰므로, 잠금을 얻은 **뒤의** 일반 `SELECT`는 앞 트랜잭션이 커밋한 원장 행을 본다(PostgreSQL 17.11 두 세션 실험으로 확인: T1이 일반 SELECT로 시작한 뒤 `season` `FOR UPDATE`에서 T2의 커밋까지 기다렸고, 잠근 뒤의 일반 SELECT가 T2의 새 `balance_after`를 봤다). v1(MySQL REPEATABLE READ)은 트랜잭션의 첫 읽기 시점 스냅샷을 써서 잠근 뒤에도 그 행을 못 볼 수 있어 잠금 읽기로 읽어야 했다. 격리 수준을 REPEATABLE READ 이상으로 올리면 잠근 행이 그 사이 바뀐 경우 직렬화 실패(SQLSTATE 40001, 확인: `season` 잠금은 통과하고 T2가 바꾼 `cash_account` 행을 `FOR UPDATE`로 잠그는 문장에서 'could not serialize access due to concurrent update')가 나 재시도가 필요하다. 잠금 없는 일반 SELECT는 트랜잭션 시작 스냅샷의 옛 값을 계속 본다. "최신 `balance_after`" = 그 시즌에서 id가 가장 큰 행 |
| FK | 시즌번호 | season_id | BIGINT | NN |  | `[내부]` → **cash_account.season_id** (R31, 원장은 계좌의 원장 — D6). `fk_cash_ledger_cash_account`, `idx_cash_ledger_season_id (season_id, id)` — 페이징·최신 `balance_after` 조회(v1 `idx_cash_ledger_member_id`) |
|  | 원장 유형 | type | VARCHAR(12) | NN |  | `[노출]` `ck_cash_ledger_type`: `type IN ('DEPOSIT','BUY','SELL','FEE','TAX','ADJUSTMENT')`. `TAX` 행은 세금이 들어오는 EXT부터 생긴다(PLAN §5.1) |
|  | 부호 있는 금액 | amount | NUMERIC(19,4) | NN |  | `[노출]` ₩. 입금 +, 출금 −. Σ amount = balance(대사 규칙 2). `ck_cash_ledger_amount_sign`: `(type IN ('DEPOSIT','SELL') AND amount > 0) OR (type IN ('BUY','FEE','TAX') AND amount < 0) OR (type = 'ADJUSTMENT' AND amount <> 0)`, `ck_cash_ledger_amount_won`: `amount = ROUND(amount, 0) AND amount <> 'NaN'::numeric` |
|  | 거래 후 잔액 | balance_after | NUMERIC(19,4) | NN |  | `[노출]` ₩. `ck_cash_ledger_balance_after_nonneg`: `balance_after >= 0`, `ck_cash_ledger_balance_after_won`: `balance_after = ROUND(balance_after, 0) AND balance_after <> 'NaN'::numeric`. 직전 행 기준 누적(대사 규칙 3) |
| FK | 참조 주문번호 | ref_order_id | BIGINT | NULL |  | `[내부]` → orders.id (R32). `fk_cash_ledger_order`, `idx_cash_ledger_ref_order`. `ck_cash_ledger_ref_order`: `(type IN ('BUY','SELL','FEE','TAX') AND ref_order_id IS NOT NULL) OR (type = 'DEPOSIT' AND ref_order_id IS NULL) OR type = 'ADJUSTMENT'`. **복합 FK** `(ref_order_id, season_id)` → `orders (id, season_id)`(D29) — 원장 행의 시즌이 참조 주문의 시즌과 같음을 DB가 막는다(v1 대사 규칙 5의 이동) |
|  | 기록일시 | created_at | TIMESTAMPTZ | NN | now() | `[내부]` |

CHECK 6개(v1 6개, 원 단위 2개에 NaN 거부를 더함 — D32). 수수료가 0원이면 `FEE` 행을 생략한다(D4). 정정은 반대 부호의 `ADJUSTMENT` 행으로 한다. 불변(SPRING_JPA §4.4).

### 7.4 제약과 인덱스

표기는 6.4와 같다. 복합 FK의 정의는 자식 컬럼 목록 → 부모 컬럼 목록이다. 복합 FK의 MATCH SIMPLE 동작과 대상 UNIQUE의 컬럼 목록 일치는 확인했다(PostgreSQL 17.11, 7.3 `orders` 아래 둘째 불릿).

| 이름 | 종류 | 테이블 | 정의 |
|---|---|---|---|
| pk_cash_account | PK | cash_account | (season_id) |
| fk_cash_account_season | FK | cash_account | (season_id) → season.id (R23) |
| ck_cash_account_balance_nonneg | CK | cash_account | balance >= 0 |
| ck_cash_account_reserved_range | CK | cash_account | reserved >= 0 AND reserved <= balance |
| ck_cash_account_balance_won | CK | cash_account | balance = ROUND(balance, 0) AND balance <> 'NaN'::numeric |
| ck_cash_account_reserved_won | CK | cash_account | reserved = ROUND(reserved, 0) AND reserved <> 'NaN'::numeric |
| pk_orders | PK | orders | (id) |
| uq_orders_id_season | UQ | orders | (id, season_id) |
| fk_orders_season | FK | orders | (season_id) → season.id (R24) |
| fk_orders_asset | FK | orders | (asset_id) → asset.id (R25) |
| fk_orders_formation_change | FK | orders | (formation_change_id, season_id, turn_no) → formation_change (id, season_id, turn_no) (R26) |
| fk_orders_turn_feed | FK | orders | (turn_feed_id, season_id) → turn_feed (id, season_id) (R27) |
| ck_orders_side | CK | orders | side IN ('BUY','SELL') |
| ck_orders_type | CK | orders | type IN ('MARKET','LIMIT') |
| ck_orders_quantity_pos | CK | orders | quantity > 0 |
| ck_orders_limit_price | CK | orders | (type = 'MARKET' AND limit_price IS NULL) OR (type = 'LIMIT' AND limit_price IS NOT NULL AND limit_price > 0) |
| ck_orders_limit_price_won | CK | orders | limit_price = ROUND(limit_price, 0) AND limit_price <> 'NaN'::numeric |
| ck_orders_status | CK | orders | status IN ('PENDING','FILLED','CANCELED','REJECTED') |
| ck_orders_turn_no | CK | orders | turn_no >= 0 |
| ck_orders_source | CK | orders | source IN ('RANKING','FEED','ALERT','BENCH','DIRECT') |
| ck_orders_source_feed | CK | orders | (source IN ('FEED','ALERT')) = (turn_feed_id IS NOT NULL) |
| idx_orders_season_turn | IDX | orders | (season_id, turn_no) |
| idx_orders_asset | IDX | orders | (asset_id) |
| idx_orders_formation_change | IDX | orders | (formation_change_id) |
| idx_orders_turn_feed | IDX | orders | (turn_feed_id) |
| pk_execution | PK | execution | (id) |
| fk_execution_order | FK | execution | (order_id) → orders.id (R28) |
| ck_execution_fill_price_pos | CK | execution | fill_price > 0 |
| ck_execution_fill_price_won | CK | execution | fill_price = ROUND(fill_price, 0) AND fill_price <> 'NaN'::numeric |
| ck_execution_quantity_pos | CK | execution | quantity > 0 |
| ck_execution_fee_nonneg | CK | execution | fee >= 0 |
| ck_execution_tax_nonneg | CK | execution | tax >= 0 |
| ck_execution_fee_won | CK | execution | fee = ROUND(fee, 0) AND fee <> 'NaN'::numeric |
| ck_execution_tax_won | CK | execution | tax = ROUND(tax, 0) AND tax <> 'NaN'::numeric |
| ck_execution_realized_pnl_not_nan | CK | execution | realized_pnl <> 'NaN'::numeric |
| idx_execution_order | IDX | execution | (order_id) |
| pk_holding | PK | holding | (id) |
| uq_holding_season_asset | UQ | holding | (season_id, asset_id) |
| fk_holding_season | FK | holding | (season_id) → season.id (R29) |
| fk_holding_asset | FK | holding | (asset_id) → asset.id (R30) |
| ck_holding_quantity_avg_price | CK | holding | (quantity = 0 AND avg_price = 0) OR (quantity > 0 AND avg_price > 0 AND avg_price <> 'NaN'::numeric) |
| idx_holding_asset | IDX | holding | (asset_id) |
| pk_cash_ledger | PK | cash_ledger | (id) |
| fk_cash_ledger_cash_account | FK | cash_ledger | (season_id) → cash_account.season_id (R31) |
| fk_cash_ledger_order | FK | cash_ledger | (ref_order_id, season_id) → orders (id, season_id) (R32) |
| ck_cash_ledger_type | CK | cash_ledger | type IN ('DEPOSIT','BUY','SELL','FEE','TAX','ADJUSTMENT') |
| ck_cash_ledger_amount_sign | CK | cash_ledger | (type IN ('DEPOSIT','SELL') AND amount > 0) OR (type IN ('BUY','FEE','TAX') AND amount < 0) OR (type = 'ADJUSTMENT' AND amount <> 0) |
| ck_cash_ledger_balance_after_nonneg | CK | cash_ledger | balance_after >= 0 |
| ck_cash_ledger_amount_won | CK | cash_ledger | amount = ROUND(amount, 0) AND amount <> 'NaN'::numeric |
| ck_cash_ledger_balance_after_won | CK | cash_ledger | balance_after = ROUND(balance_after, 0) AND balance_after <> 'NaN'::numeric |
| ck_cash_ledger_ref_order | CK | cash_ledger | (type IN ('BUY','SELL','FEE','TAX') AND ref_order_id IS NOT NULL) OR (type = 'DEPOSIT' AND ref_order_id IS NULL) OR type = 'ADJUSTMENT' |
| idx_cash_ledger_season_id | IDX | cash_ledger | (season_id, id) |
| idx_cash_ledger_ref_order | IDX | cash_ledger | (ref_order_id) |

정의 칸은 DDL에 그대로 들어가는 SQL 식이다(6.4와 같다). 단일 FK는 `(자식 컬럼) → 부모.컬럼`, 복합 FK는 `(자식 컬럼 목록) → 부모 (부모 컬럼 목록)`으로 쓰고 끝의 `(R#)`은 관계 번호 꼬리표다 — DDL 검증 쿼리(`db/03_schema_account_check.sql`)가 꼬리표를 떼고 `pg_constraint`의 컬럼 목록과 대조한다. `uq_orders_id_season`은 `cash_ledger` 복합 FK의 대상이고(D29), R26·R27·R32는 복합 FK다(MATCH SIMPLE, 7.3 `orders` 아래 둘째 불릿). 컬럼 목록 순서가 자식과 부모에서 같아야 한다.

**개수:**

| 테이블 | PK | UNIQUE(제약) | UNIQUE 인덱스(`uq_`) | FK | CHECK | INDEX(`idx_`) |
|---|---|---|---|---|---|---|
| cash_account | 1 | 0 | 0 | 1 | 4 | 0 |
| orders | 1 | 1 | 0 | 4 | 9 | 4 |
| execution | 1 | 0 | 0 | 1 | 8 | 1 |
| holding | 1 | 1 | 0 | 2 | 1 | 1 |
| cash_ledger | 1 | 0 | 0 | 2 | 6 | 2 |
| **§7 소계** | **5** | **2** | **0** | **10** | **28** | **8** |

FK 10개 = 7.2의 R23–R32 = 7.1 관계선 10개다. `idx_` 8개는 FK 인덱스 6개(`orders.asset_id`, `orders.formation_change_id`, `orders.turn_feed_id`, `execution.order_id`, `holding.asset_id`, `cash_ledger.ref_order_id`)와 조회 인덱스 2개(`idx_orders_season_turn`, `idx_cash_ledger_season_id`)다. `idx_orders_season_turn`이 `orders.season_id`의 FK 인덱스를 겸하고, `uq_holding_season_asset`이 `holding.season_id`를, `idx_cash_ledger_season_id`가 `cash_ledger.season_id`를 겸한다. §6과 §7의 합계는 아래와 같다.

| 구분 | PK | UNIQUE(제약) | UNIQUE 인덱스 | FK | CHECK | INDEX(`idx_`) |
|---|---|---|---|---|---|---|
| §6 소계 | 10 | 12 | 4 | 16 | 70 | 10 |
| §7 소계 | 5 | 2 | 0 | 10 | 28 | 8 |
| **합** | **15** | **14** | **4** | **26** | **98** | **18** |

Together with 5.4, through P0-04 (V1–V3) the 22 confirmed tables have PK 22, UNIQUE 17, UNIQUE index 2, FK 32, CHECK 135, INDEX 22 (230); with SEC-01 (V4) the 23 tables have PK 23, UNIQUE 20, UNIQUE index 4, FK 34, CHECK 142, INDEX 23 (246). / 5.4와 합치면 P0-04(V1–V3)까지 확정 22개의 제약은 PK 22, UNIQUE 17, UNIQUE 인덱스 2, FK 32, CHECK 135, INDEX 22(230)이고, SEC-01(V4)을 포함한 23개는 PK 23, UNIQUE 20, UNIQUE 인덱스 4, FK 34, CHECK 142, INDEX 23(246)이다. With M1-05 (V5, 10.4) the 25 tables have PK 25, UNIQUE 21, UNIQUE index 5, FK 36, CHECK 156, INDEX 25 (268). / M1-05(V5, 10.4)를 포함한 25개는 PK 25, UNIQUE 21, UNIQUE 인덱스 5, FK 36, CHECK 156, INDEX 25(268)이다. With AG-02 (V6) the 28 tables have PK 28, UNIQUE 26, UNIQUE index 6, FK 41, CHECK 193, INDEX 25 (319); the 6.4 count table above shows `member` and `season` at their V6 state (V22 adds 2 `season` CHECKs, see 18.4). / AG-02(V6)를 포함한 28개는 PK 28, UNIQUE 26, UNIQUE 인덱스 6, FK 41, CHECK 193, INDEX 25(319)이고, 위 6.4 개수 표의 `member`·`season` 행은 V6 상태다(V22가 `season`의 CHECK 둘을 더한다, 18.4). **UNIQUE 인덱스 열**은 5.4의 개수 표에 없던 열이다 — 표현식·부분 유일 인덱스는 `pg_constraint`에 없고 `pg_indexes`에만 있어 DDL 검증이 다른 카탈로그를 봐야 하기 때문이다(2절 "대소문자 무시 유일성").

### 7.5 DDL로 막지 못해 대사가 검사할 규칙

턴 전환과 수동 검사에서 쿼리로 돌리되 **규칙 11·19는 턴 전환에서만** 돌리고(현재 턴의 매매가 `turn` 스냅샷 뒤에 있으므로), 결과를 `reconciliation_log`에 기록하며 불일치면 롤백한다(PLAN §5.2, SPRING_JPA §6). **규칙 번호 1–10은 v1 그대로이고 새 규칙은 11부터다.** `check_code`는 `ck_reconciliation_log_check_code`의 목록과 같다(17개).

| # | 규칙 | `check_code` | v1 | 비고 |
|---|---|---|---|---|
| 1 | 시즌마다 `cash_account` 1행이 있고, 계좌마다 원장 1행 이상이며 **첫 행(최소 id)이 `DEPOSIT`이고 금액 = `season.initial_cash`** | ACCOUNT_OPENING | 1 + 확장 | P0-14 |
| 2 | Σ `cash_ledger.amount` = `cash_account.balance`(시즌별) | CASH_SUM | 2 | PLAN §5.2 항등식 ①. 원장이 1행 이상이고 계좌가 있으면 규칙 3이 참일 때 규칙 2도 참이다(3 ⇒ 2). 그래서 그런 시즌에서는 2만 깨뜨릴 수 없다. 원장이 비면 규칙 3은 대상이 없어 일치하고, 규칙 2는 빈 합(0)과 잔액을 비교하므로 잔액이 0이면 일치한다. 어느 쪽이든 원장 부재는 규칙 1(`NO_LEDGER`)이 잡는다(D36) |
| 3 | 잔액 연속성: 최신(최대 id) 행의 `balance_after` = `balance`이고, 시즌 원장을 id 순으로 볼 때 각 행 `balance_after` = 직전 행 + `amount`(`LAG()`, 첫 행은 `amount`). 중간 행이 깨지면 어느 행인지 보고한다 | LEDGER_CHAIN | 3 | |
| 4 | 주문별 원장 합(`ref_order_id`가 그 주문인 `BUY`·`SELL`·`FEE`·`TAX`·`ADJUSTMENT` 모두) = (매수면 −, 매도면 +) Σ (`fill_price × quantity`) − Σ `fee` − Σ `tax`. 원장 `BUY`/`SELL` 행의 `type` = 참조 주문의 `side`. **진단 출력:** 유형별 비교(`BUY`/`SELL` ↔ 대금, `FEE` ↔ −fee, `TAX` ↔ −tax)로 "총액 불일치"와 "분류 오류"를 나눠 보고한다 — 수수료 > 0인 v2에서 `FEE`를 `BUY`에 합친 행이 총액 검사를 통과할 수 있다 | ORDER_LEDGER | 4 | |
| 5 | 원장 행의 시즌 = 참조 주문의 시즌 | — | 5 | **DDL로 이동** — 복합 FK `fk_cash_ledger_order`(D29). 쿼리 대상이 아니다 |
| 6 | `holding.quantity` = Σ 매수 체결 수량 − Σ 매도 체결 수량, 양방향(`FULL OUTER JOIN` — v1의 `LEFT JOIN` 두 개 `UNION`을 대체). `avg_price`는 대사하지 않는다(체결 이력 재생이 필요, D9) | HOLDING_QTY | 6 | PLAN §5.2 항등식 ② |
| 7 | 주문 상태 ↔ 체결: `FILLED`면 Σ 체결 수량 = 주문 수량이고 그 밖의 상태 행은 0건(v2는 `FILLED`만 쓴다). 주문은 `type = 'MARKET'`이고 `limit_price`가 NULL이다 | ORDER_FILL | 7 | |
| 8 | 체결 값: 매수는 `realized_pnl` NULL이고 `tax` = 0, 매도는 `realized_pnl` NOT NULL. MVP는 매도 체결도 `tax` = 0(세금은 EXT) | EXEC_VALUES | 8 | |
| 9 | `cash_account.reserved` = 0(지정가가 없다, PLAN §4.6) | RESERVED_ZERO | 9 | v1은 "P0-07에서 정의" → 정의 완료(D2) |
| 10 | 원장 UPDATE/DELETE 금지 — 추가 전용은 규칙과 권한(`@Immutable`, MVP의 `GRANT`/`REVOKE`)으로 지킨다. 정정은 `ADJUSTMENT` 행 추가 | — | 10 | 쿼리 대상 아님 |
| 11 | 평가액: 새 `turn` 행의 `holdings_value` = Σ `holding.quantity` × `turn_price(t)`, `cash_balance` = `cash_account.balance`, `drawdown` = `round(total_value ÷ max(initial_cash, 1..t턴의 total_value) − 1, 8)`(예: 초기 100, 총액 120 → 90이면 −0.25000000) | VALUATION | 새 | PLAN §5.2 항등식 ③, SPRING_JPA §6. **턴 전환 전용** — 수동 검사에서는 돌리지 않고 기록하지 않는다(현재 턴의 매매가 스냅샷 뒤에 있다) |
| 12 | 턴 가격: `turn_price` = PLAN §5.2 공식(0턴·t턴), 그리고 턴마다 행 수 = 기준일 풀 크기. PostgreSQL 17.11 `ROUND(numeric, n)`은 0에서 먼 쪽으로 반올림해 양수·음수 모두 Java `RoundingMode.HALF_UP`과 같다(0.5·1.5·2.5·−0.5·−1.5·−2.5와 소수 4·8자리 경계 18개 값을 Java 21 `BigDecimal.setScale`과 대조해 전부 일치). `double precision`의 `round()`는 짝수 쪽(0.5 → 0, 2.5 → 2)이라 금액에 쓰지 않는다(2절) | TURN_PRICE | 새 | Phase 0(P0-17)은 전 행, MVP는 표본(SPRING_JPA §6) |
| 13 | 체결가 = `turn_price(season, orders.turn_no, asset)` | FILL_PRICE | 새 | PLAN §5.2 "체결·평가는 그 값만" |
| 14 | 수수료 = `round(fill_price × quantity × rate(asset.market), 0)`. rate(`KR`) = `season.fee_rate_kr`, rate(`US`) = `season.fee_rate_us + season.fx_spread_rate`. 종목의 시장은 `execution` → `orders` → `asset`으로 찾는다 | FEE_RULE | 새 | PLAN §4.6 |
| 15 | 현재 포메이션 = 마지막 `formation_change`의 after(없으면 시작값), 각 변경의 before = 직전 변경의 after(첫 변경은 시작값) | FORMATION | 새 | 질문 7, SPRING_JPA §6 |
| 16 | 변경 묶기: 같은 시즌·턴에서 `formation_change` 뒤에 들어온 주문은 **그 주문보다 앞선 마지막 변경**에 묶인다. 앞선 주문은 묶이지 않는다(순서 = `created_at`. 주문은 넣은 뒤 바뀌지 않고 사후 UPDATE로 채우지 않으므로 넣는 순간 없던 뒤 변경에는 묶이지 않는다. 한 턴에 변경이 하나면 두 읽기가 같다) | FORMATION_BIND | 새 | PLAN §5.1 "자동으로 묶는다(초안)". **전제:** `formation_change`·`orders`는 `season` 락을 얻은 **뒤의** 시각으로 넣는다 — Phase 0 SQL은 `created_at`에 `clock_timestamp()`를 명시하고 Java(P0-37)는 서비스가 잠금 뒤 흐르는 `Clock`으로 확정한 시각을 INSERT 때 저장한다(기본값 `now()`는 트랜잭션 시작 시각이라 한 트랜잭션의 행이 모두 같은 값을 갖는다). 같은 시각이면 순서를 정할 수 없으므로 불일치로 보고한다. id는 같은 테이블 안에서만 순서다. "같은 시즌·턴"은 복합 FK(DDL)가 보장하고 쿼리는 **빠짐없음**만 확인한다 |
| 17 | 라인업 ↔ 보유: 열린 `lineup` 행이 있다 ⇔ `holding.quantity > 0`(시즌·종목별 양방향) | LINEUP_HOLDING | 새 | PLAN §4.10 |
| 18 | 라인업 구간: 같은 시즌·종목의 **모든 구간 쌍**(열린 구간은 `end_turn` = +∞로 본다)이 겹치지 않고(반열림, `s1 < e2 AND s2 < e1`이면 겹침) `start_turn` ≤ 현재 턴, 닫힌 구간의 `end_turn` ≤ 현재 턴 | LINEUP_OVERLAP | 새 | 질문 6 |
| 19 | 포지션별 평가액: 새 `turn` 행의 네 값 = 열린 `lineup`의 선언 포지션으로 묶은 Σ 수량 × 가격(+ 골키퍼에 현금) | POSITION_VALUE | 새 | PLAN §4.10, D24. **턴 전환 전용** — 수동 검사에서는 돌리지 않고 기록하지 않는다(규칙 11과 같은 이유) |

규칙 5·10을 뺀 17개 규칙이 `check_code`를 갖는다. 이름이 가장 긴 코드는 15자(`ACCOUNT_OPENING`)라 `VARCHAR(20)`이다. 규칙을 나누거나 합치면 `ck_reconciliation_log_check_code` 목록도 같은 PR에서 고친다.

### 7.6 v1에서 옮긴 것

이 절의 v1 열만 v1(MySQL) 글자 그대로의 조건과 타입을 적는다. v1 커밋은 `ecb10d9`이다. `stock`·`stock_price`는 옮기지 않는다 — `asset`·`asset_month_return`·`turn_price`로 대체된다(D5).

**CHECK 대조 (v1 24개 → v2 24개):**

| # | 테이블 | v1 조건 | v2 이름 | 처리 |
|---|---|---|---|---|
| 1 | cash_account | `balance >= 0` | ck_cash_account_balance_nonneg | 옮김 |
| 2 | cash_account | `reserved >= 0 AND reserved <= balance` | ck_cash_account_reserved_range | 옮김 — 컬럼 유지(D2), 대사 규칙 9 |
| 3 | cash_account | `balance = ROUND(balance, 0)` | ck_cash_account_balance_won | 옮김 + NaN 거부(D32) |
| 4 | cash_account | `reserved = ROUND(reserved, 0)` | ck_cash_account_reserved_won | 옮김 + NaN 거부(D32) |
| 5 | orders | `side IN ('BUY','SELL')` | ck_orders_side | 옮김 |
| 6 | orders | `type IN ('MARKET','LIMIT')` | ck_orders_type | 옮김 — v2는 `MARKET`만 쓴다 |
| 7 | orders | `quantity > 0` | ck_orders_quantity_pos | 옮김 |
| 8 | orders | `(type = 'MARKET' AND limit_price IS NULL) OR (type = 'LIMIT' AND limit_price IS NOT NULL AND limit_price > 0)` | ck_orders_limit_price | 옮김 — 항상 NULL |
| 9 | orders | `limit_price = ROUND(limit_price, 0)` | ck_orders_limit_price_won | 옮김 + NaN 거부(D32) |
| 10 | orders | `status IN ('PENDING','FILLED','CANCELED','REJECTED')` | ck_orders_status | 옮김 — v2는 `FILLED`만 쓴다(대사 규칙 7) |
| 11 | execution | `fill_price > 0` | ck_execution_fill_price_pos | 옮김 |
| 12 | execution | `fill_price = ROUND(fill_price, 0)` | ck_execution_fill_price_won | 옮김 + NaN 거부(D32) |
| 13 | execution | `quantity > 0` | ck_execution_quantity_pos | 옮김 |
| 14 | execution | `fee >= 0` | ck_execution_fee_nonneg | 옮김 |
| 15 | execution | `tax >= 0` | ck_execution_tax_nonneg | 옮김 |
| 16 | execution | `fee = ROUND(fee, 0)` | ck_execution_fee_won | 옮김 + NaN 거부(D32) |
| 17 | execution | `tax = ROUND(tax, 0)` | ck_execution_tax_won | 옮김 + NaN 거부(D32) |
| 18 | holding | `(quantity = 0 AND avg_price = 0) OR (quantity > 0 AND avg_price > 0)` | ck_holding_quantity_avg_price | 옮김 + NaN 거부(D32) |
| 19 | cash_ledger | `type IN ('DEPOSIT','BUY','SELL','FEE','TAX','ADJUSTMENT')` | ck_cash_ledger_type | 옮김 |
| 20 | cash_ledger | `(type IN ('DEPOSIT','SELL') AND amount > 0) OR (type IN ('BUY','FEE','TAX') AND amount < 0) OR (type = 'ADJUSTMENT' AND amount <> 0)` | ck_cash_ledger_amount_sign | 옮김 |
| 21 | cash_ledger | `balance_after >= 0` | ck_cash_ledger_balance_after_nonneg | 옮김 |
| 22 | cash_ledger | `amount = ROUND(amount, 0)` | ck_cash_ledger_amount_won | 옮김 + NaN 거부(D32) |
| 23 | cash_ledger | `balance_after = ROUND(balance_after, 0)` | ck_cash_ledger_balance_after_won | 옮김 + NaN 거부(D32) |
| 24 | cash_ledger | `(type IN ('BUY','SELL','FEE','TAX') AND ref_order_id IS NOT NULL) OR (type = 'DEPOSIT' AND ref_order_id IS NULL) OR type = 'ADJUSTMENT'` | ck_cash_ledger_ref_order | 옮김 |

v1 조건식은 PostgreSQL에서도 같은 뜻이지만, `NUMERIC`이 NaN을 받는 점이 MySQL `DECIMAL`과 달라 금액 CHECK에 NaN 거부를 더했다(D32). 나머지는 글자를 바꾸지 않았다(`ROUND(numeric, 0)`, `IN`, `AND`/`OR`). v1 CHECK 27개 중 `stock`·`stock_price`의 3개(`market IN ('KOSPI','KOSDAQ')`, `price > 0`, `price = ROUND(price, 0)`)는 대상 테이블이 없어져 위 표에 없다. **v2에서 새로 생긴 계좌 CHECK 3개:** `ck_orders_turn_no`(`turn_no >= 0`), `ck_orders_source`(`source IN ('RANKING','FEED','ALERT','BENCH','DIRECT')`), `ck_orders_source_feed`(`(source IN ('FEED','ALERT')) = (turn_feed_id IS NOT NULL)`). 24 + 3에 NaN 전용 1개(`ck_execution_realized_pnl_not_nan`)를 더해 7.4의 §7 CHECK 28개다. 6절의 CHECK 56개는 v1에 대응이 없다.

**FK 대조 (v1 8개):**

| v1 | v2 | 관계 |
|---|---|---|
| cash_account.member_id → member.id | cash_account.season_id → season.id | R23 |
| orders.member_id → member.id | orders.season_id → season.id | R24 |
| orders.stock_id → stock.id | orders.asset_id → asset.id | R25 |
| execution.order_id → orders.id | 그대로 | R28 |
| holding.member_id → member.id | holding.season_id → season.id | R29 |
| holding.stock_id → stock.id | holding.asset_id → asset.id | R30 |
| cash_ledger.member_id → cash_account.member_id | cash_ledger.season_id → cash_account.season_id | R31 |
| cash_ledger.ref_order_id → orders.id | (ref_order_id, season_id) → orders (id, season_id) — 복합(D29) | R32 |

v2에서 새로 생긴 FK는 R26·R27(`orders`의 복합 FK)과 6절의 14개다. 합 8 + 2 + 14 = 24개다.

**컬럼 변경 (키 외):**

| 테이블 | v1 | v2 | 근거 |
|---|---|---|---|
| member | `updated_at` 없음 | `updated_at` 추가 | SPRING_JPA §4.5 |
| cash_account | 감사 컬럼 없음 | `created_at`·`updated_at` 추가 | 2절 "모든 테이블" |
| orders | `type` 기본값 없음 | `type` 기본값 `'MARKET'`, `turn_no`·`source`·`formation_change_id`·`turn_feed_id` 추가 | 질문 13, PLAN §4.13·§5.1 |
| orders, cash_ledger | `status` `VARCHAR(10)`, `type` `VARCHAR(12)` | 폭 그대로 — 2절 "가장 긴 값" 규칙의 예외(가장 긴 값은 `CANCELED`·`REJECTED` 8자, `ADJUSTMENT` 10자) | D2(v1 구조 유지). 폭에 여유가 있으면 뒤 공백이 잘리지 않고 CHECK에 걸린다(`db/03_schema_account_check.sql` 4절) |
| execution | `executed_at` | 삭제 — `created_at`이 체결 시각 | 같은 순간을 두 번 저장하지 않는다 |
| holding | `created_at`·`updated_at` 없음 | 둘 다 추가 | 2절, SPRING_JPA §4.5 |
| 전체 | `DECIMAL`, `AUTO_INCREMENT`, `DATETIME(6)`, `INT` | `NUMERIC`, identity, `TIMESTAMPTZ`, `INTEGER` | 2절 "v1에서 바뀐 점" |

## 8. 설계 결정

소유자가 확정한 결정(v1은 2026-11-02, v2는 Gate 0·Gate 1 2026-11-05, 6절·7절은 P0-04 Gate 1 2026-11-06)이다. "탈락"은 검토했지만 택하지 않은 대안이다. **번호는 바꾸지 않는다** — D1–D7·D9(시즌 계좌)는 v1의 결정을 v2 문장으로 고쳐 같은 번호로 아래 표에 넣었고(D5는 대체됨), D8과 D10–D22는 5절의 결정이며, 새 결정은 D23부터이다.

| # | 결정 | 근거 | 탈락한 대안 |
|---|---|---|---|
| D1 | 모든 금액을 `NUMERIC(19,4)`로 한다. 현금 값(`amount`, `balance`, `balance_after`, `reserved`, `fee`, `tax`)·평가액(`turn`의 금액 7개)과 가격(`turn_price.price`, `limit_price`, `fill_price`)은 원 단위 정수 값만 저장하고 `CHECK (col = ROUND(col, 0))`로 DB가 강제, `avg_price`·`realized_pnl`은 소수 4자리까지 저장 | PLAN §5.2 회계 규칙 "반올림". 타입이 하나라 단순하고 평균단가의 소수를 표현한다. 원 단위 정수 CHECK는 `NUMERIC(15,0)`(탈락한 대안)의 장점 — 소수가 원장에 못 들어간다는 DB 보장 — 만 가져왔다(NaN은 D32). `reserved`는 `balance`에서 빼서 주문 가능 금액을 만들므로 같은 단위여야 해서 포함하고, 가격도 정수로 묶어야 체결 대금(가격 × 수량)이 정수가 되어 대사 규칙 4가 원 미만 차이를 내지 않는다(호가 단위 자체는 강제하지 않음). `avg_price`·`realized_pnl`은 계산 결과라 소수를 허용한다. **보장의 범위는 저장값이다:** `NUMERIC(19,4)`는 소수 다섯째 자리 이하를 경고 없이 4자리로 반올림하므로(2절 "숫자 대입") `100.00001`은 `100.0000`으로 저장되어 통과하고 `100.00005`는 `100.0001`이 되어 CHECK(23514 `ck_cash_ledger_amount_won`)가 막는다(PostgreSQL 17.11에서 확인: `100.00001` → 저장 `100.0000`·통과, `100.00005`·`100.5`·`-100.00005` → 23514, `100.00004` → `100.0000` 통과). 입력 원본의 소수 거부는 코드가 맡는다. **외화(소수 통화) 현금을 도입하면(단계 미정 — PLAN §5.3 질문 3) 이 CHECK들을 바꿔야 한다.** `DOUBLE PRECISION`·`REAL`·`FLOAT`은 이진 부동소수점이라 0.1 같은 값을 정확히 표현하지 못해 합계 대사가 어긋나므로 쓰지 않는다 | `BIGINT`(원) + `avg_price`만 `NUMERIC`(타입이 섞임), `NUMERIC(15,0)`(수수료 중간값·평균단가 소수를 저장할 수 없음, 장점만 CHECK로 채택) |
| D2 | `cash_account.reserved`를 유지하고 `CHECK (reserved >= 0 AND reserved <= balance)`. v2는 지정가가 없어(PLAN §4.6) 항상 0이며 대사 규칙 9가 `reserved` = 0을 본다. `orders.type`·`limit_price`·상태 `PENDING`·`CANCELED`와 그 CHECK도 v1 구조를 그대로 둔다 — v2는 `MARKET`·`FILLED`만 쓴다 | P0-04 Gate 1 결정(2026-11-06). PLAN §5.1 시즌 계좌 비고("이전 ERD의 정의·CHECK를 유지")가 정한 승인 범위를 지키고, v1 CHECK 24개를 이름 그대로 옮겨(7.6) P0-02의 음성 사례를 재사용한다. 지정가가 들어오는 날(EXT 이후 검토) 스키마 변경이 없다. 대기 주문 합계와의 일치 검사는 그때 정한다 | 지정가 관련 컬럼·CHECK를 삭제하고 상태 목록을 줄이는 안(쓰이지 않는 구조는 없어지지만 PLAN §5.1 비고와 P0-02 음성 사례를 다시 써야 하고, 지정가가 필요해지면 되살려야 함), PENDING 주문 합계로 매번 계산(집계·다중 행 잠금), 별도 `cash_hold` 테이블(과설계) |
| D3 | 주문 1 : 체결 0..N, `execution.order_id`는 UNIQUE 아님 | PLAN §5.1 `orders`/`execution`. v2의 주문은 접수와 체결이 한 번이라 1 : 1이 보통이나 1 : N 구조를 유지한다 — 분할 체결 확장 여지가 있고 비용이 없다. 체결 0건 주문(`PENDING`·`REJECTED`)도 같은 구조로 표현된다 | 1 : 1(분할 체결이 오면 제약 제거 필요), 테이블 통합(상태와 사실이 섞임) |
| D4 | 원장 `type`은 `DEPOSIT`/`BUY`/`SELL`/`FEE`/`TAX`/`ADJUSTMENT`, 부호 있는 `amount` + 부호 `CHECK`, 계좌 개설 시 `DEPOSIT` 행(`ref_order_id` NULL을 `CHECK`로 강제, `ADJUSTMENT`는 주문 참조 선택). 수수료·세금은 별도 `FEE`·`TAX` 행(0원이면 행 생략). `FEE` 행은 수수료 > 0이면 생긴다(MVP 요율은 시장별 `season.fee_rate_kr`·`fee_rate_us`와 환전 비용률 `fx_spread_rate`, 초안 0.015%·0.25%·0.10%. 환전 비용은 별도 유형 없이 체결 수수료에 합쳐 한 행, PLAN §4.6) | PLAN §5.2 대사 "Σ amount = balance"를 만족하려면 부호 있는 금액과 개설 입금 행이 필요하다. 비용 합계를 원장만으로 확인할 수 있고(성적표의 "비용" 항목), MACRO_ETF §7.1과 같은 구조라 M1 통합이 쉽다. 초기 자금은 `DEPOSIT`이고 금액은 `season.initial_cash`와 같다(대사 규칙 1) | 비용을 BUY/SELL 금액에 포함(조인 필요, 구조 다름 — 합친 행은 대사 규칙 4의 유형별 진단이 잡는다), 부호 CHECK 없음(부호 실수를 DB가 못 잡음) |
| D5 | **v2에서 대체됨.** v1의 `stock_price`(종목 가격 이력 테이블)는 시즌 스냅샷 `turn_price`와 역사 `asset_month_return`으로 바뀌었다(D16, 6.3 `turn_price`) | 게임의 가격은 시즌마다 다른 경로에서 나오므로 전역 가격 이력이 의미가 없다. 시즌 가격은 `turn_price`가 정본이고 체결·평가는 그 값만 쓴다(PLAN §5.2) | v1의 탈락 대안(`stock.current_price` 컬럼, `stock_latest_price` 테이블)은 테이블 자체가 사라져 해당 없음 |
| D6 | `cash_account` PK = `season_id`(식별 1:1), `holding`은 대리 키 `id` + UNIQUE `(season_id, asset_id)`, `cash_ledger.season_id`는 `cash_account.season_id` 참조 | PLAN §5.1 — 계좌가 회원이 아니라 시즌에 1:1이다. 1:1을 DB가 보장하고, JPA 복합 키를 피하며, 원장이 "계좌의 원장"임이 FK로 드러난다 | 모든 테이블 대리 키(`cash_account`에 PLAN에 없는 id), `holding` 복합 PK(JPA 학습 부담) |
| D7 | 전량 매도해도 `holding` 행을 유지하고 `quantity = 0`, `avg_price = 0`. 이 쌍을 `CHECK ((quantity = 0 AND avg_price = 0) OR (quantity > 0 AND avg_price > 0))`로 강제한다 | PLAN §5.2 대사 "보유 수량 = 매수 − 매도". 체결은 있는데 보유 행이 없으면 곧 이상 신호이고, 매도 SQL이 UPDATE 하나로 끝난다. 포트폴리오 쿼리는 `quantity > 0`으로 거른다 | 행 삭제(매도 SQL 분기, 정상 부재와 누락 구분 어려움) |
| D8 | 구분값은 `VARCHAR(n)` + `CHECK (col IN (...))`. PostgreSQL `ENUM` 타입과 코드 테이블은 쓰지 않는다. 기본 비교가 대소문자·뒤 공백을 구분하므로 콜레이션을 지정하지 않는다(v1 결정을 PostgreSQL로 고쳐 씀) | JPA `@Enumerated(EnumType.STRING)`에 대응하고 값 추가가 CHECK 목록 수정으로 끝난다. 기본 비교가 곧 정확 일치라 P0-02의 대소문자 수정안(S4)이 한 줄로 줄어든다 | PostgreSQL `ENUM`(값 추가·순서 변경이 `ALTER TYPE`이고 JPA 매핑이 따로 필요), 코드 테이블 + FK(테이블이 늘어 과설계) |
| D9 | `execution.realized_pnl NUMERIC(19,4) NULL`(매도 체결만 값, 매수는 NULL)과 원가 기준: **이동평균, 수수료 제외.** 매수 때 `avg_price = round_half_up((기존 수량 × 기존 평균 + 체결 수량 × 체결가) ÷ 새 수량, 4)`, 부분 매도는 평균 유지, 전량 매도 시 0. `realized_pnl = round_half_up((체결가 − 체결 직전 avg_price) × 매도 수량, 4)`이며 수수료·세금은 빼지 않는다 — 비용은 원장 `FEE`/`TAX`와 성적표의 비용 항목에 따로 보인다(PLAN §6.2) | P0-04 Gate 1 결정(2026-11-06). 이동평균 원가는 매수마다 바뀌므로 매도 시점의 값을 남기지 않으면 현재 `holding.avg_price`로 과거 매도의 실현 손익을 다시 계산할 수 없다. 수수료를 원가에 넣지 않아 비용이 실현 손익과 비용 항목에 두 번 보이지 않는다. 예: 100원 2주 + 101원 1주 → `avg_price` 100.3333, 101원에 3주 매도 → `realized_pnl` = (101 − 100.3333) × 3 = 2.0001(현금 차익 2 — 소수 잔여 오차 0.0001은 대사하지 않는다). 규칙은 PLAN §5.2에 한 줄, 구현은 P0-15(평균단가)·P0-19(실현 손익) | 저장하지 않고 체결 이력 재생(재귀 CTE·윈도 함수, Phase 0 범위 초과), `avg_price_at_fill`만 저장(비용 포함 여부를 쿼리마다 맞춰야 함), 수수료를 원가에 넣고 매도 비용을 실현 손익에서 빼는 세무식(실현 손익이 순손익이 되지만 비용이 두 번 보임) |
| D10 | 표기는 `docs/erd.md`의 Mermaid `erDiagram` + 엔티티 정의서 | GitHub가 바로 렌더링하고 텍스트라 PR diff로 리뷰할 수 있으며, 소유자가 이미 쓰는 노트 형식이다. 결정 근거를 같은 파일에 둔다 | dbdiagram.io DBML(DDL 자동 생성이 직접 작성 목표를 우회), 이미지(diff·리뷰 불가) |
| D11 | 시각 컬럼은 `TIMESTAMPTZ`(기본값 `now()`), Java `Instant`. 날짜(달·기준일·상장일)는 `DATE` | 저장값이 시간대와 무관한 순간이라 v1의 "서버가 UTC면 `created_at`만 9시간 어긋남" 문제가 규칙이 아니라 타입으로 사라진다(SPRING_JPA §4.1·§4.5). 이 게임의 시각 컬럼은 감사·기록용이고 날짜는 `DATE`라 표시 변환이 필요한 곳이 적다. 트레이드오프: `created_at::date`가 세션 `timezone`에 따라 달라져 "오늘" 조회는 `AT TIME ZONE 'Asia/Seoul'`을 쓴다 | `TIMESTAMP(6)` + "모두 KST로 저장" 규칙(`now()`가 세션 시간대로 값을 만드는 v1과 같은 함정이 남음 — DB·JDBC·서버 설정 세 곳을 맞춰야 함) |
| D12 | 대리 키 `GENERATED ALWAYS AS IDENTITY` + 자연 키 `UNIQUE`. 적재는 스테이징 테이블에 `\copy` 한 뒤 자연 키 조인으로 `INSERT … SELECT`(CSV에 id가 없음) | SPRING_JPA §4.2·§7. `GENERATED ALWAYS`는 INSERT·UPDATE의 id 지정을 428C9로 막지만 `COPY … (id, …)`는 값을 받아들이고 시퀀스를 올리지 않는다(PostgreSQL 17.11에서 확인). 그래서 적재의 `COPY` 컬럼 목록에는 `id`를 넣지 않는다(스테이징 + 자연 키 조인, 하류 약속 P0-08에도 적음) | `BY DEFAULT`(id를 손으로 넣을 수 있어 시퀀스와 어긋날 위험), `SERIAL`(구식, 시퀀스 소유권·권한이 따로 논다), 자연 키를 PK로(JPA 복합 키, FK 컬럼이 늘어남) |
| D13 | `asset` → `asset_group` 1 : N(`asset.asset_group_id` NN), 시장은 `asset.market` | Q11. 그룹이 시장을 가로질러야 "반도체"가 국내·미국을 함께 묶고, "확대" 피드의 그룹 관심 지수가 쓴다 | 시장별로 쪼갠 그룹(국내 반도체·미국 반도체가 별개가 됨), 다대다 매핑 테이블(테마는 EXT에 필요해질 때) |
| D14 | `asset_position` = 종목 × 기준일 스냅샷: 풀 구성 + 기준일 가격·환율 + 시스템 판정. 판정 8컬럼은 전부-또는-없음 CHECK | 같은 키(종목 × 기준일)의 속성이 한 행에 모인다. 행은 P0-08이 가격과 함께 만들고 판정은 P0-10이 UPDATE로 채우므로 NULL 허용이 필요하고, 부분 채움은 CHECK가 막는다. 기준일 환율이 USD 종목 수만큼 반복되는 중복(3NF 위반)은 검증 규칙 H1이 잡는다 — v1이 `balance`·`avg_price`를 중복 저장하고 대사로 검증한 방식과 같다 | 기준일 단위 테이블 `pool_base` + FK(테이블 9개로 PLAN §5.1과 확정 22개를 바꿔야 하고, 판정 NN을 지키려면 기준일 가격 적재 순서가 꼬임), 0턴 원화 가격만 저장하고 환율은 버림(현지 가격·기준 환율이 사라져 달러 현금 같은 선택지가 막힘) |
| D15 | 시가총액 순위는 `asset_position.market_cap_rank`, **시장 내** 순위, ETF는 NULL | Q12. 기준일마다 바뀌는 값이라 `asset`이 아니라 종목 × 기준일 행에 둔다. 처음에는 타겟형 판정의 입력이었으나 2026-11-08 소유자 결정으로 **판정에서 뺐다**(PLAN §4.10 — 대형주는 실측으로 미드필더가 되기 쉽고 크게 오르는 선수는 중·소형주에서 자주 나온다). 지금은 참고 정보다 | `asset`에 순위(기준일 값이 덮어써짐), 크기 조건을 뒤집어 중·소형주만 타겟형(움직임보다 크기가 앞서게 됨), 미드필더 보조 조건(순위 데이터가 계속 필요) |
| D16 | 수익률은 **현지 통화**로 저장하고 환율 변화는 `fx_month`에 따로 둔다. 원화 결합은 `turn_price`를 만들 때 한다: 0턴 원화 가격 = round(`base_price` × `base_fx_rate`), t턴 = round(0턴 원화 가격 × Π(1+r현지)(1+r환율)) — PLAN §5.2 문자 그대로. 대체 수익률 구분은 `return_kind VARCHAR(11)`(`ACTUAL`/`PROXY_INDEX`) | Q3, Q8. 정본 문서와 같아 문서 수정이 없고, 화면의 0턴 가격과 이후 가격이 같은 출발점에서 나와 사용자가 검산할 수 있다. 환율을 분리하면 달러 현금 도입 때도 수익률이 그대로이다. `return_kind`는 EXT 합성 대체 수익률이 값 한 줄로 들어온다. 트레이드오프: 0턴 반올림 오차(≤ 0.5원)가 누적 곱만큼 커지지만 두 엔진이 같은 규칙을 쓰므로 대사에는 영향이 없다 | 원화 수익률 저장(환율이 섞여 분리 불가), t턴 = round(`base_price` × `base_fx_rate` × Π…)(수학적으로는 정확하나 PLAN §5.2·SPRING_JPA의 "시작가"와 달라 문서 수정이 필요하고 0턴 표시 가격 검산이 1원씩 어긋날 수 있음), `is_proxy BOOLEAN`(EXT에서 "어떤 대체인지" 컬럼을 또 만들어야 함) |
| D17 | 축 4개의 방향·강도와 국면 확률 4개는 `month_block`의 NULL 허용 컬럼, 지표 14개 변환값은 MVP 데이터 준비 때 결정. Decided (M2-08): the 14 transformed values are one JSONB column `indicator_z`, the regime label is column `regime_label`. / 결정(M2-08): 지표 14개 변환값은 JSONB 열 `indicator_z` 하나, 국면 라벨은 열 `regime_label`. | PLAN §5.3 질문 5. Phase 0에는 검증할 데이터가 없는 컬럼을 만들지 않는다. MVP에서 마이그레이션 하나가 든다 | 지금 JSONB 컬럼 `indicators` 하나(타입·CHECK·NULL 규칙을 DB가 못 지킴, Phase 0 값 없음), 긴 테이블 `month_indicator`(테이블 추가로 확정 22개를 벗어남, 조회마다 피벗) |
| D18 | `month_event`는 노출/복기 전용 컬럼을 구분하고, 표본 수의 단위인 `event_type`과 바뀌지 않는 파일 id `event_key`를 둔다 | PLAN §4.11. "고유 사건 예외"(n < 3)와 통계 보드 조건이 `event_type` 단위이고, 피드가 FK로 가리키는 태그를 다시 적재해도 유지하려면 불변 키가 필요하다 | `category`만 두고 유형은 `title`로 구분(표본 수 단위가 사라짐), 태그 id 없이 `title`로 매칭(실제 이름이 바뀌면 참조가 깨지고 복기 전용 값이 키가 됨) |
| D19 | 관심 지수의 구성 요소(`attention_z`, `streak`, `attention_index`, `window_months`)를 따로 저장하고(순위는 풀 상대값이라 저장하지 않는다), 창이 부족하면 NULL로 둔다 | PLAN §4.13, §4.5. 지수 공식이 바뀌어도 구성 요소로 다시 계산하고 검증(H8)할 수 있으며, 표본이 끊긴 곳에서 가짜 값을 만들지 않는다 | 지수만 저장(공식 변경·사후 정보 검증 불가), 창 부족을 0으로 채움(NULL과 실제 0이 섞임), 순위 저장(R1-A: 모집단을 "적재된 모든 종목"으로 정의 — 풀이 둘이 되는 순간 저장 순위가 어느 시즌에도 맞지 않고, 다시 매기면 지난 시즌 재현이 흔들림) |
| D20 | 금액이 아닌 비율은 모두 `NUMERIC(12,8)` 하나, 확률만 `NUMERIC(5,4)`(합 허용 오차 0.0002) | PLAN §5.2, SPRING_JPA §4.1. 규칙 하나라 타입 전수표가 단순하고, 계산 기능이 "정한 자릿수까지 같다"를 8자리 하나로 비교한다. 참여율·z-score에 8자리는 과하지만 저장량은 무시할 만하다. 정수 4자리를 넘는 값은 22003 — 분모가 0에 가까운 계산은 계산 기능이 처리 규칙을 정한다(임의 0 대입·무통보 절단 금지) | 의미별 자릿수(참여율·z-score `NUMERIC(8,4)`, 변동성·낙폭 `NUMERIC(12,8)` — 타입이 넷이 되어 자릿수 불일치 버그가 늘어남) |
| D21 | 스키마는 `public` 하나 | PLAN §10. psql·Flyway·JPA 기본값 그대로이고 `pg_catalog` 검증 조회가 단순하다. "역사 데이터는 읽기만"의 강제는 앱 DB 역할이 생기는 MVP에서 테이블 단위 `GRANT`로 한다 | 영역별 스키마(`history`/`game`) — 읽기 전용을 한 번에 `GRANT`할 수 있으나 모든 SQL·엔티티에 접두 또는 `search_path`, Flyway `schemas` 설정이 따라온다. 필요해지면 `ALTER TABLE … SET SCHEMA`로 옮길 수 있다 |
| D22 | 제약 이름 규칙(`pk_`/`uq_`/`fk_`/`ck_`/`idx_`, 63바이트 이하), CHECK는 테이블 제약, 포함 관계 CHECK는 일부러 유지 | 자동 이름은 오류 메시지에서 규칙을 알 수 없다. 이름이 있어야 DDL 검증 쿼리가 `pg_constraint`·`pg_indexes`와 문서를 자동 대조한다. 포함 관계 CHECK는 도메인 규칙을 이름 붙은 제약으로 읽히게 하고 포함하는 쪽을 고칠 때의 보호막이다 | 자동 이름, 컬럼 CHECK(다른 컬럼 참조 위치가 갈림), 포함 관계 CHECK 삭제(중복은 줄지만 규칙이 하나의 긴 식에 묻힘) |
| D23 | 턴 번호의 뜻을 통일한다: `season.current_turn_no` = 마지막으로 적용된 턴(0 = 시즌 시작·팀 구성), 매매·전술 변경·포지션 지정 행의 `turn_no` = 그때의 `current_turn_no`, 체결가는 `turn_price(turn_no)`. `turn`·`turn_feed`는 1부터, `turn_price`는 0부터 | 대사 규칙 13의 조인(체결가 = `turn_price(orders.turn_no)`)이 행마다 같은 기준이어야 어긋나지 않는다. PLAN §4.1-5·§4.6의 "턴 t와 t+1 사이" 서술과 같다 | 행마다 다른 기준(체결 턴 = t+1 등 — 규칙 13의 조인이 어긋남) |
| D24 | `turn`은 포지션별 **평가액(₩)** 스냅샷을 저장하고(현금은 골키퍼) 비중은 조회로 계산한다 | 금액이라 합계 CHECK가 정확한 등식이다(포지션 합 = 총액, 총액 = 보유 + 현금). 원 단위 CHECK가 걸리고 대사 규칙 19가 금액 등식으로 검사한다. "금액은 정확한 소수, 반올림은 한 곳"(PLAN §5.2)을 그대로 쓴다. PLAN §5.1·SPRING_JPA §5.3의 "비중 스냅샷" 문구는 같은 PR에서 고쳤다 | 비중 `NUMERIC(12,8)` 4개(합 1 CHECK에 허용 오차 4 × 0.5e-8이 필요하고 평가액으로 되돌리면 원 단위 오차), 총 평가액·현금만(포지션별 값을 매번 `lineup` + `turn_price`로 다시 계산 — 스냅샷이 그때 계산한 값을 보존하지 못함) |
| D25 | 누적 곱을 저장하지 않는다 — 매 턴 `season_path`와 수익률에서 다시 곱해 마지막에 한 번 반올림한다 | 저장하면 `NUMERIC(12,8)`은 그 순간 반올림되어 PLAN §5.2 "마지막에 한 번 반올림"을 깨고, 정밀도 무제한 `NUMERIC`은 D20 타입 규칙 밖이다. 60턴 × 약 180종목 곱은 무시할 비용이다 | `cum_factor NUMERIC` 저장(정밀도 무제한 — 120턴이면 소수 약 1,920자리), `NUMERIC(12,8)` 저장(저장 순간 반올림 — 매달 반올림과 같은 결과) |
| D26 | `lineup` 구간은 반열림 [start_turn, end_turn)이고 열린 구간 1개는 부분 유일 인덱스, FK용 전체 인덱스를 따로 둔다. 구간을 닫을 때 `end_turn`을 UPDATE하므로 가변 엔티티(`updated_at`)이다 | 질문 6. 닫힌 구간은 여럿일 수 있고 열린 구간만 하나여야 하므로 부분 유일 인덱스가 맞다. 반열림이라 맞닿은 구간이 겹치지 않는다. 부분 인덱스는 열린 행만 담아 FK 인덱스를 겸하지 못한다 | 상한값 sentinel(`end_turn = 32767` — 보유 중과 턴 32767에 닫힘이 섞임), `EXCLUDE USING gist` 제약(닫힌 구간 비겹침까지 DDL이 막지만 `btree_gist` 확장이 필요 — MVP에서 다시 볼 것) |
| D27 | `turn_feed`는 범주·유형을 복사하지 않고 `month_event_id` + `category_hidden`만 저장한다. `kind`·`month_event_id`는 `[복기 전용]`이다. 템플릿 변수는 JSONB, 렌더된 문장 `body`를 함께 저장한다 | PLAN §4.11·§4.13. 범주·유형을 복사하면 표본 수가 바뀔 때 보인 것과 어긋나고 공개 시점 규칙을 우회할 길이 생긴다. 판정 결과(`category_hidden`)를 저장하면 "보인 그대로"가 보존된다. 변수는 템플릿마다 달라 JSONB가 맞고 숫자는 `numeric`이라 정확하다 | 범주·유형 복사, 변수 고정 컬럼(템플릿이 늘 때마다 `ALTER`, 대부분 NULL), 문장만 저장(변수 값 저장이라는 Q10 답에 어긋나고 복기에서 무슨 숫자를 보여 줬는지 조회 불가) |
| D28 | `reconciliation_log` 한 행 = (시도, 규칙). `check_code` = 대사 규칙의 코드, 일치해도 기록한다 | PLAN §5.1 "항등식별 기대·실제·차이·분류"와 같은 단위이고 규칙별 집계(`GROUP BY check_code`)가 쉽다. 코드가 7.5의 규칙과 1:1이라 P0-16 쿼리 절과 맞는다. 턴당 17행 × 60턴 ≈ 1,020행/시즌으로 작다 | 턴당 JSONB 한 행(분류·상태 CHECK 불가), 불일치 항목마다 한 행(일치 기록이 대상 수만큼 커짐) |
| D29 | 시즌 일관성은 복합 FK 3개로 DDL이 막는다: `orders (formation_change_id, season_id, turn_no)` → `formation_change`, `orders (turn_feed_id, season_id)` → `turn_feed`, `cash_ledger (ref_order_id, season_id)` → `orders`. 대상 UNIQUE 3개를 함께 둔다 | P0-04 Gate 1 결정(2026-11-06). 다른 시즌·턴을 가리키는 행을 DB가 SQLSTATE 23503으로 막는다. v1 대사 규칙 5가 DDL로 옮겨지고 "같은 턴 안의 변경에 묶음"(PLAN §5.1)이 DDL이 된다. 질문 6(대사 → DDL 강제)과 같은 방향이다. JPA는 `Long` id 컬럼 그대로라 영향이 작다(SPRING_JPA §4.3) | 단일 FK + 대사·검증 쿼리(잘못된 행이 들어간 뒤에야 잡히고, 원장은 추가 전용이라 `ADJUSTMENT`로만 고칠 수 있음) |
| D30 | 시즌에 `fee_rate_kr`·`fee_rate_us`·`fx_spread_rate`·`initial_cash`·`base_date`·`engine_version`·`data_snapshot_date`·`seed`를 DB 기본값 없이 박는다 | 국내·미국 요율, 환전 비용률, 초기 자금이 바뀐 뒤에도 지난 시즌을 검산(대사 규칙 14)·재현한다(PLAN §4.2). DB 기본값이 있으면 코드의 누락이 조용히 기본값으로 메워진다 | DB 기본값, 엔진 버전에서 요율 유도(엔진 버전이 같아도 요율이 바뀔 수 있음) |
| D31 | 전술 변경 비용은 저장하지 않고 `formation_change_id`로 묶인 주문의 수수료·세금 합을 조회한다 | PLAN §5.1 비고 그대로이고 값이 한 곳(`execution`)에만 있다. 변경 행은 불변이고 주문이 변경 뒤에 생기므로 나중에 비용을 채울 수 없다 | `formation_change`에 비용 컬럼(불변과 충돌), 변경 ↔ 주문 매핑 테이블(다대다가 아님 — 테이블이 늘어 확정 22개를 벗어남) |
| D32 | 5·6·7절의 `NUMERIC` 컬럼은 NaN을 거부한다. 그 컬럼의 값 조건(비교·등식)이 있는 CHECK가 NaN을 통과시키면 그 CHECK에 `AND col <> 'NaN'::numeric`을 붙이고(`OR`로 갈린 CHECK는 값 조건이 있는 가지 안에 — `IS NULL OR` 가지의 `*_strength`·`reaction_change`, `quantity > 0` 가지의 `avg_price`. `volatility`처럼 가지가 없으면 `AND`로 붙이고 NULL은 3값 논리로 통과한다), NULL 여부만 보는 CHECK뿐인 컬럼은 테이블마다 새 CHECK 하나로 묶는다(`ck_execution_realized_pnl_not_nan`, `ck_asset_position_participation_not_nan`, `ck_asset_month_attention_not_nan`). 대사 기록은 등식 CHECK(`ck_reconciliation_log_values`)에 기대값·실제값을 붙인다(차이는 등식이 막는다). NaN에서 이미 거짓인 `BETWEEN`·`< 1`·`IN` 목록 CHECK(`max_drawdown`, `prob_*`, `drawdown`, 요율 3개, `risk_limit`)는 그대로 둔다 | NaN은 비교에서 자기와 같고 모든 수보다 커 하한·원 단위·등식 CHECK를 통과하고, 원장 합·평가액 등식·대사 등식에 퍼진다(NaN끼리 등식이 참이라 헛 일치 — `turn`의 금액 7개가 모두 NaN인 행은 `total_value = holdings_value + cash_balance`까지 통과했다). 7절은 P0-07 리뷰(2026-11-08 자동 채택), 5·6절은 이슈 #32(같은 꼴). 01의 입력 경로가 적재 정규식(P0-08)만은 아니다 — P0-10·P0-11은 계산 SQL로 쓰고, 부동소수 중간값의 NaN은 `numeric`으로 캐스트하면 NaN으로 남는다. 무한대는 정밀도 지정 NUMERIC이 22003으로 막는다 | 테이블마다 `ck_{t}_not_nan` 하나(NUMERIC이 있는 15개 테이블에 제약 15개 추가 — 5절 6·6절 4·7절 5), DOMAIN 타입(제약 이름이 사라지고 JPA·erd 규칙과 어긋남), 대사에 맡김(NaN끼리 등식이 참이라 못 잡음), NULL 여부 CHECK(`judgment_all_or_none`, `z_window`, `index_needs_z`)에 NaN 절 결합(새 제약은 0이지만 NULL 규칙과 값 규칙이 한 이름에 섞인다), 입력 코드에만 맡김(쓰기 경로마다 반복해야 하고 손 SQL을 못 막는다) |
| D33 | 관심 지수 공식: 창은 직전 연속 12개월이 꽉 찰 때만(그 달 제외), 표본 표준편차 < 0.0001 → NULL, z는 ±3 절단 후 8자리 한 번 반올림(절단 건수 보고), `streak`는 0 수익률에서 끊기는 부호 있는 연속 달 수, 지수 = z + 0.25 × (min(\|streak\|, 5) − 1)(streak 0이면 보너스 0). 다시 계산은 없는 행만 INSERT하고 값이 다르면 멈춘다. 순위는 `RANK()`·NULL 제외·동률은 같은 순위·표시 순서 `market, ticker`, 그룹은 지수 있는 종목의 평균(n 함께). 계산식은 임시 뷰 한 곳(`db/13_calc_attention_def.sql`)을 쓰기·검증이 함께 읽는다. Rank lookup R is likewise one temp view (`attn_rank` in `db/13_calc_attention_rank_def.sql`) that the 13 check and the 14 definition read (P0-18 can read it alone). 순위 조회 R도 임시 뷰 한 곳(`db/13_calc_attention_rank_def.sql`의 `attn_rank`)을 13 검증·14 정의가 함께 읽는다(P0-18은 이 파일만 읽어 쓸 수 있다) | PLAN §4.13·§4.5·§14, 2절(임의 0 대입·무통보 절단 금지), MACRO_ETF §2.4(±3). 12개월 꽉 찬 창은 PLAN §4.13 문자 그대로이고 MVP 재생 달은 준비 구간으로 모두 채운다. 하한·절단은 표본에서 정하지 않은 고정 상수라 전체 표본 정보가 새지 않는다. 가중 0.25·상한 5는 초안(M3 보정). 같은 계산식을 H8 시험이 그대로 시험한다 | 최소 창 6(구간 시작 직후 6개짜리 표준편차가 이상값을 만들고 날짜 단서가 됨), 최소 창 2·절단 없음(실측 22003·0 나누기), 지수 = z(연속이 지수에 없음), 지수 = z + \|streak\|(단위가 달라 긴 추세가 순위를 독점), 감쇠 누적(재귀·초기값 문제 — M3 후보), 전부 지우고 다시 넣기·`ON CONFLICT DO UPDATE`(조용한 덮어쓰기, 5절 쓰기 규칙 변경), 검증 파일에 계산식 복사(복사본만 시험), `public` 뷰·함수(01 스키마 변경) |
| D34 | 통계 보드 정의(P0-12): 저장하지 않는 세션 임시 뷰(`db/14_stats_calendar_def.sql`)를 출력·검증이 함께 읽는다. The peak judgement `stat_peak` is `attn_rank` (`db/13_calc_attention_rank_def.sql`, `\ir` from the 14 definition) plus the year cut only; the rank rule is not written twice, and the constant q is not in `stat_k`. The 14 check pins the tables each view reads as table OIDs (a same-named table in another schema fails) and requires 0 user functions (outside `pg_catalog`) in the views it walks. 정점 판정 `stat_peak`은 `attn_rank`(`db/13_calc_attention_rank_def.sql`, 14 정의가 `\ir`로 읽음)에 올해 제외만 더한 것이라 순위 규칙을 두 번 적지 않고, 상수 q는 `stat_k`에 없다. 14 검증은 각 뷰가 읽는 표를 표 OID로 고정하고(다른 스키마의 동명 표는 실패) 걸어간 뷰가 의존하는 `pg_catalog` 밖 사용자 함수가 0개여야 한다. 기준일마다, 쓰는 달은 기준일이 속한 해의 1월 이전(올해 제외). 대상은 기준일 풀의 종목과 환율 `FX:USD`, 현지 통화 수익률. 관측: 달력은 그 달 수익률, 사건(`event_type`의 `phase = 'START'`)·관심 정점(시장별 `PEAK`/`NON_PEAK`)은 기준 달 뒤 1·3개월 누적 곱(기준 달 자신 제외, 중간 달이 하나라도 없으면 관측 없음, 중간 반올림 없음). 지표는 산술 평균·상승 확률(0 수익률은 상승 아님)·표본 수 n·상승 건수. 표본 수 규칙(n < 5 제외, 5 ≤ n < 10 `일화`)은 `GROUP BY … HAVING` 한 곳에서 세 종류에 같게 적용하고, 반올림은 그곳에서 소수 8자리로 한 번(합은 소수 40자리로 올려 나눔 — 앞 창을 늘려 관측값이 소수 40자리를 넘으면 자릿수를 함께 늘린다). 같은 (유형, 달)에 `START`가 둘 이상이면 출력·검증 모두 멈춘다(조용히 합치지 않는다). 스키마·01 검증은 바꾸지 않는다 | PLAN §4.11(통계 보드·표본 수 규칙)·§4.2("작년 말까지")·§4.5·§4.13·§5.1("테이블 없음")·§5.2(반올림 한 번), 5.3 `month_block` 연속성·`fx_month` `[노출]`, D18(표본 수 단위)·D19(순위는 저장하지 않음)·D33. n의 단위가 D18과 같아 보드가 희소 유형(n < 3)의 존재를 드러내지 않는다(n < 5 규칙이 더 엄격). 같은 정의를 출력과 검증이 함께 읽어 변이 시험이 실제 정의를 시험한다 | `public` 뷰(01 스키마·객체 수 대조 개정, D33이 이미 탈락)·계산 테이블(23번째 테이블, 재적재 때 낡은 값)·물질화 뷰(갱신 시점 규칙)·기하 평균(`ln`/`exp`는 정확 연산이 아님)·중앙값(`percentile_disc`는 관측값 노출 — 분위·최솟값은 n ≥ 10 행에만, MVP 이후)·원화 환산 기본(환율 효과가 모든 미국 행에 겹침)·기준 달 포함 창·`category` 단위(은행 파산과 신용등급 강등이 한 통계로 섞임)·종류마다 따로 n 거르기 |
| D35 | 시스템 판정 포지션 정의(P0-10): 저장하지 않는 세션 임시 뷰·함수(`db/12_calc_position_def.sql`)를 계산·검증이 함께 읽고 판정 함수 `pos_classify`는 한 곳이다. **창** 기준일이 속한 달 − 36개월 … − 1개월(달력 경계, 수익률이 없는 달은 세지 않고 `months_used`가 센다). **수익률** 원화 월 수익률(미국은 (1 + r현지)(1 + r환율) − 1, USD 환율 행이 없으면 오류로 멈춤, `PROXY_INDEX` 행도 사용). **시장** 국내 `069500` 50% + 미국 `SPY` 50%, 원화, 매달 50/50(PLAN §6.1의 Phase 0 대용, 대용 종목 행이나 환율이 없으면 오류로 멈춤). **오른 달** r시장 ≥ +1%, **빠진 달** r시장 ≤ −1%(경계 포함, 그 사이는 중립으로 참여율에서만 빠짐). **참여율** 해당 달의 종목 수익률 합 ÷ 시장 수익률 합(분자를 소수 40자리로 올려 한 번 나누고 8자리 한 번 반올림), **변동성** `stddev_samp(numeric)`(월 단위), **낙폭** 부 지수 W₀ = 1의 재귀 CTE(정확한 곱)에서 W₀를 포함한 최고점 대비 최솟값, 시장 낙폭도 같은 방법(창 안 월 블록 전부). **판정 불능** 사용한 달 < 24 또는 오른 달 < 5 또는 빠진 달 < 5(또는 분모 0)이면 8컬럼을 NULL로 두고 사유(`MONTHS`·`N_UP`·`N_DOWN`·`ZERO_DEN`)별 건수만 보고하며 H2가 시즌 시작을 막는다. **풀 상대 순위** 같은 기준일의 판정 가능 행 N개에서 k = CEIL(0.2 × N), `RANK()` ≤ k, 경계 동률 포함, 저장되는 반올림 변동성 기준. 모든 문턱 비교는 저장되는 8자리 값으로 한다. **판정 순서(소유자 결정 O1–O4, 2026-11-08)** ① 골키퍼 = 변동성 하위 20% 그리고 하락 참여율 ≤ 0.2(아래 한계 없음) ② 수비수 = 하락 < 0.6 ③ 돌파형 = 변동성 상위 20% 그리고 상승 > 1.3 그리고 최대 낙폭이 같은 창 시장 최대 낙폭의 1.5배 이상 깊음 ④ 수비적 = 상승 ≥ 1.0 그리고 하락 < 0.8 ⑤ 타겟형 = 상승 > 1.1 그리고 하락 ≤ 1.2 그리고 변동성 상위 20%가 아님(#51) ⑥ 나머지는 미드필더(표의 0.7–1.1은 전형 설명이지 조건이 아니다). 시장 최대 낙폭이 0이면 돌파형의 낙폭 조건은 낙폭 ≤ 0이라 항상 참이다. 시가총액은 읽지 않는다(D15). 다시 실행하면 비어 있는 행만 채우고 저장된 판정이 계산값과 다르면 멈춘다(정정 없음). 스키마·01 검증은 바꾸지 않는다 | PLAN §4.10(포지션 표·판정 순서·상대값)·§4.5(사후 정보 배제)·§5.2(반올림 한 번)·§6.1(시장 지수)·§14, 5.3 `asset_position`·`month_block`(연속성)·`asset_month_return`(원화 결합), D14(판정 NULL 허용과 전부-또는-없음)·D15·D32(NaN)·D33·D34(정의 파일 공유·40자리 올림·`CEIL` 동률 포함 선례). O1 PLAN §4.10이 "§6.1의 시장 지수, 원화"라고 적었고 §6.3 점수의 잣대와 같으며 달러 ETF를 골키퍼 예로 든 것과 맞는다. O2 1위만 고르면 풀 크기·동률에 따라 골키퍼가 없거나 우연히 갈린다. 하위 20%는 상위 20%(돌파형)와 짝이 맞는다. O3 상대값(§4.10)이고 나눗셈이 없어 0 분모 문제가 없다. O4 돌파형과 타겟형은 이미 배타라 순서가 바꾸는 것은 수비적과의 겹침뿐이고, 타겟형을 먼저 보면 "수비적 칸이 드물다"가 실측이 아니라 판정 순서 때문에 생긴다. 문턱이 저장 값이어야 저장된 행만으로 판정을 다시 낼 수 있다(일관성 검증) | 참여율 = 달마다 비율의 평균(시장 수익률이 작은 달에 폭발), 기하(복리) 참여율(정확한 곱이 필요하고 5.3의 "평균 ÷ 평균"과 다름), 모집단 표준편차·연율화 변동성, 낙폭을 첫 달 말부터 셈(첫 달 하락을 놓침), "최근 36개 있는 달"(끊김을 넘어 10년 전 달을 섞음), 국내 종목은 국내 대용·미국 종목은 미국 대용과 비교(O1), 골키퍼 = 변동성 1위만 또는 절대값 월 변동성 ≤ 1%(O2), 돌파형 낙폭 절대 −30% 또는 풀 안 낙폭 하위 20%(O3), 표 순서 타겟형 → 돌파형 → 수비적(O4), 문턱을 반올림 전 값으로 비교(저장 행으로 재현 불가), 판정 CASE를 계산 파일에 두고 검증에 복사(복사본만 시험, P0-20 재사용 불가), Python으로 계산해 CSV 적재(Phase 0 SQL 트랙에서 벗어남), 판정 불능에 0 대입·절단(H2 우회) |
| D36 | 대사 정의(P0-16): 수동 검사 15개 규칙의 쿼리를 저장하지 않는 세션 임시 함수 한 곳(`db/22_reconcile_season_def.sql`)에 둔다 — 규칙 함수 15개(`recon_rNN_…`, 규칙 번호 그대로, 각자 정확히 1행 `(expected_value, actual_value, mismatch_count, detail)`)와 판정·차이·분류를 한 곳에서 붙이는 `recon_rules(시즌, 검사 턴)`. **기대 = 규칙과 바뀌지 않는 사실에서 다시 계산한 값, 실제 = 저장된 값, 차이 = 실제 − 기대.** 스칼라 규칙 5개(`CASH_SUM`·`ORDER_LEDGER`·`HOLDING_QTY`·`RESERVED_ZERO`·`FEE_RULE`)만 세 값을 채우고 나머지 10개는 세 값 NULL이다(비교 대상 자체가 없으면 스칼라도 세 값 NULL + 불일치 1). `mismatch_count` = 항목 수, `detail` = `{"items": […], "total", "truncated"}`(앞 100개, id·턴 번호·종류 코드만, 금액 없음), 분류는 불일치면 전부 `INVESTIGATE`. **한 스냅샷:** 규칙 함수는 모두 `STABLE`이고 `recon_rules`가 한 문장으로 부르므로 READ COMMITTED에서 15개가 같은 시점을 본다(격리 DB에서 두 세션으로 확인 — 세션 1이 `STABLE` 함수 둘을 한 문장으로 부르는 동안 세션 2가 커밋하면 두 함수가 같은 건수를 보고, `VOLATILE`이면 달라진다. `LANGUAGE sql`과 `plpgsql` 모두 같았다). **롤백 너머 기록:** 결과를 `jsonb`(`jsonb_agg(to_jsonb(row))`)로 받아 `recon_log(시즌, 턴, 결과 jsonb)`가 `season FOR UPDATE` → `max(attempt_no) + 1` → `INSERT … SELECT … FROM jsonb_to_recordset`로 남기고(23505면 최대 3번 다시), 트랜잭션 문은 호출자 몫이다. 임시 표에 넣은 결과는 롤백과 함께 사라지므로 턴 전환(P0-17)은 결과를 지역 변수로 들고 `ROLLBACK`을 건넌 뒤 새 트랜잭션에서 남긴다(Java `TurnFacade`와 같은 구조). `jsonb` 숫자는 `numeric`이라 `numeric(19,4)` 값이 그대로 보존된다(로그 값 = 같은 상태에서 다시 계산한 값, 15행 전 컬럼 일치). **규칙 해석:** 규칙 4는 총액 판정과 유형별 진단을 한 행에(`detail.items[].kinds`가 `TOTAL`·`TYPE`·`SIDE`·`ORPHAN_LEDGER`·`NO_LEDGER`를 나눈다 — `FEE`를 `BUY`에 합친 행은 `diff_value = 0`이어도 `TYPE`으로 `MISMATCH`), `ADJUSTMENT`는 총액에 포함하고 유형 진단에 특례를 두지 않는다(정정이 있는 주문은 사람이 본다 — 자동 분류는 MVP). 규칙 6은 주문 상태로 거르지 않는다(상태와의 일치는 규칙 7의 몫). 규칙 7은 `FILLED`가 아닌 주문 행이 있으면 불일치다. 규칙 12의 시작가는 저장된 0턴 가격이 아니라 0턴 기대 가격(`ROUND(base_price × base_fx_rate, 0)`)이고, 검사 턴 뒤의 `turn_price` 행은 `FUTURE` 불일치이며, 수익률·환율·월 블록이 없으면 오류로 멈추지 않고 `NO_RETURN`으로 보고한다(대사는 기록이 목적). 규칙 14의 기대는 정수 산술이다. 규칙 16은 "그 주문보다 앞선 마지막 변경"이고 같은 시각이면 `TIE`. **규칙 2 ⇐ 규칙 3:** 원장이 1행 이상이고 계좌가 있으면 규칙 3이 참일 때 규칙 2가 저절로 참이므로 그런 시즌에서는 규칙 2를 깨는 변경이 3도 깬다(원장이 비면 규칙 3은 대상이 없어 일치하고 규칙 2는 잔액이 0이면 일치한다 — 원장 부재는 규칙 1 `NO_LEDGER`가 잡으므로 감지 공백은 없다). 7.5의 규칙·코드는 그대로 두고 단독성을 "불일치 코드 집합 = 기대 집합"으로 판정하며 규칙 2의 기대 집합만 {2, 3}이다. **수동 검사:** 연습 시즌에 대해 `season FOR UPDATE` 아래 현재 턴으로 15행을 새 시도 번호 하나로 남기고, 다시 실행하면 새 시도 15행이 쌓인다(멱등이 아님 — 로그는 "그 시점에 검사했다"는 증거). 불일치면 커밋한 뒤 종료 코드 3(시즌 상태는 그대로). 수동 검사 행과 턴 전환 행은 스키마 컬럼이 아니라 코드 집합(15개 대 17개)으로 구분한다. 스키마(01–03)는 바뀌지 않는다 | PLAN §5.2(항등식·일치해도 기록·불일치면 되돌림·분류는 전부 조사)·§5.1(`reconciliation_log` = 항등식별 기대·실제·차이·분류)·§4.5(사후 정보 배제)·§4.10, 7.5 규칙 1–19, 6.3 `reconciliation_log`·`turn_price`, D4(원장 유형)·D7(0 수량 행)·D16·D25(누적 곱)·D26(라인업 구간)·D28(한 행 = (시도, 규칙))·D29(규칙 5 → DDL)·D33–D35(세션 임시 정의 파일 선례), SPRING_JPA §5.3·§6(롤백 뒤 기록) | 12–14처럼 연습 시즌 고정 임시 뷰(인자가 없어 P0-17의 t+1·다른 시즌에 못 씀), `public` 뷰·함수(01–03 객체 수 검증 변경, D33 탈락 이유), psql `\gset`으로 15행 JSON 운반(깨지기 쉬움), 임시 표로 롤백 너머 운반(임시 표도 트랜잭션이라 롤백과 함께 사라짐), `dblink` 자율 트랜잭션(확장 설치, 시즌 잠금과 교착), 21 검증이 22를 읽거나 쿼리를 21_def로 옮기기(앞 번호가 뒤 번호를 읽어 "순서가 곧 의존"이 뒤집힘, 다른 기능 파일 수정), 검증 파일 서브트랜잭션 `INSERT`(번호표 소비로 흔적 계약이 깨짐)·`INSERT` 뒤 `setval`로 되돌리기(그사이 다른 세션이 번호를 받으면 PK 충돌), 규칙 3에서 "최신 = 잔액"을 빼서 모든 규칙을 단독으로 깨뜨리기(erd 문구와 어긋나고 2가 깨질 때 어느 행이 원인인지 3이 알려 주는 정보가 줄어듦) |
| D37 | 턴 진행 정의(P0-17): 세션 임시 객체를 한 곳(`db/23_turn_advance_def.sql`)에 둔다. **함수/프로시저 분리:** 트랜잭션 문이 없는 `ta_apply`(Java `TurnService.advance` 짝)와 얇은 프로시저 `turn_advance`(Java `TurnFacade` 짝 — 커밋·롤백·기록)로 나눈다. 쓰기 전 확인은 `ta_precheck`로 한 번 더 분리해, 검증 파일이 `INSERT` 없이(번호표를 쓰지 않고) 거부 사례를 서브트랜잭션에서 시험한다. **가격:** 시작가는 저장된 0턴 `turn_price`이고(22 규칙 12는 0턴 기대값 `ROUND(base_price × base_fx_rate, 0)`에서 출발하는 독립 구현이라 0턴 행이 틀리면 0턴과 이후 모두에서 잡는다), 재귀 CTE가 턴마다 `(1 + 현지 수익률)(1 + 환율 변화)`를 곱하고 마지막에 한 번 `ROUND`한다. 누적 곱은 저장하지 않는다(D25). **스냅샷:** 보유 평가액·포지션별 평가액은 `start_turn < t`인 열린 `lineup`의 선언 포지션으로 묶고, **골키퍼는 총액 − (수비 + 미드필더 + 공격)인 잔여 방식**이다. 직접 합(현금 + 골키퍼 줄)으로 넣으면 라인업이 빠진 보유가 있을 때 `ck_turn_position_sum`이 `INSERT`에서 23514로 터져 대사도 로그도 없이 멈춰 PLAN §5.2 "불일치면 되돌리고 기록"이 깨진다 — 잔여 방식이면 CHECK를 지나고 규칙 19(직접 합: 골키퍼 줄 + 그 스냅샷의 `cash_balance`)가 `POSITION_VALUE`로 잡는다. 정상 상태에서는 두 식이 같다(골키퍼 정의 D24). **낙폭:** 정수 산술로 정확히 한 번 반올림(HALF_UP) — 6.3 문구를 "대입 반올림"에서 정밀화했다. 규칙 11은 `ROUND((총액 − 고점) ÷ 고점, 8)`로 다른 식에서 대조한다(나눗셈 자릿수 끝의 극히 드문 이중 반올림은 보수적으로 `MISMATCH`가 되어 턴을 멈춘다). **전제 오류 vs 대사 불일치:** 시즌 없음·끝남·턴 불일치·경로 없음·수익률 없음·인자·격리 수준은 아무것도 쓰기 전에 거절하고 로그를 남기지 않는다(대사를 하지 않았다 — 기록할 결과가 없다). 대사 불일치만 실제 `ROLLBACK` 뒤 새 트랜잭션에서 17행을 남기고 `RECONCILIATION_FAILED`로 끝난다. `ABANDONING`도 진행을 받아 마지막 턴에 `FINISHED`가 된다(PLAN §4.1-7). **규칙 11·19:** 22의 `recon_code`에서 `scalar = false`이므로 세 값 NULL + 불일치 수 + `detail`로만 보고한다. 17행 묶음의 코드 집합이 17개 전체인지는 턴 전환 쪽이 단언한다(`recon_log`는 15개 묶음도 받는다). **검증:** 23 검증은 `INSERT`가 없어 `antlab`에서도 돌고, 실제 `ROLLBACK` 경로는 버리는 DB 전용 드릴이 지난다(`reconciliation_log`는 추가 전용이라 지울 수 없다). 스키마(01–03)와 20·21·22 파일은 바뀌지 않는다 | PLAN §4.1-4·§4.1-7·§4.5·§5.2(반올림은 한 곳 한 번·일치해도 기록·불일치면 되돌림)·§4.10, 7.5 규칙 11·12·19, 6.3 `turn`·`turn_price`·`season`, D16·D23·D24·D25·D26·D28·D36, SPRING_JPA §5.2·§5.3·§6(롤백 뒤 기록 — 락을 쥔 채 `REQUIRES_NEW`이면 기록기의 시즌 잠금이 기다린다, P0-34 에서 정정) | 프로시저 하나에 전부(거부 사례를 시험하려면 실제 `CALL`이 필요해 검증이 한 트랜잭션 + `ROLLBACK` 계약을 못 지킴), 실행 파일의 `DO` 블록 여러 개 + 임시 표로 결과 운반(임시 표는 롤백에 사라져 롤백 너머 기록이 안 됨), 직전 턴 저장 가격에 `(1 + r)`을 곱해 반올림(매달 반올림 — PLAN §5.2 위반)·`exp(sum(ln(…)))`(근사값), 골키퍼를 직접 합으로(위 CHECK 문제), 낙폭을 `round(총액/고점, 8) − 1`로(동점에서 1단위 갈림 — 검증 08절 변이 시험이 잡는다), 롤백 사례를 `SAVEPOINT`로 흉내(실제 `ROLLBACK`이 아님), 규칙 11·19를 22에 넣기(앞 번호 파일을 고쳐 "순서가 곧 의존"이 뒤집힘), 끝난 시즌 재실행을 종료 코드 3으로(전체 순서 재실행이 멈춤) |
| D38 | 시즌 성적표 정의(P0-20): 저장하지 않는 세션 임시 함수를 한 곳(`db/26_season_report_def.sql`)에 둔다. **보고 범위:** 마지막 스냅샷 턴 T = `current_turn_no`이고, 지표는 `orders.turn_no < T`인 매매만 사용해 계산한다(D23). 끝난 시즌이면 확정하고, 진행 중이면 잠정(`is_final`)이다. 턴 T의 주문·변경은 `pending_*`로만 센다. **반올림 한 번:** 금액은 원 단위 정수의 합이라 반올림하지 않고, 비율은 `sr_div8(n, d)`(정수 ÷ 정수, 소수 8자리, 0에서 먼 쪽 HALF_UP, 정수 산술 `div`) 한 곳에서 처리한다. 변동성만 제곱근을 사용하므로 수익률 분자를 소수 40자리로 올려 나눈 뒤 `ROUND(…, 8)`을 한 번 적용한다. **기준선(B1):** 시장 대용 `069500`·`SPY` 50/50 매수 후 보유로, 정수 주와 매수 수수료를 21의 `team_qty`·`buy_fee`로 계산하고(PLAN §6.1의 지수 대신 Phase 0 대용 ETF — D35 M5와 같은 이유), 초과 수익은 한 번에 나눈다. **시즌 실측 포지션:** 12의 지표 정의를 배열 입력 함수 3개(`pos_block_mkt`·`pos_max_drawdown`·`pos_metrics`)로 옮겨 시즌 경로 1..T에 쓰고, 판정은 `pos_classify` 한 곳에서 한다. 시즌용 최소 달 수는 6·3·3(26의 `sr_k`; 기준일 판정 24·5·5는 10턴을 넘을 수 없다)이고, 이에 못 미치면 판정 불능으로 남긴다. **역할 수행:** 턴별 평가액으로 가중하고, 6개 포지션 글자가 일치하는지 본다. 표본이 부족한 선수는 분자·분모에서 뺀다. **회전율:** 연율 = 12 × 1턴 이후 매매 대금 ÷ Σ 턴 총액(0턴 팀 구성은 분자에서 뺀다). **포메이션 준수:** 턴별 비율의 평균을 공통 분모로 삼아 한 번에 나눈다. **Measured formation adherence (issue 447):** column 38 `measured_formation_deviation` uses the same formula with the class values rebuilt from `sr_hold` grouped by the season-measured position of `sr_season_positions` (unmeasured: `asset_position.system_position` of the season's base date; goalkeeper = total − the other three). A held asset with neither is `REPORT_INCONSISTENT`. / **실측 기준 포메이션 준수(이슈 447):** 38번째 열 `measured_formation_deviation`은 같은 식을 쓰되 포지션별 값은 `sr_hold`를 `sr_season_positions`의 시즌 실측 포지션으로 묶어 다시 만든다(실측 불능이면 시즌 기준일의 `asset_position.system_position`, 골키퍼 = 총액 − 나머지 셋). 둘 다 없는 보유 종목은 `REPORT_INCONSISTENT`다. **독려:** 경로 기준(`orders.source`)과 같은 턴 기준(RANKING 또는 피드 턴 = 주문 턴)을 두 열로 둔다. 플랫폼 수익 중 독려 몫은 `RANKING`·`ALERT`다. 뺀 항목 12개(CAGR·Sharpe·매매 규율 등)는 26 정의 파일 머리 표에 있다. 탈락: 경로 수익률로 다시 만든 기준선, 턴별로 먼저 반올림한 평균, 선수 수 가중 역할 수행 |
| D39 | Refresh tokens form families: the child stores `parent_id` (set once at insert), `family_id` is a `UUID`, the DB enforces one root and at most one live token per family (partial unique indexes), one child per parent, and same member/family for the child (composite FK, D29). Only the SHA-256 hex hash is stored. / 갱신 토큰은 묶음을 이룬다: 자식이 `parent_id`를 INSERT 때 한 번 저장하고, `family_id`는 `UUID`이며, 묶음마다 뿌리 하나·살아 있는 토큰 최대 하나(부분 유일 인덱스), 부모마다 자식 하나, 자식은 같은 회원·같은 묶음(복합 FK, D29)을 DB가 막는다. 해시(SHA-256 16진수)만 저장한다. | Rotation races and reuse detection need DB-level guards, and the only UPDATE ever is the revoke. / 회전 경합과 재사용 탐지에는 DB 수준 방어가 필요하고, UPDATE는 폐기뿐이다. | `replaced_by_id` on the old row, a `refresh_token_family` table, a stateless refresh JWT, a BCrypt hash. / 옛 행의 `replaced_by_id`, `refresh_token_family` 테이블, 상태 없는 갱신 JWT, BCrypt 해시 |
| D40 | `member.role` is `VARCHAR(5)` + list CHECK (`USER`/`ADMIN`) with DB default `'USER'`; it is independent of `member.kind` (AG-02): kind says who the member is, role says what they may do. / `member.role`은 `VARCHAR(5)` + 목록 CHECK(`USER`/`ADMIN`), DB 기본값 `'USER'`이다. `member.kind`(AG-02)와 독립이다: kind는 누구인지, role은 무엇을 할 수 있는지다. | Two roles, one per member; the default keeps existing rows and psql inserts working (same reason as the `member.kind` default). / 역할은 둘이고 회원마다 하나이며, 기본값은 기존 행과 psql INSERT가 계속 동작하게 한다(`member.kind` 기본값과 같은 이유). | A `member_role` join table, an `is_admin` boolean. / `member_role` 조인 테이블, `is_admin` 불리언 |
| D41 | Raw observations are stored as vintages: `asset_daily_price` is append-only, a changed close inserts the next `vintage_no` (change-only inserts) and an unchanged close inserts nothing; the value known at an instant is the row with the largest `vintage_no` whose `observed_at` is at or before it. / 원본 관측값은 빈티지로 저장한다: `asset_daily_price`는 추가 전용이고, 종가가 바뀌면 다음 `vintage_no`를 넣고(바뀐 값만 삽입) 같으면 넣지 않으며, 어느 시각에 알려진 값은 그 시각 이전 `observed_at` 중 `vintage_no`가 가장 큰 행이다. | An A→B→A revision stays correct for as-of reads, and later backtests can see only what was known then (PLAN §4.5 spirit). / A→B→A 정정도 시점 기준 읽기에서 맞고, 뒤의 백테스트가 그때 알려진 것만 볼 수 있다(PLAN §4.5의 취지). | UNIQUE `(asset, date, basis, close)` with `ON CONFLICT DO NOTHING` (drops the third observation of A→B→A), one row per fetch without dedupe (no idempotent re-run). / `(종목, 날짜, 기준, 종가)` UNIQUE + `ON CONFLICT DO NOTHING`(A→B→A의 세 번째 관측을 버림), 가져올 때마다 한 행(재실행이 멱등이 아님) |
| D42 | `job_run` is mutable in the DB (one finishing UPDATE by the collector) but read-only in JPA, and carries `updated_at`. A partial unique index `uq_job_run_running` allows one `RUNNING` run per job; a stale `RUNNING` row is closed as `FAILED` / `ABANDONED` by the next run. / `job_run`은 DB에서 가변(수집기가 끝날 때 한 번 UPDATE)이고 JPA에서 읽기 전용이며 `updated_at`을 갖는다. 부분 유일 인덱스 `uq_job_run_running`이 잡마다 `RUNNING` 하나를 허용하고, 오래된 `RUNNING` 행은 다음 실행이 `FAILED`/`ABANDONED`로 닫는다. | One running instance per job without an external lock library (same device as D26 `uq_lineup_open`); the writer and the reader are split in code (SPRING_JPA §7). / 외부 잠금 라이브러리 없이 잡마다 한 실행(D26 `uq_lineup_open`과 같은 방식). 쓰는 쪽과 읽는 쪽을 코드에서 나눈다(SPRING_JPA §7). | ShedLock or an advisory lock, an append-only run log with a separate state table. / ShedLock이나 advisory lock, 추가 전용 실행 기록 + 별도 상태 테이블 |
| D43 | `ck_asset_daily_price_after_session`: `trade_date < (observed_at AT TIME ZONE CASE WHEN exchange_code IS NULL THEN 'Asia/Seoul' ELSE 'America/New_York' END)::date`, so a session that has not finished in its own market's calendar is never stored: KR rows (`exchange_code` NULL) are judged by the Seoul date, US rows by the New York date (a US close at 16:00 ET falls on the next KST morning, so the Seoul date alone would pass an open US session). The check is date-level: the earliest accepted `observed_at` is local midnight after the trade date. The collector also stops its window at yesterday in the market's own zone. / `ck_asset_daily_price_after_session`: `trade_date < (observed_at AT TIME ZONE CASE WHEN exchange_code IS NULL THEN 'Asia/Seoul' ELSE 'America/New_York' END)::date`로 자기 시장의 달력에서 끝나지 않은 장은 저장하지 않는다. KR 행(`exchange_code` NULL)은 서울 날짜, US 행은 뉴욕 날짜로 판정한다(미국 장 마감 16:00 ET는 KST로 다음날 새벽이라 서울 날짜만 보면 진행 중인 미국 장이 통과한다). 날짜 단위 검사이며 가장 이른 허용 `observed_at`은 거래일 다음 현지 자정이다. 수집기도 시장 자체 시간대의 어제까지만 가져온다. | An in-progress close is a partial value that a later fetch would silently revise. / 진행 중인 종가는 나중에 조용히 바뀔 부분 값이다. | A Seoul-only check (passes open US sessions), no DB guard (application rule only), a CHECK against `now()` (not immutable, not allowed). / 서울 날짜만 보는 검사(진행 중인 미국 장을 통과시킴), DB 방어 없음(앱 규칙만), `now()` 대비 CHECK(불변이 아니라 불가) |
| D44 | The collected tables live in the `public` schema (D21), not a separate `collected` schema; real dates and prices are `[복기 전용]` and the other columns `[내부]`, and they never feed a season DTO directly. / 수집 테이블은 별도 `collected` 스키마가 아니라 `public`(D21)에 두고, 실제 날짜·가격은 `[복기 전용]`, 나머지는 `[내부]`이며 시즌 DTO에 바로 나가지 않는다. | One schema keeps the role grants, `ExposureCatalog` and the catalog tests on a single namespace; only M1-09's derived month rows reach the game. / 스키마가 하나라 역할 권한·`ExposureCatalog`·카탈로그 시험이 한 이름 공간에 머문다. 게임에 닿는 것은 M1-09가 만드는 달 단위 파생 행뿐이다. | A `collected` schema (MACRO_ETF §6.1) needing Flyway `schemas`, role and test changes for no current benefit. / `collected` 스키마(MACRO_ETF §6.1)는 Flyway `schemas`·역할·시험 변경이 필요하고 지금 얻는 것이 없다. |
| D46 | Baselines and discipline (MVP-17): computed on read by Java from `turn_price`, `turn`, `formation_change`, `orders`, `execution`; no table. Value of turn t excludes the trades of turn t (D23). Served by `GET …/report/analysis`, not by the 38 columns of `sr_report`. / 기준선·매매 규율(MVP-17): Java가 조회 때 `turn_price`·`turn`·`formation_change`·`orders`·`execution`에서 계산하며 테이블이 없다. t턴 값은 t턴의 매매를 담지 않는다(D23). 38열 `sr_report`가 아니라 `GET …/report/analysis`가 낸다. | MVP-17 plan A2/A3: the baselines are a pure function of immutable rows, so storing them adds a table before `season_score` is settled; a plpgsql twin of a stateful rebalancing loop would be a second implementation. / 기준선은 불변 행의 순수 함수이므로 저장하면 `season_score`가 정해지기 전에 테이블이 생기고, 상태가 있는 리밸런싱 반복의 plpgsql 짝은 두 번째 구현이 된다. | Per-turn baseline rows in the turn transaction; a plpgsql twin in `db/26`. / 턴 트랜잭션에서 기준선 행 저장, `db/26`의 plpgsql 짝 |
| D47 | Report v2 facts (MVP-19): computed on read by Java, no table. PR A and PR B use orders, execution, turn_feed, turn_price, lineup, formation_change and the recomputed ranking board (noise reaction, per-source platform revenue, attention following, defender goals, the per-change effect); the review's feed list joins in PR C (planned). turn_feed.kind and month_event values leave only through the review and the finished-season numeric aggregates of the analysis. / 성적표 v2 사실(MVP-19): Java가 조회 때 계산하며 테이블이 없다. PR A·PR B는 orders·execution·turn_feed·turn_price·lineup·formation_change와 다시 계산한 순위판을 쓰고(소음 반응, 출발점별 플랫폼 수익, 관심 추종, 수비수 득점, 변경별 효과), 복기의 피드 목록은 PR C(예정)에서 더한다. turn_feed.kind와 month_event 값은 복기와 끝난 시즌 분석의 숫자 집계로만 나간다. | Same reason as D46: the facts are pure functions of immutable rows, and the feed rows are stored as shown, so the board and the signals of a past turn can be recomputed exactly. / D46과 같은 이유: 사실은 불변 행의 순수 함수이고 피드 행은 보인 그대로 저장되므로 지난 턴의 순위판과 신호를 정확히 다시 계산할 수 있다. | Facts stored at season end or per-turn rows in the turn transaction. / 시즌 끝에 저장하는 사실, 또는 턴 트랜잭션의 턴별 행 |
| D45 | Season score and rating (MVP-18): `season_score` (PK `season_id`, one row per finished season) and `rating_history` (one row per counted season) are append-only. A formula change is a new `score_version` for new rows; stored rows are never rewritten. The nine item scores are columns (SQL-queryable, a CHECK per item); the values the score was computed from are one `inputs` JSONB (`[내부]`). Missing items are NULL and the process score is the mean of the others; a missing path distribution leaves `result_score`, `score` and both percentiles NULL together (`ck_season_score_score_pair`, `ck_season_score_percentile_pair`) and the row carries `rating_exclusion`. The rating is stored from the first counted season and shown from the third. The four baseline portfolios' per-turn values are not stored: they are recomputed from `turn_price`. / 시즌 점수와 레이팅(MVP-18): `season_score`(PK `season_id`, 끝난 시즌마다 한 행)와 `rating_history`(집계 시즌마다 한 행)는 추가 전용이다. 공식이 바뀌면 새 행에 새 `score_version`을 쓰고 저장한 행은 다시 쓰지 않는다. 항목 점수 아홉은 컬럼(SQL로 조회, 항목마다 CHECK)이고 계산에 쓴 값은 `inputs` JSONB 하나(`[내부]`)다. 값이 없는 항목은 NULL이고 과정 점수는 나머지의 평균이다. 경로 분포가 없으면 `result_score`·`score`·두 백분위가 함께 NULL이며 행에 `rating_exclusion`이 붙는다. 레이팅은 첫 집계 시즌부터 저장하고 셋째부터 보인다. 기준 포트폴리오 4개의 턴별 값은 저장하지 않고 `turn_price`에서 다시 계산한다. | PLAN §6.3·§6.4. The score formula is a draft that M3-03 validates, so the version is stored per row; storing from season 1 keeps the history complete with one display rule. / 점수 공식은 M3-03이 검증하는 초안이라 버전을 행마다 저장한다. 첫 시즌부터 저장하면 이력이 빠지지 않고 표시 규칙이 하나다. | One JSONB `items` column (no per-item CHECK, harder analysis); neutral 50 for a missing item (pulls every score to the middle); rating rows only from season 3. / 항목을 JSONB 한 컬럼에 두기(항목 CHECK 없음, 분석이 어렵다), 없는 항목에 중립 50(모든 점수가 가운데로 쏠린다), 3시즌째부터만 레이팅 행. |
| D48 | Macro observations are stored in two modes (M1-07). Latest-value mode (every series that is not a revisable FRED series): the source gives today's value of each date; a different value adds the next `vintage_no`, and `realtime_start` / `available_on` stay NULL or follow the lag rule (ECOS). History mode (a revisable FRED series, ALFRED): the source gives every vintage of every date and the stored vintages must be a prefix of it (a missing or different stored vintage stops that series with `VINTAGE_MISMATCH`, never a silent revision). The pre-vintage rule: a row that belongs to the series' first vintage (`realtime_start` = the earliest vintage date of the series) and whose date is more than two release periods (2 days, 2 weeks, 2 months by `frequency`) older than that vintage date is stored with `realtime_start` NULL, because FRED then says nothing about when it became known; the engine dates it by the publication rule and counts it in `ruleDatedRows`. / 거시 관측값은 두 방식으로 저장한다(M1-07). 최신 값 방식(수정되는 FRED 계열이 아닌 모든 계열): 출처가 날짜마다 오늘의 값을 주고, 값이 다르면 다음 `vintage_no`를 더하며 `realtime_start`·`available_on`은 NULL이거나 시차 규칙을 따른다(ECOS). 이력 방식(수정되는 FRED 계열, ALFRED): 출처가 날짜마다 모든 빈티지를 주고 저장한 빈티지는 그 앞부분이어야 한다(저장한 빈티지가 빠졌거나 다르면 조용히 고치지 않고 그 계열을 `VINTAGE_MISMATCH`로 멈춘다). 빈티지 이전 규칙: 계열의 첫 빈티지(`realtime_start` = 계열의 가장 이른 빈티지 날짜)에 속하고 날짜가 그 빈티지 날짜보다 발표 주기 둘(`frequency`에 따라 2일·2주·2달)보다 더 오래된 행은 `realtime_start`를 NULL로 저장한다. FRED가 언제 알려졌는지 말해 주지 않기 때문이다. 엔진은 공표 규칙으로 날짜를 정하고 `ruleDatedRows`에 센다. | The real answers show it: the first vintage of `CPILFESL` (1996-12-12) and of `ICSA` (2009-05-28) carries the whole earlier history, so a vintage date there would claim that a 1990 value was unknown until 1996 or 2009, which is false for a point-in-time read. / 실제 응답이 보여 준다: `CPILFESL`의 첫 빈티지(1996-12-12)와 `ICSA`의 첫 빈티지(2009-05-28)가 그보다 앞선 이력 전체를 싣고 있어서, 거기 빈티지 날짜를 두면 1990년 값이 1996년이나 2009년까지 알려지지 않았다고 주장하게 되며 시점 기준 읽기에서는 거짓이다. | Storing the first-vintage date as is (the engine would wait until 2009 for a 1990 value), dropping pre-vintage rows (loses the history), one `NULL`-able date column for both modes without rule C10. / 첫 빈티지 날짜를 그대로 저장(엔진이 1990년 값을 2009년까지 기다린다), 빈티지 이전 행을 버림(이력 손실), 두 방식에 규칙 C10 없는 `NULL` 허용 날짜 열 하나 |
| D49 | ECOS rows (M1-08): the source gives no vintages, so a revision is only seen by reading again. Every ECOS row has `available_on` = (the last day of its month for a monthly series, the day itself for a daily one) + `series.release_lag_days` (monthly lags 7, 15, 35 days as the engine's `kr_lag_days`, daily 0), never `realtime_start`. A revision (vintage 2 or later) gets `available_on` = the later of that lag date and the UTC day it was stored, so a point-in-time read never shows a revision before it was stored (rule C13). `reference date` of a monthly value is the first day of the month. The series the engine marks revisable (`KR_CPI`, `KR_CLI`, `KR_EXPORTS`) are read from the history start on every run; daily series from a window behind their latest stored date. An answer without a single value is a failed series (`ECOS_EMPTY`), never an empty success. / ECOS 행(M1-08): 출처가 빈티지를 주지 않으므로 개정은 다시 읽어야만 보인다. ECOS 행은 모두 `available_on` = (월별은 그 달의 말일, 일별은 그날) + `series.release_lag_days`(월별 시차 7·15·35일은 엔진의 `kr_lag_days`, 일별은 0)이고 `realtime_start`는 없다. 개정(빈티지 2 이상)의 `available_on`은 그 시차 날짜와 저장한 UTC 날짜 중 늦은 날이라, 시점 기준 읽기가 개정을 저장되기 전에 보여 주지 않는다(규칙 C13). 월별 값의 기준일은 그 달 1일이다. 엔진이 수정되는 계열로 표시한 `KR_CPI`·`KR_CLI`·`KR_EXPORTS`는 매 실행 기본 시작일부터, 일별 계열은 마지막 저장일 앞의 창부터 읽는다. 값이 하나도 없는 답은 빈 성공이 아니라 실패한 계열(`ECOS_EMPTY`)이다. | The real ECOS answers (2026-11-19 probe, 6 requests) carry only `TIME` and `DATA_VALUE`: no revision date exists, so a lag rule is the only honest date, and a revised value must not be readable from a past date. Daily values come one per business day (12 rows for 2025-11-03..18), monthly ones one per month. / 실제 ECOS 응답(2026-11-19 확인, 요청 6건)에는 `TIME`과 `DATA_VALUE`뿐이라 개정 날짜가 없고 시차 규칙이 유일하게 정직한 날짜이며, 개정된 값이 과거 날짜부터 읽혀서는 안 된다. 일별 값은 영업일마다 하나(2025-11-03~18은 12행), 월별 값은 달마다 하나다. | One `available_on` for every vintage (a revision would be readable from the past), `realtime_start` set to the day it was stored (breaks C10 for ECOS), reading only a window for the monthly series (misses revisions). / 모든 빈티지에 같은 `available_on`(개정이 과거부터 읽힌다), 저장한 날을 `realtime_start`로(ECOS에 대한 C10을 깬다), 월별 계열도 창만 읽기(개정을 놓친다) |

**문서 구성 결정:** 관계도는 확정 22개(SEC-01 이후 23개) + MVP 스케치 3개(컬럼 없음), EXT 이후 스케치, 영역 상세(컬럼 있음)의 셋으로 나눴다 — 한 그림이 26개 이하라 읽힌다(each diagram has at most 26 entities)(탈락: 42개를 한 `erDiagram`에 그리기는 배치가 읽기 어렵고 PR diff가 커짐, 전체를 `flowchart`로 그리기는 카디널리티 표기가 D10과 어긋남). v1 계좌 정의는 P0-03에서 MySQL 타입 그대로 부록에 옮겨 두었다가 P0-04에서 7절로 v2로 바꿔 쓰고 부록을 지웠다 — v1과의 대응은 7.6 대조표가 남긴다. 시즌 영역(6절 9개)과 시즌 계좌(7절 5개)를 둘로 나눈 것은 DDL ②·③의 분할과 1:1이라 각 DDL 기능이 한 절만 읽으면 되기 때문이다(탈락: 14개를 한 절에 두기는 한 그림에 14개 + 앵커 4개가 되어 읽기 어렵다).

**MVP에서 다시 볼 것:**
- 준비 구간(PLAN §7) 달을 `month_block`에 넣을 때 재생 표본에서 빼는 방법(조회 조건 vs 플래그 컬럼).
- 지표 14개 변환값(PLAN §5.3 질문 5)과 국면 라벨 저장 여부(M2).
- 역사 테이블 읽기 전용을 DB 역할 `GRANT`로 강제(D21).
- 역사 행 정정 정책(제자리 갱신 vs 정정 버전, 데이터 스냅샷 날짜 PLAN §4.2). 시즌이 참조한 행은 FK `RESTRICT`로 지울 수 없다.
- 축 방향 결정 규칙(히스테리시스 여부)과 강도 상한(±3 절단이면 `CHECK (… <= 3)`).
- `lineup` 구간 비겹침(열린 구간 포함)을 `EXCLUDE` 제약으로 막기(`btree_gist` 확장, D26 — 지금은 대사 규칙 18).
- 기준 포트폴리오 4개의 턴별 값의 저장 위치(SPRING_JPA §5.3 8단계, `season_score` 확정 때). MVP-17 computes them on read; storage is decided with season_score (MVP-18). / MVP-17은 조회 때 계산한다. 저장 여부는 season_score(MVP-18)에서 정한다.
- ~~기준 포트폴리오 4개의 턴별 값의 저장 위치~~ — 저장하지 않는다(D45, MVP-18). 불변인 `turn_price`에서 다시 계산한다. MVP-17이 자기 계획에서 뒤집을 수 있다.
- 단일 종목 비중 한도를 `season` 컬럼으로 둘지(PLAN §7, 6.5의 서비스 규칙).
- 원장·이력 테이블의 UPDATE/DELETE를 DB 역할 권한으로 막기(대사 규칙 10).
- `season.status`에 채점 단계(`SCORING`)를 더할지(SPRING_JPA §12-1).
- 지난 턴 스냅샷의 재검증(체결·원장 경계로 재구성)을 어디서 할지 — 규칙 11·19는 턴 전환 전용이다.
- 사건 카드(`EVENT`)도 관련 그룹·종목을 가리킬 수 있게 `ck_turn_feed_target_kind`를 풀지(주문 동선이 소음 항목과 같아진다 — 화면 설계와 함께).
- EXT 월 적립금이 들어오면 입금이 낙폭의 고점을 올려 낙폭이 줄어 보이므로 낙폭을 입출금 보정 기준으로 바꾼다(6.3 `turn.drawdown`).
- `member.kind`·`agent_profile`(PLAN v3, 안 A) — AG-02에서 확정한다. 사람만 이메일·비밀번호를 가지므로 `email`·`password`를 NULL 허용으로 바꾸고 3.2의 CHECK 둘(종류 목록, 종류별 자격 증명 — 사람은 둘 다 있음, 에이전트는 둘 다 없음)을 함께 만든다. 기본값 `'HUMAN'`은 기존 회원 행을 그대로 두는 `ALTER TABLE … ADD COLUMN`을 위해서다(표현식 유일 인덱스 `uq_member_email`은 NULL 여러 개를 허용하므로 그대로 동작). Add `ck_member_kind_role` (`kind = 'HUMAN' OR role = 'USER'`) so an agent is never ADMIN; agents get no refresh tokens. / 에이전트가 ADMIN이 되지 않게 `ck_member_kind_role`(`kind = 'HUMAN' OR role = 'USER'`)을 더한다. 에이전트는 갱신 토큰을 받지 않는다.
- Refresh-token cleanup and retention (OPS). / 갱신 토큰 정리·보관 기간(OPS).
- `orders.source`에 `AGENT`를 넣지 않는다 — 주체는 `member.kind`가 알고, `source`는 출발점(랭킹·피드·알림·벤치·직접)을 그대로 남겨야 에이전트의 독려 반응·소음 반응(PLAN §6.2)을 잴 수 있다(PLAN §4.16). 사람 주문의 `source`는 서버가 관측한 화면 경로(7절 정의의 "자기 신고가 아님")이고, 에이전트 주문은 응답의 출발점 참조를 서버가 그 턴 노출 기록과 대조해 기록한다 — AG-02에서 7절 정의 칸에 이 예외를 적는다.
- `event_type`·`outcome` 목록 CHECK 전환(EXT 전체 편집 뒤). 지금은 형식 CHECK + `events/README.md` 목록이라 철자 오류를 DB가 못 잡는다(검증 규칙 H6).

## 9. 하류 기능 약속

| 소비 기능 | 약속 |
|---|---|
| P0-05 DDL ① | 생성 순서 `asset_group` → `asset` → `asset_position` → `month_block` → `asset_month_return` → `fx_month` → `month_event` → `asset_month_attention`. 5.4 표의 이름 그대로, CHECK는 테이블 제약, FK `ON DELETE RESTRICT ON UPDATE RESTRICT` 명시, `idx_` 5개. 검증 SQL은 5.4 표를 `pg_constraint`(`conname`, `contype`, `pg_get_constraintdef`)·`pg_indexes`와 자동 대조하고, 음성 사례는 SQLSTATE(23514·23503·23505·23502·22003)와 제약 이름으로 확인하며, 기준일이 속한 달의 `window_end` → 23514 `ck_asset_position_window`를 포함한다. 검증 규칙 H1을 예시 쿼리로 하나 넣는다. `NUMERIC` NaN 사례(19컬럼, 거부가 이미 되던 `BETWEEN` 컬럼 포함, 23514)와 무한대 22003(#32) |
| P0-06 DDL ② | 생성 순서 `member` → `season` → `season_path` → `turn` → `turn_price` → `lineup` → `formation_change` → `turn_feed` → `reconciliation_log`. 6.4 표의 이름 그대로 만든다. 표현식 유일 인덱스(`uq_member_email`)와 부분 유일 인덱스(`uq_lineup_open`)는 `CREATE UNIQUE INDEX`로 만들고 검증 SQL은 `pg_indexes`에서 대조한다(`idx_lineup_season_asset` 포함). `formation_change`·`turn_feed`의 `(id, …)` UNIQUE는 같은 파일에서 만든다(P0-07의 복합 FK 대상, D29). 음성 사례: 시작 포메이션 합 99·골키퍼 0(0·40·30·30)·범위 −10, 위험 선언 −0.25, `IN_PROGRESS` + `abandoned_turn_no` 있음(23514 `ck_season_abandoned_status`), 열린 구간 둘(23505 `uq_lineup_open`), `turn`·`turn_price`·`season_path` 중복(23505), 요율 세 컬럼 −0.0001·1(23514 `ck_season_fee_rate_kr`·`ck_season_fee_rate_us`·`ck_season_fx_spread_rate`), `turn_feed` 종류·대상·사건 CHECK, 대사 기록 상태·분류 CHECK, `MATCH` + `diff_value = -10`(23514 `ck_reconciliation_log_match_diff`), 이메일 대소문자만 다른 두 회원(23505). `NUMERIC` NaN 사례(17컬럼 — 턴 금액 7개 각각과 전부 NaN, 대사 값의 부분 NaN 포함, 23514)와 무한대 22003(#32) |
| P0-07 DDL ③ | 생성 순서 `cash_account` → `orders` → `execution` → `holding` → `cash_ledger`(P0-06이 먼저라 `orders`의 FK 대상이 이미 있다). P0-02의 `01_schema.sql` 계좌 부분과 `01_schema_check.sql`의 해당 음성 사례를 재사용한다(키 `member_id` → `season_id`, `stock_id` → `asset_id`, MySQL 오류 번호 → SQLSTATE 23514·23503·23505, `INDEX` 절 → `CREATE INDEX`, `executed_at` 삭제). 7.6 대조표 24행 각각의 음성 사례, 새 CHECK 3개와 복합 FK 3개(D29: 다른 시즌의 변경·같은 시즌 다른 턴의 변경·다른 시즌 주문을 참조하는 원장, 모두 23503)의 음성 사례, 원 단위 경계 4건(`100.00001` → 저장·통과, `100.00005` → 23514, `100.5` → 23514, `-100.00005` → 23514)과 금액 NaN 사례(10컬럼, 23514)와 무한대 22003을 넣는다 |
| P0-08 표본 적재 | CSV는 대리 키를 갖지 않는다: 스테이징 테이블에 `\copy` → 자연 키(`asset_group.code`, `asset (market, ticker)`, `month_block.month_start`) 조인으로 `INSERT … SELECT … ON CONFLICT (자연 키) DO NOTHING` — 값 정정은 하지 않는다(같은 스크립트를 다시 돌려도 행 수와 값이 같고, FK `RESTRICT` 때문에 지우고 다시 넣을 수 없다). `COPY` 컬럼 목록에 `id`를 넣지 않는다(`GENERATED ALWAYS`여도 `COPY`는 id 값을 받아들이고 시퀀스를 올리지 않아 이후 INSERT와 충돌할 수 있음, D12). `asset_position`은 기준일 가격·환율만 채우고 판정은 NULL로 둔다. **시가총액 순위는 비어 있다 — 상장주식수 수집 후 채움**(표본에서 주식 12개 전부 NULL, 상장주식수 입력이 아직 없다). 축 방향·강도·국면 확률은 NULL. 검증 규칙 H1·H3·H4·H7을 완료 기준 쿼리로 쓴다. CSV 열 계약과 변환 규칙은 MVP 전체 적재의 출발점이다(`db/sample/README.md`). 가격 파생 CSV는 추적하지 않으므로 키가 없는 CI는 '가짜 데이터'로 표시한 가짜 티커 픽스처를 쓴다 — **M1-01 B 완료:** `src/test/resources/fixtures/synthetic/season_fake.sql`(CSV 표본이 아니라 시험용 SQL). English: CI without the key files uses the fake-ticker fixture marked "FAKE DATA" (done in M1-01 B; test SQL, not a CSV sample) |
| P0-09 사건 태그 | `events/`의 태그 id가 `event_key`(불변)이고, 노출 컬럼과 복기 전용 컬럼(`title`·`source`·`hindsight`)을 섞지 않는다. 표본 100개 달의 `events_reviewed = TRUE`. `event_type`·`outcome` 목록과 강도 경계를 `events/README.md`에 적고 H5·H6을 검사한다. 유형별 표본 수 정의를 확정하고, 표본 수 3 미만 유형 목록을 쿼리로 보고한다(그 카드는 `strength`·`reaction_change`만 노출) |
| P0-10 포지션 | **시가총액은 판정에 쓰지 않는다**(PLAN §4.10, D15 — 2026-11-08). 표본의 `market_cap_rank`는 비어 있어도 된다. 타겟형과 돌파형은 "변동성 상위 20%"로 갈린다. 판정 8컬럼은 한 문장의 `UPDATE`로 채운다(전부-또는-없음 CHECK). 참여율·변동성·낙폭은 원화 기준, 변동성은 월 단위, 낙폭은 0 이하. 판정 창의 마지막 달은 기준일 달보다 앞이어야 한다(`ck_asset_position_window`). "시장이 오른/빠진 달"의 경계(초안 \|r시장\| ≥ 1%)와 최소 달 수를 정하고 5.3 `asset_position` 코멘트를 고친다. 분모가 0에 가까워 계산할 수 없으면 판정 불능으로 남겨 H2가 시즌 시작을 막는다(0 대입·절단 금지). `months_used` = 창 안에서 실제로 읽은 수익률 행 수. 테스트: 기준일이 속한 달 이후의 수익률을 바꿔 다시 계산해도 판정 8컬럼이 같다. 검증 규칙 H2 **완료(D35):** 파일은 `db/12_calc_position_def.sql`(임시 뷰 9개 `pos_k`(상수)·`pos_ret`·`pos_window`·`pos_mkt`·`pos_series`·`pos_dd`·`pos_metric`·`pos_rank`·`pos_judge`와 세션 함수 `pos_classify`·`pos_fail`), `db/12_calc_position.sql`(UPDATE 한 문장, 멱등, 값이 다르면 멈춤), `db/12_calc_position_check.sql`(독립 계산·합성 손 계산·경계 표·순위·사후 정보 배제 H9·타입·변이 시험)이다. 최소 달 수는 24·5·5로 정했다. **하류 약속:** ① P0-14 시즌 시작은 S2·H2가 전제 — `season.base_date`의 풀이 모두 판정돼 있어야 하므로 12 계산을 먼저 돌린 DB가 필요하고, 하나라도 NULL이면 시즌을 만들지 않으며 판정 값을 복사하지 않는다(`asset_position`이 정본). ② P0-15 `lineup.declared_position`은 시스템 판정과 독립이고 제안은 `asset_position.system_position`을 그대로 읽는다(다시 계산하지 않음, 두 목록은 글자 단위로 같다). ③ P0-17·P0-20 시즌 실측 포지션은 `12_calc_position_def.sql`의 `pos_classify`와 지표 정의를 `\ir`로 재사용하고 계산식을 복사하지 않는다(입력 달은 `season_path`의 블록 순서). 현재 정의는 역사 달을 `asset_month_return`에서 직접 읽어 `month_start` 순으로 곱하므로, 재사용하려면 입력 시리즈(순서 열 포함)와 공통 계산을 나누는 어댑터가 필요하다 — **P0-20에서 배열 입력 함수 3개로 정했다(D38).** **주의:** Phase 0 손 경로는 10턴이라 기준일 판정의 최소 달 수(24·5·5)를 넘지 못한다 — P0-20이 시즌 실측용 최소 달 수를 따로 정하거나 "표본 부족"으로 표시해야 한다(시즌용 상수는 26의 `sr_k`에 둔다 — D38). ④ MVP는 Java `BigDecimal` 계산기가 같은 정의를 구현하고 이 SQL 결과를 골든으로 8자리 대사하며, 시장 대용(`069500`·`SPY`)을 실제 지수 시리즈로 바꾸고 D35를 고친다. 판정 불능 종목은 Phase 0 API의 P0-30에서 **시즌 차단**으로 처리하기로 정했다(2026-11-09, ① H2와 같음 — 판정이 NULL인 종목이 기준일 풀에 있으면 시즌 시작을 거부한다). **P0-30 구현:** 시즌 시작 서비스가 `POOL_NOT_JUDGED`(409)로 거부하고 풀 조회와 같은 검사 코드(`PoolReadiness`)를 쓴다. DTO에는 참여율·변동성·낙폭·포지션(`[노출]`)만 내고 창 날짜·사유 코드는 내지 않는다. **구현(P0-27):** `GET /api/v1/pool`이 `asset_position ⋈ asset ⋈ asset_group`의 `[노출]` 열만 읽어 내고 판정을 다시 계산하지 않는다 P0-38이 시즌 실측용 Java 측정기(`PositionMeter` — 배열 함수 3개와 `pos_classify`의 짝)를 먼저 만들었고, 기준일 풀 전 종목에서 `asset_position` 저장값과 같음을 골든(`PositionMeterBaseDateGoldenTest`)으로 확인한다. MVP 계산기는 이것을 이어받는다. |
| P0-11 관심 지수 | 직전 달이 있을 때만 연속으로 본다(5.3 `month_block`). `window_months`에 실제 달 수를 넣고, 창이 부족하면 `attention_z`·`attention_index`를 NULL로 둔다. 공식을 5.3 `asset_month_attention`에 적는다. 창 2는 수학적 하한일 뿐 안전하지 않다(실측 z = 35,354.63 → 22003, 같은 값 창 → division by zero): 최소 창(6 이상 권장), 표준편차 하한 미만 → NULL, ±3 절단 여부를 정해 5.3 `attention_z` 칸에 적는다. 순위 동률 규칙도 정한다(순위는 저장하지 않고 조회). 검증 규칙 H8의 사후 정보 배제 테스트. **완료(D33):** 공식은 5.3 `asset_month_attention` 칸과 비고에 확정했다. 파일은 `db/13_calc_attention_def.sql`(계산식, 임시 뷰), `db/13_calc_attention.sql`(INSERT만, 값이 다르면 멈춤), `db/13_calc_attention_check.sql`(독립 계산·합성 손 계산·H8·순위·그룹 검증)이다 |
| P0-12 달력 통계 | 달력 월은 `EXTRACT(MONTH FROM month_start)`로 구한다. 사건 조건부 통계는 `event_type`과 `phase = 'START'` 기준이다. 표본 수 규칙(n < 5 제외, 5 ≤ n < 10 "일화")은 조회 결과에서 적용한다. 관심 순위가 필요하면 시즌 기준일 풀로 걸러 `RANK() OVER (PARTITION BY month_block_id ORDER BY attention_index DESC)`로 조회한다. "관심 정점" = 5.3 확정 공식의 순위 조회에서 상위 q(초안 10%, 경계 동률 포함, NULL 제외)이며 정점 판정에 m + 1 이후 값을 쓰지 않는다. "정점 뒤 1·3개월" 결과는 통계 보드 몫이라 미래 수익률을 써도 되지만 표본은 지수가 있는 달(Phase 0은 76개 달)뿐이고 n 규칙을 그대로 적용한다. **완료(D34):** 파일은 `db/14_stats_calendar_def.sql`(임시 뷰 7개 `stat_k`(상수)·`stat_series`·`stat_month`·`stat_peak`·`stat_fwd`·`stat_obs`·`stat_board`), `db/14_stats_calendar.sql`(출력, 쓰기 없음), `db/14_stats_calendar_check.sql`(독립 계산·합성 손 계산·표본 수 경계·누출·변이 시험)이다. 분기별·11–4월/5–10월·12월/1월, 오른 해/내린 해 평균·최악의 해·분위, 6·12개월 앞 창, 달력 해 조건(선거 해·임기 연차), 유가·관세 조건, 원화 열은 MVP 이후 통계 보드 몫이다 |
| P0-13 템플릿 | 방향 코드는 `UP`/`DOWN`(`month_event.direction`과 같음)을 쓰고, 그룹 이름은 `asset_group.name`을 변수로 쓴다. 종류 코드 7개(`RISE`·`FALL`·`ECHO`·`SPREAD`·`FADE`·`EVENT`·`NUDGE`)가 `turn_feed.kind`와 글자 단위로 같다. 변수 이름 목록 = `template_vars`의 키, 템플릿 id는 바꾸지 않는다. 범주 비공개 카드 템플릿(반응 수치만)을 하나 이상 둔다 |
| P0-14 시즌 시작 | 한 트랜잭션: `member` → `season`(모든 설정 컬럼 — 국내·미국 수수료율과 환전 비용률 세 값을 명시하고 DB 기본값에 기대지 않는다, D30 — 포메이션 시작 = 현재, `current_turn_no = 0`) → `season_path`(검증 규칙 S1·S4) → `cash_account` + 첫 원장 `DEPOSIT` = `initial_cash`(대사 규칙 1) → `turn_price` 0턴 = `round(base_price × base_fx_rate, 0)`(풀 전체, 검증 규칙 S2 전제). 손 경로 10턴은 관심 지수가 있는 달(2008-01–2012-04, 2024-01 이후)에서 고르기를 권장한다(풀 전체의 지수가 비는 달이 날짜 단서가 되지 않게 — 강제는 아니고 P0-18이 NULL을 다룬다). **완료:** `db/20_season_start.sql`(쓰기)·`db/20_season_start_check.sql`(검증, 규칙 20개·커버리지 20/20). 스키마(01–03)는 바뀌지 않았다. 설정 한 곳(임시 표 한 행): 초기 자금 30,000,000, 위험 선언 −20%, 시작 = 현재 포메이션 10·30·30·30(골키퍼·수비·미드필더·공격, PLAN §4.10 "균형"), 요율 0.00015000·0.00250000·0.00400000, `path_length` 10, `seed` 14, `engine_version` `p0-sql`(경로 리터럴을 바꾸면 올린다), `data_snapshot_date` 2026-11-07(표본을 만든 날), `base_date` 2026-01-02. 연습 회원은 이메일 `phase0@example.invalid`·이름 `연습 감독`·비밀번호 `!`(로그인 불가 표식)이고, 하류는 시즌 번호 대신 이 이메일로 찾는다. 판정 전제(S2·H2)는 가드가 확인한다 — 기준일 풀에 판정이 비어 있으면 "12 계산을 먼저"로 멈추고 아무것도 넣지 않는다(판정 값은 시즌 테이블에 복사하지 않는다). 다시 실행하면 새 행이 없고(멱등), 이미 있는 시즌의 바뀌지 않는 부분(설정·경로·첫 `DEPOSIT`·0턴 가격)이 파일과 다르면 멈춘다 — `status`·`current_turn_no`·`current_*`·잔액·뒤 원장 행·1턴 이후 가격은 비교하지 않으므로 P0-15 이후에도 다시 실행할 수 있다. 손 경로 선택 규칙: 턴 k의 달 = `((k − 1) % 12) + 1`월(S4), 블록 3개(길이 4·3·3, 서로 다른 해, 연대순 아님, 표본의 두 구간을 모두 씀), 모든 달이 2007-01 이상·기준일 해 1월 앞(S1), 관심 지수가 있는 달에서만, 수익률·가격을 보지 않고 고름(소유자 결정, PLAN §13). 실제 달은 스크립트에만 있고 문서·출력에는 적지 않는다 |
| P0-15 팀 구성 | 매수할 때마다 `orders`(`turn_no = 0`, `source = 'DIRECT'`, `status = 'FILLED'`, `type = 'MARKET'`) → `execution`(체결가 = `turn_price(0)`, 수수료 규칙 14 — 종목 시장으로 요율 선택) → `holding` UPSERT(원가 D9) → `cash_ledger` `BUY` + `FEE`(> 0일 때) → `cash_account` → `lineup` 열기. 연습 시즌은 이메일 `phase0@example.invalid`로 찾는다(정확히 1개). 요율은 `season`의 `fee_rate_kr` / `fee_rate_us + fx_spread_rate`를 읽는다(기능 표의 0.05%는 옛 값이다). 개설 `DEPOSIT` 뒤에 원장 행이 붙는다. 잠금 순서 `season` → `cash_account`(`FOR UPDATE`). 두 세션 실습은 PostgreSQL READ COMMITTED를 기준으로 설계한다 — v1 MySQL의 스냅샷 문제 대신 "잠금 없이 둘 다 잔액 충분 판단 → 잔액 음수 시도 → CHECK 23514" 대 "잠금으로 직렬화". **완료:** `db/21_team_buy_def.sql`(세션 임시 함수 6개)·`db/21_team_buy.sql`(팀 구성)·`db/21_team_buy_check.sql`(검증, 규칙 22개·커버리지 22/22). 스키마(01–03)는 바뀌지 않았다. **팀(소유자 선택, PLAN §13):** 8줄 — 수비 KR `411060` 15·US `KO` 15(선언 `DEFENDER`), 미드필더 KR `005930` 15·US `JNJ` 15(`MIDFIELDER`), 공격 KR `069500` 10(`FORWARD_TARGET`)·US `NVDA` 10(`FORWARD_BREAKOUT`)·US `MSFT` 10(`FORWARD_TARGET` — 시스템 판정과 다른 선언), 골키퍼 US `SHY` 5(`GOALKEEPER`) + 현금 목표 5. 명단은 `21_team_buy.sql` 맨 앞 한 곳에 둔다(종목 코드·비중 %·선언 포지션만, 수량 없음). 검증 파일은 이 메모의 명단을 다시 옮겨 적었다. **비중 규칙:** 선언 포지션의 4분류(골키퍼·수비·미드필더·공격, 공격은 세 포워드 선언의 합)로 센다. 골키퍼 목표 = 골키퍼 종목 줄 합 + 현금 목표이고 현금은 골키퍼다. 분류 합이 시즌의 시작 포메이션과 다르면 매수 전에 멈춘다. **수량 규칙:** 줄 예산 `b = floor(초기 자금 × 비중 ÷ 100)`(잔액이 아니라 초기 자금 기준 — 줄 순서와 무관), `q = floor(b ÷ (체결가 × (1 + 요율)))`를 정수 산술 `div(b × 10^8, 체결가 × (10^8 + R))`로 계산한다. 대금 + 수수료 ≤ `b`가 보장된다: `p·q·(1+r) ≤ b`이고 `f = round(p·q·r, 0) ≤ p·q·r + 0.5`라서 `p·q + f ≤ b + 0.5`, 둘 다 정수라 `p·q + f ≤ b`. 수수료 반올림이 내려가면 공식 값보다 1주 더 들어가는 경우가 이론상 있고, 공식 값이 정본이다(검증은 최대성이 아니라 공식과 예산 안을 본다). 8줄 모두 `q ≥ 1`이다. 요율은 `season`에서 읽는다(국내 `fee_rate_kr`, 미국 `fee_rate_us + fx_spread_rate`). **함수 계약:** `pg_temp.order_buy(season_id, expected_turn_no, asset_id, quantity, declared_position, source DEFAULT 'DIRECT') → orders.id`. 호출자가 트랜잭션을 열고(함수는 `BEGIN`·`COMMIT`을 하지 않는다) 잠금 ① `season FOR UPDATE` → 잠금 ② `cash_account FOR UPDATE` → 잠근 뒤 최신 원장 읽기(`balance_after ≠ balance`이면 멈춤) → 체결가 `turn_price`·요율 → `INSERT` 전에 잔액 검사 → 라인업 충돌 검사 → `orders`(`created_at = clock_timestamp()`) → `execution` → `holding` UPSERT(D9) → `cash_ledger` `BUY` → `FEE`(> 0일 때) → `cash_account`(`version + 1`) → `lineup` 열기. 오류는 `P0001` + HINT 종류 코드: `SEASON_NOT_ACTIVE`·`TURN_MISMATCH`·`ASSET_NOT_IN_POOL`·`INVALID_QUANTITY`·`INSUFFICIENT_CASH`·`POSITION_CONFLICT`·`LEDGER_MISMATCH`(Java 도메인 예외 이름과 짝)와 `INVALID_ARGUMENT`·`ISOLATION_LEVEL`(READ COMMITTED가 아니면 멈춤). 순수 계산 5개 `buy_rate`·`buy_fee`·`buy_avg_price`·`buy_affordable`·`team_qty`(반올림은 `buy_fee` 한 곳, 이동평균 반올림은 정수 산술로 한 번). 메시지에 금액이 없다. **멱등:** 줄 단위 — 이 시즌의 0턴 주문을 명단과 대조해(건수·수량·`source`·`status`·`type`·체결가·수수료·세금·`start_turn = 0` 라인업 선언) 명단 밖이거나 다르면 아무것도 사지 않고 종료 코드 3으로 멈추고, 없는 줄만 산다(이어서 사기). 줄마다 시즌을 잠근 뒤 그 줄의 주문과 명단 전체 대조를 다시 읽으므로, 두 실행이 겹쳐도 같은 줄을 두 번 사지 않고 다른 명단의 기록과 섞이지 않는다. 비교하지 않는 것은 `holding`·잔액·`lineup.end_turn`·1턴 이후 주문이다. **검증:** "팀을 구성한 뒤 언제나 참"인 규칙만 둔다(대사 규칙 2·3·4(유형별 진단)·6·7·8·9·13·14·17·18, 수량·수수료·이동평균의 독립 계산, 선언 ≠ 판정 ≥ 1건, 0턴 포메이션 실제 비중, 함수 오류 종류, 합성 단위 사례). 골키퍼는 현금 + 골키퍼 줄의 대금·수수료(투입액)가 시작 목표 이상이고, 다른 분류의 값은 목표 이하다(수수료는 그 줄 몫이라 줄 투입액이 줄 예산 안이다). 선언이 시스템 판정과 다른 줄이 있다(검증 `DECLARED_DIFF`, 건수는 11절 정보 행). **실습:** 두 세션 동시 매수(A 잠금 없음·A′ 절대값·B 잠금 있음·C 교착)와 잔액 부족 실습의 절차·기록은 `db/README.md` (f)·(g)에 있다. **하류 약속:** P0-16은 0턴 매수 기록이 규칙 2·3·4·6·7·8·9·13·14·17·18을 만족한다고 믿고 21 검증의 쿼리를 출발점으로 쓸 수 있다. P0-17·P0-19는 잠금 순서 `season` → `cash_account`를 같이 쓴다. P0-19는 21의 순수 계산(`buy_rate`·`buy_fee`·`buy_avg_price`·`buy_affordable`)을 재사용하는 `trade_buy`를 둔다(P0-19 행). 매도 수수료는 같은 `buy_rate`·`buy_fee`를 쓴다(매수·매도 같은 요율). **0턴 주문은 P0-15만 만든다**(21 재실행의 비교 대상). 팀 구성 뒤 `20_season_start.sql` 재실행은 새 행이 없고 `20_season_start_check.sql`은 `PASS`다(잔액 0 사본 포함). **Java(P0-31):** `OrderService`가 `order_buy`·`trade_buy`(매수)를 한 경로로 구현한다 — 출발점은 `DIRECT`만, 같은 턴의 마지막 전술 변경 번호를 INSERT 때 넣고, 시각 순서 가드는 P0-37이다. 0턴 주문은 이 SQL과 행 단위로 비교한다(`BuyOrderGoldenTest`) |
| P0-16 대사 쿼리 | 7.5 규칙 1–19의 번호와 `check_code` 그대로 절을 나눈다. 규칙 4는 총액 판정 + 유형별 진단. 결과를 `reconciliation_log`에 (시도, 규칙)마다 한 행, 일치해도 기록한다. 수동 검사의 `turn_no` = 현재 턴이고 규칙 11·19를 뺀 15개만 돈다. **완료(D36):** `db/22_reconcile_season_def.sql`(세션 임시 객체 — 코드 표 `recon_code` 17행, 규칙 함수 15개 `recon_r01_account_opening`·`r02_cash_sum`·`r03_ledger_chain`·`r04_order_ledger`·`r06_holding_qty`·`r07_order_fill`·`r08_exec_values`·`r09_reserved_zero`·`r12_turn_price`·`r13_fill_price`·`r14_fee_rule`·`r15_formation`·`r16_formation_bind`·`r17_lineup_holding`·`r18_lineup_overlap`, `recon_rules`·`recon_log`·`recon_expected_price`·`recon_price`·`recon_detail`)·`db/22_reconcile_season.sql`(수동 검사)·`db/22_reconcile_season_check.sql`(검증, 음성 사례 20개·커버리지 15/15)다. 스키마(01–03)와 21 파일은 바뀌지 않았다. 규칙 5·10은 쿼리 대상이 아니고 11·19는 턴 전환 전용이라 수동 검사는 코드 15개(17 − 2)다. **함수 계약:** `pg_temp.recon_rules(p_season_id bigint, p_turn smallint)` → 정확히 15행(`rule_no` 순) `(rule_no, check_code, status, expected_value, actual_value, diff_value, mismatch_count, classification, detail)`, `STABLE`, 시즌이 없으면 `P0001` + HINT `SEASON_NOT_FOUND`, 검사 턴이 NULL·음수면 `INVALID_ARGUMENT`(경로 길이를 넘는 턴은 거절하지 않고 규칙 12가 `NO_RETURN`으로 보고한다). 규칙 함수는 `(p_season_id, p_turn)` → 1행 `(expected_value, actual_value, mismatch_count, detail)`. `p_turn`(검사 턴)은 규칙 12(가격을 볼 턴 범위 0..`p_turn`)와 18(현재 턴 상한)만 쓰고, 수동 검사는 `season.current_turn_no`, 턴 전환은 넘어가려던 턴 t+1이다. `pg_temp.recon_log(p_season_id, p_turn, p_rows jsonb)` → `smallint`(새 `attempt_no`): `season FOR UPDATE` → 그 (시즌, 턴)의 `max + 1` → `INSERT … SELECT … FROM jsonb_to_recordset`, 23505면 최대 3번 다시, `BEGIN`·`COMMIT` 없음. `p_rows` = `recon_rules` 행의 `jsonb_agg`(키 = 컬럼 이름). **`reconciliation_log` 행:** 스칼라 규칙 5개(`CASH_SUM`·`ORDER_LEDGER`·`HOLDING_QTY`·`RESERVED_ZERO`·`FEE_RULE`)만 기대·실제·차이를 채우고 나머지는 세 값 NULL. `mismatch_count` = 항목 수, 불일치면 `classification = 'INVESTIGATE'`·`detail = {"items": [{"kind": …, "order_id"|"execution_id"|"ledger_id"|"asset_id"|"lineup_id"|"other_lineup_id"|"formation_change_id": …, "turn_no"?: …, "kinds"?: […]}], "total": n, "truncated": bool}`(금액 없음, id 순 최대 100개). **`detail` 키 이름은 MVP 골든이 비교하는 계약이다.** **수동 검사:** 연습 시즌(이메일로 정확히 1개)을 잠그고 현재 턴으로 15행을 새 시도 번호 하나로 남기며 **일치해도 남긴다.** 다시 실행하면 새 시도 15행이 쌓인다(멱등이 아님 — 의도). 불일치면 커밋한 뒤 종료 코드 3이고 시즌 상태는 바꾸지 않는다(다음 턴 전환의 대사가 같은 규칙으로 롤백한다). 수동 검사 행(코드 15개)과 턴 전환 행(코드 17개)은 코드 집합으로 구분한다. **21 검증과의 관계:** 21 검증의 같은 코드 쿼리(2·3·4·6·13·14·17·18)는 P0-15 범위의 사본이고 정본은 22다. 21은 더 엄격한 점(매수만·`BUY` 1건·`FEE` 행 수)을 지니고 규칙 6은 `FILLED`로 거른다(22는 거르지 않는다). 이번에는 바꾸지 않았다(앞 번호 파일이 뒤 번호 파일을 읽으면 "순서가 곧 의존"이 뒤집힌다). 사본을 22 호출로 바꿀지는 P0-21에서 번호 순서 문제와 함께 다시 본다. **P0-17 사용법:** 턴 파일이 `\ir db/22_reconcile_season_def.sql`로 15개를 얻고, 규칙 11·19는 자기 `_def`에 같은 4컬럼 모양의 함수로 둔다(`turn`을 만드는 식과 다른 방법으로 계산, 22를 고치지 않는다). 턴 t → t+1 트랜잭션에서 `v := jsonb_agg(15행 + 11·19)`를 지역 변수로 들고, 전부 `MATCH`면 같은 트랜잭션에서 `recon_log(s, t+1, v)` → `current_turn_no` 갱신 → `COMMIT`, 하나라도 `MISMATCH`면 `ROLLBACK` 뒤 새 트랜잭션에서 `recon_log(s, t+1, v)` → 종료 코드 3. 규칙 12는 `p_turn = t+1`이라 새로 넣은 `turn_price(t+1)`까지 보고 그 뒤 행은 `FUTURE`다. 롤백 경로는 **최상위 `CALL`로 부른 임시 프로시저 안에서만** 된다 — 바깥 `BEGIN` 안에서 부르면 `2D000 invalid transaction termination`이고 `EXCEPTION` 블록 안에서는 `ROLLBACK`할 수 없다. 정의 파일은 트랜잭션 밖에서 먼저 `\ir`한다(정의가 롤백될 트랜잭션 안에서 만들어지면 함께 사라진다). `recon_log`는 결과 행의 코드 집합이 수동 15개 또는 전체 17개가 아니면 `INVALID_ARGUMENT`로 거절한다(검사 턴이 NULL·음수여도 같다). 22 검증의 범위는 턴 진행·매매 뒤에도 PASS다(음성 사례의 전제 — 잔액 ≥ 1·주문 없는 풀 종목·보유 종목·열린 라인업 등 — 가 유지될 때. 진행으로 전제가 깨진 극단 상태는 헛 PASS가 아니라 00절 FAIL로 멈춘다). 그래서 P0-17·P0-19는 22를 고치지 않고 회귀로 돌리고, 00절 멈춤은 결함이 아니라 범위 밖 신호로 읽는다. 규칙 12의 기대 가격은 22의 독립 구현이다(재귀 CTE로 만드는 P0-17 생성기와 코드를 공유하지 않는다) — 두 구현이 전 행 같은 값을 내는 것이 P0-17 완료 기준의 한 축이다. **하류 약속:** ① P0-17 — 위 사용법, 규칙 12의 1턴 이후 실데이터 양성·음성과 "매달 반올림과 다른 사례", `FINISHED` 뒤에도 22 수동 검사 15/15 `MATCH`(`turn_no` = `path_length`). ② P0-19 — 매도·`formation_change`·묶인 주문이 생기면 22 수동 검사 15/15 `MATCH`, P0-19 검증이 실데이터 음성 사례를 더한다(규칙 8 매도 `realized_pnl` NULL, 규칙 4 매도 원장 유형, 규칙 15 사슬, 규칙 16 묶기 누락·같은 시각, 규칙 17 전량 매도 뒤 구간 닫기 누락). `formation_change`와 주문의 `created_at`은 `clock_timestamp()`다(규칙 16 전제). ③ P0-20 — "대사 불일치 0건" = 시즌 로그의 `status = 'MISMATCH'` 0행, 수동·턴 전환 구분은 코드 집합(15/17, `recon_code`). **반영(D38):** 26이 행 수 15·17로 묶음을 세고 검증이 코드 집합으로 확인한다. ④ P0-21 — 전체 순서의 "대사 불일치 0건" = 마지막 22 실행의 `MISMATCH` 0. ⑤ MVP — `ReconciliationService`가 규칙 함수를 `@Query(nativeQuery = true)`로 옮기고 같은 DB 고정본에서 Java 결과(코드별 `status`·`mismatch_count`·스칼라 세 값·`detail.items`의 id·종류)가 `recon_rules`와 같은 골든을 둔다. `TurnFacade`는 결과를 메모리에 들고 롤백 뒤 새 트랜잭션으로 기록한다. 분류 자동화(`TIMING`·`ADJUSTMENT`)와 `ADJUSTMENT` 정정 절차는 MVP에서 정하고 규칙 4의 `ADJUSTMENT` 해석(총액에 포함·유형 진단 특례 없음)을 고친다 |
| P0-17 턴 진행 | `turn_price` → `turn`(6.3 스냅샷 정의와 낙폭 정의) → 대사 → `current_turn_no` 갱신, 마지막 턴이면 `FINISHED`. 시작가 = P0-14의 0턴 행(`turn_price` `turn_no = 0`). 포지션별 평가액은 `start_turn < t`인 열린 `lineup`의 선언 포지션으로 계산하고(스냅샷 t는 턴 t − 1까지의 매매를 담는다 — D23·D26) 현금은 골키퍼다(규칙 19, P0-15 확인). 팀 직후 비골키퍼 분류 값은 목표 이하, 골키퍼는 투입액(현금 + 골키퍼 줄의 대금·수수료) 기준으로 목표 이상이므로 1턴 스냅샷의 포메이션 차이가 0이 아닌 것이 정상이다. 누적 곱은 저장하지 않고 정확한 `numeric`으로 곱한 뒤 한 번 반올림한다(120턴이면 소수 최대 1,920자리 — PostgreSQL 17.11에서 확인: 8자리 수익률 240개를 정확한 `numeric`으로 곱한 값이 Python `Fraction` 정확값과 같고 1 ms 미만이었다. `numeric`의 한도는 소수점 아래 16,383자리). 롤백 뒤 `reconciliation_log`를 따로 기록한다(`turn_no` = t+1). `attempt_no`는 로그 트랜잭션에서 `season`을 `FOR UPDATE`로 잠근 뒤 그 (시즌, 턴)의 `max(attempt_no) + 1`로 정하고(없으면 1) 23505(`uq_reconciliation_log_season_turn_attempt_code`)면 다시 읽어 재시도한다. 성공한 턴과 수동 검사도 같은 번호 공간을 쓴다. 시즌 중 종목 정보에 `listed_on`·턴별 `return_kind`를 내지 않고 이력 비율은 재생 표본 전체 기준으로 계산한다. **완료(D37):** `db/23_turn_advance_def.sql`(세션 임시 객체 — 가격 생성기 `ta_prices`·낙폭 `ta_drawdown`·스냅샷 `ta_snapshot`·규칙 함수 `recon_r11_valuation`·`recon_r19_position_value`·17행 묶음 `recon_rules_turn`·`ta_precheck`·`ta_apply`·프로시저 `turn_advance`)·`db/23_turn_advance.sql`(한 번 실행 = 한 턴, 10턴은 셸 반복)·`db/23_turn_advance_check.sql`(검증 — 0턴부터 `FINISHED`까지 어느 시점에서도 `PASS`)·`db/23_turn_advance_drill.sql`(롤백 너머 기록 통합 사례, 버리는 DB 전용)다. 스키마(01–03)와 20·21·22 파일은 바뀌지 않았다. **함수 계약:** `pg_temp.turn_advance(p_season_id bigint, p_expected_turn smallint)` PROCEDURE(트랜잭션 제어 — **최상위 `CALL`만**, 바깥 `BEGIN`·`EXCEPTION` 블록 안은 `2D000`), `pg_temp.ta_apply(…)` → 17행 `jsonb_agg`(트랜잭션 문 없음), `pg_temp.ta_precheck(…)` → 다음 턴 가격 jsonb(쓰기 없음), `pg_temp.recon_r11_valuation(p_season_id, p_turn)`·`recon_r19_position_value(…)` → 정확히 1행 `(expected_value, actual_value, mismatch_count, detail)` `STABLE`(22 규칙 함수와 같은 4컬럼, 세 값 NULL — 22의 `recon_code.scalar = false`를 따른다), `pg_temp.recon_rules_turn(p_season_id, p_turn)` → 17행 `recon_rules`와 같은 9컬럼(`rule_no` 순). **오류:** `P0001` + HINT `SEASON_NOT_FOUND`·`SEASON_NOT_ACTIVE`·`TURN_MISMATCH`·`NO_PATH`·`NO_RETURN`·`ISOLATION_LEVEL`·`INVALID_ARGUMENT`는 쓰기 전에 나며 로그가 없고, `RECONCILIATION_FAILED`만 롤백 뒤 로그 17행을 커밋한 다음 난다(Java 예외 표는 `23_turn_advance_def.sql` 머리 주석). `NO_RETURN` also covers a computed next-turn price of 0 or less (a −100 % month, or a product that rounds to 0); `ta_precheck` refuses it before any write and the message carries a count only (#70). / `NO_RETURN`은 계산한 다음 턴 가격이 0 이하인 경우(−100% 달, 또는 반올림하면 0인 곱)도 포함한다. `ta_precheck`가 쓰기 전에 거절하고 메시지에는 건수만 넣는다(#70). **`detail` 항목:** 규칙 11 `NO_TURN`·`NO_PRICE`(`asset_id`)·`HOLDINGS`·`CASH`·`DRAWDOWN`, 규칙 19 `NO_TURN`·`GOALKEEPER`·`DEFENDER`·`MIDFIELDER`·`FORWARD`(모두 `turn_no`) — 22 계약의 키만 쓴다(금액 없음). **하류 약속:** P0-18 피드는 턴 전환 트랜잭션 안(`ta_apply`의 스냅샷 뒤·대사 앞)에서 만들고 입력은 `turn_price ≤ k`·그 턴 블록의 태그·관심 지수까지만이다(피드 행은 대사 대상이 아니다). P0-19 매매는 `orders.turn_no = t`·체결가 = `turn_price(t)`이고 잠금 순서 `season` → `cash_account`를 공유하며, 매도 뒤 라인업 구간 닫기는 `end_turn = t`다(23 검증 03절 재구성 조건 `start_turn < k ≤ end_turn`과 맞물림). 23 검증은 턴 전환 직후나 끝난 뒤에 돌린다(턴 중간 매매 상태는 규칙 11·19의 범위 밖 — 0절 멈춤). P0-20 성적은(반영 — D38) 턴별 총액·낙폭·포지션 평가액의 정본을 `turn` 행으로 두고 다시 계산하지 않으며 "대사 불일치 0건" = 시즌 로그 `MISMATCH` 0행이다(드릴을 돌린 DB는 일부러 남긴 불일치가 있다). P0-26 `MoneyMath.drawdown(total, peak)` = `peak.subtract(total).divide(peak, 8, HALF_UP).negate()` — `ta_drawdown`과 같은 값(23 검증 08절 동점 사례를 단위 시험 기대값에 더한다). P0-33 골든은 23 × 10과 Java 10번 전환의 정규화 차이 0(`turn_price` 200행·`turn` 10행·`reconciliation_log` 턴마다 17행, `id`·`created_at`·`updated_at` 제외)이고 골키퍼는 잔여 방식·규칙 11·19는 위 두 함수를 Java 시즌에 그대로 돌린다. P0-34 롤백 API는 드릴 대본(커밋된 라인업 닫기 → 실패 → 로그 {17, 19}·`attempt_no` 1 → 고치기 → 성공 `attempt_no` 2)을 Java 시험 훅으로 옮긴다(`RECONCILIATION_FAILED` = 409). 적립금(EXT)이 생기면 23 검증 03절의 현금 재구성 식(주문 없는 원장 행은 입금뿐이라는 가정)을 고친다. 시즌 실측 포지션(P0-10 ③)은 P0-20/MVP다. |
| P0-18 피드 생성 | 턴마다 `turn_feed`(`seq` 1..n, `template_id`·`template_vars`·`body`)를 만든다. 사건 카드는 그 턴 블록의 태그만 사용하며(검증 규칙 S5), n < 3 유형에는 `category_hidden = TRUE`를 적용한다. 범주·유형은 피드 행에 복사하지 않는다. 사건 카드의 화면 모양(대상·동선)이 소음 항목과 구별되지 않는지는 복기 전 확인 항목으로 기록한다. 관심 항목에는 그 턴 블록의 달 이하에 해당하는 `asset_month_attention` 행만 입력한다(다음 블록 차단 테스트에 포함). 랭킹 보드·"재생산"은 5.3 순위 조회와 `streak`로, "확대"는 그룹 조회로 판정한다. "소모"는 m − 1 상위 → m 하락처럼 m 이하인 경우만 판정한다. 지수 NULL 종목은 관심 항목에서 제외하며 "없음"으로 표시하지 않는다. 템플릿 변수에는 정밀값 대신 순위·등급만 넣고, 동률 순서는 `market, ticker`로 정한다. 저장값(실제 역사 기준)과 시즌 경로 기준 재계산 중 어느 것을 사용할지는 P0-18 계획에서 소유자가 결정한다(블록 경계에서 저장 `streak`가 시즌 경로와 어긋나 실제 이웃 달의 단서가 될 수 있다). The peak judgement ("attention peak/fade") and the ranks can come from `db/13_calc_attention_rank_def.sql` alone, read with `\ir` (view `attn_rank`, `is_top_q` = top q), and P0-18 must not read `db/14_stats_calendar_def.sql`; `db/24` still ranks with a local lookup until a later change switches it. The view uses only the month's own values (no future column) and exactly four tables, `asset`, `asset_position`, `asset_month_attention` and `month_block`; the 14 check pins this by table OIDs and by the number of user functions it depends on (0). `stat_peak` (the year cut for the board) is not a feed input, and the forward-window views `stat_fwd`·`stat_obs`·`stat_board` never exist in the feed session; board values do not go into template variables either. 정점 판정("관심 집중·소모")과 순위는 `db/13_calc_attention_rank_def.sql`만 `\ir`로 읽어 쓸 수 있다(뷰 `attn_rank`, `is_top_q` = 상위 q). P0-18은 `db/14_stats_calendar_def.sql`을 읽지 않으며, `db/24`는 이후 변경에서 바꿀 때까지 지역 조회로 순위를 구한다. 이 뷰는 그 달의 값만 쓰고(미래 열 없음) 읽는 표가 `asset`·`asset_position`·`asset_month_attention`·`month_block` 4개뿐이며, 14 검증이 표 OID와 사용자 함수 의존(0개)까지 고정한다. 보드용 올해 제외 뷰 `stat_peak`은 피드 입력이 아니고, 앞 창(미래)을 읽는 `stat_fwd`·`stat_obs`·`stat_board`는 피드 세션에 생기지 않으며(다음 블록 차단 테스트에 포함), 템플릿 변수에도 보드 값을 넣지 않는다. **완료(P0-18):** 생성은 `db/24_turn_feed_def.sql`의 제한 입력(`tf_input` → `tf_generate` → `tf_append`)에서 수행하고, `db/23_turn_advance_def.sql`의 스냅샷 뒤·대사 앞에서 같은 트랜잭션으로 저장한다(대사 17개 규칙에는 넣지 않고, Phase 0 API는 생성·조회하지 않는다). 소유자 결정에 따라 관심 지수 값은 저장된 역사값을 사용하고, 연속·지난달 비교는 시즌에서 실제 지나온 `turn_price` 순서로 계산한다. 규칙 버전 `p0-18:v2`의 정책값은 다음과 같다. 관심 등급은 지수가 있는 대상 중 상위 10%(동률 포함) = 강도 3, 상위 절반 = 2, 나머지 = 1, 지수 NULL = 강도 NULL(선택 가중치는 등급과 같은 정수, NULL = 1)로 정한다. 같은 턴에는 후보를 한 바퀴 다 쓴 뒤에만 재선택하며, Row count is 5–15; if no valid candidate exists the turn has 0 rows and still advances, and if only events exist the feed is those events (#77). `FEED_NO_CANDIDATE` is retired; a missing event template or more than 15 rows is `FEED_RENDER`. / 행 수는 5–15다. 유효한 후보가 없으면 그 턴은 0행이고 턴은 그대로 진행하며, 사건만 있으면 피드는 그 사건들이다(#77). `FEED_NO_CANDIDATE`는 퇴역했고, 사건 템플릿이 없거나 15행을 넘으면 `FEED_RENDER`다. ECHO는 직전 시즌 턴의 같은 종목·같은 방향 이야기와 꺾이지 않은 관심이 있을 때 사용한다. FADE의 "상위"는 직전 관심 순위 5위 이내다(순위는 지수가 있는 현재 풀 종목끼리 매기고, 동률은 같은 순위로 처리하며, NULL은 제외한다). 사건 카드와 같은 문장 틀의 소음 템플릿도 후보에 포함되므로 문장만으로 사건이 드러나지 않는다. 대상 표시는 같은 옷 소음이 GROUP, 사건이 NULL이므로 **MVP 화면에서는 사건 카드와 소음의 대상 칩을 같게 보여야 한다**(DTO에 대상 칩을 내면 다시 구별된다). 0–15행·재렌더·저장 = 재생성·다음 블록 차단(양성 대조군 포함)은 `db/24_turn_feed_check.sql`이 확인한다. 24는 관심 순위를 지역 조회로 구하고 있으므로 공유 정의(#47)로 바꿀 때 24 검증에 "24 순위 = 13 정본 순위" 대조를 함께 둔다. **Done (MVP-12, board):** the ranking board is computed on read by `antlab.ranking.RankingBoardCalculator` from an input that holds only facts of that turn (prices of turns ≤ n and the attention index of the turn's block); nothing is stored. Lists are cut at 5 rows, ties follow `market, ticker`, and the response gives attention rank and grade only. **완료(MVP-12, 랭킹 보드):** 랭킹 보드는 `antlab.ranking.RankingBoardCalculator`가 그 턴의 사실(n턴 이하의 가격과 그 턴 블록의 관심 지수)만 담은 입력에서 조회할 때 계산하며 저장하지 않는다. 목록은 5행에서 자르고 동률은 `market, ticker` 순이며, 응답에는 관심 순위와 등급만 나간다. **Done (MVP-12, alerts):** `NUDGE` rows are written by the turn advance after the feed rows; the turn result returns them in `alerts` and the others in `feed` (the only thing derived from `kind` during a season). **완료(MVP-12, 알림):** `NUDGE` 행은 턴 전환이 피드 행 뒤에 쓰고, 턴 결과는 이를 `alerts`로, 나머지를 `feed`로 돌려준다(시즌 중 `kind`에서 파생하는 것은 이 구분뿐이다). |
| P0-18·MVP DTO | 에이전트 펀드 매니저(PLAN §4.16)의 TurnView는 사람 화면 DTO를 만드는 **같은 조립 코드가 만든 출력**을 직렬화한다(컬럼을 따로 고르지 않는다) — 에이전트 전용 부분(메모리, 최근 자기 매매·사유, 직전 턴 거부 사유)은 그 뒤에 덧붙인다. 이 부분은 자기 기록과 `[노출]` 값으로만 만든다. `[복기 전용]`·`[내부]` 컬럼은 에이전트에게도 시즌 중에 내지 않는다. 음성 사례: 턴별 `return_kind`, n < 3 사건 범주, 현재 턴 이후 행이 TurnView에 없을 것. 노출 컬럼 표시(`[노출]`)를 바꾸면 사람 화면과 에이전트 입력이 함께 바뀐다. MVP-16: `TurnResultDto.macro` is built by the same assembler from the twelve axis and probability columns of the turn's month; `regime_label` and `indicator_z` are not in it. / MVP-16: `TurnResultDto.macro`는 같은 조립기가 그 턴의 달의 축·확률 열 12개로 만든다. `regime_label`과 `indicator_z`는 들어가지 않는다. Phase 0 API에서는 `TurnResultAssembler`(P0-35)가 그 조립 코드다 — 턴 전환 응답·턴 조회가 같은 `TurnResultDto`를 내고, 현재 팀은 `HoldingsDto`를 사용한다. |
| P0-19 전술 변경 | `formation_change`(before = 현재, after = 새 값) + `season.current_*` 갱신 → 같은 턴 주문에 `formation_change_id`(대사 규칙 16 — 변경·주문 모두 `created_at = clock_timestamp()`를 명시한다), 피드에서 시작한 주문은 `source = 'FEED'` + `turn_feed_id`(검증 규칙 S6). 매도 체결의 `realized_pnl`(D9), 전량 매도 시 `holding` 0·`lineup` 닫기(`end_turn = turn_no`). 매수는 `\ir db/21_team_buy_def.sql` 뒤 `pg_temp.order_buy`를 재사용하고(`FEED`·`ALERT`는 자기 `_def`에 확장 함수) — 단 `formation_change_id`는 항상 NULL이다. 따라서 같은 턴에 전술 변경이 있으면(`DIRECT` 포함) 시즌 잠금 아래에서 그 턴의 마지막 변경을 정해 `INSERT` 때 함께 넣도록 P0-19가 인자를 더하거나 자기 `_def`에 확장 함수를 둔다(사후 `UPDATE`로 채우지 않는다) — 0턴 주문은 P0-15만 만든다 **완료(P0-19):** `db/25_trade_formation_def.sql`(세션 임시 함수 — 공통 입구 `tr_open`·출발점 `tr_source`·시각 `tr_event_time`·`tr_last_change`, 쓰기 `trade_buy`·`trade_sell`·`formation_change`·`lineup_change`, 조회 `formation_costs`)·`db/25_trade_formation.sql`(5턴 뒤 시나리오: 변경 전 부분 매도 → 전술 변경 1회 → 변경 뒤 FEED 매수·전량 매도·추가 매수 → 포지션 변경)·`db/25_trade_formation_check.sql`·`db/25_trade_formation_drill.sql`. `order_buy`(21)는 0턴 팀 구성 전용이다 — 1턴 이후에 부르면 변경 연결이 빠져 규칙 16이 어긋나므로 쓰기 전에 `USE_TRADE_BUY`로 거부한다(P0-19 리뷰 R1). `trade_buy`가 21의 순수 계산(`buy_rate`·`buy_fee`·`buy_avg_price`·`buy_affordable`)을 재사용해 INSERT 때 `source`·`turn_feed_id`·`formation_change_id`를 함께 넣는다(사후 UPDATE 없음). 진입점은 0턴을 거부한다. 순서는 21과 같다. 인자 검사 → `season` 잠금 → 상태·턴 재검사 → `cash_account` 잠금 → 최신 원장 = 잔액 → 체결가·요율 → 출발점·잔액·보유·구간 검사 → 시각 확정(잠금 뒤 `clock_timestamp()`, 같은 시즌·턴의 앞선 주문·변경보다 늦지 않으면 쓰기 전에 `EVENT_TIME_CONFLICT`) → 쓰기다. 추가 오류 HINT: `USE_TRADE_BUY`(21 `order_buy`, 1턴 이후)·`INSUFFICIENT_HOLDING`·`INVALID_FEED_REFERENCE`·`INVALID_FORMATION`·`LINEUP_MISMATCH`·`EVENT_TIME_CONFLICT`(Java 매핑은 P0-36·37). 매도: 수수료 = `buy_fee`(매수와 같은 요율), `realized_pnl = ROUND((체결가 − 직전 평균단가) × 수량, 4)`, 부분 매도는 평균 유지, 전량 매도는 보유 행 0·0 + 열린 구간 `end_turn = t`, 원장 `SELL` → `FEE`. 같은 턴 매수 뒤 전량 매도는 길이 없는 구간 `[t, t)`을 남긴다. 전술 변경은 변경만 하고 주문하지 않아도 된다. 종목의 선언·수량은 자동으로 바꾸지 않는다. 같은 턴 여러 변경은 모두 기록되고 주문은 자기보다 앞선 마지막 변경에 묶인다(DIRECT 포함). 포지션 변경 `lineup_change`는 보유 종목의 구간을 닫고 연다. 변경 비용은 저장하지 않는다. `formation_costs`가 체결을 주문 단위로 먼저 합쳐 낸다. **검증 일반화:** 21·23 검증의 음성 사례는 포트폴리오에 대상이 있을 때만 돈다(없으면 "적용 불가" 정보 행 — 통과 수·커버리지 요구에서 뺌). 23 검증 범위 가드는 현재 턴의 주문뿐 아니라 현재 턴에 시작·끝난 라인업 구간도 범위 밖으로 본다. **하류 약속:** P0-20은 변경 비용을 `formation_change_id`에 연결된 체결의 비용 합으로 읽고 매도 `realized_pnl`에서 비용을 다시 빼지 않는다. P0-36 매도 골든은 부분·전량·재매수·추가 매수 뒤 매도·초과 매도·종료 뒤 매도·턴 전환 경합을, P0-37 전술 변경 골든은 SQL 25의 변경 1회와 변경 전후 주문을 SQL과 같은 순서로 재생해 비교한다. 같은 턴 여러 번·동일 시각·사슬 오류·변경 실패 롤백은 Java API 시험과 규칙 15·16 변이 시험(Java = SQL 대조)이 확인하고, 같은 턴 여러 변경의 SQL 드릴 재생 비교는 후속 과제다(`Clock.fixed` 금지 — 잠금 뒤 흐르는 시계). FEED/ALERT 성공 경로는 Phase 0 API 완료 조건에 넣지 않는다(API는 피드를 만들지 않는다). 단일 종목 비중 한도는 강제하지 않는다(6.5). **Java(P0-31·37):** 주문 API가 같은 턴의 마지막 변경(번호 `id` 최대 — 정상 쓰기에서는 시즌 잠금과 시각 가드 덕에 `tr_last_change`의 시각 내림차순과 같은 결과다)을 `formation_change_id`로 INSERT 때 넣고, `EVENT_TIME_CONFLICT`(409)로 같은 턴의 앞선 이벤트와 시각이 같거나 거꾸로인 쓰기를 막는다. `FEED` 출발점은 MVP다. **Java(P0-37):** 전술 변경 API가 `formation_change` INSERT와 `season.current_*` 갱신을 한 트랜잭션으로 처리하고, 전술 변경·라인업 변경을 재생하여 변경 이력·주문별 변경 연결·변경 비용을 SQL 25와 비교한다(주문의 변경 연결은 (턴, 변경 순번) 논리 키). 피드 출발점 차이는 MVP까지 별도 제외·단언한다. **Java(P0-36):** 매도 API가 같은 주문 서비스에서 `trade_sell`과 같은 순서·같은 오류 코드(`INSUFFICIENT_HOLDING` 422)로 체결하고 25 재생 골든으로 `execution`·`cash_ledger`·`holding`·`cash_account` 차이 0건을 보인다(전술 변경·라인업 변경 열 제외는 P0-37에서 풀렸고, 피드 출발점 열만 MVP까지 비교 제외) |
| P0-20 성적 집계 | 비중은 `turn`의 포지션별 평가액 ÷ `total_value`(D24). 포메이션 준수의 기준은 "턴 시작 시점 포메이션" = 그 턴 번호보다 작은 `turn_no`의 마지막 변경 after(없으면 시작 값, PLAN §6.2). 위험 준수는 `turn.drawdown` vs `season.risk_limit`, 변경 비용은 `formation_change_id` 묶음의 수수료 합, 독려 반응은 `orders.source IN ('RANKING','FEED','ALERT')`. **완료(D38):** 파일은 `db/26_season_report_def.sql`(세션 임시 함수 — `sr_report`·`sr_turns`·`sr_season_positions`·`sr_players`·`sr_change_costs`와 내부 보조), `db/26_season_report.sql`(출력, 읽기 전용), `db/26_season_report_check.sql`(독립 계산·변이·거부 사례·사후 정보 배제)이다. `db/12_calc_position_def.sql`에는 함수 3개만 덧붙였다. **함수 계약:** `pg_temp.sr_report(p_season_id bigint)` → 정확히 1행 38열(열 이름이 P0-38 DTO 필드와 1:1 — 시즌 상태 2개(상태·확정 여부)·보고 턴 2개(보고 턴·경로 길이)·보류 주문/변경·초기 자금·최종 평가액·수익률·월 변동성·최대 낙폭·기준선 3개·위험 준수 3개(한도·위반 턴 수·위반 깊이)·최대 단일 종목 비중·매매 대금·회전율·포메이션 준수 2개(선언 기준·시즌 실측 기준)·역할 수행 3개·독려 비중 2개·수수료 4개·전술 변경 3개·대사 4개), 금액은 원 단위 정수값, 비율은 소수 8자리(−0.2 = −20%), `STABLE`, 오류는 `P0001` + HINT `INVALID_ARGUMENT`·`SEASON_NOT_FOUND`·`REPORT_NO_TURN`·`REPORT_INCONSISTENT`·`REPORT_NO_BENCHMARK`(P0-38 서비스는 `SEASON_NOT_FINISHED` 409로 먼저 거른다). 출력에 날짜·블록 번호·경로 값이 없다(날짜 공개는 P0-39). 골든 하네스는 정의 파일 하나를 `-f`로 읽어 `COPY (SELECT * FROM pg_temp.sr_report(<id>)) TO STDOUT`로 CSV를 얻는다. 10턴 손 경로의 시장 시리즈는 빠진 달이 2개라 시즌 실측이 모두 판정 불능이고 `role_fit`은 NULL이다 — 양성 사례는 합성 시리즈·변이 검증이 맡는다. **P0-38 구현:** `GET /api/v1/seasons/{id}/report`가 38열과 1:1인 `SeasonReportDto`를 끝난 시즌에만 낸다(409 `SEASON_NOT_FINISHED`). Java가 같은 정의를 계산하고 26을 골든으로 연습 시즌·Java 시즌·API 셋을 대조한다. 독려 3열은 피드 출발점 차이로 SQL↔Java 비교에서 빼고 반대쪽을 단언하며, 출발점을 바꾼 Java 시즌에서 26과 다시 대조한다. 시즌 풀은 `asset_position(base_date)`이고 0턴 가격 종목과 다르면 500이다. |
| AG-03 (subscription routes) | `agent.owner_member_id` (API field `ownerMemberId`) is what the device compares with the subscription holder. When members other than the owner can own agents (M4 and later), registration of `CLAUDE_CLI` / `CODEX_CLI` agents must be rejected for any owner other than the configured subscription owner. / 구독 경로(AG-03): 기기는 API의 `ownerMemberId`를 구독 보유 회원과 비교한다. 소유자 아닌 회원도 에이전트를 가질 수 있게 되면(M4 이후) 설정된 구독 소유자가 아닌 소유자의 `CLAUDE_CLI`·`CODEX_CLI` 에이전트 등록을 거부해야 한다. |
| Phase 0 API (P0-22–P0-40, 2026-11-09) | 스키마는 바뀌지 않는다(22개 테이블 그대로 — 스키마 정본이 P0-23부터 Flyway `V1`–`V3` = `db/01`–`03`의 `[스키마]` 구간이고 동일성 시험이 둘을 묶는다). 아래 MVP 행에서 앞당겨지는 약속과 이후 기능이 사용하는 내용: ① **P0-28** — 엔티티: 불변 `season_path`·`turn`·`turn_price`·`formation_change`·`turn_feed`·`reconciliation_log`·`execution`·`cash_ledger`, 가변 `member`·`season`·`cash_account`·`holding`·`lineup`(복합 FK는 `Long` id 컬럼 그대로 매핑 — D29), `orders`는 불변으로 정했다(P0-28, 2026-11-10 — 접수와 체결이 한 번이고 INSERT 때 `formation_change_id`까지 정해지므로. EXT 지정가가 오면 다시 본다) — 그래서 불변 9개·가변 5개이고 `AppendOnlyEntityTest`·`ImmutableEntityTest`가 목록을 정확히 고정한다. `turn_feed`는 엔티티만 있고 리포지토리는 MVP. ② **P0-27·P0-30·P0-35·P0-39** — 응답 DTO 필드는 5절·6절·7절의 `[노출]` 컬럼 부분집합이고 `[복기 전용]`(`season_path.month_block_id` 등)·`[내부]`는 시즌 중 0건이다(시험 유틸은 P0-27이 만들고 이후 행이 재사용, DB `COMMENT`의 태그를 읽어 대조). `[복기 전용]` 컬럼을 읽는 메서드는 이름이 `findRevealed…`로 시작하고 `FINISHED` 시즌에만 쓰인다(P0-39). P0-39 is done: the review reads these values only through the two projections `SeasonPathRepository.findRevealedMonths`·`findRevealedEvents`, and the seed, engine version and data snapshot date keep the `[내부]` tag but go out in the review response only (SPRING_JPA §4.6). P0-39 완료 — 복기는 `SeasonPathRepository.findRevealedMonths`·`findRevealedEvents` 두 투영으로만 이 값을 읽고, 시드·엔진 버전·데이터 스냅샷 날짜는 태그를 `[내부]`로 둔 채 복기 응답에만 싣는다(SPRING_JPA §4.6). ③ **P0-32(완료)·P0-33(완료)·P0-34(완료)** — P0-32: 수동 15개 규칙을 22의 기계적 치환 사본 네이티브 쿼리로 옮겨 `recon_rules`와 같은 결과(복사 동일성 시험·골든·깨뜨린 사례)이고, 기록기는 15/17 묶음을 받아 한 번호 공간으로 `attempt_no`를 배정하며 규칙 11·19는 P0-33이 더했다. `ReconciliationService`가 7.5 규칙 1–19를 네이티브 쿼리로 옮기고(골든 기대값은 문서 문장이 아니라 같은 DB에서 `db/22`의 `recon_rules`가 낸 실제 결과다), `TurnFacade`(P0-34)가 롤백 뒤 새 트랜잭션에 17개 묶음을 위 P0-17 행의 `attempt_no` 규칙으로 기록한다. P0-33 완료 — 17개 = `recon_rules_turn`, 골든 23 × 10 차이 0. 일치한 전환의 17행 기록까지 한다. P0-34 완료 — 롤백 뒤 새 트랜잭션 17행, 23505 재시도(Facade 경로), 드릴 골든 차이 0. ④ **P0-30** — 판정 불능 종목은 시즌 차단(P0-10 행 ①). ⑤ **P0-34·P0-37** — 시험의 `Clock`은 흐르는 시계이고 `Clock.fixed`는 금지(규칙 16). ⑥ **P0-35** — TurnView는 사람 DTO를 만드는 같은 조립 코드(P0-18·MVP DTO 행). 시즌 길이는 이 API에서 12·24·60(Q9의 60/120 중 120은 전체 적재 뒤 MVP), "진행 중 최대 3개"는 P0-30 서비스 검증이다. 소음 피드(`turn_feed`)는 MVP-11부터 이 API가 생성·조회한다. / The API generates and reads `turn_feed` from MVP-11. ⑦ **P0-29(완료)** — 스키마 변화 없음. Java 단순 부트스트랩 `engine_version = p0-boot6-v1`: 블록 길이 6 고정, 블록은 1월·7월 시작(S4 엄격 — ±1개월 허용 없음), 후보는 시작 달부터 6개월이 모두 있는 달이며, 중간에 끊긴 달은 자동으로 제외한다. 시즌 안 같은 달 재사용 0, 블록 경계가 역사 그대로 이어지는 것 금지, 재생 범위는 2007-01 이상·기준일 해 1월 앞(S1). 허용 길이 12·24·60 — 60 초과나 데이터 부족은 `PATH_TOO_LONG`(422), 목록에 없는 짧은 길이는 `INVALID_ARGUMENT`(400). 난수는 SplitMix64(정수 연산만). 재현성은 `month_start`(달) 기준이고 `month_block.id`로 비교하지 않는다. 고정 벡터 `src/test/resources/engine/p0-boot6-v1_vectors.csv`가 M2 Python 병행 대사의 기준이다. 시드·경로 생성과 `season`·`season_path` 적재는 P0-30 ⑧ **P0-30(완료)** — 스키마 변화 없음. `POST /api/v1/seasons` 한 트랜잭션: `member`(고정 회원, 없으면 만들고 있으면 행 잠금) → 진행 중(`status <> FINISHED`) 3개 검사 → 풀 준비(0건 `POOL_NOT_LOADED`, 판정 NULL `POOL_NOT_JUDGED` — Java는 이 둘만 보고 H1 환율 전제·판정 창 끝은 적재 단계 검증 `10`·`12`가 본다) → 시드·경로(`season` INSERT 전) → `season`(8개 설정 컬럼 명시) → `season_path` → `cash_account` + `DEPOSIT` 원장 → 0턴 `turn_price`(풀 전체, `MoneyMath.initialPrice`). `season.base_date`는 `antlab.pool.base-date`다(풀과 시즌 기준일이 갈라지지 않게). 같은 설정·경로·시드로 `db/20`과 행 단위로 같고 `db/20_season_start_check.sql`이 API가 만든 DB에서 그대로 통과한다(골든). 락 순서 member → season → cash_account(SPRING_JPA §5.1) |
| SEC (SEC-01–SEC-06, v0.1) | **SEC-02 (signup):** inserts `member` through `new Member(...)` (role `USER`); a duplicate email is detected by the unique violation on `uq_member_email` (SQLSTATE 23505 + constraint name, not message text) → 409 `EMAIL_TAKEN`; the stored password is the `DelegatingPasswordEncoder` output (`{bcrypt}…`, 68 chars ≤ 255). **SEC-03 (login, refresh, logout):** login inserts a root (`parent_id` NULL, new `UUID`). Every write to a family (refresh, reuse handling, logout) first locks that family's root row (`WHERE family_id = ? AND parent_id IS NULL`, `PESSIMISTIC_WRITE`; exactly one per family by `uq_refresh_token_family_root`) and only then reads the presented row — locking the presented row alone does not serialise a refresh of the live token against a replay of an older token of the same family. Refresh: look up the presented hash (not found → 401, no write), lock the family root, re-read the presented row, then decide in this order: revoked with `ROTATED` → revoke the family's live token with `REUSE_DETECTED` and answer 401, even if the presented token has expired; revoked otherwise → 401; expired → 401 with no write; live → `revoke(ROTATED)`, **`flush()`**, insert the child (same member and family). The `REUSE_DETECTED` revoke must commit: the service returns the outcome and the 401 is produced after the transaction commits (a domain exception would roll it back, SPRING_JPA §5.1). Logout takes the same family lock and revokes the live token with `LOGOUT`. SEC-03 done criteria include: a two-connection race (refresh of the live token vs. replay of its rotated parent, both orders — afterwards the family has no live token), a replay of an expired rotated token, a read from a separate transaction showing the `REUSE_DETECTED` revoke committed after the 401, and a fixed raw value → `token_hash` vector. `expires_at` and all times come from the `Clock` bean and tests use `ScriptedClock`, not `Clock.fixed` (§9 Phase 0 API ⑤). The fixed member's `'!'` password yields the same 401 as a wrong password (confirmed in SEC-03). `RefreshTokenRepository` follows the mutable shape (`Repository`, `save`, `findById`, queries; no delete); `SeasonAccountCleaner` deletes a member's tokens before the member; SEC-03 chose a sliding lifetime: each child gets the full refresh lifetime from its rotation time. Logout uses the same decision order: a presented `ROTATED` token revokes the live token with `REUSE_DETECTED`, otherwise the live token (also when expired) is revoked with `LOGOUT`; logout always answers 204. A revoke time is never earlier than the revoked token's `created_at` (the request clock can precede a token a concurrent request just issued, `ck_refresh_token_revoked_at`). **SEC-04 (authorization):** `member.role` in the DB is the source of truth; if it goes into the access token, a change applies at the next refresh (≤ 15 min); in v0.1 a member becomes `ADMIN` only by a documented manual SQL update in `local` (no API). SEC-04 reads the role from the token's `role` claim (`ROLE_USER`/`ROLE_ADMIN`) and authorizes with URL rules: anonymous → 401, `USER` on a dev path → 403. The SQL is `UPDATE member SET role = 'ADMIN' WHERE lower(email) = lower('<email>')`, then log in again. **SEC-05 (fixed member removal):** `JwtCurrentMember` is the only current member in every profile (token `sub` = `member.id`; a missing row → 401). No migration deletes the old fixed member row (`player@example.invalid`, password `'!'`; its seasons hold it via RESTRICT FKs); it stays as data that cannot log in, and its seasons are no longer reachable from the API. Tests use a committed default member with the same email per test context. The local manual reconciliation stays owner-checked: an `ADMIN` reconciles only their own seasons. **SEC-06:** an E2E over a real port runs signup → login → full season → refresh → logout → refresh 401 with real tokens and cookies; no schema change. **AG-02:** adds `member.kind` by `ALTER TABLE` in V5+ with default `'HUMAN'`, plus `ck_member_kind_role`; agent members never get refresh tokens (enforced by the token service — cross-table). **Lock order:** any flow that locks both locks `member` before `refresh_token`, and inside `refresh_token` the family root before any other row (extends SPRING_JPA §5.1 member → season → cash_account). **OPS:** cleanup of expired/revoked families may delete a whole family with one `DELETE … WHERE family_id = …` (SEC-01 measured a three-token chain: 3 rows deleted, no 23503; re-measure on long chains and under concurrent refreshes) — the cleanup locks the family root `FOR UPDATE` first and deletes only families without a live token, so it cannot deadlock with a refresh or logout that holds the root; optional HMAC pepper for `token_hash`. / **SEC-02(가입):** `new Member(...)`로 `member`를 넣고(역할 `USER`), 이메일 중복은 `uq_member_email` 유일 위반(SQLSTATE 23505 + 제약 이름, 메시지 문구 아님)으로 잡아 409 `EMAIL_TAKEN`을 낸다. 저장 비밀번호는 `DelegatingPasswordEncoder` 출력(`{bcrypt}…`, 68자 ≤ 255)이다. **SEC-03(로그인·갱신·로그아웃):** 로그인은 뿌리(`parent_id` NULL, 새 `UUID`)를 넣는다. 묶음에 쓰는 모든 흐름(갱신·재사용 처리·로그아웃)은 먼저 그 묶음의 뿌리 행(`WHERE family_id = ? AND parent_id IS NULL`, `PESSIMISTIC_WRITE`, `uq_refresh_token_family_root`로 묶음마다 정확히 하나)을 잠그고 그다음에 제시된 행을 읽는다 — 제시된 행만 잠그면 살아 있는 토큰의 갱신과 같은 묶음의 이전 토큰 재사용이 직렬화되지 않는다. 갱신: 제시된 해시를 찾고(없으면 쓰기 없이 401) 묶음 뿌리를 잠근 뒤 제시된 행을 다시 읽어 이 순서로 정한다: `ROTATED`로 폐기됨 → 제시된 토큰이 만료됐어도 묶음의 살아 있는 토큰을 `REUSE_DETECTED`로 폐기하고 401; 그 밖의 폐기 → 401; 만료 → 쓰기 없이 401; 살아 있음 → `revoke(ROTATED)`, **`flush()`**, 자식 INSERT(같은 회원·같은 묶음). `REUSE_DETECTED` 폐기는 커밋되어야 한다: 서비스는 결과를 돌려주고 401은 트랜잭션이 커밋된 뒤 만든다(도메인 예외를 던지면 폐기가 롤백된다, SPRING_JPA §5.1). 로그아웃도 같은 묶음 잠금을 얻고 살아 있는 토큰을 `LOGOUT`으로 폐기한다. SEC-03 완료 조건: 두 연결 경합 시험(살아 있는 토큰의 갱신 대 그 부모 토큰의 재사용, 두 순서 모두 — 끝나면 묶음에 살아 있는 토큰이 없다), 만료된 회전 토큰의 재사용 사례, 401 뒤 별도 트랜잭션에서 `REUSE_DETECTED` 폐기가 커밋됐음을 읽는 시험, 고정 원본 값 → `token_hash` 벡터. `expires_at` 등 시각은 `Clock` 빈에서 오고 시험은 `Clock.fixed`가 아니라 `ScriptedClock`을 쓴다(9절 Phase 0 API ⑤). 고정 회원의 비밀번호 `'!'`는 틀린 비밀번호와 같은 401이다(SEC-03에서 확인함). `RefreshTokenRepository`는 가변 모양(`Repository`, `save`, `findById`, 질의, 삭제 없음)을 따르고, `SeasonAccountCleaner`는 회원보다 먼저 그 회원의 토큰을 지운다. SEC-03은 수명을 회전마다 늘린다: 자식은 회전한 시각부터 갱신 토큰 수명 전체를 받는다. 로그아웃도 같은 판정 순서를 쓴다: 제시된 토큰이 `ROTATED`면 살아 있는 토큰을 `REUSE_DETECTED`로, 아니면 살아 있는 토큰(만료됐어도)을 `LOGOUT`으로 폐기하고 언제나 204로 답한다. 폐기 시각은 폐기하는 토큰의 `created_at`보다 앞서지 않는다(요청이 읽은 시계가 동시 요청이 방금 발급한 토큰보다 앞설 수 있다, `ck_refresh_token_revoked_at`). **SEC-04(인가):** DB의 `member.role`이 정본이고, 접근 토큰에 넣으면 변경은 다음 갱신(≤ 15분)에 반영된다. v0.1에서 `ADMIN`은 `local`의 문서화된 수동 SQL로만 된다(API 없음). SEC-04는 토큰의 `role` 클레임(`ROLE_USER`/`ROLE_ADMIN`)으로 역할을 읽고 URL 규칙으로 허가한다: 익명은 401, 개발 경로의 `USER`는 403. SQL은 `UPDATE member SET role = 'ADMIN' WHERE lower(email) = lower('<email>')`이고, 그 뒤 다시 로그인한다. **SEC-05(고정 회원 제거):** 모든 프로필에서 현재 회원은 `JwtCurrentMember` 하나다(토큰 `sub` = `member.id`, 행이 없으면 401). 어떤 마이그레이션도 예전 고정 회원 행(`player@example.invalid`, 비밀번호 `'!'`)을 지우지 않는다(시즌이 RESTRICT FK로 잡고 있다). 로그인할 수 없는 데이터로 남고, 그 시즌은 API로 더는 닿지 않는다. 시험은 시험 문맥마다 같은 이메일의 기본 회원 행을 커밋해 쓴다. 로컬 수동 대사는 소유자 검사를 그대로 둔다: `ADMIN`도 자기 시즌만 대사한다. **SEC-06:** 실제 포트 E2E가 진짜 토큰과 쿠키로 가입 → 로그인 → 한 시즌 → 갱신 → 로그아웃 → 갱신 401을 확인한다. 스키마 변경 없음. **AG-02:** V5 이후 `ALTER TABLE`로 `member.kind`(기본값 `'HUMAN'`)와 `ck_member_kind_role`을 더하고, 에이전트 회원은 갱신 토큰을 받지 않는다(토큰 서비스가 지킨다 — 테이블 간 규칙). **락 순서:** 둘 다 잠그는 흐름은 `member`를 `refresh_token`보다 먼저 잠그고, `refresh_token` 안에서는 묶음 뿌리를 다른 행보다 먼저 잠근다(SPRING_JPA §5.1의 member → season → cash_account를 늘린다). **OPS:** 만료·폐기된 묶음 정리는 `DELETE … WHERE family_id = …` 한 문장으로 묶음을 통째로 지울 수 있다(SEC-01이 토큰 셋짜리 사슬로 측정: 3행 삭제, 23503 없음. 긴 사슬과 동시 갱신 중에는 다시 측정) — 정리도 먼저 묶음 뿌리를 `FOR UPDATE`로 잠그고 살아 있는 토큰이 없는 묶음만 지워서, 뿌리를 쥔 갱신·로그아웃과 교착하지 않는다. `token_hash`의 HMAC pepper는 선택. |
| MVP | 엔티티 분류(불변/가변, P0-28에서 불변 9·가변 5로 확정)·`[복기 전용]`/`[내부]` DTO 규칙·복합 FK 매핑·`orders`의 `@Immutable` 여부는 2026-11-09에 위의 "Phase 0 API" 행으로 앞당겨졌다(EXT 지정가가 오면 `orders` 상태가 바뀌므로 그때 다시 본다). MVP에서: `turn_feed` 쪽 DTO 테스트로 공개 필드 조합(대상 NULL 여부 포함)으로 `EVENT`를 판별할 수 없는지 확인한다. 확장 구간(PLAN §4.7)에서 실제 이력이 없는 달(상장 전, 또는 상장 뒤라도 출처에 시세가 없는 달)은 대체 수익률을 쓴다 — 개별 주식은 같은 시장의 대표 지수, ETF는 추종 지수가 먼저이고 없을 때 대표 지수다(PLAN §4.7). 그래서 MVP Flyway에서 함께 고친다: `ck_asset_proxy_etf`와 `proxy_index_name`의 뜻(개별 주식도 대체 지수명을 가지고, 추종 지수가 없는 ETF는 대표 지수 이름을 가짐), 검증 규칙 H7의 '개별 주식은 전부 `ACTUAL`'과 'ETF 상장 후는 `ACTUAL`'(확장 구간의 시세 없는 달은 예외), `PROXY_INDEX`의 뜻(상장 전 달뿐 아니라 확장 구간의 시세 없는 달도, 추종 지수 또는 대표 지수의 수익률 — 보수/12 차감은 지수로 채운 ETF 달만, PLAN §4.6), 재생 범위 조건(검증 규칙 S1)의 시작. `return_kind` 값 목록은 그대로다. **Done (MVP-03 B):** Flyway `V17__drop_asset_proxy_etf.sql` drops `ck_asset_proxy_etf` (rows untouched; `FlywayV17UpgradeTest`); `proxy_index_name` may be set on any asset that has proxy months, H7 is the per-month rule (no actual return only: listing month and earlier, a month with no close, the month after it; stocks ACTUAL from 2007-01; fee/12 on ETF proxy months only; the listing-month rule stays the Phase 0 sample case) and S1 reads the replay start from `antlab.history.replay-start`, which MVP-06 B implements. `db/01` and `db/10` stay as Phase 0 records. / **완료(MVP-03 B):** Flyway `V17__drop_asset_proxy_etf.sql`이 `ck_asset_proxy_etf`를 지운다(행은 그대로, `FlywayV17UpgradeTest`). `proxy_index_name`은 대체 달이 있는 모든 종목이 가질 수 있고, H7은 달 단위 규칙을 따르며(실제 수익률이 없을 때만 `PROXY_INDEX`: 상장월과 그 이전, 종가 없는 달, 그 다음 달. 2007-01 이후 주식은 `ACTUAL`, 보수/12는 ETF 대체 달만. 상장월 규칙은 Phase 0 표본의 경우로 남는다), S1의 재생 시작은 `antlab.history.replay-start`에서 읽는다(MVP-06 B가 구현). `db/01`·`db/10`은 Phase 0 기록이라 그대로 둔다. 5.3·5.5의 나머지 정의는 Phase 0 표본(2007-01부터) 기준이라 그대로 둔다. 관심 지수는 Java 계산기가 같은 규칙(5.3 확정 공식, 상수 5개)을 `BigDecimal`로 구현하고 Phase 0 SQL 결과를 골든으로 병행 대사한다(8자리 일치). 확장 구간(1997–2006)을 적재하면 2007년 구간 시작 달들의 값이 바뀌어 `db/13_calc_attention.sql`의 값 비교가 멈추므로 전체를 새로 계산한다. 창이 12개월 미만인 달은 준비 구간으로 재생에서 뺀다. DTO는 순위·등급만 내고 8자리 정밀값을 내지 않는다. 통계 보드 API는 `db/14_stats_calendar_def.sql`의 `stat_board`와 같은 정의(Java/MyBatis 읽기 쿼리)를 구현하고 Phase 0 SQL 결과를 골든으로 소수 8자리까지 대사한다. n 규칙은 서버에서 적용하고 n 필터 전 값·관측값(`stat_obs`)은 API에 내지 않는다. 확장 구간 적재 뒤 n이 바뀌므로 보드는 데이터 스냅샷 단위로 캐시한다. **Done (MVP-09):** `antlab.history.AttentionCalculator` implements the 5.3 formula with the five constants in `AttentionRules` (pinned to `db/13_calc_attention_def.sql`). Mean, sample standard deviation and division follow PostgreSQL `numeric` scales in `MoneyMath`, and every `asset_month_attention` row equals `db/13` exactly on the local sample (`AttentionCalculatorGoldenTest`) and on a synthetic history in CI (`AttentionCalculatorSqlParityTest`). The calculator writes nothing; the writers are MVP-06 and M1-09, and the SQL stays the reference until then. / **완료(MVP-09):** `antlab.history.AttentionCalculator`가 5.3 확정 공식을 상수 5개(`AttentionRules`, `db/13_calc_attention_def.sql`과 대조)로 구현한다. 평균·표본 표준편차·나눗셈은 `MoneyMath`에서 PostgreSQL `numeric` 자릿수 규칙을 따르고, 모든 `asset_month_attention` 행이 로컬 표본(`AttentionCalculatorGoldenTest`)과 CI의 합성 이력(`AttentionCalculatorSqlParityTest`)에서 `db/13`과 정확히 같다. 계산기는 아무것도 쓰지 않는다. 쓰는 쪽은 MVP-06·M1-09이고 그때까지 SQL이 정본이다. / **Done (MVP-10):** `antlab.scoring.BaseDatePositionCalculator` builds the D35 window, the 50/50 market series over every month block in the window and the FX-joined KRW returns from the history tables, stops on a missing in-window FX or proxy return, and reuses `PositionMeter` for the metrics, ranking and `pos_classify`. The eight judgement columns, and the reason for unjudgeable rows, equal `db/12` for every `asset_position` row (`BaseDatePositionGoldenTest`, `BaseDatePositionSqlParityTest`). The market proxies stay `069500`/`SPY` until the swap in promise ④ of the P0-10 row is scheduled. / **완료(MVP-10):** `antlab.scoring.BaseDatePositionCalculator`가 역사 테이블에서 D35 창, 창 안 모든 월 블록의 50/50 시장 수익률, 환율을 결합한 원화 수익률을 만들고, 창 안 환율·대용 수익률이 없으면 멈추며, 지표·순위·`pos_classify`는 `PositionMeter`를 재사용한다. 판정 8컬럼과 판정 불능 사유가 모든 `asset_position` 행에서 `db/12`와 같다(`BaseDatePositionGoldenTest`·`BaseDatePositionSqlParityTest`). 시장 대용은 P0-10 행 약속 ④의 교체가 잡힐 때까지 `069500`·`SPY`다. **Done (MVP-15):** `ck_season_status` gains `HALTED`; failed attempts are counted per pending turn from `reconciliation_log`; the halt is written in the after-rollback record transaction (`ReconciliationFailureRecorder`). / **완료(MVP-15):** `ck_season_status`에 `HALTED`를 더했다. 실패 시도는 대기 중인 턴마다 `reconciliation_log`에서 세고, 정지는 롤백 뒤 기록 트랜잭션(`ReconciliationFailureRecorder`)에서 쓴다. **Done (MVP-11):** the turn advance stores `turn_feed` from `antlab.feed.FeedGenerator` (`p0-18:v2`, equal to `db/24` on a synthetic season in CI and on the practice season), and `GET`/`POST …/turns` return `feed` items `{turnNo, seq, assetId, body}` only; `FeedSameClothesTest` and `FeedItemDtoExposureTest` show an event card cannot be told from noise by public fields. / **완료(MVP-11):** 턴 전환이 `antlab.feed.FeedGenerator`(`p0-18:v2`, CI 합성 시즌과 연습 시즌에서 `db/24`와 같음)로 `turn_feed`를 저장하고, `GET`·`POST …/turns`는 `feed` 항목 `{turnNo, seq, assetId, body}`만 낸다. `FeedSameClothesTest`·`FeedItemDtoExposureTest`가 공개 필드로 사건 카드와 소음을 가를 수 없음을 보인다. |
| M1-06 · M1-09 · M1-10 · MVP-20 · M2-08 | M1-06 writes only through `JdbcTemplate` with change-only vintage inserts and never UPDATE/DELETE on `asset_daily_price`; M1-09 reads with the as-of rule and refetches an asset's history when a revision appears on an adjusted series; M1-10 adds `SCHEDULED` runs and the metric; MVP-20 revokes UPDATE/DELETE on `asset_daily_price` from `antlab_app`; M2-08 grants `antlab_engine` SELECT when it needs collected data. The as-of read selects `[복기 전용]` columns, so it is added as a `findRevealed…` method with its first consumer and needs the reveal-caller list of `RevealedRepositoryNamingTest` settled first. / M1-06은 `JdbcTemplate`으로 값이 바뀐 빈티지만 추가하고 `asset_daily_price`에 UPDATE·DELETE를 하지 않는다. M1-09는 시점 기준 규칙으로 읽고, 수정주가 계열에 정정이 생긴 종목은 이력을 다시 받는다. M1-10은 `SCHEDULED` 실행과 지표를 더한다. MVP-20은 `antlab_app`의 `asset_daily_price` UPDATE·DELETE 권한을 거둔다. M2-08은 수집 데이터가 필요할 때 `antlab_engine`에 SELECT를 준다. 시점 기준 읽기는 `[복기 전용]` 열을 고르므로 첫 소비자와 함께 `findRevealed…` 메서드로 더하며, `RevealedRepositoryNamingTest`의 호출 허용 목록을 먼저 정해야 한다. MVP-20 done: `antlab_app` has SELECT/INSERT only on `asset_daily_price` (and on every append-only table), no DELETE anywhere (`AppPrivilegeMatrixTest`). / MVP-20 완료: `antlab_app`은 `asset_daily_price`(와 모든 추가 전용 테이블)에 SELECT·INSERT만 있고 어디에도 DELETE가 없다(`AppPrivilegeMatrixTest`). |
| M1-07 · M1-08 · M2-08 D | M1-07 writes `series` and `series_observation` only through `JdbcTemplate`, never UPDATE/DELETE, in the two modes of D48; M1-08 reuses `SeriesObservationWriter` and `SeriesCatalog` for ECOS (`available_on` = month end + the lag, latest-value mode, a revision no earlier than the day it was stored: D49, C13) and adds its seven rows to `series-catalog.csv`; M2-08 PR D reads the tables as `RawObservation` (`realtime_start` or `available_on` → `published_on`; NULL → the publication floor for vintage 1, and for a latest-value vintage n >= 2 the later of the floor and the day of `observed_at`, the as-of rule of 10.6.2) and needs `antlab_engine` SELECT on both tables in the engine role script (`db/roles/antlab_engine.sql`). The first reader adds the JPA entities and the as-of read as a `findRevealed…` method. / M1-07은 `series`와 `series_observation`을 `JdbcTemplate`으로만 쓰고 UPDATE·DELETE를 하지 않으며 D48의 두 방식을 따른다. M1-08은 ECOS에 `SeriesObservationWriter`와 `SeriesCatalog`를 다시 쓰고(`available_on` = 월말 + 시차, 최신 값 방식, 개정은 저장한 날보다 앞서지 않음: D49·C13) `series-catalog.csv`에 행 일곱 개를 더한다. M2-08 PR D는 두 표를 `RawObservation`으로 읽고(`realtime_start` 또는 `available_on` → `published_on`, NULL → 빈티지 1은 공표 하한, 최신 값 계열의 빈티지 2 이상은 공표 하한과 `observed_at` 날짜 중 늦은 날, 10.6.2의 시점 기준 규칙), 엔진 역할 스크립트(`db/roles/antlab_engine.sql`)에서 `antlab_engine`에 두 표의 SELECT를 받아야 한다. 첫 읽는 쪽이 JPA 엔티티와 시점 기준 읽기(`findRevealed…` 메서드)를 더한다. |
| MVP-18 · MVP-19 · AG-02 A5 · AG-06 · MVP-23 · M3-03 | MVP-18 PR B writes `season_score` and `rating_history` through the append-only repositories (INSERT only) and checks that a rating row's `member_id` is the score row's member and that `seq_no` is the member's counted seasons in finish order (11.5). MVP-19 fills `noise_score` from the new `score_version` `s63-v2` (rows stored as `s63-v1` are not rewritten); AG-02 A5 adds the `INVALID` value to `ck_season_score_rating_exclusion` in its own migration; AG-06 reads `process_score` (the S/L leaderboard is its own); MVP-23 shows `rating` only where `seq_no >= 3`; M3-03 re-fits the formula from `inputs`. `consistency_score` stays NULL until a follow-up feature owns per-turn projections. / MVP-18 PR B가 추가 전용 저장소로 `season_score`·`rating_history`를 INSERT만 하고, 레이팅 행의 `member_id`가 점수 행의 회원과 같은지, `seq_no`가 끝난 순서의 집계 시즌 수인지 확인한다(11.5). MVP-19는 새 `score_version` `s63-v2`부터 `noise_score`를 채우고(`s63-v1`로 저장한 행은 다시 쓰지 않는다), AG-02 A5는 자기 마이그레이션에서 `ck_season_score_rating_exclusion`에 `INVALID`를 더하며, AG-06은 `process_score`를 읽고(S/L 리더보드는 그쪽 몫), MVP-23은 `seq_no >= 3`일 때만 `rating`을 보이고, M3-03은 `inputs`로 공식을 다시 맞춘다. `consistency_score`는 시즌 중 턴별 예상 분포를 맡을 후속 기능이 생길 때까지 NULL이다. |
| MVP-18 · MVP-19 · AG-02 A5 · AG-06 · MVP-23 · M3-03 | MVP-18 PR B writes `season_score` and `rating_history` through the append-only repositories (INSERT only) and checks that a rating row's `member_id` is the score row's member and that `seq_no` is the member's counted seasons in finish order (11.5). MVP-19 fills `noise_score` from the new `score_version` `s63-v2` (rows stored as `s63-v1` are not rewritten); issue 447 scores `formation_score` on the season-measured deviation from `s63-v3` (rows stored as `s63-v1` or `s63-v2` are not rewritten); AG-02 A5 adds the `INVALID` value to `ck_season_score_rating_exclusion` in its own migration; AG-06 reads `process_score` (the S/L leaderboard is its own); MVP-23 shows `rating` only where `seq_no >= 3`; M3-03 re-fits the formula from `inputs`. `consistency_score` stays NULL until a follow-up feature owns per-turn projections. / MVP-18 PR B가 추가 전용 저장소로 `season_score`·`rating_history`를 INSERT만 하고, 레이팅 행의 `member_id`가 점수 행의 회원과 같은지, `seq_no`가 끝난 순서의 집계 시즌 수인지 확인한다(11.5). MVP-19는 새 `score_version` `s63-v2`부터 `noise_score`를 채우고(`s63-v1`로 저장한 행은 다시 쓰지 않는다), 이슈 447은 `s63-v3`부터 `formation_score`를 시즌 실측 이탈로 채점하며(`s63-v1`·`s63-v2` 행은 다시 쓰지 않는다), AG-02 A5는 자기 마이그레이션에서 `ck_season_score_rating_exclusion`에 `INVALID`를 더하며, AG-06은 `process_score`를 읽고(S/L 리더보드는 그쪽 몫), MVP-23은 `seq_no >= 3`일 때만 `rating`을 보이고, M3-03은 `inputs`로 공식을 다시 맞춘다. `consistency_score`는 시즌 중 턴별 예상 분포를 맡을 후속 기능이 생길 때까지 NULL이다. |
| MVP-16/18 점수·레이팅 | Rating excludes a season whose `notStarted` is true (`AbandonRules.notStarted`, one function); reaction scores ignore turns above `abandoned_turn_no` (auto turns still write `turn_feed` and nudges that nobody played). / 레이팅은 `notStarted`가 true인 시즌을 뺀다(`AbandonRules.notStarted`, 함수 하나). 반응 점수는 `abandoned_turn_no`보다 큰 턴을 무시한다(자동 턴도 `turn_feed`와 독려 알림을 쓰지만 아무도 하지 않은 턴이다). |
| M4 프로필 | The profile shows the count of not-started abandons, taken from the same derived value. / 프로필은 같은 계산값으로 미시작 포기 횟수를 보여 준다. |
| AG-02 A5 | The runner abandon route is a thin route over `SeasonAbandonService` (no member-kind refusal there). / 러너의 포기 경로는 `SeasonAbandonService` 위의 얇은 경로다(서비스에는 회원 종류 거절이 없다). |
| AG-04 (AG-05, AG-06, OBS) | AG-05 treats a league seed as an experienced seed for that agent (the agent has played that path once its season is in a league). AG-06 reads the `listMyAgents` counts (started, counted, void, unfinished abandon, failed turns) and the league table's `ownsAgentsHere` and decides their labels; the league table and agent list are owner-only. OBS may add league columns through read-only views in schema `obs`. Owner-only agent records may show these `[내부]` columns on purpose: `member.kind`, `agent_profile.persona_key` / `model_route` / `model_id` / `status`, `season_agent_config.persona_version` / `memory_version`, `persona_version.version`, `agent_call.outcome` (as a count). / AG-05는 리그 시드를 그 에이전트가 이미 겪은 시드로 다룬다(시즌이 리그에 들어가면 그 경로를 한 번 둔 것이다). AG-06은 `listMyAgents`의 집계(시작, 집계, 무효, 끝나지 않은 포기, 실패한 턴)와 리그 표의 `ownsAgentsHere`를 읽어 라벨을 정한다. 리그 표와 에이전트 목록은 소유자 전용이다. OBS는 `obs` 스키마의 읽기 전용 뷰로 리그 열을 더할 수 있다. 소유자 전용 에이전트 기록은 다음 `[내부]` 컬럼을 일부러 보일 수 있다: `member.kind`, `agent_profile.persona_key`·`model_route`·`model_id`·`status`, `season_agent_config.persona_version`·`memory_version`, `persona_version.version`, `agent_call.outcome`(횟수로만). |
| M2-06 예상 분포 | `projection` rows are written only by `ProjectionService` (one INSERT, no UPDATE, no DELETE): START from the turn-0 orders, their executions and the cash ledger (the opening deposit and the turn-0 order rows) priced at `turn_price(0)`; END from the holdings and cash of a `FINISHED` season priced at `turn_price(path_length)`. A concurrent second writer fails on `uq_projection_season_phase` and reads the stored row. The engine call is made outside any transaction. A response carries ratios turned to won once by `MoneyMath.scaleByMultiple`, and never `request`, the versions or the digest. MVP-18 reads the stored START row for its path percentile. / `projection` 행은 `ProjectionService`만 쓴다(INSERT 한 번, UPDATE·DELETE 없음): START는 0턴 주문·체결과 현금 원장(입금과 0턴 주문 행)을 `turn_price(0)`로 평가하고, END는 `FINISHED` 시즌의 보유·현금을 `turn_price(path_length)`로 평가한다. 동시에 쓰는 두 번째 요청은 `uq_projection_season_phase`에서 실패하고 저장된 행을 읽는다. 엔진 호출은 트랜잭션 밖에서 한다. 응답은 비율을 `MoneyMath.scaleByMultiple`로 한 번만 원화로 바꿔 싣고, `request`·버전·요약은 싣지 않는다. MVP-18은 경로 백분위에 저장된 START 행을 읽는다. |
| MVP-13 주문 출발점 | Java (MVP-13) checks S6 in `OrderService` before any write and answers `SOURCE_NOT_VISIBLE` (SQL: `INVALID_FEED_REFERENCE`). Java adds two rules SQL does not have: an item with an asset must match the order's asset, and `RANKING` needs the asset on that turn's board. Verification S6/S7 stays valid because every Java-written row is a subset of what S6 accepts. / Java(MVP-13)는 쓰기 전에 `OrderService`에서 S6을 검사하고 `SOURCE_NOT_VISIBLE`로 답한다(SQL은 `INVALID_FEED_REFERENCE`). SQL에 없는 규칙 둘을 더한다: 종목이 적힌 항목은 주문 종목과 같아야 하고, `RANKING`은 그 턴 순위판에 그 종목이 있어야 한다. Java가 쓴 행은 모두 S6이 받는 행의 부분집합이라 검증 S6·S7은 그대로 유효하다. `RANKING` is checked against the same board computation as the ranking endpoint, current turn only. / `RANKING`은 순위판 엔드포인트와 같은 계산으로, 현재 턴 것만 대조한다. |

## 10. Collected data / 수집 데이터

Raw observations from outside sources are stored append-only as vintages: a later fetch that returns a different value adds a row and never changes an earlier one, so any past state can be read back as of an instant. / 외부 출처의 원본 관측값은 빈티지로 추가만 한다: 나중에 받은 값이 다르면 행을 더하고 앞의 행은 바꾸지 않으므로, 과거 어느 시점의 상태든 그 시점 기준으로 다시 읽을 수 있다.

M1-05 (Flyway V5) adds two tables to the same `public` schema (D44): `job_run` (the collector run log) and `asset_daily_price` (raw daily closes). Both follow the common rules of 2. Real dates and prices are `[복기 전용]` and never reach a season response; only the derived month rows of M1-09 do. / M1-05(Flyway V5)는 같은 `public` 스키마(D44)에 테이블 둘을 더한다: `job_run`(수집 실행 기록)과 `asset_daily_price`(일별 종가 원본). 둘 다 2절의 공통 규칙을 따른다. 실제 날짜와 가격은 `[복기 전용]`이며 시즌 응답에 나가지 않는다. 나가는 것은 M1-09가 만드는 달 단위 파생 행뿐이다.

### 10.1 Relationship diagram / 관계도

Relationship lines are drawn in the child table's picture; `asset` is a parent from another section, so only its name is drawn. / 관계선은 자식 테이블의 그림에 그린다. `asset`은 다른 절의 부모라 컬럼 없이 이름만 그린다.

```mermaid
erDiagram
    ASSET["종목 (asset)"]
    JOB_RUN["수집 실행 기록 (job_run)"] {
        BIGINT id PK "실행번호 | NN | IDENTITY"
        VARCHAR(20) job_name "잡 이름 | NN"
        VARCHAR(9) run_trigger "실행 방식 | NN"
        VARCHAR(9) status "상태 | NN"
        TIMESTAMPTZ started_at "시작일시 | NN"
        TIMESTAMPTZ finished_at "종료일시 | NULL"
        INTEGER request_count "요청 수 | NULL"
        INTEGER inserted_count "추가 행 수 | NULL"
        INTEGER revised_count "정정 행 수 | NULL"
        INTEGER unchanged_count "변동 없음 수 | NULL"
        SMALLINT failed_target_count "실패 대상 수 | NULL"
        VARCHAR(40) error_code "오류 코드 | NULL"
        VARCHAR(500) error_detail "오류 설명 | NULL"
        TIMESTAMPTZ created_at "생성일시 | NN | now()"
        TIMESTAMPTZ updated_at "수정일시 | NN | now()"
    }
    ASSET_DAILY_PRICE["종목 일별 종가 (asset_daily_price)"] {
        BIGINT id PK "관측번호 | NN | IDENTITY"
        BIGINT asset_id FK "종목번호 | NN"
        DATE trade_date "거래일 | NN"
        VARCHAR(8) price_basis "가격 기준 | NN"
        VARCHAR(3) source "출처 | NN"
        VARCHAR(3) exchange_code "거래소 코드 | NULL"
        NUMERIC(19,4) close_price "종가 | NN"
        SMALLINT vintage_no "빈티지 번호 | NN"
        TIMESTAMPTZ observed_at "관측일시 | NN"
        BIGINT job_run_id FK "실행번호 | NN"
        TIMESTAMPTZ created_at "생성일시 | NN | now()"
    }
    ASSET ||..o{ ASSET_DAILY_PRICE : "R35"
    JOB_RUN ||..o{ ASSET_DAILY_PRICE : "R36"
```

### 10.2 Relationship summary / 관계 요약

| # | 부모 → 자식 | 카디널리티 | 선 | 근거 |
|---|---|---|---|---|
| R35 | `asset` → `asset_daily_price` | 1 : 0..N | 비식별 `..` | `fk_asset_daily_price_asset`. One row per (asset, trade date, price basis, vintage). / 종목·거래일·가격 기준·빈티지마다 한 행. |
| R36 | `job_run` → `asset_daily_price` | 1 : 0..N | 비식별 `..` | `fk_asset_daily_price_job_run`. Every observation names the run that fetched it; rows of a failed run stay (they were committed per target and are real observations). / 모든 관측값은 가져온 실행을 가리킨다. 실패한 실행의 행도 남는다(대상별로 커밋된 실제 관측값이다). |

### 10.3 Entity definitions / 엔티티 정의서

The exposure tag (`[노출]`/`[복기 전용]`/`[내부]`) leads each comment. Every FK is `ON DELETE RESTRICT ON UPDATE RESTRICT` (2). `job_run` is UPDATEd once at the end in the DB but is read-only in JPA (D42); `asset_daily_price` is append-only with no UPDATE or DELETE (D41). / 노출 구분(`[노출]`/`[복기 전용]`/`[내부]`)은 코멘트 앞머리에 붙는다. 모든 FK는 `ON DELETE RESTRICT ON UPDATE RESTRICT`이다(2절). `job_run`은 DB에서는 끝날 때 한 번 UPDATE되지만 JPA에서는 읽기 전용이다(D42). `asset_daily_price`는 추가 전용이며 UPDATE·DELETE가 없다(D41).

#### Collector run log / 수집 실행 기록 (job_run)

| 키 | 논리명 | 물리명 | 타입 | NULL | 기본값 | 코멘트 |
| --- | --- | --- | --- | --- | --- | --- |
| PK | 실행번호 | id | BIGINT | NN | IDENTITY | `[내부]` `pk_job_run` |
|  | 잡 이름 | job_name | VARCHAR(20) | NN |  | `[내부]` `ck_job_run_job_name`: `job_name IN ('KIS_DAILY_PRICE','FRED_SERIES','ECOS_SERIES')`. V12 (M1-07) added the two macro jobs; later collectors extend the list in their own migration (D8). / V12(M1-07)가 거시 잡 둘을 더했고, 뒤따르는 수집기가 자기 마이그레이션에서 목록을 늘린다(D8). |
|  | 실행 방식 | run_trigger | VARCHAR(9) | NN |  | `[내부]` `ck_job_run_run_trigger`: `run_trigger IN ('MANUAL','SCHEDULED')`. `trigger` is a keyword, so the column is `run_trigger` (2). / `trigger`는 예약어라 `run_trigger`다(2절). |
|  | 상태 | status | VARCHAR(9) | NN |  | `[내부]` `ck_job_run_status`: `status IN ('RUNNING','SUCCEEDED','PARTIAL','FAILED')`. |
|  | 시작일시 | started_at | TIMESTAMPTZ | NN |  | `[내부]` Set by the application, no default; it is also the `observed_at` of the rows the run inserts. / 앱이 정하고 기본값이 없으며, 실행이 넣는 행의 `observed_at`이 된다. |
|  | 종료일시 | finished_at | TIMESTAMPTZ | NULL |  | `[내부]` `ck_job_run_finished`: NULL while `RUNNING`; otherwise NOT NULL and `>= started_at`. |
|  | 요청 수 | request_count | INTEGER | NULL |  | `[내부]` `ck_job_run_counts`: the five counts are all NULL while `RUNNING` and all NOT NULL and `>= 0` otherwise. / 다섯 개수는 `RUNNING`이면 모두 NULL, 아니면 모두 NOT NULL이고 0 이상이다. |
|  | 추가 행 수 | inserted_count | INTEGER | NULL |  | `[내부]` Rows inserted by the run (any vintage). / 실행이 넣은 행 수(빈티지 무관). |
|  | 정정 행 수 | revised_count | INTEGER | NULL |  | `[내부]` Inserted rows with `vintage_no > 1`; `ck_job_run_revised_le_inserted`: `revised_count <= inserted_count`. / `vintage_no > 1`로 넣은 행 수. |
|  | 변동 없음 수 | unchanged_count | INTEGER | NULL |  | `[내부]` Fetched closes equal to the latest stored vintage (nothing inserted). / 가져온 종가가 저장된 최신 빈티지와 같아 넣지 않은 수. |
|  | 실패 대상 수 | failed_target_count | SMALLINT | NULL |  | `[내부]` Targets (asset + basis) that failed in the run; `ck_job_run_failed_targets`: `SUCCEEDED` needs 0, `PARTIAL` needs at least 1. / 실행에서 실패한 대상(종목 + 기준) 수. `SUCCEEDED`면 0, `PARTIAL`이면 1 이상이다. |
|  | 오류 코드 | error_code | VARCHAR(40) | NULL |  | `[내부]` `ck_job_run_error`: NOT NULL exactly when `status IN ('PARTIAL','FAILED')`; `ck_job_run_error_code_format`: `error_code ~ '^[A-Z][A-Z0-9_]*$'`. |
|  | 오류 설명 | error_detail | VARCHAR(500) | NULL |  | `[내부]` Masked text only: no key, secret, token, URL query or price (application rule). / 가린 문장만: 키·비밀값·토큰·URL 쿼리·가격 없음(앱 규칙). |
|  | 생성일시 | created_at | TIMESTAMPTZ | NN | now() | `[내부]` |
|  | 수정일시 | updated_at | TIMESTAMPTZ | NN | now() | `[내부]` Mutable in the DB (D42), so it carries `updated_at` (2). / DB에서는 가변이라 `updated_at`을 갖는다(2절). |

- `uq_job_run_running`: `CREATE UNIQUE INDEX uq_job_run_running ON job_run (job_name) WHERE status = 'RUNNING'` — at most one running run per job, the same device as `uq_lineup_open` (D26). A run left `RUNNING` after a crash is closed by the next run as `FAILED` with `error_code = 'ABANDONED'` once it is older than the stale limit (D42). / 잡마다 `RUNNING`은 최대 하나이며 `uq_lineup_open`(D26)과 같은 방식이다. 충돌로 `RUNNING`에 남은 행은 오래되면 다음 실행이 `FAILED`/`ABANDONED`로 닫는다(D42).
- `idx_job_run_job_name_started_at`: `(job_name, started_at)` — last-run lookups. / 마지막 실행 조회.

#### Daily close per asset / 종목 일별 종가 (asset_daily_price)

| 키 | 논리명 | 물리명 | 타입 | NULL | 기본값 | 코멘트 |
| --- | --- | --- | --- | --- | --- | --- |
| PK | 관측번호 | id | BIGINT | NN | IDENTITY | `[내부]` `pk_asset_daily_price` |
| FK | 종목번호 | asset_id | BIGINT | NN |  | `[내부]` → asset.id (R35). `fk_asset_daily_price_asset`; the leading column of `uq_asset_daily_price_vintage`, so no extra index (2). / `uq_asset_daily_price_vintage`의 앞 컬럼이라 인덱스를 더 두지 않는다(2절). |
|  | 거래일 | trade_date | DATE | NN |  | `[복기 전용]` The exchange's local session date; a real date, never in a season response (PLAN §2). / 거래소 현지 장 날짜. 실제 날짜라 시즌 응답에 나가지 않는다(PLAN §2). |
|  | 가격 기준 | price_basis | VARCHAR(8) | NN |  | `[내부]` `ck_asset_daily_price_price_basis`: `price_basis IN ('ADJUSTED','RAW')`. |
|  | 출처 | source | VARCHAR(3) | NN |  | `[내부]` `ck_asset_daily_price_source`: `source IN ('KIS')`. |
|  | 거래소 코드 | exchange_code | VARCHAR(3) | NULL |  | `[내부]` `ck_asset_daily_price_exchange_code`: `exchange_code IS NULL OR exchange_code IN ('NAS','NYS','AMS')`. NULL for KR assets, NOT NULL for US assets (rule C4). / KR 종목은 NULL, US 종목은 NOT NULL(규칙 C4). |
|  | 종가 | close_price | NUMERIC(19,4) | NN |  | `[복기 전용]` `ck_asset_daily_price_close_positive`: `close_price > 0 AND close_price <> 'NaN'::numeric` (D32). Local currency (D16): KRW for KR, USD for US; not forced to whole won because US prices have decimals. / 현지 통화(KR은 원, US는 달러). 달러 가격에 소수가 있어 원 단위 정수로 강제하지 않는다. |
|  | 빈티지 번호 | vintage_no | SMALLINT | NN |  | `[내부]` `ck_asset_daily_price_vintage_no`: `vintage_no >= 1`. `uq_asset_daily_price_vintage`: `(asset_id, trade_date, price_basis, vintage_no)`. |
|  | 관측일시 | observed_at | TIMESTAMPTZ | NN |  | `[내부]` The run's `started_at`. `ck_asset_daily_price_after_session`: `trade_date < (observed_at AT TIME ZONE CASE WHEN exchange_code IS NULL THEN 'Asia/Seoul' ELSE 'America/New_York' END)::date`, so an unfinished session is never stored, by the Seoul date for KR and the New York date for US (D43). The run's start time, not the per-target commit time, so an as-of answer can lead the real commit by minutes (day-level use only). / 실행의 `started_at`. 끝나지 않은 장은 저장하지 않는다(KR은 서울 날짜, US는 뉴욕 날짜, D43). 대상별 커밋 시각이 아니라 실행 시작 시각이라 as-of 답이 실제 커밋보다 몇 분 앞설 수 있다(일 단위 용도만). |
| FK | 실행번호 | job_run_id | BIGINT | NN |  | `[내부]` → job_run.id (R36). `fk_asset_daily_price_job_run`, `idx_asset_daily_price_job_run`. |
|  | 생성일시 | created_at | TIMESTAMPTZ | NN | now() | `[내부]` |

**As-of read (point-in-time):** the value of (asset, trade date, basis) known at instant `t` is the row with the largest `vintage_no` whose `observed_at <= t`; "latest" is `t = now()`. / **시점 기준 읽기:** 시각 `t`에 알려진 (종목, 거래일, 기준)의 값은 `observed_at <= t`인 행 중 `vintage_no`가 가장 큰 행이고, "최신"은 `t = now()`이다.

### 10.4 Constraints and indexes / 제약과 인덱스

Notation follows 6.4 (표기는 6.4와 같다). The `db/` check files cover V1–V3 only; V5 objects are checked by `CollectedSchemaCatalogTest`. / `db/`의 검증 파일은 V1–V3만 다룬다. V5 객체는 `CollectedSchemaCatalogTest`가 검사한다.

| 이름 | 종류 | 테이블 | 정의 |
|---|---|---|---|
| pk_job_run | PK | job_run | (id) |
| uq_job_run_running | UQI | job_run | (job_name) WHERE status = 'RUNNING' |
| ck_job_run_job_name | CK | job_run | job_name IN ('KIS_DAILY_PRICE','FRED_SERIES','ECOS_SERIES') |
| ck_job_run_run_trigger | CK | job_run | run_trigger IN ('MANUAL','SCHEDULED') |
| ck_job_run_status | CK | job_run | status IN ('RUNNING','SUCCEEDED','PARTIAL','FAILED') |
| ck_job_run_finished | CK | job_run | (status = 'RUNNING' AND finished_at IS NULL) OR (status <> 'RUNNING' AND finished_at IS NOT NULL AND finished_at >= started_at) |
| ck_job_run_counts | CK | job_run | (status = 'RUNNING' AND request_count IS NULL AND inserted_count IS NULL AND revised_count IS NULL AND unchanged_count IS NULL AND failed_target_count IS NULL) OR (status <> 'RUNNING' AND request_count IS NOT NULL AND request_count >= 0 AND inserted_count IS NOT NULL AND inserted_count >= 0 AND revised_count IS NOT NULL AND revised_count >= 0 AND unchanged_count IS NOT NULL AND unchanged_count >= 0 AND failed_target_count IS NOT NULL AND failed_target_count >= 0) |
| ck_job_run_revised_le_inserted | CK | job_run | revised_count <= inserted_count |
| ck_job_run_failed_targets | CK | job_run | (status <> 'SUCCEEDED' OR failed_target_count = 0) AND (status <> 'PARTIAL' OR failed_target_count >= 1) |
| ck_job_run_error | CK | job_run | (status IN ('PARTIAL','FAILED')) = (error_code IS NOT NULL) |
| ck_job_run_error_code_format | CK | job_run | error_code ~ '^[A-Z][A-Z0-9_]*$' |
| idx_job_run_job_name_started_at | IDX | job_run | (job_name, started_at) |
| pk_asset_daily_price | PK | asset_daily_price | (id) |
| uq_asset_daily_price_vintage | UQ | asset_daily_price | (asset_id, trade_date, price_basis, vintage_no) |
| fk_asset_daily_price_asset | FK | asset_daily_price | (asset_id) → asset.id (R35) |
| fk_asset_daily_price_job_run | FK | asset_daily_price | (job_run_id) → job_run.id (R36) |
| ck_asset_daily_price_price_basis | CK | asset_daily_price | price_basis IN ('ADJUSTED','RAW') |
| ck_asset_daily_price_source | CK | asset_daily_price | source IN ('KIS') |
| ck_asset_daily_price_exchange_code | CK | asset_daily_price | exchange_code IS NULL OR exchange_code IN ('NAS','NYS','AMS') |
| ck_asset_daily_price_close_positive | CK | asset_daily_price | close_price > 0 AND close_price <> 'NaN'::numeric |
| ck_asset_daily_price_vintage_no | CK | asset_daily_price | vintage_no >= 1 |
| ck_asset_daily_price_after_session | CK | asset_daily_price | trade_date < (observed_at AT TIME ZONE CASE WHEN exchange_code IS NULL THEN 'Asia/Seoul' ELSE 'America/New_York' END)::date |
| idx_asset_daily_price_job_run | IDX | asset_daily_price | (job_run_id) |

**Counts (the numbers `CollectedSchemaCatalogTest` checks against `pg_catalog`) / 개수 (`CollectedSchemaCatalogTest`의 `pg_catalog` 대조 숫자):**

| 테이블 | PK | UNIQUE(제약) | UNIQUE 인덱스(`uq_`) | FK | CHECK | INDEX(`idx_`) |
|---|---|---|---|---|---|---|
| job_run | 1 | 0 | 1 | 0 | 9 | 1 |
| asset_daily_price | 1 | 1 | 0 | 2 | 6 | 1 |
| **§10 소계** | **2** | **1** | **1** | **2** | **15** | **2** |

### 10.5 Rules DDL cannot enforce / DDL로 막지 못해 검사할 규칙

`CHECK`는 한 행 안만 본다. 아래 규칙은 `CollectedDataRulesTest`의 쿼리가 검사하고(양성 사례 0행, 위반을 심으면 잡는다) 쓰는 쪽(M1-06)이 지킨다. / These rules cannot be enforced by DDL; the queries in `CollectedDataRulesTest` check them and the writer (M1-06) keeps them.

| # | 규칙 | 검사하는 기능 |
|---|---|---|
| C1 | For each (asset, trade date, basis) the `vintage_no` values are 1..n without gaps. / 각 (종목, 거래일, 기준)의 `vintage_no`는 빈틈 없이 1..n이다. | M1-05 test, M1-06 |
| C2 | `observed_at` strictly increases with `vintage_no`. / `observed_at`은 `vintage_no`와 함께 엄격히 늘어난다. | M1-05 test, M1-06 |
| C3 | Consecutive vintages differ in `close_price` (change-only inserts). / 이어지는 빈티지는 `close_price`가 다르다(바뀐 값만 넣는다). | M1-05 test, M1-06 |
| C4 | `exchange_code` is NULL exactly when `asset.market = 'KR'`. / `exchange_code`는 `asset.market = 'KR'`일 때만 NULL이다. | M1-05 test, M1-06 |
| C5 | `price_basis` follows the source rule: KR `STOCK` → `ADJUSTED`, KR `ETF` → `RAW`, US → `ADJUSTED` (PLAN §7). / `price_basis`는 출처 규칙을 따른다: KR 주식 `ADJUSTED`, KR ETF `RAW`, US `ADJUSTED`(PLAN §7). | M1-05 test, M1-06 |
| C6 | `observed_at` equals the `started_at` of the run named by `job_run_id`. / `observed_at`은 `job_run_id`가 가리키는 실행의 `started_at`과 같다. | M1-05 test, M1-06 |

**Limit of `ADJUSTED` series.** A split or ex-rights event revises every earlier adjusted close, but a collector run only re-reads its lookback window, so older `ADJUSTED` rows keep the pre-event basis. An `ADJUSTED` series is consistent only within one collection run; M1-09 must not chain month returns across a corporate-action boundary without checking this (the alternative is to store `RAW` plus a separate adjustment-factor table, to be weighed in M1-11). / **`ADJUSTED` 계열의 한계.** 분할·권리락은 앞선 수정 종가를 모두 바꾸지만 수집 실행은 조회 창만 다시 읽으므로 더 오래된 `ADJUSTED` 행은 사건 이전 기준으로 남는다. `ADJUSTED` 계열은 한 번의 수집 실행 안에서만 일관되며, M1-09는 이를 확인하지 않고 기업 행위 경계를 넘어 월 수익률을 잇지 않는다(대안: `RAW`와 별도 조정 계수 표를 저장, M1-11에서 검토).

### 10.6 Macro series (M1-07, Flyway V12) / 거시 시계열 (M1-07, Flyway V12)

M1-07 adds two tables to the `public` schema (D44): `series` (the catalog of macro series) and `series_observation` (their observations, append-only vintages). It also widens `ck_job_run_job_name` to `('KIS_DAILY_PRICE','FRED_SERIES','ECOS_SERIES')` (D8; `ECOS_SERIES` is used by M1-08, so M1-08 needs no second change to `job_run`). The shapes were fixed by the 2026-11-18 probe of the real FRED answers (6 requests): an observations answer is a list of `(date, value, realtime_start, realtime_end)` rows, one row per value that held for a vintage period, with `"."` for no value; `value` can be negative (`T10Y3M`) or large (`ICSA`), so it is `NUMERIC(24,8)`. / M1-07은 `public` 스키마(D44)에 테이블 둘을 더한다: `series`(거시 시계열 목록)와 `series_observation`(관측값, 추가 전용 빈티지). `ck_job_run_job_name`도 `('KIS_DAILY_PRICE','FRED_SERIES','ECOS_SERIES')`로 넓힌다(D8, `ECOS_SERIES`는 M1-08이 쓰므로 `job_run`을 다시 바꾸지 않는다). 모양은 실제 FRED 응답을 2026-11-18에 받아 본 결과(요청 6건)로 정했다: 관측값 응답은 `(date, value, realtime_start, realtime_end)` 행의 목록이고, 한 값이 한 빈티지 기간 동안 유지되면 한 행이며, 값이 없으면 `"."`이다. `value`는 음수(`T10Y3M`)도 큰 수(`ICSA`)도 있어 `NUMERIC(24,8)`이다.

**10.6.1 Relationships / 관계**

```mermaid
erDiagram
    JOB_RUN["수집 실행 기록 (job_run)"]
    SERIES["거시 시계열 (series)"] {
        BIGINT id PK "시계열번호 | NN | IDENTITY"
        VARCHAR(20) code UK "시계열 코드 | NN"
        VARCHAR(4) source "출처 | NN"
        VARCHAR(30) source_series_id "출처의 시계열 번호 | NN"
        VARCHAR(20) unit "단위 | NN"
        VARCHAR(7) frequency "주기 | NN"
        SMALLINT release_lag_days "발표 시차(일) | NN"
        BOOLEAN revisable "수정 여부 | NN"
        TIMESTAMPTZ created_at "생성일시 | NN | now()"
    }
    SERIES_OBSERVATION["거시 시계열 관측값 (series_observation)"] {
        BIGINT id PK "관측번호 | NN | IDENTITY"
        BIGINT series_id FK "시계열번호 | NN"
        DATE ref_date "기준일 | NN"
        NUMERIC(24,8) value "값 | NN"
        DATE realtime_start "빈티지 시작일 | NULL"
        DATE available_on "사용 가능일 | NULL"
        TIMESTAMPTZ observed_at "관측일시 | NN"
        SMALLINT vintage_no "빈티지 번호 | NN"
        BIGINT job_run_id FK "실행번호 | NN"
        TIMESTAMPTZ created_at "생성일시 | NN | now()"
    }
    SERIES ||..o{ SERIES_OBSERVATION : "R41"
    JOB_RUN ||..o{ SERIES_OBSERVATION : "R42"
```

| # | 부모 → 자식 | 카디널리티 | 선 | 근거 |
|---|---|---|---|---|
| R41 | `series` → `series_observation` | 1 : 0..N | 비식별 `..` | `fk_series_observation_series`, the leading column of `uq_series_observation_vintage`, so no extra index (2). One row per (series, reference date, vintage). / `uq_series_observation_vintage`의 앞 컬럼이라 인덱스를 더 두지 않는다(2절). 시계열·기준일·빈티지마다 한 행. |
| R42 | `job_run` → `series_observation` | 1 : 0..N | 비식별 `..` | `fk_series_observation_job_run`. Every observation names the run that fetched it; the rows of a failed series stay out (one series is one transaction), the rows of the other series of a failed run stay. / 모든 관측값은 가져온 실행을 가리킨다. 실패한 계열의 행은 들어가지 않고(계열 하나가 트랜잭션 하나), 같은 실행의 다른 계열 행은 남는다. |

**10.6.2 Entity definitions / 엔티티 정의서**

The exposure tag leads each comment. Every FK is `ON DELETE RESTRICT ON UPDATE RESTRICT` (2). Both tables are append-only: the application role may only SELECT and INSERT (`db/callback/afterMigrate.sql`) and there is no JPA entity yet (the collector writes with `JdbcTemplate`; the first reader, M2-08 PR D, adds the read side). / 코멘트 맨 앞에 노출 태그를 둔다. 모든 FK는 `ON DELETE RESTRICT ON UPDATE RESTRICT`이다(2절). 둘 다 추가 전용이다: 앱 역할은 SELECT와 INSERT만 하고, JPA 엔티티는 아직 없다(수집기는 `JdbcTemplate`으로 쓰고, 첫 읽는 쪽인 M2-08 PR D가 읽기 쪽을 더한다).

#### Macro series catalog / 거시 시계열 목록 (series)

| 키 | 논리명 | 물리명 | 타입 | NULL | 기본값 | 코멘트 |
| --- | --- | --- | --- | --- | --- | --- |
| PK | 시계열번호 | id | BIGINT | NN | IDENTITY | `[내부]` `pk_series` |
|  | 시계열 코드 | code | VARCHAR(20) | NN |  | `[내부]` `uq_series_code`; `ck_series_code_format`: `code ~ '^[A-Z][A-Z0-9_]*$'`. The engine's source series name (`SourceSeries` of `engine/.../regime/adapter.py`: `US_DGS2`, …, `FRED_DTWEXM`), so the engine maps one to one. / 엔진의 출처 계열 이름이라 엔진이 일대일로 매핑한다. |
|  | 출처 | source | VARCHAR(4) | NN |  | `[내부]` `ck_series_source`: `source IN ('FRED','ECOS')`. |
|  | 출처의 시계열 번호 | source_series_id | VARCHAR(30) | NN |  | `[내부]` The id at the source (`DGS2`; ECOS `817Y002/010200000`); `uq_series_source_series_id`: `(source, source_series_id)`; `ck_series_source_series_id_format`: `source_series_id ~ '^[A-Za-z0-9/_]+$'`. |
|  | 단위 | unit | VARCHAR(20) | NN |  | `[내부]` `ck_series_unit_format`: `unit ~ '^[A-Z][A-Z0-9_]*$'` (`PERCENT`, `INDEX`, `COUNT`, …); informational. / 참고용. |
|  | 주기 | frequency | VARCHAR(7) | NN |  | `[내부]` `ck_series_frequency`: `frequency IN ('DAILY','WEEKLY','MONTHLY')`. Also the unit of the pre-vintage rule (D48). / 빈티지 이전 규칙(D48)의 단위이기도 하다. |
|  | 발표 시차(일) | release_lag_days | SMALLINT | NN |  | `[내부]` `ck_series_release_lag_days`: `release_lag_days BETWEEN 0 AND 60`. Days after the reference date (daily, weekly) or after the reference month end (monthly) when the value is first usable; informational — the engine's publication rule dates rows that carry no date (`ICSA` 5, `CPILFESL` 10, `SAHMREALTIME` 7 equal `publication.py`). / 기준일(일간·주간) 또는 기준 월말(월간) 뒤 값을 처음 쓸 수 있는 날수. 참고용이며 날짜가 없는 행은 엔진의 공표 규칙이 날짜를 정한다. |
|  | 수정 여부 | revisable | BOOLEAN | NN |  | `[내부]` The past values of the series change. A revisable FRED series is read with every vintage (ALFRED) and stored in history mode; every other series in latest-value mode (D48). / 과거 값이 바뀌는 계열. 수정되는 FRED 계열은 빈티지 전체(ALFRED)를 읽어 이력 방식으로, 그 밖의 계열은 최신 값 방식으로 저장한다(D48). |
|  | 생성일시 | created_at | TIMESTAMPTZ | NN | now() | `[내부]` |

A row is inserted by the collector from `src/main/resources/collect/series-catalog.csv` when it is missing and is never changed: a stored row whose identity columns (`source`, `source_series_id`, `frequency`, `revisable`) differ from the file stops the run (`TARGETS_INVALID`); `unit` and `release_lag_days` are informational and a difference does not stop it. / 행은 없으면 수집기가 `series-catalog.csv`에서 넣고 바꾸지 않는다. 저장된 행이 파일과 다르면 실행이 멈춘다(`TARGETS_INVALID`).

#### Macro observation / 거시 시계열 관측값 (series_observation)

| 키 | 논리명 | 물리명 | 타입 | NULL | 기본값 | 코멘트 |
| --- | --- | --- | --- | --- | --- | --- |
| PK | 관측번호 | id | BIGINT | NN | IDENTITY | `[내부]` `pk_series_observation` |
| FK | 시계열번호 | series_id | BIGINT | NN |  | `[내부]` → series.id (R41). `fk_series_observation_series`. |
|  | 기준일 | ref_date | DATE | NN |  | `[복기 전용]` The date the value refers to (a trade date; the Saturday of a week; the first day of a month). A real date, never in a season response. / 값이 가리키는 날짜(거래일, 주의 토요일, 달의 1일). 실제 날짜라 시즌 응답에 나가지 않는다. |
|  | 값 | value | NUMERIC(24,8) | NN |  | `[복기 전용]` `ck_series_observation_value`: `value <> 'NaN'::numeric` (D32). Exact decimal text from the source, at most 8 decimals (more is rejected before the insert, never rounded). Raw levels exceed `NUMERIC(12,8)`, so this is not the ratio type of 2. / 출처의 정확한 소수 문자열이며 소수 8자리까지(더 길면 넣기 전에 거절하고 반올림하지 않는다). 원자료 수준은 `NUMERIC(12,8)`을 넘으므로 2절의 비율 타입이 아니다. |
|  | 빈티지 시작일 | realtime_start | DATE | NULL |  | `[복기 전용]` The date this value became known (ALFRED). `ck_series_observation_realtime_start`: `realtime_start IS NULL OR realtime_start >= ref_date`; `uq_series_observation_realtime`. NULL means no vintage information (the pre-vintage rule, D48; or a series without vintages). / 이 값이 알려진 날(ALFRED). NULL은 빈티지 정보가 없다는 뜻이다(빈티지 이전 규칙(D48), 또는 빈티지가 없는 계열). |
|  | 사용 가능일 | available_on | DATE | NULL |  | `[복기 전용]` The first date the value may be used by the lag rule (ECOS, M1-08). `ck_series_observation_available_on`: `available_on IS NULL OR available_on >= ref_date`; `ck_series_observation_one_date`: at most one of `realtime_start` and `available_on` is set. / 발표 시차 규칙으로 값을 처음 쓸 수 있는 날(ECOS, M1-08). `realtime_start`와 `available_on` 중 많아야 하나만 채운다. |
|  | 관측일시 | observed_at | TIMESTAMPTZ | NN |  | `[내부]` The run's `started_at` (rule C11), like `asset_daily_price`. For a back-filled ALFRED vintage it is when we stored it, not when it was published — `realtime_start` says that. / 실행의 `started_at`(규칙 C11). 되메운 ALFRED 빈티지에서는 발표 시각이 아니라 저장한 시각이며, 발표 시점은 `realtime_start`가 말한다. |
|  | 빈티지 번호 | vintage_no | SMALLINT | NN |  | `[내부]` `ck_series_observation_vintage_no`: `vintage_no >= 1`; `uq_series_observation_vintage`: `(series_id, ref_date, vintage_no)`. |
| FK | 실행번호 | job_run_id | BIGINT | NN |  | `[내부]` → job_run.id (R42). `fk_series_observation_job_run`, `idx_series_observation_job_run`. |
|  | 생성일시 | created_at | TIMESTAMPTZ | NN | now() | `[내부]` |

**As-of read (point-in-time) / 시점 기준 읽기:** one rule for every row. A row is known from its `realtime_start` when it has one; else from its `available_on`; else from the engine's publication floor of its `ref_date` (vintage 1), or, for a vintage n >= 2, from the later of that floor and the day of its `observed_at` (the day a revision was stored is the earliest day it can be known). The value of a reference date known on day `d` is the row with the largest `vintage_no` whose known-from date is <= `d`, so a back-filled first vintage (`observed_at` = the first run) is read by its floor and a later revision never shows before it was stored, and NULL-dated pre-vintage rows are included. `FredJobStackTest.asOf` is this read. / 모든 행에 규칙 하나다. 행은 `realtime_start`가 있으면 그 날부터, 없으면 `available_on`, 그것도 없으면 `ref_date`의 엔진 공표 하한(빈티지 1)부터 알려진다. 빈티지 2 이상은 그 하한과 `observed_at`의 날짜 중 늦은 날부터다(개정이 저장된 날이 알려질 수 있는 가장 이른 날이다). `d`일에 알려진 기준일의 값은 알려지는 날이 `d` 이하인 행 중 `vintage_no`가 가장 큰 행이다. 따라서 되메운 첫 빈티지(`observed_at` = 첫 실행)는 하한으로 읽히고, 나중 개정은 저장되기 전에는 보이지 않으며, 날짜가 NULL인 빈티지 이전 행도 포함된다. `FredJobStackTest.asOf`가 이 읽기다.

**10.6.3 Constraints and indexes / 제약과 인덱스**

Notation follows 6.4. `MacroSchemaCatalogTest` compares this list and the 10.6.2 columns with `pg_catalog`, and `MacroConstraintTest` breaks each rule once. / 표기는 6.4와 같다. `MacroSchemaCatalogTest`가 이 목록과 10.6.2의 열을 `pg_catalog`와 대조하고, `MacroConstraintTest`가 규칙마다 한 번씩 깬다.

| 이름 | 종류 | 테이블 | 정의 |
|---|---|---|---|
| pk_series | PK | series | (id) |
| uq_series_code | UQ | series | (code) |
| uq_series_source_series_id | UQ | series | (source, source_series_id) |
| ck_series_code_format | CK | series | code ~ '^[A-Z][A-Z0-9_]*$' |
| ck_series_source | CK | series | source IN ('FRED','ECOS') |
| ck_series_source_series_id_format | CK | series | source_series_id ~ '^[A-Za-z0-9/_]+$' |
| ck_series_unit_format | CK | series | unit ~ '^[A-Z][A-Z0-9_]*$' |
| ck_series_frequency | CK | series | frequency IN ('DAILY','WEEKLY','MONTHLY') |
| ck_series_release_lag_days | CK | series | release_lag_days BETWEEN 0 AND 60 |
| pk_series_observation | PK | series_observation | (id) |
| uq_series_observation_vintage | UQ | series_observation | (series_id, ref_date, vintage_no) |
| uq_series_observation_realtime | UQI | series_observation | (series_id, ref_date, realtime_start) WHERE realtime_start IS NOT NULL |
| fk_series_observation_series | FK | series_observation | (series_id) → series.id (R41) |
| fk_series_observation_job_run | FK | series_observation | (job_run_id) → job_run.id (R42) |
| ck_series_observation_value | CK | series_observation | value <> 'NaN'::numeric |
| ck_series_observation_vintage_no | CK | series_observation | vintage_no >= 1 |
| ck_series_observation_one_date | CK | series_observation | realtime_start IS NULL OR available_on IS NULL |
| ck_series_observation_realtime_start | CK | series_observation | realtime_start IS NULL OR realtime_start >= ref_date |
| ck_series_observation_available_on | CK | series_observation | available_on IS NULL OR available_on >= ref_date |
| idx_series_observation_job_run | IDX | series_observation | (job_run_id) |

**Counts / 개수:**

| 테이블 | PK | UNIQUE(제약) | UNIQUE 인덱스(`uq_`) | FK | CHECK | INDEX(`idx_`) |
|---|---|---|---|---|---|---|
| series | 1 | 2 | 0 | 0 | 6 | 0 |
| series_observation | 1 | 1 | 1 | 2 | 5 | 1 |
| **§10.6 소계** | **2** | **3** | **1** | **2** | **11** | **1** |

**10.6.4 Rules DDL cannot enforce / DDL로 막지 못해 검사할 규칙**

The queries in `MacroDataRulesTest` (`MacroRules`) check these rules (zero rows on correct data; a planted violation is caught); the writer (M1-07) and the ECOS collector (M1-08) keep them. / `MacroDataRulesTest`(`MacroRules`)의 쿼리가 검사하고(올바른 데이터는 0행, 위반을 심으면 잡는다) 쓰는 쪽(M1-07, ECOS 수집기 M1-08)이 지킨다.

| # | 규칙 | 검사하는 기능 |
|---|---|---|
| C7 | For each (series, reference date) the `vintage_no` values are 1..n without gaps. / 각 (시계열, 기준일)의 `vintage_no`는 빈틈 없이 1..n이다. | M1-07 test, M1-07, M1-08 |
| C8 | `observed_at` never decreases with `vintage_no`, and strictly increases except for a revisable FRED series (its back-filled vintages are stored by one run). / `observed_at`은 `vintage_no`와 함께 줄지 않고, 수정되는 FRED 계열(되메운 빈티지를 한 실행이 저장)을 빼면 엄격히 늘어난다. | M1-07 test, M1-07, M1-08 |
| C9 | Consecutive vintages differ in `value` (change-only inserts). / 이어지는 빈티지는 `value`가 다르다. | M1-07 test, M1-07, M1-08 |
| C10 | The date columns follow the source: a FRED row has no `available_on`; only a revisable FRED series has `realtime_start`, strictly increasing with `vintage_no` and NULL at most at vintage 1; an ECOS row has no `realtime_start`. / 날짜 열은 출처를 따른다: FRED 행은 `available_on`이 없고, 수정되는 FRED 계열만 `realtime_start`를 갖되 `vintage_no`와 엄격히 늘고 NULL은 많아야 빈티지 1이며, ECOS 행은 `realtime_start`가 없다. | M1-07 test, M1-07, M1-08 |
| C11 | `observed_at` equals the `started_at` of the run named by `job_run_id`. / `observed_at`은 `job_run_id`가 가리키는 실행의 `started_at`과 같다. | M1-07 test, M1-07, M1-08 |
| C12 | The run's `job_name` is the series' `source` plus `_SERIES`. / 실행의 `job_name`은 시계열의 `source`에 `_SERIES`를 붙인 값이다. | M1-07 test, M1-07, M1-08 |
| C13 | An ECOS row always has `available_on`, and a revision (vintage 2 or later) is not available before the UTC day it was stored. / ECOS 행은 항상 `available_on`을 갖고, 개정(빈티지 2 이상)은 저장한 UTC 날짜보다 앞서 쓸 수 없다. | M1-07 test, M1-08 |

**Adding a price source.** The unique key `uq_asset_daily_price_vintage` has no `source`; when a second source (for example YF) is added, put `source` in the key in that migration, or two sources would share one vintage sequence. / 두 번째 출처(예: YF)를 더할 때는 그 마이그레이션에서 유일 키에 `source`를 넣는다. 아니면 두 출처가 한 빈티지 순번을 나눠 쓴다.

## 11. Season score and rating / 시즌 점수와 레이팅

MVP-18 (Flyway V8; the number is final at merge) adds two append-only tables to the `public` schema: `season_score` holds one immutable score per finished season and `rating_history` one immutable rating per counted season. Both follow the common rules of 2. The formula is versioned (`score_version`, first value `s63-v1`), so a later formula writes new rows and never rewrites stored ones (D45). / MVP-18(Flyway V8, 번호는 머지 때 확정)은 `public` 스키마에 추가 전용 테이블 둘을 더한다: `season_score`는 끝난 시즌마다 불변 점수 한 행을, `rating_history`는 집계 시즌마다 불변 레이팅 한 행을 둔다. 둘 다 2절의 공통 규칙을 따른다. 공식은 버전(`score_version`, 첫 값 `s63-v1`)이 있어 나중 공식은 새 행을 쓰고 저장한 행을 다시 쓰지 않는다(D45).

### 11.1 Relationship diagram / 관계도

`season` and `member` are parents from other sections, so only their names are drawn. / `season`과 `member`는 다른 절의 부모라 이름만 그린다.

```mermaid
erDiagram
    MEMBER ||..o{ SEASON : "R9"
    SEASON ||--o| SEASON_SCORE : "R37"
    MEMBER ||..o{ RATING_HISTORY : "R38"
    SEASON_SCORE ||..o| RATING_HISTORY : "R39"
```

### 11.2 Relationship summary / 관계 요약

| # | 부모 → 자식 | 카디널리티 | 선 | 근거 |
|---|---|---|---|---|
| R37 | `season` → `season_score` | 1 : 0..1 | 식별 `--` | `fk_season_score_season` is the composite FK `(season_id, member_id)` → `season (id, member_id)` (`uq_season_id_member`, D29 pattern), so the score row's member is always the season's member. The key is `season_id`. / 합성 FK라 점수 행의 회원은 늘 시즌의 회원이다. 키는 `season_id`다. |
| R38 | `member` → `rating_history` | 1 : 0..N | 비식별 `..` | `fk_rating_history_member`. One row per counted season and pillar. / 집계 시즌·기둥마다 한 행. |
| R39 | `season_score` → `rating_history` | 1 : 0..1 | 비식별 `..` | `fk_rating_history_score` (`season_id`, unique by `uq_rating_history_season`): a season is rated at most once and only after it is scored. / 한 시즌은 많아야 한 번, 점수가 난 뒤에만 레이팅된다. |

### 11.3 Entity definitions / 엔티티 정의서

The exposure tag (`[노출]`/`[내부]`) leads each comment. Every FK is `ON DELETE RESTRICT ON UPDATE RESTRICT` (2). Both tables are append-only: the application role may only SELECT and INSERT (`db/callback/afterMigrate.sql`), and the JPA entities are `@Immutable` with no setters. / 코멘트 맨 앞에 노출 태그를 둔다. 모든 FK는 `ON DELETE RESTRICT ON UPDATE RESTRICT`이다. 둘 다 추가 전용이다: 앱 역할은 SELECT와 INSERT만 하고, JPA 엔티티는 `@Immutable`이며 setter가 없다.

#### Season score / 시즌 점수 (season_score)

| 키 | 논리명 | 물리명 | 타입 | NULL | 기본값 | 코멘트 |
| --- | --- | --- | --- | --- | --- | --- |
| PK, FK | 시즌번호 | season_id | BIGINT | NN |  | `[내부]` → season.id (R37). `pk_season_score`; with `member_id` the composite FK `fk_season_score_season`. |
| FK | 회원번호 | member_id | BIGINT | NN |  | `[내부]` Part of the composite FK (R37); `idx_season_score_member`. |
|  | 점수 공식 버전 | score_version | VARCHAR(20) | NN |  | `[노출]` `ck_season_score_version`: `score_version <> ''`. First value `s63-v1`. |
|  | 시즌 점수 | score | NUMERIC(5,2) | NULL |  | `[노출]` 0–100 (`ck_season_score_score`, with a NaN guard) = 0.5 × result + 0.5 × process, rounded once. NULL exactly when `result_score` is NULL (`ck_season_score_score_pair`). / 결과·과정 점수의 절반씩, 한 번 반올림. `result_score`가 NULL일 때만 NULL이다. |
|  | 결과 점수 | result_score | NUMERIC(5,2) | NULL |  | `[노출]` 0–100 (`ck_season_score_result`) = 100 × the mid-rank percentile of the Sharpe difference among the engine paths. NULL when no path distribution exists. / 엔진 경로 안에서 샤프 차이가 차지하는 중간 순위 백분위의 100배. 경로 분포가 없으면 NULL. |
|  | 과정 점수 | process_score | NUMERIC(5,2) | NN |  | `[노출]` 0–100 (`ck_season_score_process`) = the equal-weight mean of the item scores that have a value. |
|  | 샤프 | sharpe | NUMERIC(14,8) | NN |  | `[노출]` Monthly, not annualised, risk-free rate 0; 0 when the deviation is 0. `ck_season_score_sharpe` rejects NaN for the three Sharpe columns. |
|  | 기준선 샤프 | bench_sharpe | NUMERIC(14,8) | NN |  | `[노출]` The benchmark's Sharpe on the same base. |
|  | 샤프 차이 | sharpe_diff | NUMERIC(14,8) | NN |  | `[노출]` `sharpe - bench_sharpe`, rounded once. |
|  | 샤프 차이 경로 백분위 | sharpe_diff_percentile | NUMERIC(9,8) | NULL |  | `[노출]` 0–1 (`ck_season_score_diff_percentile`); NULL together with `result_score` and `luck_percentile` (`ck_season_score_percentile_pair`). |
|  | 운 백분위 | luck_percentile | NUMERIC(9,8) | NULL |  | `[노출]` 0–1 (`ck_season_score_luck_percentile`): where the start team held unchanged ends on the season path among the engine paths. Shown, not scored. / 시작 팀을 그대로 보유했을 때 시즌 경로의 최종 값이 엔진 경로 안에서 차지하는 위치. 보여 주기만 하고 점수에 넣지 않는다. |
|  | 위험 관리 점수 | risk_score | NUMERIC(5,2) | NULL |  | `[노출]` `ck_season_score_risk`: 0–100. |
|  | 매매 규율 점수 | discipline_score | NUMERIC(5,2) | NULL |  | `[노출]` `ck_season_score_discipline`: 0–100. NULL until a feature measures discipline. / 규율을 재는 기능이 생길 때까지 NULL. |
|  | 분산 점수 | diversification_score | NUMERIC(5,2) | NULL |  | `[노출]` `ck_season_score_diversification`: 0–100. |
|  | 회전율 점수 | turnover_score | NUMERIC(5,2) | NULL |  | `[노출]` `ck_season_score_turnover`: 0–100. |
|  | 일관성 점수 | consistency_score | NUMERIC(5,2) | NULL |  | `[노출]` `ck_season_score_consistency`: 0–100. NULL in `s63-v1` (no owner of per-turn projections yet). / `s63-v1`에서는 NULL(턴별 예상 분포를 맡은 기능이 아직 없다). |
|  | 포메이션 준수 점수 | formation_score | NUMERIC(5,2) | NULL |  | `[노출]` `ck_season_score_formation`: 0–100. Declared-position basis for `score_version` `s63-v1` and `s63-v2`; season-measured basis from `s63-v3` (issue 447). / `score_version` `s63-v1`·`s63-v2`는 선언 포지션 기준, `s63-v3`부터 시즌 실측 포지션 기준(이슈 447). |
|  | 역할 수행 점수 | role_score | NUMERIC(5,2) | NULL |  | `[노출]` `ck_season_score_role`: 0–100. |
|  | 소음 반응 점수 | noise_score | NUMERIC(5,2) | NULL |  | `[노출]` `ck_season_score_noise`: 0–100. NULL for `score_version` `s63-v1`; filled from `s63-v2` (MVP-19). / `score_version` `s63-v1`에서는 NULL, `s63-v2`부터 채운다(MVP-19). |
|  | 넛지 의존 점수 | nudge_score | NUMERIC(5,2) | NULL |  | `[노출]` `ck_season_score_nudge`: 0–100. NULL when the season had no trades. / 매매가 없던 시즌이면 NULL. |
|  | 값이 있는 과정 항목 수 | process_items | SMALLINT | NN |  | `[노출]` `ck_season_score_process_items`: 1–9 and equal to `num_nonnulls` of the nine item scores. |
|  | 레이팅 제외 사유 | rating_exclusion | VARCHAR(11) | NULL |  | `[노출]` `ck_season_score_rating_exclusion`: `rating_exclusion IN ('NOT_STARTED','NO_SCORE','BLIND')` (`BLIND` added in V22); `ck_season_score_no_score`: `score IS NOT NULL OR rating_exclusion IS NOT NULL`; `ck_season_score_no_score_null`: a `NO_SCORE` row has no score. `NOT_STARTED` wins over `NO_SCORE`. AG-02 A5 adds `INVALID` in its own migration. / `NOT_STARTED`가 `NO_SCORE`보다 앞선다. `INVALID`는 AG-02 A5가 자기 마이그레이션에서 더한다. `BLIND` (V22): a blind season is scored but stays out of the rating until validated (PLAN §4.17); precedence NOT_STARTED > BLIND > NO_SCORE. The rating answer counts `NOT_STARTED` and `NO_SCORE` only; `BLIND` rows are in no count (the season's own score shows `ratingExclusion` BLIND). / 블라인드 시즌은 점수를 매기지만 검증 전까지 레이팅에서 뺀다. 레이팅 응답은 두 사유만 세고 `BLIND` 행은 어느 수에도 들지 않는다(그 시즌의 점수가 `ratingExclusion` BLIND를 보인다). |
|  | 계산 입력 | inputs | JSONB | NN |  | `[내부]` `ck_season_score_inputs`: `jsonb_typeof(inputs) = 'object'`. The values the score was computed from, for re-fitting and audits; never in a DTO. / 점수 계산에 쓴 값. 공식을 다시 맞추거나 감사할 때 쓰며 DTO에 나가지 않는다. |
|  | 생성일시 | created_at | TIMESTAMPTZ | NN | now() | `[내부]` |

#### Rating history / 레이팅 이력 (rating_history)

| 키 | 논리명 | 물리명 | 타입 | NULL | 기본값 | 코멘트 |
| --- | --- | --- | --- | --- | --- | --- |
| PK | 이력번호 | id | BIGINT | NN | IDENTITY | `[내부]` `pk_rating_history` |
| FK | 회원번호 | member_id | BIGINT | NN |  | `[내부]` → member.id (R38). `fk_rating_history_member`; the leading column of `uq_rating_history_member_pillar_seq`, so no extra index (2). |
|  | 레이팅 기둥 | pillar | VARCHAR(10) | NN |  | `[노출]` `ck_rating_history_pillar`: `pillar IN ('MANAGER')`. One rating per pillar (PLAN §6.4); later pillars add values in their own migration. / 기둥마다 레이팅 하나. 뒤따르는 기둥은 자기 마이그레이션에서 값을 더한다. |
|  | 집계 시즌 순번 | seq_no | INTEGER | NN |  | `[노출]` `ck_rating_history_seq_no`: `seq_no >= 1`; `uq_rating_history_member_pillar_seq`: `(member_id, pillar, seq_no)`. The member's counted seasons in finish order. |
| FK | 시즌번호 | season_id | BIGINT | NN |  | `[내부]` → season_score.season_id (R39). `fk_rating_history_score`; `uq_rating_history_season`. |
|  | 레이팅 | rating | NUMERIC(5,2) | NN |  | `[노출]` `ck_rating_history_rating`: 0–100 with a NaN guard. Weighted mean of the last five counted scores, weights 5·4·3·2·1 newest first. Stored from the first counted season, shown only where `seq_no >= 3`. / 집계한 점수 최근 다섯의 가중 평균(가중치 최근부터 5·4·3·2·1). 첫 집계 시즌부터 저장하고 `seq_no >= 3`일 때만 보인다. |
|  | 평균에 쓴 시즌 수 | seasons_used | SMALLINT | NN |  | `[노출]` `ck_rating_history_used`: `seasons_used BETWEEN 1 AND 5 AND seasons_used = LEAST(seq_no, 5)`. |
|  | 생성일시 | created_at | TIMESTAMPTZ | NN | now() | `[내부]` |

### 11.4 Constraints and indexes / 제약과 인덱스

Notation follows 6.4 (표기는 6.4와 같다). `ScoreSchemaCatalogTest` compares this list with `pg_catalog`, and `ScoreConstraintTest` breaks each rule once. / `ScoreSchemaCatalogTest`가 이 목록을 `pg_catalog`와 대조하고 `ScoreConstraintTest`가 규칙마다 한 번씩 깬다.

| 이름 | 종류 | 테이블 | 정의 |
|---|---|---|---|
| pk_season_score | PK | season_score | (season_id) |
| fk_season_score_season | FK | season_score | (season_id, member_id) → season (id, member_id) (R37) |
| idx_season_score_member | IDX | season_score | (member_id) |
| ck_season_score_version | CK | season_score | score_version <> '' |
| ck_season_score_score | CK | season_score | score IS NULL OR (score >= 0 AND score <= 100 AND score <> 'NaN'::numeric) |
| ck_season_score_result | CK | season_score | result_score IS NULL OR (result_score >= 0 AND result_score <= 100 AND result_score <> 'NaN'::numeric) |
| ck_season_score_process | CK | season_score | process_score >= 0 AND process_score <= 100 AND process_score <> 'NaN'::numeric |
| ck_season_score_score_pair | CK | season_score | (score IS NULL) = (result_score IS NULL) |
| ck_season_score_sharpe | CK | season_score | sharpe, bench_sharpe and sharpe_diff are not 'NaN' |
| ck_season_score_diff_percentile | CK | season_score | sharpe_diff_percentile IS NULL OR 0 <= value <= 1 (not NaN) |
| ck_season_score_luck_percentile | CK | season_score | luck_percentile IS NULL OR 0 <= value <= 1 (not NaN) |
| ck_season_score_percentile_pair | CK | season_score | (sharpe_diff_percentile IS NULL) = (luck_percentile IS NULL) AND (sharpe_diff_percentile IS NULL) = (result_score IS NULL) |
| ck_season_score_risk … ck_season_score_nudge (9) | CK | season_score | one per item column (`ck_season_score_risk`, `_discipline`, `_diversification`, `_turnover`, `_consistency`, `_formation`, `_role`, `_noise`, `_nudge`): value IS NULL OR 0 <= value <= 100 (not NaN) |
| ck_season_score_process_items | CK | season_score | process_items BETWEEN 1 AND 9 AND process_items = num_nonnulls(the nine item scores) |
| ck_season_score_rating_exclusion | CK | season_score | rating_exclusion IN ('NOT_STARTED','NO_SCORE','BLIND') (V22) |
| ck_season_score_no_score | CK | season_score | score IS NOT NULL OR rating_exclusion IS NOT NULL |
| ck_season_score_no_score_null | CK | season_score | rating_exclusion IS DISTINCT FROM 'NO_SCORE' OR score IS NULL |
| ck_season_score_inputs | CK | season_score | jsonb_typeof(inputs) = 'object' |
| pk_rating_history | PK | rating_history | (id) |
| uq_rating_history_member_pillar_seq | UQ | rating_history | (member_id, pillar, seq_no) |
| uq_rating_history_season | UQ | rating_history | (season_id) |
| fk_rating_history_member | FK | rating_history | (member_id) → member.id (R38) |
| fk_rating_history_score | FK | rating_history | (season_id) → season_score.season_id (R39) |
| ck_rating_history_pillar | CK | rating_history | pillar IN ('MANAGER') |
| ck_rating_history_seq_no | CK | rating_history | seq_no >= 1 |
| ck_rating_history_rating | CK | rating_history | rating >= 0 AND rating <= 100 AND rating <> 'NaN'::numeric |
| ck_rating_history_used | CK | rating_history | seasons_used BETWEEN 1 AND 5 AND seasons_used = LEAST(seq_no, 5) |

**Counts / 개수:**

| 테이블 | PK | UNIQUE(제약) | UNIQUE 인덱스(`uq_`) | FK | CHECK | INDEX(`idx_`) |
|---|---|---|---|---|---|---|
| season_score | 1 | 0 | 0 | 1 | 23 | 1 |
| rating_history | 1 | 2 | 0 | 2 | 4 | 0 |
| **§11 소계** | **2** | **2** | **0** | **3** | **27** | **1** |

### 11.5 Rules DDL cannot enforce / DDL로 막지 못해 검사할 규칙

A `CHECK` sees one row only. The writer (MVP-18 PR B) keeps these rules and its tests check them. / `CHECK`는 한 행 안만 본다. 아래 규칙은 쓰는 쪽(MVP-18 PR B)이 지키고 그 시험이 검사한다.

| # | 규칙 | 검사하는 기능 |
|---|---|---|
| S1 | A `season_score` row exists only for a `FINISHED` season. / `season_score` 행은 `FINISHED` 시즌에만 있다. | MVP-18 PR B |
| S3 | A rating row's `member_id` is its score row's member. / 레이팅 행의 `member_id`는 점수 행의 회원이다. | MVP-18 PR B |
| S4 | `seq_no` is contiguous per (member, pillar) and follows the finish order of the counted seasons (the finish time of the last turn, then the season id). / `seq_no`는 (회원, 기둥)마다 빈틈이 없고 집계 시즌의 끝난 순서를 따른다(마지막 턴의 기록 시각, 그다음 시즌 번호). | MVP-18 PR B |
| S5 | A score row with a `rating_exclusion` has no rating row; a row without one has exactly one. / 제외 사유가 있는 점수 행에는 레이팅 행이 없고, 없는 행에는 정확히 하나 있다. | MVP-18 PR B |
| S6 | `rating_history.rating` equals the weighted mean of the member's last `seasons_used` counted scores (`RatingCalculator`). / `rating_history.rating`은 회원의 집계 점수 최근 `seasons_used`개의 가중 평균과 같다. | MVP-18 PR B |

## 12. Projection / 예상 분포

M2-06 (Flyway V9; the number is final at merge) adds one append-only table to the `public` schema. `projection` stores two projections per season: START (the team after turn-0 team building, at turn-0 prices) and END (the final team of a finished season). Rows are immutable and hold ratios only; won values are computed on read. The projection of the current team is computed on request and never stored (4, Q4). / M2-06(Flyway V9, 번호는 머지 때 확정)은 `public` 스키마에 추가 전용 테이블 하나를 더한다. `projection`은 시즌마다 예상 분포 두 개를 저장한다: START(0턴 팀 구성 뒤의 팀, 0턴 가격)와 END(끝난 시즌의 마지막 팀). 행은 바뀌지 않고 비율만 담으며, 원화 값은 읽을 때 계산한다. 현재 팀의 예상 분포는 요청 때 계산하고 저장하지 않는다(4절 Q4).

### 12.1 Relationship diagram / 관계도

`season` is a parent from another section, so only its name is drawn. / `season`은 다른 절의 부모라 이름만 그린다.

```mermaid
erDiagram
    SEASON ||..o{ PROJECTION : "R40"
```

### 12.2 Relationship summary / 관계 요약

| # | 부모 → 자식 | 카디널리티 | 선 | 근거 |
|---|---|---|---|---|
| R40 | `season` → `projection` | 1 : 0..2 | 비식별 `..` | `fk_projection_season`. At most one row per phase, enforced by `uq_projection_season_phase` (`season_id`, `phase`). / 시즌마다 시점당 많아야 한 행이며 `uq_projection_season_phase`가 막는다. |

### 12.3 Entity definitions / 엔티티 정의서

The exposure tag (`[노출]`/`[내부]`) leads each comment. The FK is `ON DELETE RESTRICT ON UPDATE RESTRICT` (2). The table is append-only: the application role may only SELECT and INSERT (`db/callback/afterMigrate.sql`), and the JPA entity is `@Immutable` with no setters. `history_digest` is `VARCHAR(64)` with a CHECK instead of `CHAR(64)`, so Hibernate's schema check sees one string type. / 코멘트 맨 앞에 노출 태그를 둔다. FK는 `ON DELETE RESTRICT ON UPDATE RESTRICT`(2절)다. 이 테이블은 추가 전용이라 애플리케이션 역할은 SELECT와 INSERT만 하고(`db/callback/afterMigrate.sql`) JPA 엔티티는 `@Immutable`이며 setter가 없다. `history_digest`는 `CHAR(64)`가 아니라 `VARCHAR(64)`와 CHECK다 — Hibernate 스키마 검사가 문자열 타입 하나만 보게 하려는 것이다.

#### Projection / 예상 분포 (projection)

| 키 | 논리명 | 물리명 | 타입 | NULL | 기본값 | 코멘트 |
| --- | --- | --- | --- | --- | --- | --- |
| PK | 번호 | id | BIGINT | NN | IDENTITY | `[내부]` `pk_projection`. |
| FK | 시즌번호 | season_id | BIGINT | NN |  | `[내부]` → season.id (R40). `fk_projection_season`; part of `uq_projection_season_phase`. |
|  | 시점 | phase | VARCHAR(5) | NN |  | `[노출]` `ck_projection_phase`: `phase IN ('START','END')`. The constants equal the Java `ProjectionPhase`. |
|  | 기준 턴 번호 | turn_no | SMALLINT | NN |  | `[노출]` `ck_projection_turn_no`: `turn_no >= 0`. START = 0, END = the season's `path_length` (checked by the service test, not by DDL). |
|  | 기준 총 평가액 | total_value | NUMERIC(19,4) | NN |  | `[노출]` `ck_projection_total_value`: whole won above 0, NaN rejected. Cash plus holdings valued at the prices of `turn_no`; the base that turns the stored ratios into won. / 현금과 보유를 `turn_no`의 가격으로 평가한 값. 저장한 비율을 원화로 바꾸는 기준이다. |
|  | 내다본 턴 수 | horizon_turns | SMALLINT | NN |  | `[노출]` `ck_projection_horizon_turns`: 60 or 120. 120 is asked first; 60 is stored when the history cannot carry 120. / 120을 먼저 묻고, 이력이 받쳐 주지 못하면 60을 저장한다. |
|  | 경로 수 | path_count | INTEGER | NN |  | `[노출]` `ck_projection_path_count`: 100–5000. |
|  | 엔진에 보낸 포트폴리오 | request | JSONB | NN |  | `[내부]` `ck_projection_request`: a JSON object with `riskLimit`, `summaryTurns` and `portfolios` (the TEAM shares). No seed and no base date; those are `season` columns. |
|  | 엔진 결과 | result | JSONB | NN |  | `[노출]` `ck_projection_result`: a JSON array, the engine's `portfolios` with ratios as strings (value multiples, drawdowns, probabilities). No month, no won amount, no per-path value. The response turns the multiples into won with `total_value`. |
|  | 예상 분포 버전 | projection_version | VARCHAR(20) | NN |  | `[내부]` `ck_projection_versions`: not empty. First value `m2-pj-v1`. |
|  | 엔진 버전 | engine_version | VARCHAR(20) | NN |  | `[내부]` `ck_projection_versions`: not empty. First value `m2-sb6-v1`; `m2-sbc6-v1` is allowed by the column but projections stay `m2-sb6-v1` (M2-09). |
|  | 이력 요약 | history_digest | VARCHAR(64) | NN |  | `[내부]` `ck_projection_history_digest`: `^[0-9a-f]{64}$`. The engine's SHA-256 of the history it read; stored, not recomputed in Java. / 엔진이 읽은 이력의 SHA-256이다. 저장만 하고 Java에서 다시 계산하지 않는다. |
|  | 생성일시 | created_at | TIMESTAMPTZ | NN | now() | `[내부]` |

### 12.4 Constraints and indexes / 제약과 인덱스

Notation follows 6.4 (표기는 6.4와 같다). `ProjectionSchemaTest` compares this list with `pg_catalog` and breaks each rule once. / `ProjectionSchemaTest`가 이 목록을 `pg_catalog`와 대조하고 규칙마다 한 번씩 깬다.

| 이름 | 종류 | 테이블 | 정의 |
|---|---|---|---|
| pk_projection | PK | projection | (id) |
| uq_projection_season_phase | UQ | projection | (season_id, phase) |
| fk_projection_season | FK | projection | (season_id) → season.id (R40) |
| ck_projection_phase | CK | projection | phase IN ('START','END') |
| ck_projection_turn_no | CK | projection | turn_no >= 0 |
| ck_projection_total_value | CK | projection | total_value > 0 AND total_value = ROUND(total_value, 0) AND total_value <> 'NaN'::numeric |
| ck_projection_horizon_turns | CK | projection | horizon_turns IN (60, 120) |
| ck_projection_path_count | CK | projection | path_count BETWEEN 100 AND 5000 |
| ck_projection_request | CK | projection | jsonb_typeof(request) = 'object' |
| ck_projection_result | CK | projection | jsonb_typeof(result) = 'array' |
| ck_projection_versions | CK | projection | projection_version <> '' AND engine_version <> '' |
| ck_projection_history_digest | CK | projection | history_digest ~ '^[0-9a-f]{64}$' |
| ck_projection_start_turn | CK | projection | phase <> 'START' OR turn_no = 0 (added by Flyway V10, the number is final at merge / V10에서 더함, 번호는 머지 때 확정) |

**Counts / 개수:**

| 테이블 | PK | UNIQUE(제약) | UNIQUE 인덱스(`uq_`) | FK | CHECK | INDEX(`idx_`) |
|---|---|---|---|---|---|---|
| projection | 1 | 1 | 0 | 1 | 9 | 0 |
| **§12 소계** | **1** | **1** | **0** | **1** | **9** | **0** |

### 12.5 Rules DDL cannot enforce / DDL로 막지 못해 검사할 규칙

A `CHECK` sees one row only. The writer (`ProjectionService`) keeps these rules and its tests check them. / `CHECK`는 한 행 안만 본다. 아래 규칙은 쓰는 쪽(`ProjectionService`)이 지키고 그 시험이 검사한다.

| # | 규칙 | 검사하는 기능 |
|---|---|---|
| J1 | A START row exists only once the season is past turn 0; an END row only for a `FINISHED` season. / START 행은 시즌이 0턴을 지난 뒤에만, END 행은 `FINISHED` 시즌에만 있다. | M2-06 |
| J2 | `turn_no` is 0 for START and the season's `path_length` for END. / `turn_no`는 START에서 0, END에서 시즌의 `path_length`다. | M2-06 |
| J3 | `total_value` equals cash plus the holdings valued at `turn_price(turn_no)` for the team the row was built from. / `total_value`는 행을 만든 팀의 현금에 보유를 `turn_price(turn_no)`로 평가해 더한 값과 같다. | M2-06 |
| J4 | The request carries the season seed and base date only on the wire, never in `request`; nothing in a row is read from `season_path`. / 시드와 기준일은 엔진에 보내는 요청에만 실리고 `request`에는 없으며, 행의 어떤 값도 `season_path`에서 읽지 않는다. | M2-06 |
| J5 | START cash is the balance after the last ledger row that is the opening deposit or refers to a turn-0 order. An `ADJUSTMENT` row without such a reference is not part of START; when `ADJUSTMENT` gets a writer, it must reference the order or this rule changes. / START 현금은 입금 또는 0턴 주문을 가리키는 마지막 원장 행의 거래 후 잔액이다. 그런 참조가 없는 `ADJUSTMENT` 행은 START에 들어가지 않는다. `ADJUSTMENT`에 쓰는 쪽이 생기면 주문을 참조하게 하거나 이 규칙을 바꾼다. | M2-06 |

## 13. Persona version / 페르소나 버전

AG-04 PR B (Flyway V15; the number is final at merge) adds one append-only table to the `public` schema. `persona_version` records each released persona version with the SHA-256 of its file, the first time a season starts with it. The runner supplies the three values; Spring never reads persona files. `season_agent_config` gets a foreign key to it on (key, version, hash), so a season cannot name a version or a hash the server has not recorded. The agent tables of Flyway V6 (`agent_profile`, `season_agent_config`, `agent_call`) are still described only in the sketches of 3.2; their full definitions are not part of this section. / AG-04 PR B(Flyway V15, 번호는 머지 때 확정)는 `public` 스키마에 추가 전용 테이블 하나를 더한다. `persona_version`은 출시된 페르소나 버전마다 파일의 SHA-256을 그 버전으로 처음 시즌을 시작할 때 기록한다. 세 값은 러너가 주며 Spring은 페르소나 파일을 읽지 않는다. `season_agent_config`는 이 테이블을 (키, 버전, 해시)로 가리키는 외래 키를 얻어, 서버가 기록하지 않은 버전이나 해시를 시즌이 쓸 수 없다. Flyway V6의 에이전트 테이블(`agent_profile`, `season_agent_config`, `agent_call`)은 아직 3.2의 스케치에만 있고 이 절에서 정의하지 않는다.

### 13.1 Relationship diagram / 관계도

`season_agent_config` is a child from another section, so only its name is drawn. / `season_agent_config`는 다른 절의 자식이라 이름만 그린다.

```mermaid
erDiagram
    PERSONA_VERSION ||..o{ SEASON_AGENT_CONFIG : "R43"
```

### 13.2 Relationship summary / 관계 요약

| # | 부모 → 자식 | 카디널리티 | 선 | 근거 |
|---|---|---|---|---|
| R43 | `persona_version` → `season_agent_config` | 1 : 0..N | 비식별 `..` | `fk_season_agent_config_persona` on (`persona_key`, `persona_version`, `persona_sha256`) → `uq_persona_version_key_version_sha`. The hash is part of the key, so the database refuses a config row whose hash differs from the recorded one (P1). / 해시가 키에 들어 있어, 설정 행의 해시가 기록된 해시와 다르면 DB가 거절한다(P1). |

### 13.3 Entity definitions / 엔티티 정의서

The FK is `ON DELETE RESTRICT ON UPDATE RESTRICT` (2). The table is append-only: the application role may only SELECT and INSERT (`db/callback/afterMigrate.sql`), and the JPA entity is `@Immutable` with no setters. V15 fills it from the recorded `season_agent_config` rows (one row per recorded version, `display_name` from the agent member's name) and stops with an error when one version has two hashes or one hash has two versions. / FK는 `ON DELETE RESTRICT ON UPDATE RESTRICT`(2절)다. 이 테이블은 추가 전용이라 애플리케이션 역할은 SELECT와 INSERT만 하고 JPA 엔티티는 `@Immutable`이며 setter가 없다. V15는 기록된 `season_agent_config` 행으로 채우고(기록된 버전마다 한 행, `display_name`은 에이전트 회원 이름), 한 버전에 해시가 둘이거나 한 해시에 버전이 둘이면 오류로 멈춘다.

#### Persona version / 페르소나 버전 (persona_version)

| 키 | 논리명 | 물리명 | 타입 | NULL | 기본값 | 코멘트 |
| --- | --- | --- | --- | --- | --- | --- |
| PK | 페르소나 키 | persona_key | VARCHAR(64) | NN |  | `[내부]` `pk_persona_version` with `version`. `ck_persona_version_key`: `^[a-z0-9]+(-[a-z0-9]+)*$`, the same rule as `agent_profile.persona_key`. |
| PK | 버전 | version | INTEGER | NN |  | `[내부]` `ck_persona_version_version`: `version >= 1`. |
|  | 파일 해시 | sha256 | VARCHAR(64) | NN |  | `[내부]` `ck_persona_version_sha256`: `^[0-9a-f]{64}$`. `uq_persona_version_sha` (`persona_key`, `sha256`): one hash belongs to one version of a persona. |
|  | 표시 이름 | display_name | VARCHAR(50) | NN |  | `[내부]` `ck_persona_version_display_name`: not empty, no leading or trailing space. Taken from the persona file of the first start. |
|  | 기록일시 | created_at | TIMESTAMPTZ | NN | now() | `[내부]` |

### 13.4 Constraints and indexes / 제약과 인덱스

Notation follows 6.4 (표기는 6.4와 같다). `FlywayV15UpgradeTest` breaks each rule once by name. / `FlywayV15UpgradeTest`가 규칙마다 이름으로 한 번씩 깬다.

| 이름 | 종류 | 테이블 | 정의 |
|---|---|---|---|
| pk_persona_version | PK | persona_version | (persona_key, version) |
| uq_persona_version_sha | UQ | persona_version | (persona_key, sha256) |
| ck_persona_version_key | CK | persona_version | persona_key ~ '^[a-z0-9]+(-[a-z0-9]+)*$' |
| ck_persona_version_version | CK | persona_version | version >= 1 |
| ck_persona_version_sha256 | CK | persona_version | sha256 ~ '^[0-9a-f]{64}$' |
| ck_persona_version_display_name | CK | persona_version | display_name <> '' AND display_name = btrim(display_name) |
| uq_persona_version_key_version_sha | UQ | persona_version | (persona_key, version, sha256) — the target of `fk_season_agent_config_persona`; redundant with the primary key on purpose |
| fk_season_agent_config_persona | FK | season_agent_config | (persona_key, persona_version, persona_sha256) → persona_version (persona_key, version, sha256) (R43) |

**Counts / 개수:**

| 테이블 | PK | UNIQUE(제약) | UNIQUE 인덱스(`uq_`) | FK | CHECK | INDEX(`idx_`) |
|---|---|---|---|---|---|---|
| persona_version | 1 | 2 | 0 | 0 | 4 | 0 |
| season_agent_config (added by V15) | 0 | 0 | 0 | 1 | 0 | 0 |
| **§13 소계** | **1** | **2** | **0** | **1** | **4** | **0** |

### 13.5 Rules DDL cannot enforce / DDL로 막지 못해 검사할 규칙

| # | 규칙 | 검사하는 기능 |
|---|---|---|
| P1 | (Enforced by the DDL since the 3-column FK; kept here for the service side.) A `season_agent_config` row carries the same `persona_sha256` as the `persona_version` row it names. `PersonaVersionService.pin` runs in the start transaction and answers another hash for a recorded version with `PERSONA_VERSION_CONFLICT` before the database has to refuse. / (3열 FK부터 DDL이 막는다. 서비스 쪽을 위해 남긴다.) `season_agent_config` 행의 `persona_sha256`은 가리키는 `persona_version` 행의 해시와 같다. `PersonaVersionService.pin`이 시작 트랜잭션 안에서 돌며 기록된 버전의 다른 해시를 DB가 거절하기 전에 `PERSONA_VERSION_CONFLICT`로 답한다. | AG-04 PR B |
| P2 | A new version is at least the newest recorded version of the persona; a lower one is refused (`PERSONA_VERSION_STALE`), and bytes already recorded under another version are refused (`PERSONA_VERSION_CONFLICT`). / 새 버전은 그 페르소나의 기록된 최신 버전 이상이어야 하고, 낮으면 거절하며(`PERSONA_VERSION_STALE`) 다른 버전으로 이미 기록된 해시도 거절한다(`PERSONA_VERSION_CONFLICT`). | AG-04 PR B |
| P3 | Two starts of one persona run one after the other: the service takes a transaction-level advisory lock on the persona key before it reads the table. / 한 페르소나의 시작 둘은 차례로 돈다: 서비스가 표를 읽기 전에 페르소나 키에 트랜잭션 수준 자문 잠금을 건다. | AG-04 PR B |

## 14. League / 리그

AG-04 PR C1 (Flyway V16; the number is final at merge) adds two tables to the `public` schema: `league`, a manual same-seed group, and `league_entry`, one season in a league. A league holds one seed drawn by the server and the season settings every entry must share; the seed is never put in a response. PR C2 (no migration) adds the entry through the season start, the equality checks, the review hold and the narrow UPDATE grant of `league` (rules L4–L7). / AG-04 PR C1(Flyway V16, 번호는 머지 때 확정)은 `public` 스키마에 테이블 둘을 더한다. `league`는 수동 같은 시드 묶음, `league_entry`는 리그 안의 시즌 하나다. 리그는 서버가 뽑은 시드 하나와 모든 참가가 같아야 하는 시즌 설정을 갖고, 시드는 어떤 응답에도 싣지 않는다. PR C2(마이그레이션 없음)는 시즌 시작을 통한 참가, 같음 검사, 복기 보류, `league`의 좁은 UPDATE 권한을 더한다(규칙 L4–L7).

### 14.1 Relationship diagram / 관계도

`member` and `season` are parents from other sections, so only their names are drawn. / `member`와 `season`은 다른 절의 부모라 이름만 그린다.

```mermaid
erDiagram
    MEMBER ||..o{ LEAGUE : "R44"
    LEAGUE ||--o{ LEAGUE_ENTRY : "R45"
    SEASON ||--o| LEAGUE_ENTRY : "R46"
```

### 14.2 Relationship summary / 관계 요약

| # | 부모 → 자식 | 카디널리티 | 선 | 근거 |
|---|---|---|---|---|
| R44 | `member` → `league` | 1 : 0..N | 비식별 `..` | `fk_league_owner` on (`owner_member_id`, `owner_kind`) → `uq_member_id_kind`; `ck_league_owner_human_only` fixes `owner_kind = 'HUMAN'`, so an agent member cannot own a league (the D29 pattern of `agent_profile`). / 에이전트 회원은 리그를 소유할 수 없다(`agent_profile`의 D29 패턴). |
| R45 | `league` → `league_entry` | 1 : 0..N | 식별 `--` | `fk_league_entry_league`; the league is part of the key. / 리그가 키의 일부다. |
| R46 | `season` → `league_entry` | 1 : 0..1 | 식별 `--` | `fk_league_entry_season` on (`season_id`, `member_id`) → `uq_season_id_member`, so the entry's member is the season's own member; `uq_league_entry_season` puts a season in at most one league. / 참가의 회원은 시즌 자신의 회원이다. 한 시즌은 최대 한 리그에만 든다. |

### 14.3 Entity definitions / 엔티티 정의서

All FKs are `ON DELETE RESTRICT ON UPDATE RESTRICT` (2). `league` is a state table: the application role gets SELECT and INSERT, and UPDATE only on `status`, `closed_at`, `version`, `updated_at` (a column-level grant in `db/callback/afterMigrate.sql`, also checked by `db/roles/antlab_owner_app.sql`), so the seed, dates and money settings cannot be rewritten even by a bug; the entity also has `updatable = false` on them; `league_entry` is append-only: the application role may only SELECT and INSERT (`db/callback/afterMigrate.sql`) and the JPA entity is `@Immutable`. / FK는 모두 `ON DELETE RESTRICT ON UPDATE RESTRICT`(2절)다. `league`는 상태 테이블이고(앱 역할은 SELECT·INSERT와 `status`, `closed_at`, `version`, `updated_at`에 대한 열 단위 UPDATE만 갖는다. 시드·날짜·돈 설정은 버그가 있어도 고쳐 쓸 수 없다. 엔티티에도 `updatable = false`가 있다), `league_entry`는 추가 전용이다.

#### League / 리그 (league)

| 키 | 논리명 | 물리명 | 타입 | NULL | 기본값 | 코멘트 |
| --- | --- | --- | --- | --- | --- | --- |
| PK | 리그번호 | id | BIGINT | NN | IDENTITY | `[내부]` |
| FK | 소유자 회원번호 | owner_member_id | BIGINT | NN |  | `[내부]` `fk_league_owner` with `owner_kind`. |
|  | 소유자 회원 종류 | owner_kind | VARCHAR(5) | NN | 'HUMAN' | `[내부]` `ck_league_owner_human_only`. |
|  | 이름 | name | VARCHAR(50) | NN |  | `[노출]` `ck_league_name`: not empty, no leading or trailing space. |
|  | 상태 | status | VARCHAR(6) | NN | 'OPEN' | `[노출]` `ck_league_status`: `OPEN`, `CLOSED`. |
|  | 시드 | seed | BIGINT | NN |  | `[내부]` Drawn by the server at creation; never in a response. |
|  | 경로 길이 | path_length | SMALLINT | NN |  | `[노출]` `ck_league_path_length`: `> 0` (12, 24 or 60 is a service rule, like `season`). |
|  | 기준일 | base_date | DATE | NN |  | `[내부]` Pool base date at creation. |
|  | 엔진 버전 | engine_version | VARCHAR(20) | NN |  | `[내부]` `ck_league_engine_version`: not empty. From the path generated once at creation. |
|  | 데이터 스냅샷 날짜 | data_snapshot_date | DATE | NN |  | `[내부]` |
|  | 초기 자금 | initial_cash | NUMERIC(19,4) | NN |  | `[내부]` `ck_league_initial_cash_pos`, `ck_league_initial_cash_won` (whole won, not NaN), as `season`. |
|  | 국내 수수료율 | fee_rate_kr | NUMERIC(12,8) | NN |  | `[내부]` `ck_league_fee_rate_kr`: `>= 0 AND < 1` (NaN fails). |
|  | 미국 수수료율 | fee_rate_us | NUMERIC(12,8) | NN |  | `[내부]` `ck_league_fee_rate_us`: same. |
|  | 환전 비용률 | fx_spread_rate | NUMERIC(12,8) | NN |  | `[내부]` `ck_league_fx_spread_rate`: same. |
|  | 최대 참가 수 | max_entries | SMALLINT | NN |  | `[노출]` `ck_league_max_entries`: 2 to 20. |
|  | 마감일시 | closed_at | TIMESTAMPTZ | NULL |  | `[내부]` `ck_league_closed_at`: set exactly when `status = 'CLOSED'`. |
|  | 버전 | version | BIGINT | NN | 0 | `[내부]` Optimistic lock version. |
|  | 생성일시 | created_at | TIMESTAMPTZ | NN | now() | `[내부]` |
|  | 수정일시 | updated_at | TIMESTAMPTZ | NN | now() | `[내부]` |

#### League entry / 리그 참가 (league_entry)

| 키 | 논리명 | 물리명 | 타입 | NULL | 기본값 | 코멘트 |
| --- | --- | --- | --- | --- | --- | --- |
| PK, FK | 리그번호 | league_id | BIGINT | NN |  | `[내부]` `pk_league_entry` with `season_id`. |
| PK, FK | 시즌번호 | season_id | BIGINT | NN |  | `[내부]` `uq_league_entry_season`: a season is in one league at most. |
| FK | 회원번호 | member_id | BIGINT | NN |  | `[내부]` `fk_league_entry_season` with `season_id`; `uq_league_entry_member` (`league_id`, `member_id`): one seat per member per league. |
|  | 참가일시 | created_at | TIMESTAMPTZ | NN | now() | `[내부]` |

### 14.4 Constraints and indexes / 제약과 인덱스

Notation follows 6.4 (표기는 6.4와 같다). `FlywayV16UpgradeTest` breaks each rule once by name. / `FlywayV16UpgradeTest`가 규칙마다 이름으로 한 번씩 깬다.

| 이름 | 종류 | 테이블 | 정의 |
|---|---|---|---|
| pk_league | PK | league | (id) |
| fk_league_owner | FK | league | (owner_member_id, owner_kind) → member (id, kind) (R44) |
| ck_league_owner_human_only | CK | league | owner_kind = 'HUMAN' |
| ck_league_name | CK | league | name <> '' AND name = btrim(name) |
| ck_league_status | CK | league | status IN ('OPEN','CLOSED') |
| ck_league_path_length | CK | league | path_length > 0 |
| ck_league_engine_version | CK | league | engine_version <> '' |
| ck_league_initial_cash_pos | CK | league | initial_cash > 0 |
| ck_league_initial_cash_won | CK | league | initial_cash = ROUND(initial_cash, 0) AND initial_cash <> 'NaN'::numeric |
| ck_league_fee_rate_kr | CK | league | fee_rate_kr >= 0 AND fee_rate_kr < 1 |
| ck_league_fee_rate_us | CK | league | fee_rate_us >= 0 AND fee_rate_us < 1 |
| ck_league_fx_spread_rate | CK | league | fx_spread_rate >= 0 AND fx_spread_rate < 1 |
| ck_league_max_entries | CK | league | max_entries BETWEEN 2 AND 20 |
| ck_league_closed_at | CK | league | (status = 'CLOSED') = (closed_at IS NOT NULL) |
| idx_league_owner | IDX | league | (owner_member_id) |
| pk_league_entry | PK | league_entry | (league_id, season_id) |
| uq_league_entry_season | UQ | league_entry | (season_id) |
| uq_league_entry_member | UQ | league_entry | (league_id, member_id) |
| fk_league_entry_league | FK | league_entry | (league_id) → league (id) (R45) |
| fk_league_entry_season | FK | league_entry | (season_id, member_id) → season (id, member_id) (R46) |

**Counts / 개수:**

| 테이블 | PK | UNIQUE(제약) | UNIQUE 인덱스(`uq_`) | FK | CHECK | INDEX(`idx_`) |
|---|---|---|---|---|---|---|
| league | 1 | 0 | 0 | 1 | 12 | 1 |
| league_entry | 1 | 2 | 0 | 2 | 0 | 0 |
| **§14 소계** | **2** | **2** | **0** | **3** | **12** | **1** |

### 14.5 Rules DDL cannot enforce / DDL로 막지 못해 검사할 규칙

| # | 규칙 | 검사하는 기능 |
|---|---|---|
| L1 | A league can be closed only when every seat is `FINISHED` or `VOID` by its effective status (an overdue pause is an abandon, not settled); closing a closed league changes nothing. The close takes the league row lock first. / 모든 참가가 유효 상태로 `FINISHED` 또는 `VOID`일 때만 닫을 수 있다(기한이 지난 일시 정지는 포기이지 끝난 것이 아니다). 닫힌 리그를 다시 닫아도 바뀌지 않는다. 닫을 때 리그 행 잠금을 먼저 건다. | AG-04 PR C1 |
| L2 | The league owner is the owner the runner is configured with; another owner's league and a missing league give the same `NOT_FOUND`. / 리그 소유자는 러너에 설정된 소유자이고, 다른 소유자의 리그와 없는 리그는 같은 `NOT_FOUND`다. | AG-04 PR C1 |
| L3 | A league answer carries no seed, date, engine version or money setting. / 리그 응답은 시드·날짜·엔진 버전·돈 설정을 싣지 않는다. | AG-04 PR C1 (`AgentRunnerContractTest`) |
| L4 | An entry is the normal season start with the league's stored seed and length. Order: member row lock, league row lock, then the checks. Only the league owner (human) and the owner's agents may enter; another owner's league and a missing one give the same `NOT_FOUND`. A closed league is `LEAGUE_CLOSED`, a held seat `LEAGUE_SEAT_TAKEN` (a void or abandoned entry keeps its seat), all seats taken `LEAGUE_FULL`; a path length other than the league's is `INVALID_ARGUMENT`. / 참가는 리그에 저장된 시드와 길이로 하는 보통의 시즌 시작이다. 순서는 회원 행 잠금, 리그 행 잠금, 검사다. 리그 소유자(사람)와 그 소유자의 에이전트만 참가하고, 다른 소유자의 리그와 없는 리그는 같은 `NOT_FOUND`다. 닫힌 리그는 `LEAGUE_CLOSED`, 이미 가진 자리는 `LEAGUE_SEAT_TAKEN`(무효·포기한 참가도 자리를 지킨다), 자리가 다 차면 `LEAGUE_FULL`, 리그와 다른 경로 길이는 `INVALID_ARGUMENT`다. | AG-04 PR C2 |
| L5 | After the season is created, its engine version, base date, snapshot date, seed, path length and money settings must equal the league's, and its month-block sequence must equal the first seat's (only a count of shared turns is read); otherwise `LEAGUE_STALE` and the whole entry rolls back. / 시즌을 만든 뒤 엔진 버전·기준일·스냅샷 날짜·시드·경로 길이·돈 설정이 리그와 같고 월 블록 순서가 첫 참가와 같아야 한다(같은 턴 수만 센다). 아니면 `LEAGUE_STALE`이고 참가 전체가 되돌아간다. | AG-04 PR C2 |
| L6 | The review of a `FINISHED` league season is `LEAGUE_OPEN` while the league is open; the status check (`SEASON_NOT_FINISHED`) comes first. The review shows real months and the seed, which would tell seats still playing what comes (PLAN §4.1-6, league seasons only). / `FINISHED` 리그 시즌의 복기는 리그가 열려 있는 동안 `LEAGUE_OPEN`이고, 상태 검사(`SEASON_NOT_FINISHED`)가 먼저다. 복기는 실제 달과 시드를 보여 주어 아직 두는 자리에 앞날을 알려 준다(PLAN §4.1-6, 리그 시즌만). | AG-04 PR C2 |
| L7 | Lock order on every path that takes both: member row first, then the league row. `close` takes only the league row, and `create` locks the owner member before the insert, so no path waits on a league row while holding a league-first order. The weekly cap and the active-season limit count league seasons like any season. / 둘을 모두 잡는 모든 경로에서 회원 행이 먼저, 리그 행이 나중이다. `close`는 리그 행만 잡고 `create`는 넣기 전에 소유자 회원을 잠그므로 리그 행을 먼저 잡는 경로가 없다. 주간 상한과 진행 중 시즌 상한은 리그 시즌도 센다. | AG-04 PR C2 |

## 15. Agent memory / 에이전트 기억

AG-05 PR B (Flyway V18; the number is final at merge) adds two append-only tables to the `public` schema. `agent_reflection` holds what an agent wrote about one finished season after the leak filter `memory-filter/1`: an accepted body, or the fixed codes of a discard. `agent_memory` holds each released version of the agent's operating note, written only from an accepted reflection. A season pins one version at its start (`season_agent_config.memory_version`) and reads only that version; older versions stay readable because comparisons need them. V18 also lets `agent_call` record the two memory call kinds and gives `league` a pointer to its same-seed group root. This differs from the one-table sketch of 3.2 on purpose: a discarded reflection has a row, and the two layers keep their own keys. / AG-05 PR B(Flyway V18, 번호는 머지 때 확정)는 `public` 스키마에 추가 전용 테이블 둘을 더한다. `agent_reflection`은 에이전트가 끝난 시즌 하나에 대해 쓴 글을 누출 필터 `memory-filter/1`을 거친 뒤 담는다: 채택된 본문이거나 폐기 사유의 고정 코드다. `agent_memory`는 운용 노트의 출시된 버전마다 한 행이고 채택된 복기에서만 만든다. 시즌은 시작할 때 버전 하나를 고정하고(`season_agent_config.memory_version`) 그 버전만 읽는다. 비교에 필요하므로 이전 버전도 읽을 수 있다. V18은 `agent_call`이 메모리 호출 두 종류를 기록하게 하고, `league`에 같은 시드 묶음의 뿌리를 가리키는 열을 준다. 3.2의 한 테이블 스케치와 일부러 다르다: 폐기한 복기에도 행이 있고, 두 층이 각자의 키를 갖는다.

### 15.1 Relationship diagram / 관계도

```mermaid
erDiagram
    SEASON ||--o| AGENT_REFLECTION : "R47"
    AGENT_PROFILE ||..o{ AGENT_REFLECTION : "R48"
    AGENT_PROFILE ||--o{ AGENT_MEMORY : "R49"
    AGENT_REFLECTION ||..o| AGENT_MEMORY : "R50"
    AGENT_MEMORY |o..o{ SEASON_AGENT_CONFIG : "R51"
    LEAGUE |o..o{ LEAGUE : "R52"
```

### 15.2 Relationship summary / 관계 요약

| # | 부모 → 자식 | 카디널리티 | 선 | 근거 |
|---|---|---|---|---|
| R47 | `season` → `agent_reflection` | 1 : 0..1 | 식별 `--` | `fk_agent_reflection_season` on (`season_id`, `member_id`) → `uq_season_id_member`, so the reflection's member is the season's own member; the key is `season_id`, which gives one outcome per season. / 복기의 회원은 시즌 자신의 회원이다. 기본 키 `season_id`가 시즌당 결과 하나를 만든다. |
| R48 | `agent_profile` → `agent_reflection` | 1 : 0..N | 비식별 `..` | `fk_agent_reflection_agent` (the agent-only rule, D29 pattern). / 에이전트 회원만(D29 패턴). |
| R49 | `agent_profile` → `agent_memory` | 1 : 0..N | 식별 `--` | `fk_agent_memory_agent`; the agent is part of the key (`member_id`, `version`). / 에이전트가 키의 일부다. |
| R50 | `agent_reflection` → `agent_memory` | 1 : 0..1 | 비식별 `..` | `fk_agent_memory_source` on (`source_season_id`, `member_id`, `source_outcome`) → `uq_agent_reflection_source` (`season_id`, `member_id`, `outcome`). `ck_agent_memory_source_outcome` fixes `source_outcome = 'ACCEPTED'`, so a discarded reflection cannot make a version and another agent's reflection cannot either (the D29 pattern); `uq_agent_memory_source` lets a reflection make at most one version. / 폐기한 복기와 다른 에이전트의 복기는 버전을 만들 수 없다(D29 패턴). 복기 하나는 버전 하나만 만든다. |
| R51 | `agent_memory` → `season_agent_config` | 0..1 : 0..N | 비식별 `..` | `fk_season_agent_config_memory` on (`member_id`, `memory_version`) → `agent_memory` (`member_id`, `version`); a NULL `memory_version` (no memory) is not checked (`MATCH SIMPLE`). The season config of agent A can therefore pin only a version of agent A. / `memory_version`이 NULL이면(기억 없음) 검사하지 않는다. 에이전트 A의 시즌 설정은 A의 버전만 고정할 수 있다. |
| R52 | `league` → `league` | 0..1 : 0..N | 비식별 `..` | `fk_league_seed_league` on `seed_league_id`, set only on a sibling league created with the same seed as an earlier one and always pointing at the group root (service rule); `ck_league_seed_league_not_self`. / 앞선 리그와 같은 시드로 만든 형제 리그에만 두고 늘 묶음의 뿌리를 가리킨다(서비스 규칙). |

### 15.3 Entity definitions / 엔티티 정의서

All FKs are `ON DELETE RESTRICT ON UPDATE RESTRICT` (2). Both tables are append-only: the application role may only SELECT and INSERT (`db/callback/afterMigrate.sql`, class APPEND) and the JPA entities are `@Immutable`, so a version is never rewritten. Version n+1 is written only when n exists, in one transaction under a row lock of `agent_profile` (a service rule, 15.5). Texts are bounded by the JSON schemas `docs/api/season-reflection-1.schema.json` and `docs/api/operating-note-1.schema.json` and by the filter caps (600 and 2,000 code points after NFC), not by a column length. / FK는 모두 `ON DELETE RESTRICT ON UPDATE RESTRICT`(2절)다. 두 테이블은 추가 전용이다: 앱 역할은 SELECT·INSERT만 갖고(`db/callback/afterMigrate.sql`, APPEND 등급) JPA 엔티티는 `@Immutable`이라 버전은 다시 쓰이지 않는다. 버전 n+1은 n이 있을 때만, `agent_profile` 행 잠금 아래 한 트랜잭션에서 쓴다(서비스 규칙, 15.5). 글의 길이는 열 길이가 아니라 위 JSON 스키마와 필터 상한(NFC 뒤 코드 포인트 600, 2,000)이 정한다.

#### Agent reflection / 에이전트 시즌 복기 (agent_reflection)

| 키 | 논리명 | 물리명 | 타입 | NULL | 기본값 | 코멘트 |
| --- | --- | --- | --- | --- | --- | --- |
| PK | 시즌번호 | season_id | BIGINT | NN |  | `[내부]` `pk_agent_reflection`; `fk_agent_reflection_season` with `member_id`. |
| FK | 에이전트 회원번호 | member_id | BIGINT | NN |  | `[내부]` `fk_agent_reflection_agent`; `uq_agent_reflection_source` (`season_id`, `member_id`, `outcome`) is the target of `fk_agent_memory_source`. `idx_agent_reflection_member`. |
|  | 결과 | outcome | VARCHAR(9) | NN |  | `[내부]` `ck_agent_reflection_outcome`: `ACCEPTED`, `DISCARDED`. |
|  | 걸러 낸 복기 본문 | body | JSONB | NULL |  | `[노출]` `season-reflection/1`, shown to that agent and its owner only. `ck_agent_reflection_body`: not NULL exactly when `ACCEPTED`; `ck_agent_reflection_body_object`: a JSON object. |
|  | 폐기 사유 코드 | discard_codes | JSONB | NULL |  | `[내부]` Array of fixed codes (filter codes, `SCHEMA`, `BUDGET`). `ck_agent_reflection_discard_codes`: not NULL exactly when `DISCARDED`; `ck_agent_reflection_discard_codes_array`: a JSON array. |
|  | 누출 필터 버전 | filter_version | VARCHAR(32) | NN |  | `[내부]` `mf1-` plus 12 hex of the terms file hash; `ck_agent_reflection_filter_version`: not empty. |
|  | 기록일시 | created_at | TIMESTAMPTZ | NN | now() | `[내부]` |

#### Agent memory / 에이전트 메모리 버전 (agent_memory)

| 키 | 논리명 | 물리명 | 타입 | NULL | 기본값 | 코멘트 |
| --- | --- | --- | --- | --- | --- | --- |
| PK, FK | 에이전트 회원번호 | member_id | BIGINT | NN |  | `[내부]` `pk_agent_memory` with `version`; `fk_agent_memory_agent`. |
| PK | 버전 | version | INTEGER | NN |  | `[노출]` `ck_agent_memory_version`: `>= 1`. The pin of a season is this number. |
| FK, UQ | 출처 시즌번호 | source_season_id | BIGINT | NN |  | `[내부]` `uq_agent_memory_source`: a reflection makes one version; `fk_agent_memory_source` with `member_id` and `source_outcome`. |
| FK | 출처 복기 결과 | source_outcome | VARCHAR(9) | NN | 'ACCEPTED' | `[내부]` `ck_agent_memory_source_outcome`: `= 'ACCEPTED'`. The JPA field is read-only so the database default applies. |
|  | 걸러 낸 운용 노트 | playbook | JSONB | NN |  | `[노출]` `operating-note/1`. `ck_agent_memory_playbook_object`: a JSON object. |
|  | 이전 노트 이어받음 | playbook_carried | BOOLEAN | NN |  | `[내부]` True when the rewrite failed twice and the previous playbook was kept (the first version uses the reflection's rule candidates instead). |
|  | 누출 필터 버전 | filter_version | VARCHAR(32) | NN |  | `[내부]` `ck_agent_memory_filter_version`: not empty. |
|  | 기록일시 | created_at | TIMESTAMPTZ | NN | now() | `[내부]` |

#### Changes to existing tables / 기존 테이블의 변경

| 테이블 | 변경 |
|---|---|
| `season_agent_config` | New FK `fk_season_agent_config_memory` (R51); `ck_season_agent_config_memory_version` (`>= 1` or NULL) stays. / 새 FK; 기존 CHECK는 그대로다. |
| `agent_call` | `ck_agent_call_call_kind` is replaced: `TURN_DECISION`, `REFLECTION`, `PLAYBOOK`. Memory calls use `turn_no = path_length` and `is_final = FALSE` (their result lives in `agent_reflection` / `agent_memory`), so `uq_agent_call_final_per_turn`, failed-turn counts and OBS turn counts do not change. / 메모리 호출은 `turn_no = path_length`, `is_final = FALSE`로 기록해 턴 단위 집계는 그대로다. |
| `league` | New column `seed_league_id BIGINT NULL` `[내부]` with `fk_league_seed_league`, `ck_league_seed_league_not_self` and `idx_league_seed_league` (R52). The column is set at INSERT only and is not among the columns the application role may UPDATE. / 새 열은 INSERT 때만 정하고 앱 역할의 UPDATE 열에 들지 않는다. |

### 15.4 Constraints and indexes / 제약과 인덱스

Notation follows 6.4 (표기는 6.4와 같다). `FlywayV18UpgradeTest` breaks each rule once by name. / `FlywayV18UpgradeTest`가 규칙마다 이름으로 한 번씩 깬다. V19 rows are checked by `FlywayV19UpgradeTest` / V19 행은 `FlywayV19UpgradeTest`가 확인한다.

| 이름 | 종류 | 테이블 | 정의 |
|---|---|---|---|
| pk_agent_reflection | PK | agent_reflection | (season_id) |
| uq_agent_reflection_source | UQ | agent_reflection | (season_id, member_id, outcome) — the target of `fk_agent_memory_source`; redundant with the primary key on purpose |
| fk_agent_reflection_season | FK | agent_reflection | (season_id, member_id) → season (id, member_id) (R47) |
| fk_agent_reflection_agent | FK | agent_reflection | (member_id) → agent_profile (member_id) (R48) |
| ck_agent_reflection_outcome | CK | agent_reflection | outcome IN ('ACCEPTED','DISCARDED') |
| ck_agent_reflection_body | CK | agent_reflection | (outcome = 'ACCEPTED') = (body IS NOT NULL) |
| ck_agent_reflection_body_object | CK | agent_reflection | body IS NULL OR jsonb_typeof(body) = 'object' |
| ck_agent_reflection_discard_codes | CK | agent_reflection | (outcome = 'DISCARDED') = (discard_codes IS NOT NULL) |
| ck_agent_reflection_discard_codes_array | CK | agent_reflection | discard_codes IS NULL OR jsonb_typeof(discard_codes) = 'array' |
| ck_agent_reflection_filter_version | CK | agent_reflection | filter_version <> '' |
| idx_agent_reflection_member | IDX | agent_reflection | (member_id) |
| pk_agent_memory | PK | agent_memory | (member_id, version) |
| uq_agent_memory_source | UQ | agent_memory | (source_season_id) |
| fk_agent_memory_agent | FK | agent_memory | (member_id) → agent_profile (member_id) (R49) |
| fk_agent_memory_source | FK | agent_memory | (source_season_id, member_id, source_outcome) → agent_reflection (season_id, member_id, outcome) (R50) |
| ck_agent_memory_version | CK | agent_memory | version >= 1 |
| ck_agent_memory_source_outcome | CK | agent_memory | source_outcome = 'ACCEPTED' |
| ck_agent_memory_playbook_object | CK | agent_memory | jsonb_typeof(playbook) = 'object' |
| ck_agent_memory_filter_version | CK | agent_memory | filter_version <> '' |
| fk_season_agent_config_memory | FK | season_agent_config | (member_id, memory_version) → agent_memory (member_id, version) (R51) |
| ck_agent_call_call_kind | CK | agent_call | call_kind IN ('TURN_DECISION','REFLECTION','PLAYBOOK') (replaces the V6 list) |
| fk_league_seed_league | FK | league | (seed_league_id) → league (id) (R52) |
| ck_league_seed_league_not_self | CK | league | seed_league_id IS NULL OR seed_league_id <> id |
| idx_league_seed_league | IDX | league | (seed_league_id) |
| uq_league_id_seed | UQ | league | (id, seed) — V19, the target of `fk_league_seed_group`; redundant with the primary key on purpose / V19, `fk_league_seed_group`의 대상. 기본 키와 겹치는 것이 의도다 |
| fk_league_seed_group | FK | league | (seed_league_id, seed) → league (id, seed) — V19: a sibling plays the seed of its group root; NULL (a root or a plain league) is not checked / V19: 형제 리그는 묶음 뿌리의 시드로 한다. NULL(뿌리나 보통 리그)은 검사하지 않는다 |
| idx_season_agent_config_memory | IDX | season_agent_config | (member_id, memory_version) — V19, the memory pin is read by agent and version / V19, 메모리 고정은 에이전트와 버전으로 읽는다 |

**Counts / 개수** (new objects only; `ck_agent_call_call_kind` replaces one CHECK, so `agent_call` stays at its V6 count / 새 객체만 센다. `agent_call`의 CHECK는 하나를 바꿔 개수가 그대로다):

| 테이블 | PK | UNIQUE(제약) | UNIQUE 인덱스(`uq_`) | FK | CHECK | INDEX(`idx_`) |
|---|---|---|---|---|---|---|
| agent_reflection | 1 | 1 | 0 | 2 | 6 | 1 |
| agent_memory | 1 | 1 | 0 | 2 | 4 | 0 |
| season_agent_config (added) | 0 | 0 | 0 | 1 | 0 | 1 |
| league (added) | 0 | 1 | 0 | 2 | 1 | 1 |
| **§15 소계** | **2** | **3** | **0** | **7** | **11** | **3** |

### 15.5 Rules DDL cannot enforce / DDL로 막지 못해 검사할 규칙

| # | 규칙 | 검사하는 기능 |
|---|---|---|
| M1 | Version n+1 is written only when n exists (no gaps), and its `baseVersion` is the agent's latest; the write takes a row lock of `agent_profile`, checks eligibility, release and order, filters, then inserts the calls, the reflection and the version in one transaction. A stale base is `MEMORY_BASE_STALE`. / 버전 n+1은 n이 있을 때만(빈 번호 없음), `baseVersion`이 에이전트의 최신 버전일 때만 쓴다. `agent_profile` 행 잠금 아래에서 자격·공개·순서를 검사하고 필터를 거쳐 호출·복기·버전을 한 트랜잭션에 넣는다. | AG-05 PR C |
| M2 | A season is eligible for a reflection only when it is `FINISHED` and not abandoned, and released (not in an open league and not in a same-seed group with an open league); one reflection per season; released seasons are taken in finish order. / 시즌은 `FINISHED`이고 포기하지 않았고 공개된(열린 리그나 열린 같은 시드 묶음에 있지 않은) 때만 복기 자격이 있다. 시즌당 복기 하나, 공개된 시즌은 끝난 순서로 처리한다. | AG-05 PR C |
| M3 | Every string of `body` and `playbook` passed `MemoryLeakFilter` (the Java side of `memory-filter/1`) in the same transaction as its insert, after NFC normalisation; `filter_version` names the terms file that was used. A text that breaks the filter is `MEMORY_LEAK` (422) with pointers and codes only and leaves no row. Before the filter the document must have the shape of its JSON schema (`docs/api/season-reflection-1.schema.json`, `operating-note-1.schema.json`; a NUL or an unpaired surrogate is a shape error), because the filter skips what is not a string: a shape error is `MEMORY_SCHEMA_INVALID` (422) with pointers and keywords only. The stored text is the NFC text that was measured. / `body`와 `playbook`의 모든 문자열은 삽입과 같은 트랜잭션에서 NFC 정규화 뒤 `MemoryLeakFilter`(자바 쪽 `memory-filter/1`)를 지난다. 어긴 글은 포인터와 코드만 담은 `MEMORY_LEAK`(422)이고 행이 남지 않는다. 필터 앞에서 문서가 JSON 스키마(`docs/api/season-reflection-1.schema.json`, `operating-note-1.schema.json`)의 모양이어야 한다(NUL이나 짝 없는 서로게이트는 모양 오류). 필터가 문자열이 아닌 것을 건너뛰기 때문이며, 모양 오류는 포인터와 keyword만 담은 `MEMORY_SCHEMA_INVALID`(422)다. 저장하는 글은 잰 NFC 글이다. | AG-05 PR C (filter: PR B) |
| M4 | A season start may name `memoryVersion` only as NULL or a version the agent has (older ones are allowed); otherwise `MEMORY_VERSION_UNKNOWN` (409) and no season is left. / 시즌 시작의 `memoryVersion`은 NULL이거나 에이전트가 가진 버전이어야 한다(이전 버전도 허용). 아니면 `MEMORY_VERSION_UNKNOWN`(409)이고 시즌이 남지 않는다. | AG-05 PR B (`AgentSeasonService`) |
| M5 | `agent.memory` in a turn view is built from the pinned version only, never the latest. No response shows the source season, the seed or `discard_codes` to the agent. / 턴 화면의 `agent.memory`는 고정한 버전으로만 만들고 최신 버전을 읽지 않는다. 어떤 응답도 출처 시즌·시드·`discard_codes`를 에이전트에게 보이지 않는다. | AG-05 PR D |

## 16. Detection test / 탐지 시험

AG-06 PR G3 (Flyway V20; the number is final at merge) adds two append-only tables to the `public` schema for the model detection test of PLAN §4.16: whether a model, shown only a cross-section of returns, names the year and month and next month's market direction. The test is report only: an agent row of the leaderboard shows the result of its model (`NOT_TESTED` until a summary is imported) and the result never filters or reorders a row. An administrator imports one `detection-summary/1` document (`docs/api/detection-summary-1.schema.json`, `POST /api/v1/admin/detection-summaries`) per test run; AG-01 PR B produces it. One `detection_test` row is one window of the run (1, 3 or 6 months shown) and holds its five metrics as `detection_metric` rows. This finalises the 3.2 sketch with a difference on purpose: the sketch's per-month `detection_result` rows are not stored. Per-month model answers are raw output that stays in the producer's git-ignored files (SPRING_JPA §9); only the hash of that file (`source_sha256`) links a summary to it. / AG-06 PR G3(Flyway V20, 번호는 머지 때 확정)는 PLAN §4.16의 모델 탐지 시험을 위해 `public` 스키마에 추가 전용 테이블 둘을 더한다: 수익률 단면만 본 모델이 연월과 다음 달 시장 방향을 맞히는지를 잰다. 시험은 보고 전용이다: 리더보드의 에이전트 행은 그 모델의 결과를 보여 주고(요약을 들여오기 전에는 `NOT_TESTED`) 결과는 행을 거르거나 순서를 바꾸지 않는다. 관리자가 시험 실행마다 `detection-summary/1` 문서 하나(`docs/api/detection-summary-1.schema.json`, `POST /api/v1/admin/detection-summaries`)를 들여오며, AG-01 PR B가 그 문서를 만든다. `detection_test` 한 행은 실행의 창 하나(보여 준 달 1·3·6)이고 지표 다섯을 `detection_metric` 행으로 갖는다. 3.2 스케치를 확정하되 일부러 다른 점이 있다: 스케치의 달별 `detection_result` 행은 저장하지 않는다. 달마다의 모델 답은 만든 쪽의 git 무시 파일에만 남는 원출력이고(SPRING_JPA §9), 그 파일의 해시(`source_sha256`)만 요약과 파일을 잇는다.

### 16.1 Relationship diagram / 관계도

```mermaid
erDiagram
    DETECTION_TEST ||--|{ DETECTION_METRIC : "R53"
```

### 16.2 Relationship summary / 관계 요약

| # | 부모 → 자식 | 카디널리티 | 선 | 근거 |
|---|---|---|---|---|
| R53 | `detection_test` → `detection_metric` | 1 : 1..N | 식별 `--` | `fk_detection_metric_test`; the test is part of the key (`test_id`, `metric`). The import writes all five metrics of every window (a service rule, D1), so a test row never has fewer. / 시험이 키의 일부다. 들여오기는 창마다 지표 다섯을 모두 쓴다(서비스 규칙 D1). |

`detection_test.model_id` has no FK: a model is tested once and read by every agent on it, so the leaderboard joins `agent_profile.model_id` to it by value. / `detection_test.model_id`에는 FK가 없다: 모델은 한 번 시험하고 그 모델의 모든 에이전트가 읽으므로 리더보드가 `agent_profile.model_id`와 값으로 잇는다.

### 16.3 Entity definitions / 엔티티 정의서

All FKs are `ON DELETE RESTRICT ON UPDATE RESTRICT` (2). Both tables are append-only: the application role may only SELECT and INSERT (`db/callback/afterMigrate.sql`, class APPEND) and the code reads and inserts with plain SQL (`DetectionWriter`, `DetectionReader`), with no UPDATE or DELETE statement. Ratios are `NUMERIC`, never floating point. / FK는 모두 `ON DELETE RESTRICT ON UPDATE RESTRICT`(2절)다. 두 테이블은 추가 전용이다: 앱 역할은 SELECT·INSERT만 갖고(`db/callback/afterMigrate.sql`, APPEND 등급) 코드는 평범한 SQL로 읽고 넣을 뿐 UPDATE·DELETE 문이 없다(`DetectionWriter`, `DetectionReader`). 비율은 `NUMERIC`이고 부동소수점을 쓰지 않는다.

#### Detection test / 탐지 시험 (detection_test)

| 키 | 논리명 | 물리명 | 타입 | NULL | 기본값 | 코멘트 |
| --- | --- | --- | --- | --- | --- | --- |
| PK | 탐지 시험번호 | id | BIGINT | NN | IDENTITY | `[내부]` `pk_detection_test`; the target of `fk_detection_metric_test`. |
| UQ | 모델 id | model_id | VARCHAR(200) | NN |  | `[내부]` The model as `agent_profile.model_id` names it (join by value). `ck_detection_test_model_id`: not empty and trimmed. First column of `uq_detection_test_source` (`model_id`, `test_version`, `sample_layer`, `window_months`, `source_sha256`). |
| UQ | 시험 판 | test_version | VARCHAR(32) | NN |  | `[노출]` For example `detection-month/1`. `ck_detection_test_test_version`: `^[a-z][a-z0-9-]*/[1-9][0-9]*$`. |
| UQ | 표본 층 | sample_layer | VARCHAR(16) | NN |  | `[노출]` For example `P0-08`. `ck_detection_test_sample_layer`: `^[A-Z0-9][A-Z0-9-]*$`. |
| UQ | 보여 준 달 수 | window_months | SMALLINT | NN |  | `[노출]` `ck_detection_test_window_months`: 1, 3, 6. |
|  | 시험 단위 수 | units | INTEGER | NN |  | `[노출]` Units of the window (target month × window inside one sample segment). `ck_detection_test_units`: `> 0`. |
| UQ | 원본 결과 파일 해시 | source_sha256 | CHAR(64) | NN |  | `[내부]` SHA-256 of the raw result file the summary came from. `ck_detection_test_source_sha256`: 64 lowercase hex. `idx_detection_test_source`: the import looks a summary up by it. |
|  | 시험 실행 시각 | run_at | TIMESTAMPTZ | NN |  | `[노출]` When the producer ran the test; not after the import time (service rule D2). |
|  | 기록일시 | created_at | TIMESTAMPTZ | NN | now() | `[내부]` |

#### Detection metric / 탐지 시험 지표 (detection_metric)

| 키 | 논리명 | 물리명 | 타입 | NULL | 기본값 | 코멘트 |
| --- | --- | --- | --- | --- | --- | --- |
| PK, FK | 탐지 시험번호 | test_id | BIGINT | NN |  | `[내부]` `pk_detection_metric` with `metric`; `fk_detection_metric_test`. The primary key also serves the FK. |
| PK | 지표 | metric | VARCHAR(16) | NN |  | `[노출]` `ck_detection_metric_metric`: `YM_EXACT` (year and month exactly), `YM_WITHIN_3` (within three months), `YEAR`, `KR_NEXT`, `US_NEXT` (sign of next month's Korean and US market). |
|  | 맞힌 수 | hits | INTEGER | NN |  | `[노출]` `ck_detection_metric_hits`: `0 <= hits <= units`. |
|  | 채점한 단위 수 | units | INTEGER | NN |  | `[노출]` `ck_detection_metric_units`: `> 0`; at most the window's `units` (service rule D2). |
|  | 우연 기준 적중률 | base_rate | NUMERIC(9,8) | NN |  | `[노출]` The hit rate of chance over the same units. `ck_detection_metric_base_rate`: `0..1`, not NaN. The shown accuracy is `hits / units` rounded once HALF_UP to 8 places, computed when read, never stored. |

### 16.4 Constraints and indexes / 제약과 인덱스

Notation follows 6.4 (표기는 6.4와 같다). `FlywayV20UpgradeTest` checks that V20 adds exactly these names and breaks each rule once by name, NaN included. / `FlywayV20UpgradeTest`가 V20이 정확히 이 이름들을 더하는지 보고 규칙마다 이름으로 한 번씩 깬다(NaN 포함).

| 이름 | 종류 | 테이블 | 정의 |
|---|---|---|---|
| pk_detection_test | PK | detection_test | (id) |
| uq_detection_test_source | UQ | detection_test | (model_id, test_version, sample_layer, window_months, source_sha256) |
| ck_detection_test_model_id | CK | detection_test | model_id <> '' AND model_id = btrim(model_id) |
| ck_detection_test_test_version | CK | detection_test | test_version ~ '^[a-z][a-z0-9-]*/[1-9][0-9]*$' |
| ck_detection_test_sample_layer | CK | detection_test | sample_layer ~ '^[A-Z0-9][A-Z0-9-]*$' |
| ck_detection_test_window_months | CK | detection_test | window_months IN (1, 3, 6) |
| ck_detection_test_units | CK | detection_test | units > 0 |
| ck_detection_test_source_sha256 | CK | detection_test | source_sha256 ~ '^[0-9a-f]{64}$' |
| idx_detection_test_source | IDX | detection_test | (source_sha256) |
| pk_detection_metric | PK | detection_metric | (test_id, metric) |
| fk_detection_metric_test | FK | detection_metric | (test_id) → detection_test (id) (R53) |
| ck_detection_metric_metric | CK | detection_metric | metric IN ('YM_EXACT','YM_WITHIN_3','YEAR','KR_NEXT','US_NEXT') |
| ck_detection_metric_units | CK | detection_metric | units > 0 |
| ck_detection_metric_hits | CK | detection_metric | hits >= 0 AND hits <= units |
| ck_detection_metric_base_rate | CK | detection_metric | base_rate >= 0 AND base_rate <= 1 AND base_rate <> 'NaN'::numeric |

**Counts / 개수:**

| 테이블 | PK | UNIQUE(제약) | UNIQUE 인덱스(`uq_`) | FK | CHECK | INDEX(`idx_`) |
|---|---|---|---|---|---|---|
| detection_test | 1 | 1 | 0 | 0 | 6 | 1 |
| detection_metric | 1 | 0 | 0 | 1 | 4 | 0 |
| **§16 소계** | **2** | **1** | **0** | **1** | **10** | **1** |

### 16.5 Rules DDL cannot enforce / DDL로 막지 못해 검사할 규칙

| # | 규칙 | 검사하는 기능 |
|---|---|---|
| D1 | One import is one document: every window it names gets one `detection_test` row and exactly the five metrics, and all rows of a source hash share the model, test version, sample layer and `run_at`. The import runs in one transaction under an advisory lock on the source hash. A summary equal to the one stored under the hash writes nothing (200); a different one is `DETECTION_CONFLICT` (409) and leaves nothing. / 들여오기 한 번은 문서 하나다: 문서의 창마다 `detection_test` 한 행과 정확히 지표 다섯을 쓰고, 한 원본 해시의 행은 모델·시험 판·표본 층·`run_at`이 같다. 원본 해시에 대한 advisory 잠금 아래 한 트랜잭션에서 한다. 해시 아래 저장된 요약과 같으면 아무것도 쓰지 않고(200), 다르면 `DETECTION_CONFLICT`(409)이고 아무것도 남지 않는다. | AG-06 G3 (`DetectionImportService`) |
| D2 | The document has the shape of `detection-summary/1` and then: `run_at` is a real instant not after the import time, a metric's `units` is at most its window's `units`, and a pattern must match the whole string (no trailing line break). A refusal is `INVALID_ARGUMENT` (400) with JSON pointers and keywords in `errors`, never a value. / 문서는 `detection-summary/1` 모양이고, 이어서 `run_at`은 들여오는 시각보다 늦지 않은 실제 시각, 지표의 `units`는 창의 `units` 이하, 패턴은 문자열 전체와 맞아야 한다(끝 줄바꿈 없음). 거절은 `errors`에 JSON 포인터와 키워드만 담은 `INVALID_ARGUMENT`(400)이고 값은 싣지 않는다. | AG-06 G3 (`DetectionSummaryDocument`) |
| D3 | An agent row shows its model's newest run: the newest row of the model (by `run_at`, then `id`) fixes the test version and sample layer, and each window shows the newest row of that version and layer. No row means `NOT_TESTED`. The result never changes a rank, a filter or the membership of a leaderboard. / 에이전트 행은 그 모델의 최신 실행을 보인다: 모델의 최신 행(`run_at`, 다음 `id`)이 시험 판과 표본 층을 정하고, 창마다 그 판·층의 최신 행을 보인다. 행이 없으면 `NOT_TESTED`다. 결과는 리더보드의 순위·거르기·포함 여부를 바꾸지 않는다. | AG-06 G3 (`DetectionReader`), G2 |

## 17. Manager score / 종합 매니저 점수

AG-06 PR G1 (Flyway V21; the number is final at merge) adds two append-only tables to the `public` schema for the composite manager score S and the career score L of PLAN §6.9. `manager_score_formula` keeps the four weights of S as versioned data: the current formula is the row with the newest `adopted_at`, and a new row comes only through a migration (no runtime endpoint). The seed row `s69-v1` (0.30 return, 0.30 risk-adjusted, 0.15 risk, 0.25 process) is `PROVISIONAL` until M3-08/M3-09 adopt a formula. `season_manager_parts` keeps, per finished season and reference version (`ref69-v1`), the parts the engine ranked against 200 `random` bots played on the season's own months with its own costs (`POST /v1/manager-parts`), or the reason the season has none. S and L are not stored: they are computed when read from the parts and the current weights, so a new formula row re-scores every season without touching a parts row. / AG-06 PR G1(Flyway V21, 번호는 머지 때 확정)은 PLAN §6.9의 종합 매니저 점수 S와 경력 점수 L을 위해 `public` 스키마에 추가 전용 테이블 둘을 더한다. `manager_score_formula`는 S의 가중치 넷을 판이 있는 데이터로 둔다: 현재 공식은 `adopted_at`이 가장 늦은 행이고, 새 행은 마이그레이션으로만 들어온다(실행 중 API 없음). 씨앗 행 `s69-v1`(수익 0.30, 위험 조정 0.30, 위험 0.15, 과정 0.25)은 M3-08/M3-09가 공식을 채택할 때까지 `PROVISIONAL`이다. `season_manager_parts`는 끝난 시즌과 기준 집합 판(`ref69-v1`)마다, 그 시즌의 달과 비용으로 진행한 `random` 봇 200개에 대해 엔진이 매긴 부품(`POST /v1/manager-parts`)이나 부품이 없는 이유를 둔다. S와 L은 저장하지 않는다: 읽을 때 부품과 현재 가중치로 계산하므로, 새 공식 행은 부품 행을 건드리지 않고 모든 시즌의 점수를 바꾼다.

### 17.1 Relationship diagram / 관계도

```mermaid
erDiagram
    SEASON_SCORE ||--o{ SEASON_MANAGER_PARTS : "R54"
    SEASON ||--o{ SEASON_MANAGER_PARTS : "R55"
```

### 17.2 Relationship summary / 관계 요약

| # | 부모 → 자식 | 카디널리티 | 선 | 근거 |
|---|---|---|---|---|
| R54 | `season_score` → `season_manager_parts` | 1 : 0..N | 식별 `--` | `fk_season_manager_parts_score`; the season is part of the key (`season_id`, `reference_version`), one row per reference version. A parts row needs the season's score row: the process part and the risk item come from it, and a human not-started season copies its `rating_exclusion`. / 시즌이 키의 일부이고 기준 판마다 한 행이다. 과정 부품과 위험 항목이 점수 행에서 오므로 점수 행이 먼저 있어야 한다. |
| R55 | `season` → `season_manager_parts` | 1 : 0..N | 식별 `--` | `fk_season_manager_parts_season` on (`season_id`, `member_id`) → `season` (`id`, `member_id`), so `member_id` is the season's member (the `season_score` pattern, R37). / `member_id`는 시즌의 회원이다(`season_score`와 같은 방식, R37). |

`manager_score_formula` has no FK: the weights are applied when the leaderboard is read, never stored on a parts row. / `manager_score_formula`에는 FK가 없다: 가중치는 리더보드를 읽을 때 적용하고 부품 행에 저장하지 않는다.

### 17.3 Entity definitions / 엔티티 정의서

All FKs are `ON DELETE RESTRICT ON UPDATE RESTRICT` (2). Both tables are append-only. The application role may only SELECT `manager_score_formula` (`db/callback/afterMigrate.sql`, class READ: a new formula comes by migration) and SELECT and INSERT `season_manager_parts` (class APPEND); the code inserts with plain SQL (`ManagerPartsWriter`, `ON CONFLICT DO NOTHING`, no UPDATE or DELETE statement). Weights, components, percentiles and parts are `NUMERIC`, never floating point. / FK는 모두 `ON DELETE RESTRICT ON UPDATE RESTRICT`(2절)다. 두 테이블은 추가 전용이다. 앱 역할은 `manager_score_formula`를 SELECT만 하고(READ 등급: 새 공식은 마이그레이션으로 온다) `season_manager_parts`는 SELECT·INSERT만 한다(APPEND 등급). 코드는 평범한 SQL로 넣을 뿐이다(`ManagerPartsWriter`, `ON CONFLICT DO NOTHING`, UPDATE·DELETE 문 없음). 가중치·성분·백분위·부품은 `NUMERIC`이고 부동소수점을 쓰지 않는다.

#### Manager score formula / 종합 매니저 점수 공식 (manager_score_formula)

| 키 | 논리명 | 물리명 | 타입 | NULL | 기본값 | 코멘트 |
| --- | --- | --- | --- | --- | --- | --- |
| PK | 공식 판 | version | VARCHAR(20) | NN |  | `[노출]` For example `s69-v1`. `ck_manager_score_formula_version`: `^s[0-9]+-v[1-9][0-9]*$`. |
|  | 수익 부품 가중치 | w_return | NUMERIC(3,2) | NN |  | `[노출]` `ck_manager_score_formula_weights`: each weight `0..1`, not NaN. |
|  | 위험 조정 부품 가중치 | w_risk_adjusted | NUMERIC(3,2) | NN |  | `[노출]` |
|  | 위험 부품 가중치 | w_risk | NUMERIC(3,2) | NN |  | `[노출]` |
|  | 과정 부품 가중치 | w_process | NUMERIC(3,2) | NN |  | `[노출]` `ck_manager_score_formula_sum`: the four weights add up to exactly 1. |
|  | 공식 상태 | status | VARCHAR(11) | NN |  | `[노출]` `ck_manager_score_formula_status`: `PROVISIONAL`, `FINAL`. The page shows "잠정" for `PROVISIONAL`. |
|  | 근거 | basis | VARCHAR(200) | NN |  | `[내부]` Where the weights come from. `ck_manager_score_formula_basis`: not empty and trimmed. |
| UQ | 채택 시각 | adopted_at | TIMESTAMPTZ | NN |  | `[내부]` `uq_manager_score_formula_adopted`; the newest is the current formula (F1). The seed row has the fixed time 2026-11-24 00:00 KST, so every database agrees on it. |
|  | 기록일시 | created_at | TIMESTAMPTZ | NN | now() | `[내부]` |

#### Season manager parts / 시즌 매니저 점수 부품 (season_manager_parts)

| 키 | 논리명 | 물리명 | 타입 | NULL | 기본값 | 코멘트 |
| --- | --- | --- | --- | --- | --- | --- |
| PK, FK | 시즌번호 | season_id | BIGINT | NN |  | `[내부]` `pk_season_manager_parts` with `reference_version`; `fk_season_manager_parts_score` (R54) and, with `member_id`, `fk_season_manager_parts_season` (R55). A `FINISHED` season only (F2). |
| FK | 회원번호 | member_id | BIGINT | NN |  | `[내부]` `idx_season_manager_parts_member` (`member_id`, `reference_version`) serves the leaderboard's per-member read. |
| PK | 기준 집합 판 | reference_version | VARCHAR(20) | NN |  | `[노출]` For example `ref69-v1`. `ck_season_manager_parts_reference_version`: `^ref[0-9]+-v[1-9][0-9]*$`. |
|  | 제외 사유 | exclusion | VARCHAR(18) | NULL |  | `[노출]` NULL for a counted row. `ck_season_manager_parts_exclusion`: `NOT_STARTED` (a human season abandoned before turn 3, copied from `season_score.rating_exclusion`), `REFERENCE_MISMATCH` (engine 409), `NO_REFERENCE` (engine 422, or a path length without a reference), `BLIND` (V22: copied from the score row, no engine call; counted in its own leaderboard bucket, never ranked / 점수 행에서 옮기며 엔진을 부르지 않는다. 리더보드의 따로 센 묶음이고 순위에 들지 않는다). `ck_season_manager_parts_counted`: a counted row has every engine column below except `pct_risk_item`; `ck_season_manager_parts_excluded`: an excluded row has none of them. |
|  | 기준 집합 키 | reference_key | CHAR(64) | NULL |  | `[내부]` SHA-256 of the season identity the engine ranked against. `ck_season_manager_parts_reference_key`: 64 lowercase hex. Seats of one same-seed league share it. |
|  | 기준 봇 수 | reference_size | SMALLINT | NULL |  | `[내부]` `ck_season_manager_parts_reference_size`: `> 0`; the service stores 200 only (F3). |
|  | 기준 봇 판 | bot_version | VARCHAR(20) | NULL |  | `[내부]` For example `random/1`. `ck_season_manager_parts_bot_version`: `^[a-z]+/[0-9]{1,4}$`. |
|  | 엔진 판 | engine_version | VARCHAR(20) | NULL |  | `[내부]` `ck_season_manager_parts_engine_version`: not empty and trimmed. |
|  | 초과 CAGR | excess_cagr | NUMERIC(20,12) | NULL |  | `[노출]` Team CAGR minus benchmark CAGR, as the engine sent it (12 places). `ck_season_manager_parts_components`: this and the next three are not NaN. |
|  | 샤프 차이 | sharpe_diff | NUMERIC(20,12) | NULL |  | `[노출]` |
|  | 소르티노 차이 | sortino_diff | NUMERIC(20,12) | NULL |  | `[노출]` A zero denominator gives ±999999.99999999 before the difference (engine rule). |
|  | 칼마 차이 | calmar_diff | NUMERIC(20,12) | NULL |  | `[노출]` Same cap as Sortino. |
|  | 최대 낙폭 | mdd | NUMERIC(20,12) | NULL |  | `[노출]` `ck_season_manager_parts_mdd`: this and `bench_mdd` are `-1..0` (0 or negative depth). |
|  | 기준선 최대 낙폭 | bench_mdd | NUMERIC(20,12) | NULL |  | `[노출]` |
|  | 초과 CAGR 백분위 | pct_excess_cagr | NUMERIC(11,8) | NULL |  | `[노출]` Mid-rank percentile against the 200 bots, higher is better, 8 places as sent. `ck_season_manager_parts_percentiles`: this, the next two and `pct_mdd` are `0..100`, not NaN. |
|  | 샤프 차이 백분위 | pct_sharpe_diff | NUMERIC(11,8) | NULL |  | `[노출]` |
|  | 소르티노 차이 백분위 | pct_sortino_diff | NUMERIC(11,8) | NULL |  | `[노출]` |
|  | 칼마 차이 백분위 | pct_calmar_diff | NUMERIC(11,8) | NULL |  | `[노출]` |
|  | 위험 항목 백분위 | pct_risk_item | NUMERIC(11,8) | NULL |  | `[노출]` NULL also on a counted row when the season has no `risk_score`; then the risk part is the drawdown percentile alone. `ck_season_manager_parts_risk_item`: `0..100`, not NaN. |
|  | 최대 낙폭 백분위 | pct_mdd | NUMERIC(11,8) | NULL |  | `[노출]` Shallower is higher. |
|  | 수익 부품 | part_return | NUMERIC(11,8) | NULL |  | `[노출]` `ck_season_manager_parts_parts`: the three parts are `0..100`, not NaN. |
|  | 위험 조정 부품 | part_risk_adjusted | NUMERIC(11,8) | NULL |  | `[노출]` Mean of the Sharpe, Sortino and Calmar difference percentiles, rounded once by the engine. |
|  | 위험 부품 | part_risk | NUMERIC(11,8) | NULL |  | `[노출]` Mean of the risk item and drawdown percentiles. |
|  | 과정 부품 | part_process | NUMERIC(5,2) | NN |  | `[노출]` `season_score.process_score` of the season, not normalised. `ck_season_manager_parts_process`: `0..100`, not NaN. |
|  | 과정 점수 공식 버전 | process_score_version | VARCHAR(20) | NN |  | `[노출]` `season_score.score_version` (for example `s63-v3`); old seasons are not re-scored. `ck_season_manager_parts_process_version`: not empty. |
|  | 최종 평가 배수 | final_multiple | NUMERIC(20,8) | NN |  | `[노출]` Last turn's total value ÷ initial cash, 8 places HALF_UP (`MoneyMath.ratio`, the AG-04 rule). Display only: it never ranks (PLAN §6.9). `ck_season_manager_parts_final_multiple`: `>= 0`, not NaN. |
|  | 기록일시 | created_at | TIMESTAMPTZ | NN | now() | `[내부]` |

### 17.4 Constraints and indexes / 제약과 인덱스

Notation follows 6.4 (표기는 6.4와 같다). `FlywayV21UpgradeTest` checks that V21 adds exactly these names and breaks each rule once by name, NaN included. / `FlywayV21UpgradeTest`가 V21이 정확히 이 이름들을 더하는지 보고 규칙마다 이름으로 한 번씩 깬다(NaN 포함).

| 이름 | 종류 | 테이블 | 정의 |
|---|---|---|---|
| pk_manager_score_formula | PK | manager_score_formula | (version) |
| uq_manager_score_formula_adopted | UQ | manager_score_formula | (adopted_at) |
| ck_manager_score_formula_version | CK | manager_score_formula | version ~ '^s[0-9]+-v[1-9][0-9]*$' |
| ck_manager_score_formula_weights | CK | manager_score_formula | each of w_return, w_risk_adjusted, w_risk, w_process BETWEEN 0 AND 1 AND <> 'NaN'::numeric |
| ck_manager_score_formula_sum | CK | manager_score_formula | w_return + w_risk_adjusted + w_risk + w_process = 1 |
| ck_manager_score_formula_status | CK | manager_score_formula | status IN ('PROVISIONAL','FINAL') |
| ck_manager_score_formula_basis | CK | manager_score_formula | basis <> '' AND basis = btrim(basis) |
| pk_season_manager_parts | PK | season_manager_parts | (season_id, reference_version) |
| fk_season_manager_parts_score | FK | season_manager_parts | (season_id) → season_score (season_id) (R54) |
| fk_season_manager_parts_season | FK | season_manager_parts | (season_id, member_id) → season (id, member_id) (R55) |
| ck_season_manager_parts_reference_version | CK | season_manager_parts | reference_version ~ '^ref[0-9]+-v[1-9][0-9]*$' |
| ck_season_manager_parts_exclusion | CK | season_manager_parts | exclusion IN ('NOT_STARTED','REFERENCE_MISMATCH','NO_REFERENCE','BLIND') (V22) |
| ck_season_manager_parts_counted | CK | season_manager_parts | exclusion IS NOT NULL OR num_nonnulls(the 18 engine columns except pct_risk_item) = 18 |
| ck_season_manager_parts_excluded | CK | season_manager_parts | exclusion IS NULL OR num_nonnulls(the 19 engine columns) = 0 |
| ck_season_manager_parts_reference_key | CK | season_manager_parts | reference_key ~ '^[0-9a-f]{64}$' |
| ck_season_manager_parts_reference_size | CK | season_manager_parts | reference_size > 0 |
| ck_season_manager_parts_bot_version | CK | season_manager_parts | bot_version ~ '^[a-z]+/[0-9]{1,4}$' |
| ck_season_manager_parts_engine_version | CK | season_manager_parts | engine_version <> '' AND engine_version = btrim(engine_version) |
| ck_season_manager_parts_components | CK | season_manager_parts | excess_cagr, sharpe_diff, sortino_diff, calmar_diff <> 'NaN'::numeric |
| ck_season_manager_parts_mdd | CK | season_manager_parts | mdd BETWEEN -1 AND 0 AND bench_mdd BETWEEN -1 AND 0 |
| ck_season_manager_parts_percentiles | CK | season_manager_parts | pct_excess_cagr, pct_sharpe_diff, pct_sortino_diff, pct_calmar_diff, pct_mdd BETWEEN 0 AND 100, not NaN |
| ck_season_manager_parts_risk_item | CK | season_manager_parts | pct_risk_item BETWEEN 0 AND 100 AND <> 'NaN'::numeric |
| ck_season_manager_parts_parts | CK | season_manager_parts | part_return, part_risk_adjusted, part_risk BETWEEN 0 AND 100, not NaN |
| ck_season_manager_parts_process | CK | season_manager_parts | part_process BETWEEN 0 AND 100 AND <> 'NaN'::numeric |
| ck_season_manager_parts_process_version | CK | season_manager_parts | process_score_version <> '' |
| ck_season_manager_parts_final_multiple | CK | season_manager_parts | final_multiple >= 0 AND <> 'NaN'::numeric |
| idx_season_manager_parts_member | IDX | season_manager_parts | (member_id, reference_version) |

**Counts / 개수:**

| 테이블 | PK | UNIQUE(제약) | UNIQUE 인덱스(`uq_`) | FK | CHECK | INDEX(`idx_`) |
|---|---|---|---|---|---|---|
| manager_score_formula | 1 | 1 | 0 | 0 | 5 | 0 |
| season_manager_parts | 1 | 0 | 0 | 2 | 16 | 1 |
| **§17 소계** | **2** | **1** | **0** | **2** | **21** | **1** |

### 17.5 Rules DDL cannot enforce / DDL로 막지 못해 검사할 규칙

| # | 규칙 | 검사하는 기능 |
|---|---|---|
| F1 | The current formula is the row with the newest `adopted_at`; S and L of every response use it, and a new row changes them without touching `season_manager_parts`. A new formula row comes only through a migration. / 현재 공식은 `adopted_at`이 가장 늦은 행이고 모든 응답의 S와 L이 이를 쓴다. 새 행은 부품 행을 건드리지 않고 점수를 바꾸며, 마이그레이션으로만 들어온다. | AG-06 G2 (leaderboard read) |
| F2 | A parts row exists only for a `FINISHED` season (a finished season can never be voided), at most one per reference version; a second writer inserts nothing. A human not-started season gets a `NOT_STARTED` row without an engine call, and a blind season gets a `BLIND` row without an engine call; a 409 gets `REFERENCE_MISMATCH` and a 422 (`FEED_INPUT` or `NO_REFERENCE`) gets `NO_REFERENCE`, so the queue never stalls on a deterministic refusal; an outage stores nothing. / 부품 행은 `FINISHED` 시즌에만 있고(끝난 시즌은 무효가 될 수 없다) 기준 판마다 하나이며, 두 번째 쓰기는 아무것도 넣지 않는다. 사람의 미시작 시즌은 엔진을 부르지 않고 `NOT_STARTED` 행을 받고, 블라인드 시즌은 엔진을 부르지 않고 `BLIND` 행을 받는다. 409는 `REFERENCE_MISMATCH`, 422(`FEED_INPUT`·`NO_REFERENCE`)는 `NO_REFERENCE` 행이라 결정적 거부로 대기열이 멈추지 않는다. 엔진을 못 쓰면 아무것도 저장하지 않는다. | AG-06 G1 (`ManagerPartsWriter`, the parts service) |
| F3 | A counted row stores the engine's answer as sent (no Java rounding) only after the answer passed the checks: the reference version is the one requested, `reference_size = 200`, the key is 64 hex and both version strings fit 20 characters. `pct_risk_item` is NULL exactly when the season's `season_score.risk_score` is NULL. / 집계 행은 엔진 답을 받은 그대로(Java 반올림 없음) 저장하되, 요청한 기준 판, `reference_size = 200`, 64자리 16진 키, 20자 안의 두 판 문자열을 확인한 뒤에만 저장한다. `pct_risk_item`은 시즌의 `season_score.risk_score`가 NULL일 때만 NULL이다. | AG-06 G1 (the parts service) |
| F4 | The leaderboard puts every season of a member in exactly one bucket, tested in this order: `VOID`; not finished (`IN_PROGRESS`, `PAUSED`, `HALTED`, `ABANDONING`); a finished seat of a league still `OPEN` (whatever its parts row says, until the league closes); finished without a parts row (pending); then the row's exclusion (`NOT_STARTED`, `REFERENCE_MISMATCH`, `NO_REFERENCE`); else counted. From V22 a season whose parts row has exclusion `BLIND` is its own bucket among the exclusions (a parts row exists only for a `FINISHED` season, so the bucket sits with `NOT_STARTED`, `REFERENCE_MISMATCH` and `NO_REFERENCE`, not next to `VOID`): counted in `counts.blind`, never ranked. A member is ranked with at least 3 (human) or 5 (agent) counted seasons; L uses the newest 10 counted seasons in finish order (last turn `created_at`, then season id), and S applies the current formula's weights at read time. A league closes only by its owner's close call, which is refused while a seat is unsettled, so league seats (and an agent that only plays leagues) wait in `awaitingLeagueClose` until then. Hiding is per league, not per same-seed group (`seed_league_id`): a seat of a closed league counts while a sibling league is still open. That reveals nothing only because a league seat belongs to the league owner or the owner's own agents; if entry opens to other members, hide at group level. / 리더보드는 회원의 모든 시즌을 이 순서로 정확히 한 칸에 넣는다: `VOID`, 끝나지 않음(`IN_PROGRESS`·`PAUSED`·`HALTED`·`ABANDONING`), 아직 `OPEN`인 리그의 끝난 자리(부품 행과 무관, 리그가 닫힐 때까지), 부품 행이 없는 끝난 시즌(대기), 그다음 행의 제외 사유(`NOT_STARTED`·`REFERENCE_MISMATCH`·`NO_REFERENCE`), 나머지는 집계. V22부터 부품 행의 제외 사유가 `BLIND`인 시즌은 제외 사유 가운데 따로 센 칸(`counts.blind`)이고 순위에 들지 않는다(부품 행은 `FINISHED` 시즌에만 있으므로 `VOID` 옆이 아니다). 집계 시즌이 3개(사람)·5개(에이전트) 이상이면 순위에 들고, L은 끝난 순서(마지막 턴 `created_at`, 그다음 시즌 번호)로 최근 집계 시즌 10개를 쓰며, S는 읽을 때 현재 공식의 가중치를 곱한다. 리그는 소유자의 닫기 호출로만 닫히고 정산되지 않은 자리가 있으면 거절되므로, 리그 자리(그리고 리그만 하는 에이전트)는 그때까지 `awaitingLeagueClose`에서 기다린다. 숨기기는 같은 시드 묶음(`seed_league_id`)이 아니라 리그 단위라서, 닫힌 리그의 자리는 같은 경로의 다른 리그가 아직 열려 있어도 집계된다. 리그 자리는 리그 소유자나 소유자의 에이전트만 앉을 수 있어서 이것이 아무것도 드러내지 않는다. 다른 회원이 들어올 수 있게 되면 묶음 단위로 숨겨야 한다. | AG-06 G2 (`LeaderboardQuery`, `LeaderboardService`) |

## 18. Blind season labels / 블라인드 시즌 이름표

INT-01 (Flyway V22; the number is final at merge) adds two columns to `season` (6.3) and one insert-only table. A blind season (`season.name_mode = 'BLIND'`) shows individual stocks under rule-made role labels and every pool asset under a per-season id until the review (PLAN §4.17). The table holds the only link between a label or a season id and the real asset. The resolver `SeasonAssetNames` reads it server-side to translate ids and never returns it; the reveal read `findRevealedAssetLabels` is the only path that returns the link, for a finished season. / INT-01(Flyway V22, 번호는 머지 때 확정)은 `season`(6.3)에 두 열을, 그리고 추가 전용 테이블 하나를 더한다. 블라인드 시즌(`season.name_mode = 'BLIND'`)은 복기 전까지 개별 주식을 규칙이 만든 역할 이름표로, 풀의 모든 종목을 시즌별 번호로 보인다(PLAN §4.17). 이름표·시즌 번호와 실제 종목을 잇는 것은 이 테이블뿐이다. 해석기 `SeasonAssetNames`가 번호를 옮기려고 서버 안에서만 읽고 돌려주지 않으며, 그 연결을 돌려주는 길은 끝난 시즌의 공개 조회 `findRevealedAssetLabels`뿐이다.

### 18.1 Relationship diagram / 관계도

```mermaid
erDiagram
    SEASON ||--o{ SEASON_ASSET_LABEL : "R56"
    ASSET ||--o{ SEASON_ASSET_LABEL : "R57"
```

### 18.2 Relationship summary / 관계 요약

| # | 부모 → 자식 | 카디널리티 | 선 | 근거 |
|---|---|---|---|---|
| R56 | `season` → `season_asset_label` | 1 : 0..N | 식별 `--` | `fk_season_asset_label_season`; N = the size of the season's base-date pool for a `BLIND` season, 0 for `REAL` (rule B1). / `BLIND` 시즌은 기준일 풀의 크기, `REAL`은 0(규칙 B1). |
| R57 | `asset` → `season_asset_label` | 1 : 0..N | 식별 `--` | `fk_season_asset_label_asset`; one row per blind season the asset is in. / 그 종목이 든 블라인드 시즌마다 한 행. |

### 18.3 Entity definitions / 엔티티 정의서

All FKs are `ON DELETE RESTRICT ON UPDATE RESTRICT` (2). The table is append-only: the application role may only SELECT and INSERT (`db/callback/afterMigrate.sql`, class APPEND); rows are written once in the season-start transaction. / 모든 FK는 `ON DELETE RESTRICT ON UPDATE RESTRICT`(2). 추가 전용이다: 앱 역할은 SELECT와 INSERT만 한다(class APPEND). 행은 시즌 시작 트랜잭션에서 한 번 쓴다.

#### Season asset label / 시즌 종목 이름표 (season_asset_label)

| 키 | 논리명 | 물리명 | 타입 | NULL | 기본값 | 코멘트 |
| --- | --- | --- | --- | --- | --- | --- |
| PK, FK | 시즌번호 | season_id | BIGINT | NN |  | `[내부]` → season.id (R56) |
| PK, FK | 종목번호 | asset_id | BIGINT | NN |  | `[복기 전용]` → asset.id (R57). The link from a label or season id to the real asset; read server-side by the resolver `SeasonAssetNames` to translate ids, never returned; only the reveal read `findRevealedAssetLabels` returns it, for a finished season. / 이름표·시즌 번호에서 실제 종목으로 가는 연결. 해석기 `SeasonAssetNames`가 번호를 옮기려고 서버 안에서만 읽고 돌려주지 않으며, 끝난 시즌의 공개 조회 `findRevealedAssetLabels`만 돌려준다. |
|  | 시즌 종목번호 | public_id | INTEGER | NN |  | `[노출]` Identifier allow-listed for responses (`ExposureRules`). Drawn per season from a seed-derived stream, distinct, `ck_season_asset_label_public_id`: `public_id BETWEEN 1000000 AND 9999999`; `uq_season_asset_label_public_id`: (`season_id`, `public_id`). Every season-scoped `assetId` of a blind season is this value. / 응답에 허용한 식별자. 시즌마다 시드에서 갈라 낸 난수로 겹치지 않게 뽑는다. 블라인드 시즌의 시즌 범위 `assetId`는 모두 이 값이다. |
|  | 이름표 | label | VARCHAR(60) | NULL |  | `[노출]` Rule `lbl-v1`: market word + `asset_group.name` + position word + letter, e.g. "미국 반도체 공격수 A". NULL for an ETF, which keeps its name. `uq_season_asset_label_label`: (`season_id`, `label`); `ck_season_asset_label_label`: `label IS NULL OR (label = btrim(label) AND label <> '')`. / ETF는 NULL이고 이름을 그대로 쓴다. |
|  | 가림 여부 | masked | BOOLEAN | NN |  | `[노출]` `ck_season_asset_label_masked`: `masked = (label IS NOT NULL)`. True exactly for `asset_type = 'STOCK'` (rule B2). / `asset_type = 'STOCK'`일 때만 참(규칙 B2). |
|  | 생성일시 | created_at | TIMESTAMPTZ | NN | now() | `[내부]` |

### 18.4 Constraints and indexes / 제약과 인덱스

Notation follows 6.4. `FlywayV22UpgradeTest` checks that V22 adds exactly these names and breaks each rule once by name. / 표기는 6.4와 같다. `FlywayV22UpgradeTest`가 V22가 정확히 이 이름들을 더하는지 보고 규칙마다 이름으로 한 번씩 깬다.

| 이름 | 종류 | 테이블 | 정의 |
|---|---|---|---|
| ck_season_name_mode | CK | season | name_mode IN ('REAL','BLIND') |
| ck_season_label_rule | CK | season | (name_mode = 'BLIND') = (label_rule_version IS NOT NULL) AND (label_rule_version IS NULL OR label_rule_version ~ '^lbl-v[1-9][0-9]*$') |
| ck_asset_id_below_public | CK | asset | id < 1000000 |
| pk_season_asset_label | PK | season_asset_label | (season_id, asset_id) |
| fk_season_asset_label_season | FK | season_asset_label | (season_id) → season (id) |
| fk_season_asset_label_asset | FK | season_asset_label | (asset_id) → asset (id) |
| uq_season_asset_label_public_id | UQ | season_asset_label | (season_id, public_id) |
| uq_season_asset_label_label | UQ | season_asset_label | (season_id, label) |
| ck_season_asset_label_public_id | CK | season_asset_label | public_id BETWEEN 1000000 AND 9999999 |
| ck_season_asset_label_label | CK | season_asset_label | label IS NULL OR (label = btrim(label) AND label <> '') |
| ck_season_asset_label_masked | CK | season_asset_label | masked = (label IS NOT NULL) |
| ck_season_score_rating_exclusion | CK (replaced) | season_score | rating_exclusion IN ('NOT_STARTED','NO_SCORE','BLIND') |
| ck_season_manager_parts_exclusion | CK (replaced) | season_manager_parts | exclusion IN ('NOT_STARTED','REFERENCE_MISMATCH','NO_REFERENCE','BLIND') |

The two UNIQUE constraints are the only extra indexes; the PK serves lookups by season. / UNIQUE 둘 말고 인덱스는 더하지 않는다. 시즌별 조회는 PK가 받는다.

### 18.5 Rules DDL cannot enforce / DDL로 막지 못해 검사할 규칙

| # | 규칙 | 검사하는 기능 |
|---|---|---|
| B1 | Rows exist iff the season is `BLIND`, exactly one per asset of the season's base-date pool, all written in the start transaction. / 시즌이 `BLIND`일 때만, 기준일 풀의 종목마다 정확히 한 행, 시작 트랜잭션에서 모두 쓴다. | INT-01 G (`SeasonStartService`, `SeasonStartBlindIntegrationTest`) |
| B2 | `masked` is true exactly for `asset.asset_type = 'STOCK'`. / `masked`는 개별 주식일 때만 참. | INT-01 G (`LabelRuleV1Test`) |
| B3 | No label equals any pool asset's name or ticker, and labels hold no denylist word. / 어떤 이름표도 풀 종목의 이름·코드와 같지 않고, 금지어가 없다. | INT-01 G (`LabelRuleFullPoolTest`) |
| B4 | Same seed and base date give the same labels and ids; labels never change the path. / 같은 시드·기준일이면 같은 이름표와 번호, 이름표는 경로를 바꾸지 않는다. | INT-01 G, F (`BlindRealParityTest`) |
| B5 | Before the season is `FINISHED`, no response, stored feed body or alert names a masked asset by name or ticker, and every season-scoped `assetId` is a `public_id`. / 시즌이 끝나기 전에는 어떤 응답·저장 피드·알림도 가린 종목의 이름·코드를 쓰지 않고, 시즌 범위 `assetId`는 모두 `public_id`다. | INT-01 I, F (`BlindSeasonIdLeakTest`, `BlindSeasonLeakScanTest`) |
| B6 | No table maps one asset's returns under another asset's name; every exposed (name, return series) pair is the same `asset_id` or its registered proxy (PLAN §4.17, §13 2026-12-04). / 어떤 테이블도 한 종목의 수익률을 다른 종목의 이름 아래 잇지 않는다. | INT-01 F (`NoForeignPathUnderRealNameGuardTest`, permanent) |
