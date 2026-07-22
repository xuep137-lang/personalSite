package com.example.imageshare.config;

import com.example.imageshare.exception.BusinessExceptionMapper;
import com.example.imageshare.exception.GenericExceptionMapper;
import com.example.imageshare.filter.JwtAuthFilter;
import org.glassfish.jersey.server.ResourceConfig;
import org.glassfish.jersey.media.multipart.MultiPartFeature;
import org.springframework.context.annotation.Configuration;

@Configuration
public class JerseyConfig extends ResourceConfig {

    public JerseyConfig() {
        packages("com.example.imageshare.resource");
        register(CorsPreflightFilter.class);
        register(CorsResponseFilter.class);
        register(JwtAuthFilter.class);
        register(MultiPartFeature.class);
        register(BusinessExceptionMapper.class);
        register(GenericExceptionMapper.class);
    }
}
