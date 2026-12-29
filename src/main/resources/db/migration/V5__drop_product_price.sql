-- 가격은 옵션(product_options.price)에만 두므로 상품 가격 칸 삭제
ALTER TABLE products DROP COLUMN price;