package com.xiangdian.shop.common;

import org.springframework.http.HttpStatus;

public class BizException extends RuntimeException {

    private final HttpStatus status;
    private final String errorCode;

    public BizException(HttpStatus status, String errorCode, String message) {
        super(message);
        this.status = status;
        this.errorCode = errorCode;
    }

    public static BizException badRequest(String errorCode, String message) {
        return new BizException(HttpStatus.BAD_REQUEST, errorCode, message);
    }

    public static BizException unauthorized(String errorCode, String message) {
        return new BizException(HttpStatus.UNAUTHORIZED, errorCode, message);
    }

    public static BizException forbidden(String errorCode, String message) {
        return new BizException(HttpStatus.FORBIDDEN, errorCode, message);
    }

    public static BizException notFound(String errorCode, String message) {
        return new BizException(HttpStatus.NOT_FOUND, errorCode, message);
    }

    public static BizException conflict(String errorCode, String message) {
        return new BizException(HttpStatus.CONFLICT, errorCode, message);
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getErrorCode() {
        return errorCode;
    }
}
