package com.jinsol.stockmate.domain.product.controller;

import com.jinsol.stockmate.domain.product.dto.OptionCreateRequest;
import com.jinsol.stockmate.domain.product.dto.OptionUpdateRequest;
import com.jinsol.stockmate.domain.product.dto.ProductDetailResponse;
import com.jinsol.stockmate.domain.product.service.ProductOptionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

// 옵션 관리 API (관리자 전용)
@RestController
@RequestMapping("/products/{productId}/options")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class ProductOptionController {

    private final ProductOptionService productOptionService;

    //옵션 추가
    @PostMapping
    public ResponseEntity<ProductDetailResponse> addOption(
            @PathVariable Long productId,
            @Valid @RequestBody OptionCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(productOptionService.addOption(productId, request));
    }

    //옵션 수정
    @PatchMapping("/{optionId}")
    public ResponseEntity<ProductDetailResponse> updateOption(
            @PathVariable Long productId,
            @PathVariable Long optionId,
            @Valid @RequestBody OptionUpdateRequest request) {
        return ResponseEntity.ok(productOptionService.updateOption(productId, optionId, request));
    }

    //옵션 삭제
    @DeleteMapping("/{optionId}")
    public ResponseEntity<Void> deleteOption(
            @PathVariable Long productId,
            @PathVariable Long optionId) {
        productOptionService.deleteOption(productId, optionId);
        return ResponseEntity.noContent().build();
    }
}