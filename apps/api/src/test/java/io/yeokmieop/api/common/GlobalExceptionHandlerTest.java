package io.yeokmieop.api.common;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.yeokmieop.api.common.exception.DomainException;
import io.yeokmieop.api.common.exception.GlobalExceptionHandler;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class GlobalExceptionHandlerTest {

    MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new FixtureController())
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    // ---- (a) @Valid 위반 본문 → 400 VALIDATION_ERROR + 필드명 포함 ----
    @Test
    void validationError_returnsCode400WithFieldName() throws Exception {
        mockMvc.perform(post("/test/body")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.error.message").value(containsString("email")))
                .andExpect(jsonPath("$.data").value(nullValue()));
    }

    // ---- (b) 깨진 JSON → 400 MALFORMED_REQUEST ----
    @Test
    void malformedJson_returnsMalformedRequest() throws Exception {
        mockMvc.perform(post("/test/body")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("MALFORMED_REQUEST"))
                .andExpect(jsonPath("$.error.message").value("요청 본문을 해석할 수 없습니다."))
                .andExpect(jsonPath("$.data").value(nullValue()));
    }

    // ---- (c) 필수 쿼리 파라미터 누락 → 400 VALIDATION_ERROR ----
    @Test
    void missingRequiredParam_returnsValidationError() throws Exception {
        mockMvc.perform(get("/test/param"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.error.message").value(containsString("q")))
                .andExpect(jsonPath("$.data").value(nullValue()));
    }

    // ---- (d) 정상 요청 → 200 ----
    @Test
    void validRequest_returns200() throws Exception {
        String body = new ObjectMapper().writeValueAsString(new SampleBody("user@example.com"));
        mockMvc.perform(post("/test/body")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").value("ok"))
                .andExpect(jsonPath("$.error").value(nullValue()));
    }

    // ---- (e) DomainException → 기존 status/code 유지 (회귀 가드) ----
    @Test
    void domainException_preservesStatusAndCode() throws Exception {
        mockMvc.perform(get("/test/domain"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("TEST_CONFLICT"))
                .andExpect(jsonPath("$.error.message").value("conflict!"))
                .andExpect(jsonPath("$.data").value(nullValue()));
    }

    // ---- (f) 비검사 RuntimeException → 500 INTERNAL_ERROR ----
    @Test
    void unhandledRuntimeException_returns500() throws Exception {
        mockMvc.perform(get("/test/boom"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.error.code").value("INTERNAL_ERROR"))
                .andExpect(jsonPath("$.error.message").value("서버 오류가 발생했습니다."))
                .andExpect(jsonPath("$.data").value(nullValue()));
    }

    // ---- DTOs & Fixture Controller (테스트 전용) ----

    record SampleBody(@Email @NotBlank String email) {}

    @RestController
    @RequestMapping("/test")
    @Validated
    static class FixtureController {

        @PostMapping("/body")
        ApiResponse<String> body(@Valid @RequestBody SampleBody req) {
            return ApiResponse.ok("ok");
        }

        @GetMapping("/param")
        ApiResponse<String> param(@RequestParam String q) {
            return ApiResponse.ok(q);
        }

        @GetMapping("/domain")
        ApiResponse<String> domain() {
            throw new DomainException(HttpStatus.CONFLICT, "TEST_CONFLICT", "conflict!");
        }

        @GetMapping("/boom")
        ApiResponse<String> boom() {
            throw new RuntimeException("unexpected");
        }
    }
}
