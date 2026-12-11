# adr-write

- 종류: skill
- 정의: `.claude/skills/adr-write/SKILL.md`
- 설계: `00-overview.md` §7 Phase 1 (첫 skill), 원칙 3(수작업 1회 후 skill화: ADR 0001~0005 수작업 작성 후 만듦)

## 목적

ADR을 기존 형식(Context → Decision → 검토한 대안 → Consequences)대로 쓰고, 가장 빠뜨리기 쉬운 **연결 문서 갱신**(overview 결정 표·기술 스택·미결 사항·변경 이력)까지 한 번에 처리한다.

## 입력

- 결정할 주제. 예: "Spring Boot 버전 ADR 써줘", `/adr-write 캐시`
- 읽는 문서: `docs/adr/` 전체, `00-overview.md` §5.1·§5.2·§11, 관련 `docs/01-architecture/`

## 출력

1. 선택지(대안 2개 이상, 추천) → **사용자 결정 대기**
2. `docs/adr/000N-<kebab-case>.md`
3. 연결 문서 갱신
4. 보고: 결정 한 줄, 바꾼 파일, 커밋 메시지 제안

## 사용 예시

```
> /adr-write Spring Boot 버전
(선택지 제시 → 사용자 결정)
→ docs/adr/0006-runtime-baseline.md 작성, 00-overview.md §5.2·변경 이력 갱신
```

## 검증 기록

| 일자 | 상황 | 결과 |
|---|---|---|
| 2026-12-11 | ADR 0006 런타임 기준 버전 작성 | 만든 세션에서 바로 skill 목록에 인식됨, 사용자의 "adr" 요청으로 호출. 선택지 제시 후 사용자 결정(B안, JDK 21)까지 파일을 쓰지 않음 ✓. 연결 문서 갱신: overview §5.2·변경 이력·머리말 버전, 로드맵 Phase 9, enforcement §4 ✓ |

## 실패 사례와 개선 이력

| 일자 | 무엇이 잘못됐나 | 원인 | 개선 | 커밋 |
|---|---|---|---|---|
| 2026-12-11 | 버전 정보의 근거가 약함: 첫 조사에서 서드파티 블로그 값으로 선택지를 제시함 | skill에 "사실 확인 출처" 기준이 없음 | 결정 전 공식 출처(`api.spring.io`)로 재확인. 재발하면 skill 절차 2단계에 "버전·지원 기간은 공식 출처로 확인"을 추가한다 | - |
| 2026-12-11 | Phase 1 산출물인데 Phase 2 말까지 저장소에 없었음 | ADR 5개를 수작업으로 쓴 뒤 skill화를 하지 않고 넘어감 | Phase 2 DoD 점검(구성요소 문서 작성) 중 발견해 추가 | - |
