package com.jinsol.stockmate.global.exception;

// 요청 내용이 비즈니스 규칙에 맞지 않을 때 (형식은 맞지만 의미가 틀림) → 400
public class InvalidRequestException extends RuntimeException {
    public InvalidRequestException(String message) {
        super(message);
    }
}