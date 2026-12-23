# services

도메인 서비스 코드를 다룰 때 적용하는 규칙이다. 루트 `CLAUDE.md`의 공통 금지 규칙도 함께 지킨다.

여기에는 hook·build가 잡지 못해 **지시로만 강제하는** 규칙을 둔다. 규칙의 이유와 예외는 링크한 문서가 기준이다.

## 이름

- 클래스: 엔티티는 `[Entity]`(Entity·VO 접미사 없음, `BaseEntity` 상속), `[Entity]Service` / `[Entity]Mapper` / `[Entity]Controller` (`docs/03-conventions/code.md` §3)
- Controller는 요청을 엔티티가 아니라 DTO(`Req`)로 받는다. 응답은 엔티티를 그대로 돌려도 되고, 조인 결과·민감정보 제외가 필요할 때만 `Res`를 만든다 (`code.md` §3.2)
- 요청·응답: 조회 `[Entity]Req`, 등록 `[Entity]AddReq`, 수정 `[Entity]ModifyReq`, 응답 `[Entity]Res`(조인 결과·민감정보 제외가 필요할 때만) (`code.md` §3)
- Service 메서드: `add` · `adds` · `modify` · `modifys` · `remove` · `removes` · `findOne` · `findList` · `findPage` (`code.md` §3)

## API

- 업무 에러 코드는 `{서비스 약어}_{enum 상수 이름}`(예: `ORG_AGENT_NOT_FOUND`)으로, 서비스별 enum에 정의하고 `ErrorCode`를 구현한다. 상수 이름을 바꾸면 응답 코드가 바뀌므로 호환을 깨는 변경이다 (`docs/03-conventions/api.md` §1.2 규칙 3)
- 오류는 `BusinessException`(예상 가능한 업무 오류) 또는 `SystemException`(장애)으로 던진다. 대상 없음·중복은 공통 코드 `BaseErrorCode.DATA_NOT_FOUND`·`DUPLICATED`를 쓰고, 그 외 업무 규칙 오류는 서비스 코드를 만든다. 에러 코드 enum마다 `ErrorCodeVerifier.verify(enum, "약어")`를 부르는 단위 테스트를 둔다 (`api.md` §1.2 예외 체계)

## 사용자

- 현재 사용자는 `UserContextHolder.require()`(역할 확인은 `requireRole`)로 꺼낸다. `X-User-*` 헤더를 직접 읽지 않는다. 요청자 ID는 `BaseReq.requestUserId`에 frmk가 채운다 (`docs/03-conventions/api.md` §1.5)
- `UserContextHolder.set`/`clear`는 부르지 않는다. frmk 전용이고, 부르면 감사 컬럼을 다른 사용자로 위조할 수 있다 (`api.md` §1.5)

## 데이터

- Mapper는 `BaseMapper<엔티티>`를 상속하고, SQL은 같은 경로의 `[Entity]Mapper.xml`에 쓴다 (`docs/03-conventions/code.md` §3.1)
- 검색 조회(목록·페이징)가 있으면 `BaseSearchMapper<[Entity]Req, 결과>`도 상속한다. `selectList`·`selectPage`·`selectCount`를 다른 파라미터로 다시 선언하지 않는다(MyBatis는 오버로딩 불가) (`code.md` §3.1)
- 감사 컬럼(`frst_cret_*`, `last_chng_*`)은 직접 채우지 않는다. frmk가 채운다. update는 엔티티 객체로 넘긴다 (`docs/03-conventions/db.md` §3 규칙 1-1)
- 정렬은 `SortColumns.toOrderBy(req.getSortBy())`가 만든 값만 `ORDER BY ${orderBy}`에 넣는다. `${sortBy}` 등 클라이언트 입력을 `${}`로 넣지 않는다 (`api.md` §3 정렬)
- DB 유니크·FK 위반은 frmk가 `DUPLICATED`·`DATA_IN_USE`로 바꾼다. 잡아서 같은 트랜잭션에서 계속 실행하지 않는다 (`api.md` §1.2 DB 예외 변환)

## 금액

- 금액 계산 메서드에는 `@MoneyCalc`를 붙인다. 붙인 메서드는 단위 테스트가 있어야 한다 (`docs/03-conventions/code.md` §4)
- 반올림·자리 맞춤은 `MoneyUtils`를 쓰고 `RoundingMode`를 명시한다. 금액 비교는 `equals`가 아니라 `MoneyUtils.isSameAmount`를 쓴다 (`code.md` §4)

## 이벤트

- 이벤트 이름은 과거형으로 쓴다: `GradeChanged` ✓, `ChangeGrade` ✗ (`docs/03-conventions/event.md` §3 규칙 2)
- 호환이 깨지는 변경은 `schemaVersion`을 올리고 새 토픽(`.v2`)으로 기존 토픽과 **함께** 발행한다. ADR을 남긴다 (`event.md` §3 규칙 6)
