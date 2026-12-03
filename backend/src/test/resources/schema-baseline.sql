CREATE TABLE IF NOT EXISTS regions (code TEXT PRIMARY KEY, name TEXT NOT NULL, latitude REAL NOT NULL, longitude REAL NOT NULL, parent_code TEXT REFERENCES regions(code));
-- parent_code는 앱이 뜰 때 RegionFacade가 코드 접두어로 채운다. 기존 DB에는 Hibernate가 이 스크립트 다음에 컬럼을 더하기 때문이다.
-- 서울 밖 지역은 regions.sql(scripts/regions/generate_regions.py가 만듦)이 넣는다. 서울 코드만 비공식 번호다.
INSERT OR IGNORE INTO regions(code,name,latitude,longitude) VALUES ('KR-11','서울특별시',37.5665,126.9780);
INSERT OR IGNORE INTO regions(code,name,latitude,longitude) VALUES
('KR-11-110','종로구',37.5729,126.9794),('KR-11-140','중구',37.5637,126.9975),('KR-11-170','용산구',37.5326,126.9905),('KR-11-200','성동구',37.5634,127.0369),('KR-11-230','광진구',37.5385,127.0823),('KR-11-260','동대문구',37.5744,127.0396),('KR-11-290','중랑구',37.6063,127.0925),('KR-11-320','성북구',37.5894,127.0167),('KR-11-350','강북구',37.6396,127.0257),('KR-11-380','도봉구',37.6688,127.0471),('KR-11-410','노원구',37.6542,127.0568),('KR-11-440','은평구',37.6027,126.9291),('KR-11-470','서대문구',37.5791,126.9368),('KR-11-500','마포구',37.5663,126.9014),('KR-11-530','양천구',37.5170,126.8665),('KR-11-560','강서구',37.5509,126.8495),('KR-11-590','구로구',37.4955,126.8874),('KR-11-620','금천구',37.4519,126.9020),('KR-11-650','영등포구',37.5264,126.8962),('KR-11-680','동작구',37.5124,126.9393),('KR-11-710','관악구',37.4784,126.9516),('KR-11-740','서초구',37.4837,127.0324),('KR-11-770','강남구',37.5172,127.0473),('KR-11-800','송파구',37.5145,127.1059),('KR-11-830','강동구',37.5301,127.1238);
CREATE TABLE IF NOT EXISTS participants (id TEXT PRIMARY KEY, nickname TEXT NOT NULL, nickname_key TEXT NOT NULL UNIQUE, region_code TEXT NOT NULL REFERENCES regions(code), created_at TEXT NOT NULL DEFAULT (strftime('%Y-%m-%d %H:%M:%f','now')));
CREATE TABLE IF NOT EXISTS sessions (token_hash TEXT PRIMARY KEY, user_id TEXT NOT NULL REFERENCES participants(id) ON DELETE CASCADE, expires_at TEXT NOT NULL);
CREATE INDEX IF NOT EXISTS sessions_user ON sessions(user_id);
CREATE TABLE IF NOT EXISTS assessments (id TEXT PRIMARY KEY, user_id TEXT NOT NULL REFERENCES participants(id) ON DELETE CASCADE, source TEXT NOT NULL CHECK(source IN ('KAKAO','INSTAGRAM')), score_hundredths INTEGER NOT NULL CHECK(score_hundredths BETWEEN 0 AND 10000), verdict TEXT NOT NULL, comment TEXT NOT NULL, components TEXT NOT NULL, created_at TEXT NOT NULL DEFAULT (strftime('%Y-%m-%d %H:%M:%f','now')), prompt_version INTEGER);
-- prompt_version은 기존 DB에 Hibernate(ddl-auto: update)가 이 스크립트 다음에 더한다. 프롬프트를 DB로 옮기기 전 평가는 NULL이다.
-- low_confidence(근거가 부족해 사전값(중립 점수 55와 근거 있는 다른 항목 평균들의 평균)을 준 항목 키를 쉼표로 이은 값)도 기존 DB에 Hibernate가 더한다. 그 전 평가는 NULL이다.
-- playfulness(장난기 0~100), score_rule_version(점수 규칙 판, 2판부터), quote(본인 한마디), badges(배지 코드:횟수)도 Hibernate가 더한다. 그 전 평가는 NULL이다.
CREATE INDEX IF NOT EXISTS assessments_user ON assessments(user_id,created_at DESC);
CREATE TABLE IF NOT EXISTS analysis_jobs (id TEXT PRIMARY KEY, user_id TEXT NOT NULL REFERENCES participants(id) ON DELETE CASCADE, idempotency_key TEXT NOT NULL, request_hash TEXT NOT NULL, source TEXT NOT NULL, payload TEXT, status TEXT NOT NULL DEFAULT 'QUEUED', attempts INTEGER NOT NULL DEFAULT 0, lease_token TEXT, lease_until TEXT, error_code TEXT, assessment_id TEXT REFERENCES assessments(id) ON DELETE SET NULL, created_at TEXT NOT NULL DEFAULT (strftime('%Y-%m-%d %H:%M:%f','now')), finished_at TEXT, digest_hash TEXT, UNIQUE(user_id,idempotency_key));
-- digest_hash는 기존 DB에 Hibernate(ddl-auto: update)가 이 스크립트 다음에 더한다. 같은 채점 입력의 재제출이 AI를 다시 부르지 않게 하는 해시다.
-- recap_started_at(채점 뒤 리캡 만들기를 시작한 시각, 진행 단계 RECAP 표시용)도 기존 DB에 Hibernate가 더한다. 실행 중에만 값이 있다.
CREATE INDEX IF NOT EXISTS analysis_jobs_pending ON analysis_jobs(status,created_at);
CREATE TABLE IF NOT EXISTS analysis_uploads (job_id TEXT PRIMARY KEY REFERENCES analysis_jobs(id) ON DELETE CASCADE, source TEXT NOT NULL, self_speaker TEXT NOT NULL, content BLOB NOT NULL, created_at TEXT NOT NULL);
CREATE INDEX IF NOT EXISTS analysis_uploads_created ON analysis_uploads(created_at);
-- 호출 수로 세던 하루 AI 한도 테이블이다. 지금은 쓰지 않으므로 예전 DB에 남은 것을 지운다.
DROP TABLE IF EXISTS ai_daily_budget;
-- 앱 안의 AI 비용 가드가 읽는 날짜(한국)별 토큰 사용량. 호출 수 대신 토큰 수 × 단가로 하루·한 달 비용을 어림한다.
CREATE TABLE IF NOT EXISTS ai_usage_days (usage_date TEXT PRIMARY KEY, input_tokens INTEGER NOT NULL DEFAULT 0, output_tokens INTEGER NOT NULL DEFAULT 0, calls INTEGER NOT NULL DEFAULT 0);
-- cached_input_tokens(암묵적 캐시에서 읽은 입력 토큰 수)는 기존 DB에 Hibernate가 기본값 0으로 더한다.
CREATE TABLE IF NOT EXISTS result_snapshots (id TEXT PRIMARY KEY, user_id TEXT NOT NULL REFERENCES participants(id) ON DELETE CASCADE, assessment_id TEXT NOT NULL REFERENCES assessments(id) ON DELETE CASCADE, rank INTEGER NOT NULL, delivery_sequence INTEGER NOT NULL, eta TEXT NOT NULL, computed_at TEXT NOT NULL, tied INTEGER NOT NULL DEFAULT 0);
CREATE INDEX IF NOT EXISTS snapshots_latest ON result_snapshots(computed_at,user_id);
-- 가장 최근 순위 계산 때 센 장난기 기준값과 유형별 참가자 수. 행은 id=1 하나뿐이고 순위를 다시 계산할 때 덮어쓴다.
CREATE TABLE IF NOT EXISTS result_populations (id INTEGER PRIMARY KEY, playfulness_split INTEGER NOT NULL, archetype_counts TEXT NOT NULL);
CREATE TABLE IF NOT EXISTS shares (token TEXT PRIMARY KEY, user_id TEXT NOT NULL REFERENCES participants(id) ON DELETE CASCADE, snapshot_id TEXT NOT NULL REFERENCES result_snapshots(id) ON DELETE CASCADE, nickname TEXT NOT NULL, score_hundredths INTEGER NOT NULL, rank INTEGER NOT NULL, eta TEXT NOT NULL, verdict TEXT NOT NULL, comment TEXT NOT NULL, computed_at TEXT NOT NULL, revoked_at TEXT, tied INTEGER NOT NULL DEFAULT 0, stage TEXT NOT NULL DEFAULT 'PREVIEW', created_at TEXT);
CREATE INDEX IF NOT EXISTS shares_owner ON shares(user_id,snapshot_id);
-- archetype, top_percent, badge, weakest_dimension, dimension_scores, quote(본인이 고른 한마디), recap_json(공유 당시 리캡 카드 덱 JSON, TEXT)은 기존 DB에 Hibernate가 더한다. 그 전 링크는 NULL이다.

