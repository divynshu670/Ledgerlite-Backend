package com.ledgerlite.gateway.util;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Setter
@Getter
@Component
@ConfigurationProperties(prefix = "otp.limit")
public class GatewayProps {
    private int windowSeconds = 60;
    private int maxRequests = 5;

}
