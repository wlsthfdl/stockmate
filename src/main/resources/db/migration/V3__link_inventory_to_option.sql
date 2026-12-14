-- 0) V2 이후 옵션 없이 만들어진 상품(예: 테스트 데이터)에도 기본 옵션 생성
INSERT INTO product_options (created_at, updated_at, product_id, name, sku, price, status, sort_order)
SELECT NOW(6), NOW(6), p.id, '기본',
       CONCAT('SM-', UPPER(SUBSTRING(REPLACE(UUID(), '-', ''), 1, 8))),
       p.price,
       IF(p.status = 'DELETED', 'DELETED', 'ACTIVE'),
       0
FROM products p
WHERE NOT EXISTS (SELECT 1 FROM product_options o WHERE o.product_id = p.id);

-- 1) 재고에 옵션 연결 컬럼 추가 (처음엔 비워 둘 수 있게)
ALTER TABLE inventories ADD COLUMN option_id bigint NULL;

-- 2) 각 재고를 그 상품의 기본 옵션과 연결 (지금은 상품마다 옵션이 하나)
UPDATE inventories i
JOIN product_options o ON o.product_id = i.product_id
SET i.option_id = o.id;

-- 3) 다 채웠으니 필수 + 옵션당 재고 하나 + 외래 키
ALTER TABLE inventories MODIFY option_id bigint NOT NULL;
ALTER TABLE inventories ADD CONSTRAINT uk_inventories_option UNIQUE (option_id);
ALTER TABLE inventories ADD CONSTRAINT fk_inventories_option FOREIGN KEY (option_id) REFERENCES product_options (id);

-- 4) 기존 상품 연결 제거 (외래 키 → 유일 인덱스 → 컬럼 순서)
ALTER TABLE inventories DROP FOREIGN KEY FK8drmqyx629j3oo8ct9jnc5y3y;
ALTER TABLE inventories DROP INDEX UK3bms153u88bt0daekfy4qpj6k;
ALTER TABLE inventories DROP COLUMN product_id;

-- 5) 품절은 이제 저장하지 않고 계산하므로, 저장된 SOLD_OUT을 판매중으로
UPDATE products SET status = 'ON_SALE' WHERE status = 'SOLD_OUT';