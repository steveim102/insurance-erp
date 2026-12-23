# 개발 환경 설정

- 상태: 초안 (Phase 3-2 범위. 로컬 인프라용 Docker Compose는 이후 추가)
- 일자: 2026-12-14
- 관련: `02-agent-framework/enforcement.md` §2(hook 구조), §6(검사 스크립트 언어), `03-conventions/git.md` §5(줄바꿈)

clone한 뒤 한 번만 하면 된다. 이 설정이 없으면 컨벤션 검사 hook이 돌지 않아 위반 커밋이 그대로 들어간다.

## 1. 필수 도구

| 도구 | 버전 | 확인 명령 | 이유 |
|---|---|---|---|
| Git | 2.x (Windows는 Git for Windows) | `git --version` | Windows의 Git Bash가 hook 스크립트(`sh`)를 실행한다 |
| Python | 3.9 이상, 외부 패키지 불필요 | `python --version` 또는 `python3 --version` | 검사 스크립트(`tools/checks/`)가 Python이다 (`enforcement.md` §6) |
| JDK | 21 이상 | `java -version` | 기준 런타임 Java 21 (ADR 0006). 빌드가 검사한다(Enforcer) |
| Maven | 3.9 이상 | `mvn -v` | 멀티모듈 빌드. 빌드가 검사한다(Enforcer) |
| Docker | Docker Desktop(Windows) 또는 Docker Engine | `docker info` | frmk-data 테스트가 Testcontainers로 PostgreSQL을 띄운다. 꺼져 있으면 `mvn verify`가 실패한다 |

- Windows: python.org 설치 프로그램에서 **Add python.exe to PATH**를 체크한다. Microsoft Store 별칭(`python` 입력 시 Store가 열림)만 있으면 검사가 건너뛰어진다.
- Rocky Linux 9: 기본 `python3`(3.9)를 그대로 쓴다.
- Python이 없으면 hook은 경고만 출력하고 커밋을 통과시킨다(`tools/checks/run.sh`). 검사가 **조용히 꺼진 상태**이므로 반드시 설치한다.
- Maven `settings.xml`에 mirror(`mirrorOf *`)를 쓰면, 그 저장소가 Maven Central을 프록시해야 플러그인을 받는다. 처음 받는 플러그인에서 `Could not find artifact`가 나면 mirror 상태를 먼저 확인한다.

## 2. Git hook 연결

```sh
git clone https://github.com/steveim102/insurance-erp.git
cd insurance-erp
git config core.hooksPath .githooks
```

- `core.hooksPath`는 로컬 설정이라 clone할 때 따라오지 않는다. 그래서 hook 파일을 `.githooks/`에 두고 직접 연결한다(`enforcement.md` §2).
- Claude Code로 이 저장소를 열면 SessionStart hook이 자동으로 설정한다. Maven 빌드(`mvn validate` 이상)도 자동으로 설정한다(`enforcement.md` §4.2). 빌드 전에 커밋할 수도 있으므로 위 명령은 그대로 실행한다.

| hook | 실행 시점 | 검사 |
|---|---|---|
| `pre-commit` | `git commit` 직전 | staged 파일: 시크릿(S01·S02), 텍스트 포맷(F01~F05) |
| `commit-msg` | 커밋 메시지 입력 후 | 메시지 형식(C01~C04, `git.md` §4) |

## 3. 동작 확인

```sh
git config core.hooksPath
# .githooks

git commit --allow-empty -m "훅 확인"
# COMMIT_EDITMSG:1: [C01] 차단 - 첫 줄은 'type(scope): 제목' 형식이어야 합니다. ...
# 검사 실패: 차단 1건, 경고 0건
```

- 커밋이 **차단되면** 정상이다. 형식이 틀린 메시지라 커밋은 만들어지지 않는다.
- 커밋이 만들어졌다면 hook이 연결되지 않은 것이다. `git reset --soft HEAD~1`로 되돌리고 §2를 다시 확인한다.
- `[checks] Python 3.9 이상을 찾지 못해 검사를 건너뜁니다`가 나오면 §1의 Python 설치와 PATH를 확인한다.

파일을 직접 검사하거나 검사 스크립트를 고친 뒤 테스트를 돌릴 때:

```sh
python tools/checks/check.py <파일>...
python -m unittest discover -s tools/checks -t tools/checks
```

## 4. 빌드 명령

저장소 루트에서 실행한다. 루트 `pom.xml`이 frmk 모듈을 의존 순서대로 함께 빌드한다.

| 상황 | 명령 | 비고 |
|---|---|---|
| 개발 중 빠른 확인 | `mvn compile` 또는 `mvn -DskipTests verify` | 테스트 실행만 건너뛴다 |
| **커밋·PR 전** | `mvn verify` | 테스트 포함. 반드시 이 명령으로 확인한다 |
| 모듈을 따로 빌드하기 위해 frmk 설치 | `mvn install` | 방금 `mvn verify`를 통과했으면 `-DskipTests`를 붙여도 된다 |
| 의존성 다운로드 실패 | 위 명령에 `-U` 추가 | 원격 저장소를 매번 다시 확인해 느리므로 평소에는 쓰지 않는다 |
| 포맷 수정 | `mvn spotless:apply` | §5 |

