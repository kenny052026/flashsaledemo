USE flashsale_demo;

-- 1. Users Table: Stores account and financial data
CREATE TABLE `users` (
                         `id` bigint NOT NULL AUTO_INCREMENT,
                         `email` varchar(150) DEFAULT NULL COMMENT 'User email address for authentication',
                         `phone` varchar(20) DEFAULT NULL COMMENT 'User phone number for authentication',
                         `password_hash` varchar(255) NOT NULL COMMENT 'BCrypt hashed password',
                         `balance` decimal(15,2) DEFAULT '0.00' COMMENT 'Current wallet balance of the user',
                         `created_at` timestamp NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Registration timestamp',
                         PRIMARY KEY (`id`),
                         UNIQUE KEY `email` (`email`),
                         UNIQUE KEY `phone` (`phone`),
                         CONSTRAINT `chk_identity` CHECK (((`email` is not null) or (`phone` is not null)))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Stores user account and financial information';

-- 2. Products Table: Base product catalog
CREATE TABLE `products` (
                            `id` bigint NOT NULL AUTO_INCREMENT,
                            `name` varchar(255) NOT NULL COMMENT 'Generic product name',
                            `description` text COMMENT 'Full product description',
                            `version` int DEFAULT '0' COMMENT 'Optimistic locking version',
                            `price` decimal(15,2) DEFAULT NULL COMMENT 'Original retail price',
                            `stock` int DEFAULT '0' COMMENT 'Total physical warehouse stock',
                            PRIMARY KEY (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=1 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Base product catalog';

-- 3. Flash Sale Campaigns Table: Manages event time slots
CREATE TABLE `flash_sale_campaigns` (
                                        `id` bigint NOT NULL AUTO_INCREMENT,
                                        `name` varchar(255) NOT NULL COMMENT 'Flash sale campaign name',
                                        `start_time` datetime NOT NULL COMMENT 'Start time of the flash sale slot',
                                        `end_time` datetime NOT NULL COMMENT 'End time of the flash sale slot',
                                        `status` enum('PENDING','ACTIVE','FINISHED') DEFAULT 'PENDING' COMMENT 'Current lifecycle status of the campaign',
                                        PRIMARY KEY (`id`),
                                        KEY `idx_time` (`start_time`, `end_time`)
) ENGINE=InnoDB AUTO_INCREMENT=1 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Manages time slots for flash sale events';

-- 4. Flash Sale Products Table: Maps products to specific campaigns
CREATE TABLE `flash_sale_products` (
                                       `id` bigint NOT NULL AUTO_INCREMENT,
                                       `campaign_id` bigint DEFAULT NULL COMMENT 'Reference to the flash sale campaign',
                                       `product_id` bigint DEFAULT NULL COMMENT 'Reference to the base product',
                                       `flash_price` decimal(15,2) NOT NULL COMMENT 'Special discounted price during the flash sale',
                                       `total_quantity` int NOT NULL COMMENT 'Initial stock allocated for flash sale',
                                       `available_quantity` int NOT NULL COMMENT 'Remaining stock available for purchase',
                                       `version` bigint DEFAULT '0' COMMENT 'Optimistic locking version',
                                       PRIMARY KEY (`id`),
                                       KEY `campaign_id` (`campaign_id`),
                                       KEY `product_id` (`product_id`),
                                       CONSTRAINT `flash_sale_products_ibfk_1` FOREIGN KEY (`campaign_id`) REFERENCES `flash_sale_campaigns` (`id`),
                                       CONSTRAINT `flash_sale_products_ibfk_2` FOREIGN KEY (`product_id`) REFERENCES `products` (`id`),
                                       CONSTRAINT `check_stock` CHECK ((`available_quantity` >= 0))
) ENGINE=InnoDB AUTO_INCREMENT=1 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Maps products to campaigns with specific pricing and stock';

-- 5. Orders Table: Records successful transactions (Partitioned by date)
CREATE TABLE `orders` (
                          `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'Unique order ID',
                          `user_id` bigint NOT NULL COMMENT 'User who made the purchase',
                          `flash_sale_product_id` bigint NOT NULL COMMENT 'Reference to the specific flash sale product entry',
                          `campaign_id` bigint NOT NULL COMMENT 'Used for validating the one-purchase-per-day rule',
                          `sale_date` date NOT NULL COMMENT 'The date of purchase (YYYY-MM-DD)',
                          `amount` decimal(15,2) NOT NULL COMMENT 'Actual amount paid by the user',
                          `status` enum('SUCCESS','FAILED') DEFAULT 'SUCCESS' COMMENT 'Order status',
                          `created_at` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
                          PRIMARY KEY (`id`,`sale_date`),
                          -- UNIQUE KEY `unique_user_product_day` (`user_id`,`sale_date`),
                          KEY `idx_user_id` (`user_id`)
) ENGINE=InnoDB AUTO_INCREMENT=6 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Records successful flash sale transactions'
PARTITION BY RANGE COLUMNS(sale_date) (
    PARTITION p20260503 VALUES LESS THAN ('2026-05-04'),
    PARTITION p20260504 VALUES LESS THAN ('2026-05-05'),
    PARTITION p20260505 VALUES LESS THAN ('2026-05-06'),
    PARTITION p_future VALUES LESS THAN (MAXVALUE)
);

ALTER TABLE orders REORGANIZE PARTITION p_future INTO (
    PARTITION p20260506 VALUES LESS THAN ('2026-05-07'),
    PARTITION p20260507 VALUES LESS THAN ('2026-05-08'),
    PARTITION p20260508 VALUES LESS THAN ('2026-05-09'),
    PARTITION p20260509 VALUES LESS THAN ('2026-05-10'),
    PARTITION p20260510 VALUES LESS THAN ('2026-05-11'),
    PARTITION p_future VALUES LESS THAN (MAXVALUE)
    );

-- 6. Outbox Table: Transactional Outbox Pattern for reliable messaging
CREATE TABLE `outbox` (
                          `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'Unique identifier for each outbox entry',
                          `event_type` varchar(50) NOT NULL COMMENT 'Type of event (e.g., ORDER_CREATED)',
                          `payload` json NOT NULL COMMENT 'The actual event data serialized as JSON',
                          `status` enum('PENDING','SENT','FAILED') DEFAULT 'PENDING' COMMENT 'Processing status of the message',
                          `retry_count` int DEFAULT '0' COMMENT 'Retry attempts for sending the event',
                          `error_log` text COMMENT 'Detailed error message if failed',
                          `created_at` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
                          `updated_at` timestamp NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                          PRIMARY KEY (`id`),
                          KEY `idx_status` (`status`) COMMENT 'Optimizes polling for PENDING events'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Stores events for reliable Kafka delivery';


-- Insert Base Products
INSERT INTO products (name, price, stock) VALUES
                                              ('MacBook Pro M1 Max', 3500.00, 50),
                                              ('Samsung Galaxy S24 Ultra', 1300.00, 150),
                                              ('Sony WH-1000XM5', 400.00, 200),
                                              ('iPad Pro M4', 1200.00, 80),
                                              ('Logitech G Pro X Superlight', 150.00, 500);

-- Insert Campaigns
INSERT INTO flash_sale_campaigns (name, start_time, end_time, status) VALUES
                                                                          ('Summer Tech Fest', '2026-05-01 00:00:00', '2026-06-30 23:59:59', 'ACTIVE'),
                                                                          ('Flash Sale 6.6', '2026-06-06 00:00:00', '2026-06-06 23:59:59', 'PENDING'),
                                                                          ('Early May Blowout', '2026-05-01 08:00:00', '2026-05-05 23:59:59', 'FINISHED');

-- Map Products to "Summer Tech Fest" (Campaign ID: 1)
INSERT INTO flash_sale_products (campaign_id, product_id, flash_price, total_quantity, available_quantity) VALUES
                                                                                                               (1, 1, 2800.00, 5, 5),    -- Shocking price for MacBook Pro
                                                                                                               (1, 2, 900.00, 20, 20),   -- Galaxy S24 Ultra discount
                                                                                                               (1, 3, 250.00, 50, 50),   -- Sony Headphone deal
                                                                                                               (1, 5, 99.00, 100, 100);  -- Ultra cheap Logitech mouse