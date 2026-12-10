package com.jinsol.stockmate.domain.product.enums;

// 옵션 상태 (삭제된 옵션도 과거 주문 기록 보존을 위해 행은 남김)
public enum OptionStatus {
    ACTIVE,     // 사용 중
    DELETED     // 삭제됨 (소프트 삭제)
}