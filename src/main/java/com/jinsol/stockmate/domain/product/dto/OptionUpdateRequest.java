package com.jinsol.stockmate.domain.product.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

// 옵션 부분 수정 (보낸 값만 변경)
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class OptionUpdateRequest {

    @Size(max = 100, message = "옵션 이름은 100자 이하여야 합니다.")
    @Pattern(regexp = ".*\\S.*", message = "옵션 이름은 공백만으로 이루어질 수 없습니다.")
    private String name;

    @Positive(message = "옵션 가격은 0보다 커야 합니다.")
    private Integer price;
}