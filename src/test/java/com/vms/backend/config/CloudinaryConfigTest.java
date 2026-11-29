package com.vms.backend.config;

import com.cloudinary.Cloudinary;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.MutablePropertySources;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.core.env.SystemEnvironmentPropertySource;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class CloudinaryConfigTest {

    private ApplicationContextRunner isolatedContextRunner() {
        return new ApplicationContextRunner()
                .withUserConfiguration(CloudinaryConfig.class)
                .withInitializer(replaceSystemEnvironment(Map.of()));
    }

    private ApplicationContextInitializer<ConfigurableApplicationContext> replaceSystemEnvironment(
            Map<String, Object> envVars
    ) {
        return context -> {
            MutablePropertySources sources = context.getEnvironment().getPropertySources();
            sources.remove(StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME);
            sources.addLast(new SystemEnvironmentPropertySource(
                    StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME,
                    envVars
            ));
        };
    }

    @Test
    void doesNotCreateCloudinaryBeanWhenCredentialsAreMissing() {
        isolatedContextRunner().run(context -> {
            assertThat(context).hasNotFailed();
            assertThat(context).doesNotHaveBean(Cloudinary.class);
        });
    }

    @Test
    void doesNotCreateCloudinaryBeanWhenCredentialsAreBlankEvenIfEnvVarsExist() {
        new ApplicationContextRunner()
                .withUserConfiguration(CloudinaryConfig.class)
                .withInitializer(replaceSystemEnvironment(Map.of(
                        "CLOUDINARY_CLOUD_NAME", "host-cloud",
                        "CLOUDINARY_API_KEY", "host-key",
                        "CLOUDINARY_API_SECRET", "host-secret"
                )))
                .withPropertyValues(
                        "cloudinary.cloud-name=   ",
                        "cloudinary.api-key=",
                        "cloudinary.api-secret="
                )
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context).doesNotHaveBean(Cloudinary.class);
                });
    }

    @Test
    void createsCloudinaryBeanWhenAllCredentialsAreProvided() {
        isolatedContextRunner()
                .withPropertyValues(
                        "cloudinary.cloud-name=demo-cloud",
                        "cloudinary.api-key=demo-key",
                        "cloudinary.api-secret=demo-secret"
                )
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context).hasSingleBean(Cloudinary.class);
                    Cloudinary cloudinary = context.getBean(Cloudinary.class);
                    assertThat(cloudinary.config.cloudName).isEqualTo("demo-cloud");
                    assertThat(cloudinary.config.secure).isTrue();
                });
    }

    @Test
    void createsCloudinaryBeanFromEnvStylePropertyNames() {
        new ApplicationContextRunner()
                .withUserConfiguration(CloudinaryConfig.class)
                .withInitializer(replaceSystemEnvironment(Map.of(
                        "CLOUDINARY_CLOUD_NAME", "env-cloud",
                        "CLOUDINARY_API_KEY", "env-key",
                        "CLOUDINARY_API_SECRET", "env-secret"
                )))
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context).hasSingleBean(Cloudinary.class);
                    Cloudinary cloudinary = context.getBean(Cloudinary.class);
                    assertThat(cloudinary.config.cloudName).isEqualTo("env-cloud");
                });
    }

    @Test
    void doesNotCreateCloudinaryBeanWhenExplicitlyDisabled() {
        isolatedContextRunner()
                .withPropertyValues(
                        "cloudinary.enabled=false",
                        "cloudinary.cloud-name=demo-cloud",
                        "cloudinary.api-key=demo-key",
                        "cloudinary.api-secret=demo-secret"
                )
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context).doesNotHaveBean(Cloudinary.class);
                });
    }
}
