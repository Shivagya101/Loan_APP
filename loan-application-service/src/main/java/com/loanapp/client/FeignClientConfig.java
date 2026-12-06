package com.loanapp.client;

import feign.Logger;
import feign.codec.ErrorDecoder;
import org.springframework.context.annotation.Bean;
import tools.jackson.databind.ObjectMapper;

public class FeignClientConfig {

    @Bean
    public Logger.Level feignLoggerLevel() {
        return Logger.Level.FULL;
    }

    @Bean
    public ErrorDecoder userServiceErrorDecoder(ObjectMapper objectMapper) {
        return new UserServiceErrorDecoder(objectMapper);
    }
}