CREATE UNIQUE INDEX IF NOT EXISTS shares_active_snapshot_unique ON shares(user_id,snapshot_id) WHERE revoked_at IS NULL;
-- AI 시스템 프롬프트 판. 같은 이름 안에서 판 번호는 1부터 늘고 겹치지 않는다. score 1판은 prompts.sql이 넣는다.
CREATE TABLE IF NOT EXISTS prompts (id TEXT PRIMARY KEY, name TEXT NOT NULL, version INTEGER NOT NULL CHECK(version>=1), content TEXT NOT NULL, created_at TEXT NOT NULL DEFAULT (strftime('%Y-%m-%d %H:%M:%f','now')), UNIQUE(name,version));
-- 순위 다시 계산 요청 표시. 행은 하나뿐이고, 처음 만들 때는 앱이 뜨면 한 번 다시 계산하도록 요청된 상태로 둔다.
CREATE TABLE IF NOT EXISTS ranking_refresh (id INTEGER PRIMARY KEY, requested_version INTEGER NOT NULL, rebuilt_version INTEGER NOT NULL);
INSERT OR IGNORE INTO ranking_refresh (id, requested_version, rebuilt_version) VALUES (1, 1, 0);
-- 지역 변경 기록. 변경 한도를 세는 데만 쓰고 바꾼 지역은 남기지 않는다.
CREATE TABLE IF NOT EXISTS region_changes (id TEXT PRIMARY KEY, user_id TEXT NOT NULL REFERENCES participants(id) ON DELETE CASCADE, changed_at TEXT NOT NULL);
CREATE INDEX IF NOT EXISTS region_changes_user ON region_changes(user_id,changed_at);
