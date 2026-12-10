package com.fci.common.config;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.module.SimpleModule;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.Bean;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 全局时间反序列化容错：同时接受 ISO（{@code 2026-12-01T10:00:00}）与
 * 空格分隔（{@code 2026-12-01 10:00:00}）两种 LocalDateTime 写法，
 * 使 Swagger 示例参数可直接执行。序列化行为保持 Spring Boot 默认。
 */
@AutoConfiguration
public class JacksonTimeAutoConfiguration {

    private static final DateTimeFormatter SPACE_SEPARATED =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Bean
    public SimpleModule flexibleLocalDateTimeModule() {
        SimpleModule module = new SimpleModule("fci-flexible-local-date-time");
        module.addDeserializer(LocalDateTime.class, new FlexibleLocalDateTimeDeserializer());
        return module;
    }

    static final class FlexibleLocalDateTimeDeserializer extends JsonDeserializer<LocalDateTime> {
        @Override
        public LocalDateTime deserialize(JsonParser parser, DeserializationContext context)
                throws IOException {
            String text = parser.getText();
            if (text == null || text.trim().isEmpty()) {
                return null;
            }
            String value = text.trim();
            if (value.length() <= 10) {
                return LocalDate.parse(value).atStartOfDay();
            }
            return value.indexOf('T') >= 0
                    ? LocalDateTime.parse(value, DateTimeFormatter.ISO_LOCAL_DATE_TIME)
                    : LocalDateTime.parse(value, SPACE_SEPARATED);
        }
    }
}