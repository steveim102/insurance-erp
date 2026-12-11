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
→ docs/adr/0006-spring-boot-version.md 작성, 00-overview.md §5.2·변경 이력 갱신
```

## 검증 기록

| 일자 | 상황 | 결과 |
|---|---|---|

아직 실제 ADR 작성에 쓰지 않았다. DoD ②를 채우려면 1회 이상 사용하고 여기에 기록한다.

## 실패 사례와 개선 이력

| 일자 | 무엇이 잘못됐나 | 원인 | 개선 | 커밋 |
|---|---|---|---|---|
| 2026-12-11 | Phase 1 산출물인데 Phase 2 말까지 저장소에 없었음 | ADR 5개를 수작업으로 쓴 뒤 skill화를 하지 않고 넘어감 | Phase 2 DoD 점검(구성요소 문서 작성) 중 발견해 추가 | - |
