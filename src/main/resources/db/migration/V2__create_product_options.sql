-- 1) 옵션 테이블 생성
CREATE TABLE product_options (
    id          bigint       NOT NULL AUTO_INCREMENT,
    created_at  datetime(6)  DEFAULT NULL,
    updated_at  datetime(6)  DEFAULT NULL,
    product_id  bigint       NOT NULL,
    name        varchar(100) NOT NULL,
    sku         varchar(30)  NOT NULL,
    price       int          NOT NULL,
    status      enum('ACTIVE','DELETED') NOT NULL,
    sort_order  int          NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_product_options_sku (sku),
    KEY idx_product_options_product_id (product_id),
    CONSTRAINT fk_product_options_product FOREIGN KEY (product_id) REFERENCES products (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 2) 기존 상품마다 "기본" 옵션 하나씩 생성 (가격은 상품 가격 그대로)
INSERT INTO product_options (created_at, updated_at, product_id, name, sku, price, status, sort_order)
SELECT NOW(6),
       NOW(6),
       p.id,
       '기본',
       CONCAT('SM-', UPPER(SUBSTRING(REPLACE(UUID(), '-', ''), 1, 8))),
       p.price,
       IF(p.status = 'DELETED', 'DELETED', 'ACTIVE'),
       0
FROM products p;