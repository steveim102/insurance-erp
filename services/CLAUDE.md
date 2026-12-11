# services

도메인 서비스 코드를 다룰 때 적용하는 규칙이다. 루트 `CLAUDE.md`의 공통 금지 규칙도 함께 지킨다.

여기에는 hook·build가 잡지 못해 **지시로만 강제하는** 규칙을 둔다. 규칙의 이유와 예외는 링크한 문서가 기준이다.

## 이름

- 클래스: 도메인은 `[Entity]`(Entity·VO 접미사 없음), `[Entity]Service` / `[Entity]Mapper` / `[Entity]Controller` (`docs/03-conventions/code.md` §3)
- 요청·응답: 조회 `[Entity]Req`, 등록 `[Entity]AddReq`, 수정 `[Entity]ModifyReq`, 응답 `[Entity]Res`(조인 결과·민감정보 제외가 필요할 때만) (`code.md` §3)
- Service 메서드: `add` · `adds` · `modify` · `modifys` · `remove` · `removes` · `findOne` · `findList` · `findPage` (`code.md` §3)
- 서비스 코드의 새 클래스에 `Base` 접두어를 쓰지 않는다. frmk 전용이다 (`code.md` §3.1)

## API

- 업무 에러 코드는 `{서비스 약어}-{4자리}`(예: `ORG-0001`)로, 서비스별 enum에 정의하고 `BaseErrorCode`를 구현한다 (`docs/03-conventions/api.md` §1.2 규칙 3)

## 이벤트

- 이벤트 이름은 과거형으로 쓴다: `GradeChanged` ✓, `ChangeGrade` ✗ (`docs/03-conventions/event.md` §3 규칙 2)
- 호환이 깨지는 변경은 `schemaVersion`을 올리고 새 토픽(`.v2`)으로 기존 토픽과 **함께** 발행한다. ADR을 남긴다 (`event.md` §3 규칙 6)
