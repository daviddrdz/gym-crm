package com.davidrdz.gymcrm.web;

import com.davidrdz.gymcrm.web.filter.RequestLoggingFilter;
import com.davidrdz.gymcrm.web.filter.TransactionIdFilter;
import jakarta.servlet.Filter;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class FilterConfig {
    @Bean
    public FilterRegistrationBean<TransactionIdFilter> transactionIdFilter() {
        return register(new TransactionIdFilter(), 1);
    }

    @Bean
    public FilterRegistrationBean<RequestLoggingFilter> requestLoggingFilter() {
        return register(new RequestLoggingFilter(), 2);
    }

    private <T extends Filter> FilterRegistrationBean<T> register(T filter, int order) {
        FilterRegistrationBean<T> registration = new FilterRegistrationBean<>(filter);
        registration.addUrlPatterns("/api/*");
        registration.setOrder(order);
        return registration;
    }
}