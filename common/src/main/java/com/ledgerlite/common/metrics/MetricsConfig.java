package com.ledgerlite.common.metrics;

import io.micrometer.core.aop.TimedAspect;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.EnableAspectJAutoProxy;

/**
 * Configuration for custom metrics and monitoring.
 */
@Configuration
@EnableAspectJAutoProxy
public class MetricsConfig {

    /**
     * Enable @Timed annotation support for method timing metrics
     */
    @Bean
    public TimedAspect timedAspect(MeterRegistry registry) {
        return new TimedAspect(registry);
    }

    /**
     * Custom metric names for business operations
     */
    public static class MetricNames {
        // Transaction metrics
        public static final String TRANSFER_DURATION = "ledgerlite.transfer.duration";
        public static final String TRANSFER_SUCCESS = "ledgerlite.transfer.success";
        public static final String TRANSFER_FAILURE = "ledgerlite.transfer.failure";
        public static final String COMPENSATION_EXECUTED = "ledgerlite.compensation.executed";
        
        // Account metrics
        public static final String ACCOUNT_DEBIT = "ledgerlite.account.debit";
        public static final String ACCOUNT_CREDIT = "ledgerlite.account.credit";
        public static final String ACCOUNT_BALANCE_CHECK = "ledgerlite.account.balance.check";
        
        // Ledger metrics
        public static final String LEDGER_WRITE = "ledgerlite.ledger.write";
        public static final String LEDGER_QUERY = "ledgerlite.ledger.query";
        
        // Auth metrics
        public static final String LOGIN_ATTEMPT = "ledgerlite.auth.login.attempt";
        public static final String LOGIN_SUCCESS = "ledgerlite.auth.login.success";
        public static final String LOGIN_FAILURE = "ledgerlite.auth.login.failure";
        public static final String OTP_GENERATED = "ledgerlite.auth.otp.generated";
        public static final String OTP_VERIFIED = "ledgerlite.auth.otp.verified";
        
        // Saga metrics
        public static final String SAGA_STATE_TRANSITION = "ledgerlite.saga.state.transition";
    }
}
