package com.ricardo.materialsreturn.configuration;

import java.util.List;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import tools.jackson.databind.DeserializationFeature;

@Configuration
public class JsonConfiguration implements WebMvcConfigurer {

    @Override
    public void configureMessageConverters(
            org.springframework.http.converter.HttpMessageConverters.ServerBuilder builder
    ) {
        builder.configureMessageConvertersList(this::configureJsonConverters);
    }

    private void configureJsonConverters(
            List<HttpMessageConverter<?>> converters
    ) {
        for (int index = 0; index < converters.size(); index++) {
            if (converters.get(index)
                    instanceof JacksonJsonHttpMessageConverter existing) {
                var mapper = existing.getMapper().rebuild()
                        .disable(DeserializationFeature.ACCEPT_FLOAT_AS_INT)
                        .build();

                var replacement = new JacksonJsonHttpMessageConverter(mapper);
                replacement.setSupportedMediaTypes(existing.getSupportedMediaTypes());

                if (existing.getDefaultCharset() != null) {
                    replacement.setDefaultCharset(existing.getDefaultCharset());
                }

                converters.set(index, replacement);
            }
        }
    }
}
