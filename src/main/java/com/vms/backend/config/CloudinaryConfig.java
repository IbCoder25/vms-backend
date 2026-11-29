package com.vms.backend.config;

import com.cloudinary.Cloudinary;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Condition;
import org.springframework.context.annotation.ConditionContext;
import org.springframework.context.annotation.Conditional;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.type.AnnotatedTypeMetadata;
import org.springframework.util.StringUtils;

import java.util.HashMap;
import java.util.Map;

@Configuration
@EnableConfigurationProperties(CloudinaryProperties.class)
public class CloudinaryConfig {

    private static final Logger log = LoggerFactory.getLogger(CloudinaryConfig.class);

    @Bean
    @Conditional(CloudinaryConfiguredCondition.class)
    public Cloudinary cloudinary(CloudinaryProperties properties) {
        Map<String, Object> config = new HashMap<>();
        config.put("cloud_name", properties.getCloudName().trim());
        config.put("api_key", properties.getApiKey().trim());
        config.put("api_secret", properties.getApiSecret().trim());
        config.put("secure", true);

        log.info("Cloudinary SDK initialized.");
        return new Cloudinary(config);
    }

    static class CloudinaryConfiguredCondition implements Condition {

        @Override
        public boolean matches(ConditionContext context, AnnotatedTypeMetadata metadata) {
            Environment env = context.getEnvironment();
            boolean enabled = env.getProperty("cloudinary.enabled", Boolean.class, true);
            if (!enabled) {
                return false;
            }

            String cloudName = resolveProperty(env, "cloudinary.cloud-name", "CLOUDINARY_CLOUD_NAME");
            String apiKey = resolveProperty(env, "cloudinary.api-key", "CLOUDINARY_API_KEY");
            String apiSecret = resolveProperty(env, "cloudinary.api-secret", "CLOUDINARY_API_SECRET");

            return StringUtils.hasText(cloudName)
                    && StringUtils.hasText(apiKey)
                    && StringUtils.hasText(apiSecret);
        }

        private String resolveProperty(Environment env, String propertyKey, String envKey) {
            if (env.containsProperty(propertyKey)) {
                return env.getProperty(propertyKey);
            }
            return env.getProperty(envKey);
        }
    }
}
