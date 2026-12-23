package com.insuranceerp.frmk.web.testapp;

import com.insuranceerp.frmk.core.error.BaseErrorCode;
import com.insuranceerp.frmk.core.error.BusinessException;
import com.insuranceerp.frmk.core.error.SystemException;
import com.insuranceerp.frmk.core.user.UserContext;
import com.insuranceerp.frmk.core.user.UserContextHolder;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

@RestController
@RequestMapping("/test")
public class TestController {

    @GetMapping("/business")
    public void business() {
        throw new BusinessException(BaseErrorCode.DATA_NOT_FOUND, "설계사 A0011");
    }

    @GetMapping("/system")
    public void system() {
        throw new SystemException(new IOException("db password=secret"));
    }

    @GetMapping("/unexpected")
    public void unexpected() {
        throw new IllegalStateException("boom");
    }

    @GetMapping("/too-large")
    public void tooLarge() {
        throw new MaxUploadSizeExceededException(1024);
    }

    @PostMapping("/add")
    public Map<String, Object> add(@Valid @RequestBody SampleAddReq req) {
        Map<String, Object> result = new HashMap<>();
        result.put("requestUserId", req.getRequestUserId());
        result.put("amount", req.getAmount());
        return result;
    }

    @PostMapping("/adds")
    public List<String> adds(@RequestBody List<SampleAddReq> reqs) {
        return reqs.stream().map(SampleAddReq::getRequestUserId).toList();
    }

    @GetMapping("/page")
    public Map<String, Object> page(@Valid @ModelAttribute SamplePageReq req) {
        Map<String, Object> result = new HashMap<>();
        result.put("requestUserId", req.getRequestUserId());
        result.put("page", req.getPage());
        return result;
    }

    @GetMapping("/param")
    public int param(@RequestParam @Min(1) int size) {
        return size;
    }

    @GetMapping("/me")
    public UserContext me() {
        return UserContextHolder.require();
    }

    @GetMapping("/manager")
    public UserContext manager() {
        return UserContextHolder.requireRole("MANAGER");
    }

    @GetMapping("/money")
    public Map<String, Object> money() {
        return Map.of("amount", new BigDecimal("1250000.10"), "exponent", new BigDecimal("1E+3"));
    }
}
