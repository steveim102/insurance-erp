# 이벤트 컨벤션 (Event)

- 상태: 초안
- 일자: 2026-12-08
- 관련: `01-architecture/communication.md`, ADR 0005(Kafka), `db.md`

> 강제 수단: **build** / **hook** / **skill** / **CLAUDE.md** (`code.md` 참고)

## 1. 본문 형식: JSON

**결정: 이벤트 본문은 JSON으로 쓴다.**

- 이유: 쉽고 디버깅이 편하다. 지금은 이벤트를 발행하는 서비스가 organization 하나이고, 모노레포라 발행 코드와 수신 코드를 한 PR에서 함께 볼 수 있다.
- 검토한 대안: Avro + Schema Registry. 호환성을 보장하지만, Registry 서버와 문법을 추가로 운영하고 배워야 한다.
- 다시 검토할 시점: 이벤트를 발행하는 서비스가 늘어 **필드 변경 때문에 받는 쪽이 깨지는 사고**가 생기면, Avro로 전환하는 ADR을 쓴다.

## 2. 이벤트 구조

모든 이벤트는 공통 봉투(envelope)에 업무 데이터(`payload`)를 담는다.

```json
{
  "eventId": "0b9c7e1a-...",
  "eventType": "GradeChanged",
  "schemaVersion": 1,
  "source": "organization",
  "occurredAt": "2026-12-08T10:30:00+09:00",
  "effectiveDate": "2026-12-01",
  "key": "A0012345",
  "payload": {
    "agentId": "A0012345",
    "gradeCd": "03",
    "baseAmount": "1250000.00"
  }
}
```

| 필드 | 의미 | 쓰는 곳 |
|---|---|---|
| `eventId` | 이벤트 고유 ID (UUID) | 수신 측 멱등 처리 (`t_event_received`) |
| `eventType` | 과거형 사실 이름 | 수신 측 분기 |
| `schemaVersion` | payload 구조 버전 | 호환성 판단 |
| `occurredAt` / `effectiveDate` | 발생 시각 / **업무 적용일** | 사본 이력, "그 달 기준" 계산 |
| `key` | 파티션 키 (주로 대상 엔터티 ID) | 같은 대상의 순서 보장 (ADR 0005) |

봉투는 frmk가 만들고, 서비스는 `payload`만 채운다.

## 3. 규칙

| # | 규칙 | 이유 | 강제 수단 |
|---|---|---|---|
| 1 | 토픽 이름은 `{발행 서비스}.{이벤트 kebab-case}` (예: `organization.grade-changed`) | 이름만 보고 소유 서비스를 안다 | skill + hook |
| 2 | 이벤트 이름은 과거형 (`GradeChanged` ✓, `ChangeGrade` ✗) | 명령이 아니라 일어난 사실 | skill + CLAUDE.md |
| 3 | **금액은 JSON 문자열**로 보낸다 (`"1250000.00"`) | JSON 숫자는 수신 측에서 `double`로 읽힐 수 있다 → 금액 오차 (`code.md` §4) | hook + build (계약 테스트) |
| 4 | 날짜는 ISO-8601, 시각에는 시간대를 넣는다 | 서버 시간대 차이 방지 | skill |
| 5 | 필드는 **추가만** 한다. 이름 변경·삭제·타입 변경은 금지 | JSON은 스키마 검사가 없어 받는 쪽이 조용히 깨진다 | hook (계약 파일 diff 검사) |
| 6 | 호환이 깨지는 변경이 필요하면 `schemaVersion`을 올리고 새 토픽(`.v2`)으로 함께 발행한다 | 기존 수신 측을 보호한다 | CLAUDE.md + ADR |
| 7 | 이벤트 코드는 서비스끼리 공유하지 않는다. 발행 서비스는 **계약 파일**(JSON Schema)을 `src/main/resources/events/`에 두고, 수신 서비스는 자기 DTO를 만든다 | `code.md` 규칙 3 (다른 서비스 import 금지) | build (계약 테스트: 수신 DTO가 계약 파일과 맞는지) |
| 8 | 발행은 Outbox로만 한다 (Kafka에 직접 보내지 않는다) | DB 저장과 발행의 원자성 (`communication.md` §4) | build (ArchUnit: `KafkaTemplate` 직접 사용 금지) |
