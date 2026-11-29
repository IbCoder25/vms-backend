package com.vms.backend.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.web.filter.CorsFilter;

import static org.assertj.core.api.Assertions.assertThat;

class CorsConfigTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withUserConfiguration(CorsConfig.class);

    @Test
    void loadsCorsPropertiesAsListCorrectly() {
        contextRunner
                .withPropertyValues(
                        "app.cors.allowed-origins[0]=http://localhost:*",
                        "app.cors.allowed-origins[1]=http://127.0.0.1:*"
                )
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context).hasSingleBean(CorsFilter.class);
                    CorsProperties props = context.getBean(CorsProperties.class);
                    assertThat(props.getAllowedOrigins())
                            .containsExactly("http://localhost:*", "http://127.0.0.1:*");
                });
    }

    @Test
    void rejectsWildcardOrigin() {
        contextRunner
                .withPropertyValues("app.cors.allowed-origins[0]=*")
                .run(context -> assertThat(context).hasFailed());
    }
}
