package com.jinsol.stockmate.domain.product.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;

import java.util.List;

@Getter
public class ProductCreateRequest {

    @NotBlank(message = "상품명은 필수입니다.")
    @Size(max = 100, message = "상품명은 100자 이하여야 합니다.")
    private String name;

    @Size(max = 500, message = "상품 설명은 500자 이하여야 합니다.")
    private String description;

    @NotBlank(message = "통화는 필수입니다.")
    private String currency;

    @NotNull(message = "카테고리는 필수입니다.")
    private Long categoryId;

    // 판매 옵션 목록 (최소 1개). 옵션이 없는 상품은 {"name":"기본","price":...} 하나만 보냄
    @NotEmpty(message = "옵션은 최소 1개 이상이어야 합니다.")
    @Valid
    private List<OptionCreateRequest> options;
}