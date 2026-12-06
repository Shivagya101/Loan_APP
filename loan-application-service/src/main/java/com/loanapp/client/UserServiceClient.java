package com.loanapp.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(
        name = "user-service",
        url = "${services.user-service.url}",
        configuration = FeignClientConfig.class
)
public interface UserServiceClient {

    @GetMapping("/api/users/{userId}")
    UserClientResponse getUserById(@PathVariable("userId") Long userId);
}
