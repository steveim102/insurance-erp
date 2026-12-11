# AI 구성요소 문서

skill · agent · hook마다 한 문서를 둔다. `00-overview.md` §8 Definition of Done의 "AI 구성요소 단위" 세 항목을 채우는 곳이다.

- **왜 이렇게 설계했는지**(결정·이유)는 `enforcement.md`에 둔다. 여기에는 **어떻게 쓰고, 실제로 어떻게 동작했는지**를 쓴다.
- 이력은 정의 파일(`.claude/agents/*.md`, `SKILL.md`)에 쓰지 않는다. 정의 파일은 호출할 때마다 로드되어 이력이 쌓일수록 비용이 커진다.

## 목록

| 구성요소 | 종류 | 문서 | 설계 |
|---|---|---|---|
| 컨벤션 검사 (S·C·F 규칙) | hook | [checks-hook.md](checks-hook.md) | `enforcement.md` §2, §3 |
| convention-reviewer | subagent | [convention-reviewer.md](convention-reviewer.md) | `enforcement.md` §5 |
| 읽기 전용 agent Bash 제한 (A01) | hook | [agent-guard.md](agent-guard.md) | `enforcement.md` §5.1 |
| `core.hooksPath` 자동 설정 | hook | [session-start.md](session-start.md) | `enforcement.md` §2 |
| adr-write | skill | [adr-write.md](adr-write.md) | `00-overview.md` §7 Phase 1 |

## 양식

```markdown
# <이름>

- 종류: skill / subagent / hook
- 정의: <파일 경로>
- 설계: <enforcement.md 등 §절>

## 목적
## 입력
## 출력
## 사용 예시
## 검증 기록
| 일자 | 상황 | 결과 |
## 실패 사례와 개선 이력
| 일자 | 무엇이 잘못됐나 | 원인 | 개선 | 커밋 |
```

- 검증 기록: 실제 작업에 쓴 경우만 적는다. 단위 테스트는 테스트 파일이 기록이다.
- 실패 사례: 오탐(막지 말아야 할 것을 막음), 미탐(막아야 할 것을 놓침), 정의 결함을 모두 적는다. 고치지 않은 한계도 적는다.
