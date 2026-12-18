-- 1) 새 칸 3개를 비어 있게 추가 (연결선 + 이름 스냅샷 2개)
ALTER TABLE order_items
    ADD COLUMN option_id    bigint       NULL,
    ADD COLUMN product_name varchar(100) NULL,
    ADD COLUMN option_name  varchar(100) NULL;

-- 2) 기존 주문 상품 채우기: 상품의 첫 번째 옵션과 현재 이름으로
UPDATE order_items oi
JOIN products p ON p.id = oi.product_id
JOIN (SELECT product_id, MIN(id) AS first_option_id
      FROM product_options
      GROUP BY product_id) f ON f.product_id = oi.product_id
JOIN product_options o ON o.id = f.first_option_id
SET oi.option_id    = o.id,
    oi.product_name = p.name,
    oi.option_name  = o.name;

-- 3) 다 채웠으니 필수로 바꾸고 옵션 외래 키 연결
ALTER TABLE order_items
    MODIFY option_id    bigint       NOT NULL,
    MODIFY product_name varchar(100) NOT NULL,
    MODIFY option_name  varchar(100) NOT NULL,
    ADD CONSTRAINT fk_order_items_option FOREIGN KEY (option_id) REFERENCES product_options (id);

-- 4) 기존 상품 연결 제거 (외래 키 → 인덱스 → 칸 순서)
ALTER TABLE order_items DROP FOREIGN KEY FKocimc7dtr037rh4ls4l95nlfi;
ALTER TABLE order_items DROP INDEX FKocimc7dtr037rh4ls4l95nlfi;
ALTER TABLE order_items DROP COLUMN product_id;