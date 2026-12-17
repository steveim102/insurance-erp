package com.insuranceerp.frmk.web.error;

import com.insuranceerp.frmk.core.error.BaseErrorCode;
import com.insuranceerp.frmk.core.error.ErrorCode;
import com.insuranceerp.frmk.core.error.FrmkException;
import io.micrometer.tracing.Span;
import io.micrometer.tracing.Tracer;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.validation.method.ParameterErrors;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * 모든 예외를 ProblemDetail 응답으로 바꾼다 (api.md §1.2). 서비스는 예외를 던지기만 하고 try-catch로 응답을 만들지 않는다.
 *
 * <ul>
 *   <li>{@link FrmkException}: 에러 코드의 상태·메시지를 그대로 쓴다.
 *   <li>Spring MVC 예외(검증 실패, 없는 URL 등): 공통 코드({@link BaseErrorCode})로 바꾼다. 응답 상태는 Spring이 정한 값을 유지한다.
 *   <li>그 외 모든 예외: {@link BaseErrorCode#SYSTEM_ERROR}(500). 원인은 로그에만 남긴다.
 * </ul>
 *
 * <p>4xx는 WARN(스택 없음), 5xx는 ERROR(스택 포함)로 로그를 남긴다. 로그에는 traceId가 함께 찍힌다.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private final ObjectProvider<Tracer> tracer;

    public GlobalExceptionHandler(ObjectProvider<Tracer> tracer) {
        this.tracer = tracer;
    }

    @ExceptionHandler(FrmkException.class)
    public ResponseEntity<Object> handleFrmkException(FrmkException ex) {
        ErrorCode code = ex.getErrorCode();
        HttpStatusCode status = HttpStatusCode.valueOf(code.status());
        logException(ex, code, status);
        return ResponseEntity.status(status).body(problem(code, status, ex.getMessage(), List.of()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Object> handleUnexpected(Exception ex) {
        ErrorCode code = BaseErrorCode.SYSTEM_ERROR;
        HttpStatusCode status = HttpStatusCode.valueOf(code.status());
        logException(ex, code, status);
        return ResponseEntity.status(status).body(problem(code, status, code.message(), List.of()));
    }

    /** Spring MVC가 처리하는 예외(검증 실패, 405, 415 등)가 모두 이 메서드를 거친다. */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception ex, Object body, HttpHeaders headers, HttpStatusCode statusCode, WebRequest request) {
        ErrorCode code = codeOf(ex, statusCode);
        logException(ex, code, statusCode);
        ProblemDetail problem = problem(code, statusCode, code.message(), fieldErrors(ex));
        return ResponseEntity.status(statusCode).headers(headers).body(problem);
    }

    private static ErrorCode codeOf(Exception ex, HttpStatusCode status) {
        if (ex instanceof NoResourceFoundException || ex instanceof NoHandlerFoundException) {
            return BaseErrorCode.API_NOT_FOUND;
        }
        if (ex instanceof HttpRequestMethodNotSupportedException) {
            return BaseErrorCode.METHOD_NOT_ALLOWED;
        }
        if (ex instanceof HttpMediaTypeNotSupportedException) {
            return BaseErrorCode.UNSUPPORTED_MEDIA_TYPE;
        }
        if (ex instanceof MaxUploadSizeExceededException) {
            return BaseErrorCode.PAYLOAD_TOO_LARGE;
        }
        if (status.is5xxServerError()) {
            return status.value() == HttpStatus.SERVICE_UNAVAILABLE.value()
                    ? BaseErrorCode.SERVICE_UNAVAILABLE
                    : BaseErrorCode.SYSTEM_ERROR;
        }
        // 검증 실패·깨진 JSON·파라미터 누락·타입 오류와 그 밖의 4xx
        return BaseErrorCode.INVALID_INPUT;
    }

    /** 입력값 검증 실패의 필드별 사유. {@code @Valid} 객체와 {@code @RequestParam} 같은 메서드 파라미터 검증을 모두 모은다. */
    private static List<Map<String, String>> fieldErrors(Exception ex) {
        List<Map<String, String>> errors = new ArrayList<>();
        if (ex instanceof BindingResult result) {
            addFieldErrors(errors, result.getFieldErrors());
        } else if (ex instanceof HandlerMethodValidationException validation) {
            validation.getParameterValidationResults().forEach(result -> {
                if (result instanceof ParameterErrors parameterErrors) {
                    addFieldErrors(errors, parameterErrors.getFieldErrors());
                } else {
                    String name = result.getMethodParameter().getParameterName();
                    result.getResolvableErrors().forEach(error -> errors.add(error(name, error.getDefaultMessage())));
                }
            });
        }
        return errors;
    }

    private static void addFieldErrors(List<Map<String, String>> errors, List<FieldError> fieldErrors) {
        fieldErrors.forEach(error -> errors.add(error(error.getField(), error.getDefaultMessage())));
    }

    private static Map<String, String> error(String field, String reason) {
        return Map.of("field", String.valueOf(field), "reason", String.valueOf(reason));
    }

    private ProblemDetail problem(
            ErrorCode code, HttpStatusCode status, String detail, List<Map<String, String>> errors) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setProperty("code", code.code());
        String traceId = currentTraceId();
        if (traceId != null) {
            problem.setProperty("traceId", traceId);
        }
        if (!errors.isEmpty()) {
            problem.setProperty("errors", errors);
        }
        return problem;
    }

    private String currentTraceId() {
        Tracer current = tracer.getIfAvailable();
        Span span = current == null ? null : current.currentSpan();
        return span == null ? null : span.context().traceId();
    }

    private static void logException(Exception ex, ErrorCode code, HttpStatusCode status) {
        if (status.is5xxServerError()) {
            log.error("[{}] {}", code.code(), ex.getMessage(), ex);
        } else {
            log.warn("[{}] {}", code.code(), ex.getMessage());
        }
    }
}
