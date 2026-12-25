-- 下单幂等落库化：为订单主表增加幂等键列与唯一索引
ALTER TABLE `oms_order`
    ADD COLUMN `idempotency_key` VARCHAR(64) NULL COMMENT '下单幂等键（请求头 Idempotency-Key 或入参幂等键）',
    ADD UNIQUE KEY `uk_order_idempotency` (`idempotency_key`);