- 단계는 앞 단계를 모두 포함한다(validate → compile → test → package → verify → install). `install`에 `package`·`verify`를 함께 쓰지 않는다. 같은 단계를 다시 실행할 뿐이다.
- 루트에서 전체를 빌드할 때는 `install`이 필요 없다. 같은 빌드 안에서 frmk 모듈을 바로 쓴다. 모듈 하나만 따로 빌드할 때(예: 서비스 폴더에서 `mvn verify`)는 frmk를 로컬 저장소에서 가져오므로 먼저 `mvn install`을 한다.
- 커밋 전에는 테스트를 빼지 않는다. ArchUnit 규칙(`double` 금지, 레이어 방향 등)과 금액 계산 테스트가 test 단계에서 실행된다. 테스트를 빼면 이 컨벤션 검사도 함께 빠진다(`02-agent-framework/enforcement.md` §1).
- 테스트를 건너뛸 때는 `-DskipTests`를 쓴다. `-Dmaven.test.skip=true`는 테스트 컴파일까지 건너뛰어, 깨진 테스트 코드를 알아채지 못한다.
- 테스트를 빼도 Enforcer(validate)와 Spotless(verify)는 실행된다. 빌드 때 실행되는 플러그인은 `02-agent-framework/enforcement.md` §4.2를 본다.

## 5. IntelliJ로 열기

루트 `pom.xml`을 Maven 프로젝트로 연다. 폴더만 열면 IntelliJ가 일반 Java 모듈로 인식해 테스트 폴더·라이브러리가 연결되지 않는다(테스트 옆 ▶ 실행 버튼이 나오지 않는다).

1. **File → Open**에서 루트 `pom.xml`을 고르고 **Open as Project**를 누른다.
   - 이미 폴더로 열었다면: 루트 `pom.xml` 우클릭 → **Add as Maven Project**.
2. Maven 도구 창에 `insurance-erp` 아래 `frmk-parent`, `frmk-core` 등 모듈이 보이면 된다.
3. 테스트 클래스를 열어 클래스·메서드 옆 ▶로 실행한다.

**Settings → Build, Execution, Deployment → Build Tools → Maven**

| 항목 | 값 | 이유 |
|---|---|---|
| Maven home path | §1에서 설치한 Maven (3.9 이상) | 명령줄과 같은 Maven을 쓴다. 번들 Maven은 버전이 다를 수 있다 |
| User settings file | `~/.m2/settings.xml` | 명령줄과 같은 로컬 저장소·mirror를 쓴다 |
| Work offline | 평소 끔. 가져오기가 오래 멈추면 켠다 | mirror가 응답하지 않을 때 로컬 저장소만 쓴다 |

- **Project Structure → Project SDK**는 21로 둔다(ADR 0006).
- `pom.xml`을 바꾼 뒤에는 Maven 도구 창의 **Reload All Maven Projects**를 누른다. 새 모듈·의존성이 반영된다.
- 그래도 테스트·라이브러리가 인식되지 않으면 **File → Invalidate Caches**를 실행한다. 마지막 방법은 IntelliJ를 닫고 `.idea/`를 지운 뒤 1번부터 다시 하는 것이다(`.idea/`는 git에 올라가지 않는다).
- IDE의 ▶ 실행은 Maven을 거치지 않는다. Enforcer·Spotless는 검사하지 않으므로 커밋 전에는 `mvn verify`를 실행한다(§4).

## 6. Java 코드 포맷

`mvn verify`는 Palantir 포맷이 아닌 Java 파일을 찾으면 실패한다(`03-conventions/code.md` §6).

```sh
mvn spotless:apply   # 포맷을 자동으로 고친다
mvn spotless:check   # 검사만 한다
```

- IntelliJ: Marketplace에서 `palantir-java-format` 플러그인을 설치하고 플러그인 설정에서 켠다. IDE의 코드 정리가 같은 포맷을 쓴다.
- 다른 편집기는 커밋 전에 `mvn spotless:apply`를 실행한다.
- IDE 결과와 빌드 결과가 다르면 빌드(`mvn spotless:apply`)가 기준이다. 버전은 `frmk/frmk-parent/pom.xml`의 `palantir-java-format.version`이다.

## 7. Windows 주의사항

| 상황 | 문제 | 대응 |
|---|---|---|
| PowerShell 5.1에서 `>`·`Out-File`로 파일 생성 | UTF-16으로 저장되어 git이 바이너리로 처리한다 (F01 차단) | 편집기(IntelliJ, VS Code)로 만든다. 스크립트로 만들어야 하면 `[IO.File]::WriteAllText(경로, 내용)`을 쓴다(BOM 없는 UTF-8) |
| PowerShell 5.1에서 `Out-File`·`Set-Content`에 `-Encoding utf8` 지정 | UTF-8 BOM이 붙는다 (F02 차단, `*.ps1`만 예외) | 위와 같다 |
| 편집기가 CRLF로 저장 | 커밋할 때 `.gitattributes`가 LF로 바꾼다 | 따로 할 일 없음. `core.autocrlf`는 바꾸지 않는다 (`git.md` §5) |

## 8. 우회 금지

- `git commit --no-verify`는 hook을 건너뛴다. 쓰지 않는다. 오탐이면 검사 규칙을 고친다(규칙과 테스트는 `tools/checks/rules/`, 기록은 `02-agent-framework/components/`).
- 우회한 커밋도 Phase 3 이후 build(CI)가 다시 검사한다(`enforcement.md` §1).
