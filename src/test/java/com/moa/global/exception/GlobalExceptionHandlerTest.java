package com.moa.global.exception;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@DisplayName("예외의 HTTP 변환")
class GlobalExceptionHandlerTest {

    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new FailingController())
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();

    @ParameterizedTest(name = "{0} -> {1}")
    @CsvSource({"INVALID, 400", "NOT_FOUND, 404", "CONFLICT, 409", "RULE_VIOLATION, 422"})
    @DisplayName("업무 예외는 종류에 맞는 상태와 오류 코드로 응답한다")
    void mapsBusinessException(ErrorType type, int expectedStatus) throws Exception {
        mvc.perform(get("/business/{type}", type))
                .andExpect(status().is(expectedStatus))
                .andExpect(jsonPath("$.code").value("SAMPLE_ERROR"))
                .andExpect(jsonPath("$.detail").value("예시 오류"));
    }

    @Test
    @DisplayName("IllegalArgumentException은 사용자 잘못이 아니라 500이며 내부 내용을 숨긴다")
    void hidesUnexpectedException() throws Exception {
        mvc.perform(get("/unexpected"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
                .andExpect(content().string(not(containsString("secret"))));
    }

    @Test
    @DisplayName("형식 검증에 실패하면 어느 항목이 틀렸는지 알려 준다")
    void describesInvalidField() throws Exception {
        mvc.perform(post("/validated").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\" \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.detail").value("name: 이름을 입력해 주세요."));
    }

    @Test
    @DisplayName("읽을 수 없는 JSON은 400이다")
    void rejectsMalformedJson() throws Exception {
        mvc.perform(post("/validated").contentType(MediaType.APPLICATION_JSON).content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }

    @RestController
    static class FailingController {

        @GetMapping("/business/{type}")
        void business(@PathVariable ErrorType type) {
            throw new BusinessException(new SampleError(type));
        }

        @GetMapping("/unexpected")
        void unexpected() {
            throw new IllegalArgumentException("secret");
        }

        @PostMapping("/validated")
        void validated(@RequestBody @Valid SampleRequest request) {
        }
    }

    record SampleRequest(@NotBlank(message = "이름을 입력해 주세요.") String name) {
    }

    record SampleError(ErrorType type) implements ErrorCode {

        @Override
        public String name() {
            return "SAMPLE_ERROR";
        }

        @Override
        public String message() {
            return "예시 오류";
        }
    }
}
