# Git 컨벤션 (Git)

- 상태: 초안
- 일자: 2026-12-11
- 관련: `02-agent-framework/enforcement.md` §3.1, ADR 0001(모노레포)

> 강제 수단: **build** / **hook** / **skill** / **CLAUDE.md** (`code.md` 참고)

## 1. 커밋 메시지 형식: Conventional Commits

**결정: 커밋 메시지는 Conventional Commits 형식으로 쓰고, 제목은 한국어로 쓴다.**

```
<type>(<scope>): <제목>

<본문 (조건부 필수, §4 규칙 5)>

<꼬리말 (선택)>
```

예:
```
feat(organization): 직급 변경 이벤트 발행 추가

직급이 바뀌면 organization.grade-changed 토픽으로 GradeChanged를 발행한다.
outbox 테이블을 거쳐 발행한다 (event.md §6).
```

- 이유: 업계 표준이라 CHANGELOG 생성·버전 결정 도구를 그대로 쓸 수 있다. 모노레포라 scope로 어느 서비스의 변경인지 커밋 목록에서 바로 보인다.
- 한국어 제목 이유: 팀이 한국어를 쓰고, 보험 업무 용어는 한국어가 더 정확하다. `type`·`scope`만 영어로 쓴다.

## 2. type

| type | 언제 | 예 |
|---|---|---|
| `feat` | 기능 추가 | `feat(organization): 직급 조회 API 추가` |
| `fix` | 버그 수정 | `fix(commission): 수수료 반올림 방식 오류 수정` |
| `refactor` | 동작 변화 없는 구조 변경 | `refactor(frmk): 예외 처리기 패키지 분리` |
| `test` | 테스트만 추가·수정 | `test(commission): 수수료 계산 경계값 테스트 추가` |
| `docs` | 문서만 변경 | `docs: 이벤트 컨벤션 초안 작성` |
| `build` | 빌드·의존성·배포 설정 | `build(platform): Spring Cloud 버전 변경` |
| `chore` | 그 외 (hook, 도구, 설정, `.claude/`의 agent·skill 정의) | `chore: 시크릿 검사 hook 추가` |

- `.claude/`의 agent·skill 정의는 문서가 아니라 설정이다. 설계 문서(`docs/`)와 함께 바뀌면 `chore`와 `docs` 커밋으로 나눈다. 이유: `docs` 커밋만 골라 보면 문서 변경 이력이 그대로 보이게 하기 위해서다.
- 호환성을 깨는 변경은 type 뒤에 `!`를 붙인다. 예: `feat(organization)!: 직급 API 응답 필드 이름 변경`

## 3. scope

- scope는 **변경한 서비스·모듈 이름**이다. 예: `organization`, `commission`, `auth`, `gateway`, `frmk`, `batch`, `checks`
- 소문자 kebab-case로 쓴다.
- 여러 서비스에 걸치거나 저장소 전체 변경(문서, 루트 설정)이면 생략한다.
- 한 커밋에 여러 서비스의 기능 변경을 섞지 않는다. 섞이면 커밋을 나눈다.

## 4. 제목·본문 규칙

| # | 규칙 | 이유 | 강제 수단 |
|---|---|---|---|
| 1 | 첫 줄은 `type(scope): 제목` 형식, type은 §2 목록 중 하나 | 형식이 다르면 도구가 읽지 못한다 | hook (commit-msg) |
| 2 | 제목은 50자 이하 | 커밋 목록·도구에서 잘리지 않게 | hook (commit-msg) |
| 3 | 제목 끝에 마침표를 쓰지 않는다 | 제목은 문장이 아니라 요약이다 | hook (commit-msg) |
| 4 | 본문이 있으면 제목 다음 줄은 비운다 | git이 첫 빈 줄로 제목과 본문을 나눈다 | hook (commit-msg) |
| 5 | 제목은 "무엇을 했는지", 본문은 "왜 했는지"를 쓴다. 왜가 diff·제목으로 드러나지 않으면 본문은 필수다 | 무엇은 diff로 보이지만 왜는 메시지에만 남는다 | CLAUDE.md, reviewer |

- 규칙 5의 본문 생략: 오타·링크·서식 수정처럼 이유가 제목만으로 분명한 변경만 생략한다. 이유가 ADR·설계 문서에 있으면 본문에 한 줄로 링크해도 된다. 예: `왜: Spring Cloud 지원 종료 대비 (ADR 0006)`
- 규칙 5는 판단이 필요해 hook이 아니라 `convention-reviewer`가 본다 (`enforcement.md` §5).
- `Merge ...`, `Revert "..."`, `fixup!`, `squash!`로 시작하는 git 자동 메시지는 검사하지 않는다.
- `#`으로 시작하는 줄은 git이 지우는 주석이므로 검사하지 않는다.

## 5. 줄바꿈

**결정: 저장소에는 LF로 저장한다. `.gitattributes`(`* text=auto eol=lf`)가 강제한다.**

- 이유: Windows 개발 PC(CRLF)와 Rocky Linux CI(LF)가 섞여 있다. 편집기 설정에 따라 줄바꿈이 바뀌면 내용이 몇 줄만 바뀌어도 파일 전체가 diff에 잡히고, `git blame` 이력이 끊긴다.
- 개인 설정(`core.autocrlf`)에 맡기지 않고 저장소 파일로 정한다. clone한 모든 PC에 같은 규칙이 적용된다.
- 예외: Windows 전용 스크립트(`*.bat`, `*.cmd`, `*.ps1`)는 CRLF로 둔다.
