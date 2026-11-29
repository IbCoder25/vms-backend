package com.vms.backend.common.exception;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.executable.ExecutableValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;

import java.util.Set;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class GlobalExceptionHandlerTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();

        mockMvc = MockMvcBuilders.standaloneSetup(new TestController(validator.getValidator().forExecutables()))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .build();
    }

    @Test
    void handlesDataIntegrityViolationWithoutExposingSqlDetails() throws Exception {
        mockMvc.perform(get("/test/conflict"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value(not(containsString("vehicles_vehicle_number_key"))));
    }

    @Test
    void handlesMaxUploadSizeExceeded() throws Exception {
        mockMvc.perform(get("/test/max-upload"))
                .andExpect(status().isPayloadTooLarge())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void handlesMultipartException() throws Exception {
        mockMvc.perform(get("/test/multipart"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void handlesMalformedJson() throws Exception {
        mockMvc.perform(post("/test/body")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{invalid-json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void handlesMethodArgumentTypeMismatch() throws Exception {
        mockMvc.perform(get("/test/items/not-a-number"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Invalid value for parameter 'id'."));
    }

    @Test
    void handlesConstraintViolation() throws Exception {
        mockMvc.perform(get("/test/validated-param").param("page", "-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.data.page").exists());
    }

    @RestController
    @RequestMapping("/test")
    static class TestController {

        private final ExecutableValidator executableValidator;

        TestController(ExecutableValidator executableValidator) {
            this.executableValidator = executableValidator;
        }

        @GetMapping("/conflict")
        public void conflict() {
            throw new DataIntegrityViolationException("duplicate key value violates unique constraint \"vehicles_vehicle_number_key\"");
        }

        @GetMapping("/max-upload")
        public void maxUpload() {
            throw new MaxUploadSizeExceededException(10_485_760L);
        }

        @GetMapping("/multipart")
        public void multipart() {
            throw new MultipartException("Current request is not a multipart request");
        }

        @PostMapping("/body")
        public void body(@Valid @RequestBody SampleBody body) {
        }

        @GetMapping("/items/{id}")
        public void item(@PathVariable Long id) {
        }

        @GetMapping("/validated-param")
        public void validatedParam(@RequestParam int page) throws NoSuchMethodException {
            Set<ConstraintViolation<TestController>> violations = executableValidator.validateParameters(
                    this,
                    TestController.class.getMethod("checkedValidatedParam", int.class),
                    new Object[]{page}
            );
            if (!violations.isEmpty()) {
                throw new ConstraintViolationException(violations);
            }
        }

        public void checkedValidatedParam(@Min(0) int page) {
        }

        record SampleBody(@NotBlank String name) {
        }
    }
}
