package com.insuranceerp.frmk.web.user;

import com.insuranceerp.frmk.core.dto.BaseReq;
import com.insuranceerp.frmk.core.user.UserContext;
import com.insuranceerp.frmk.core.user.UserContextHolder;
import java.util.Collection;
import org.springframework.core.MethodParameter;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

/**
 * 다른 resolver를 감싸, 만들어진 {@link BaseReq}의 {@code requestUserId}를 현재 사용자로 덮어쓴다 (code.md §3.1).
 *
 * <p>요청 본문({@code @RequestBody})·쿼리({@code @ModelAttribute}) 어느 쪽으로 들어온 값이든 무시한다. 클라이언트가 다른 사람
 * ID를 넣어 감사 컬럼(생성자·변경자)을 위조하지 못하게 하기 위해서다. 사용자가 없으면 {@code null}로 둔다. 목록으로 받는 요청(다건
 * 등록)은 요소마다 덮어쓴다.
 */
class RequestUserIdResolver implements HandlerMethodArgumentResolver {

    private final HandlerMethodArgumentResolver delegate;

    RequestUserIdResolver(HandlerMethodArgumentResolver delegate) {
        this.delegate = delegate;
    }

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return delegate.supportsParameter(parameter);
    }

    @Override
    public Object resolveArgument(
            MethodParameter parameter,
            ModelAndViewContainer mavContainer,
            NativeWebRequest webRequest,
            WebDataBinderFactory binderFactory)
            throws Exception {
        Object argument = delegate.resolveArgument(parameter, mavContainer, webRequest, binderFactory);
        String userId = UserContextHolder.get().map(UserContext::userId).orElse(null);
        if (argument instanceof BaseReq req) {
            req.setRequestUserId(userId);
        } else if (argument instanceof Collection<?> items) {
            for (Object item : items) {
                if (item instanceof BaseReq req) {
                    req.setRequestUserId(userId);
                }
            }
        }
        return argument;
    }
}
