package com.jinsol.stockmate.global.exception;

// 현재 상태에서는 할 수 없는 요청 → 409 (예: 마지막 남은 옵션 삭제)
public class InvalidStateException extends RuntimeException {
    public InvalidStateException(String message) {
        super(message);
    }
}