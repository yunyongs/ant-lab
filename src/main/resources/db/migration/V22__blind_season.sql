-- INT-01 PR G: blind training seasons (PLAN 4.17, erd 18). A season has a name mode fixed at start; a BLIND season shows
-- individual stocks under rule-made role labels and every pool asset under a per-season id until the review.
-- season_asset_label holds the only link between a label or season id and the real asset; it is append-only.
-- The two exclusion CHECKs gain BLIND (a blind season is scored but stays out of the rating and the manager leaderboard).
-- ck_asset_id_below_public keeps real asset ids below the season-local range, so a missed translation fails loudly.

ALTER TABLE season
    ADD COLUMN name_mode           VARCHAR(5)  NOT NULL DEFAULT 'REAL',
    ADD COLUMN label_rule_version  VARCHAR(20),
    ADD CONSTRAINT ck_season_name_mode CHECK (name_mode IN ('REAL','BLIND')),
    ADD CONSTRAINT ck_season_label_rule CHECK (
        (name_mode = 'BLIND') = (label_rule_version IS NOT NULL)
        AND (label_rule_version IS NULL OR label_rule_version ~ '^lbl-v[1-9][0-9]*$'));
COMMENT ON COLUMN season.name_mode IS '[노출] 이름 방식(실명·블라인드), 시작 때 고정';
COMMENT ON COLUMN season.label_rule_version IS '[내부] 블라인드 시즌의 이름표 규칙 판(예 lbl-v1)';

ALTER TABLE asset
    ADD CONSTRAINT ck_asset_id_below_public CHECK (id < 1000000);

CREATE TABLE season_asset_label (
    season_id   BIGINT       NOT NULL,
    asset_id    BIGINT       NOT NULL,
    public_id   INTEGER      NOT NULL,
    label       VARCHAR(60),
    masked      BOOLEAN      NOT NULL,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT pk_season_asset_label PRIMARY KEY (season_id, asset_id),
    CONSTRAINT fk_season_asset_label_season FOREIGN KEY (season_id) REFERENCES season (id)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_season_asset_label_asset FOREIGN KEY (asset_id) REFERENCES asset (id)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT uq_season_asset_label_public_id UNIQUE (season_id, public_id),
    CONSTRAINT uq_season_asset_label_label UNIQUE (season_id, label),
    CONSTRAINT ck_season_asset_label_public_id CHECK (public_id BETWEEN 1000000 AND 9999999),
    CONSTRAINT ck_season_asset_label_label CHECK (label IS NULL OR (label = btrim(label) AND label <> '')),
    CONSTRAINT ck_season_asset_label_masked CHECK (masked = (label IS NOT NULL))
);
COMMENT ON TABLE season_asset_label IS '블라인드 시즌 종목 이름표(추가 전용)';
COMMENT ON COLUMN season_asset_label.season_id IS '[내부] 시즌 번호';
COMMENT ON COLUMN season_asset_label.asset_id IS '[복기 전용] 실제 종목 번호(이름표·시즌 번호에서 실제 종목으로 가는 연결)';
COMMENT ON COLUMN season_asset_label.public_id IS '[노출] 시즌 종목 번호(시즌마다 다른 1,000,000 이상 번호)';
COMMENT ON COLUMN season_asset_label.label IS '[노출] 역할 이름표(ETF는 NULL, 이름을 그대로 쓴다)';
COMMENT ON COLUMN season_asset_label.masked IS '[노출] 이름을 가렸는가(개별 주식일 때만 참)';
COMMENT ON COLUMN season_asset_label.created_at IS '[내부] 기록일시';

ALTER TABLE season_score
    DROP CONSTRAINT ck_season_score_rating_exclusion,
    ADD CONSTRAINT ck_season_score_rating_exclusion CHECK (rating_exclusion IN ('NOT_STARTED','NO_SCORE','BLIND'));

ALTER TABLE season_manager_parts
    DROP CONSTRAINT ck_season_manager_parts_exclusion,
    ADD CONSTRAINT ck_season_manager_parts_exclusion CHECK (
        exclusion IN ('NOT_STARTED','REFERENCE_MISMATCH','NO_REFERENCE','BLIND'));
