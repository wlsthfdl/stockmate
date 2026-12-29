package com.jinsol.stockmate.domain.product.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;

// 상품 공통 정보 부분 수정 (보낸 값만 변경). 가격·옵션은 옵션 API로 수정
@Getter
public class ProductUpdateRequest {

    @Pattern(regexp = ".*\\S.*", message = "상품명은 공백만으로 이루어질 수 없습니다.")
    @Size(min = 1, max = 100, message = "상품명은 1~100자여야 합니다.")
    private String name;

    @Size(max = 500, message = "상품 설명은 500자 이하여야 합니다.")
    private String description;

    private String currency;

    private Long categoryId;
}