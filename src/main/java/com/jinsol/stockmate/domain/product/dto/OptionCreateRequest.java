package com.jinsol.stockmate.domain.product.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

// 옵션 하나의 생성 요청 (상품 등록 시 목록으로, 옵션 추가 API에서 단건으로 재사용)
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class OptionCreateRequest {

    @NotBlank(message = "옵션 이름은 필수입니다.")
    @Size(max = 100, message = "옵션 이름은 100자 이하여야 합니다.")
    private String name;

    @NotNull(message = "옵션 가격은 필수입니다.")
    @Positive(message = "옵션 가격은 0보다 커야 합니다.")
    private Integer price;
}