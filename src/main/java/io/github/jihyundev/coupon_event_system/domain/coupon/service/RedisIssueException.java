package io.github.jihyundev.coupon_event_system.domain.coupon.service;

import org.springframework.dao.DataAccessException;

public class RedisIssueException extends RuntimeException {
    private final String code;
    public RedisIssueException(String code, DataAccessException e) {
        super(code, e);
        this.code = code;
    }

    public String getCode() {return code;}
}
