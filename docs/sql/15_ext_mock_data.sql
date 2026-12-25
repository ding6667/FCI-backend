-- ============================================================
-- 扩展功能测试数据（2026-12-25）
-- 覆盖：薪酬、分级标准、图册、供应商评分、离线交易、购物车、投放位、
--      退货收货、履约策略、成长值、团购/参团/佣金
-- 可重复执行：使用唯一键 + INSERT IGNORE / WHERE NOT EXISTS
-- ============================================================
USE fci_retail;
SET NAMES utf8mb4;

INSERT IGNORE INTO `employee_payroll`
(payroll_no,employee_id,store_id,period,base_salary,attendance_days,overtime_minutes,commission_amount,deduction_amount,gross_amount,net_amount,status,pay_time,remark,create_time,update_time,is_deleted)
VALUES
('PAY2026120001',1,1,'2026-12',8500.00,22,180,520.00,0.00,9110.00,9110.00,2,'2026-12-10 10:00:00','12月工资',NOW(),NOW(),0),
('PAY2026120002',2,1,'2026-12',5200.00,21,60,210.00,50.00,5440.00,5390.00,1,NULL,'12月工资',NOW(),NOW(),0),
('PAY2026120003',3,1,'2026-12',6200.00,22,120,300.00,0.00,6590.00,6590.00,0,NULL,'12月工资',NOW(),NOW(),0);

INSERT IGNORE INTO `art_grade_standard`
(category_id,grade_code,grade_name,min_weight,max_weight,min_sugar,max_sugar,appearance_pass_rate,price_factor,status,create_time,update_time,is_deleted)
VALUES
(1,'A','特级果',200.000,350.000,13.00,20.00,0.9800,1.30,1,NOW(),NOW(),0),
(1,'B','一级果',150.000,199.999,11.00,12.99,0.9500,1.00,1,NOW(),NOW(),0),
(1,'C','二级果',100.000,149.999,9.00,10.99,0.9000,0.80,1,NOW(),NOW(),0);

INSERT INTO `art_product_image`(product_id,image_url,image_type,sort_order,create_time,is_deleted)
SELECT 1,'https://mock.fci.local/art/product1-main.jpg',1,0,NOW(),0 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM art_product_image WHERE product_id=1 AND image_url='https://mock.fci.local/art/product1-main.jpg');
INSERT INTO `art_product_image`(product_id,image_url,image_type,sort_order,create_time,is_deleted)
SELECT 1,'https://mock.fci.local/art/product1-detail.jpg',2,0,NOW(),0 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM art_product_image WHERE product_id=1 AND image_url='https://mock.fci.local/art/product1-detail.jpg');

INSERT IGNORE INTO `pur_supplier_score`
(supplier_id,period,receipt_pass_rate,on_time_rate,claim_count,claim_amount,score,grade,order_limit,create_time,update_time)
SELECT id,'2026-12',0.9600,0.9500,0,0.00,88.50,'B',20,NOW(),NOW()
FROM pur_supplier WHERE is_deleted=0 ORDER BY id LIMIT 5;

INSERT IGNORE INTO `store_offline_trade`
(trade_no,store_id,employee_id,trade_time,amount,payment_method,payload_json,sync_status,idempotency_key,create_time,update_time)
VALUES
('OFF20261225001',1,2,'2026-12-25 09:15:00',38.60,'CASH','{"items":[{"skuId":1,"qty":1}],"offline":true}',1,'off-001',NOW(),NOW()),
('OFF20261225002',1,2,'2026-12-25 09:40:00',72.30,'CASH','{"items":[{"skuId":2,"qty":2}],"offline":true}',0,'off-002',NOW(),NOW());

INSERT IGNORE INTO `omp_cart`(id,member_id,store_id,create_time,update_time) VALUES (1,1,1,NOW(),NOW());
INSERT IGNORE INTO `omp_cart_item`(cart_id,sku_id,qty,unit_price,create_time,update_time) VALUES
(1,1,2.000,19.90,NOW(),NOW()),
(1,2,1.000,35.50,NOW(),NOW());

INSERT IGNORE INTO `omp_campaign_slot`
(slot_code,slot_name,slot_type,store_id,channel_code,sku_id,start_time,end_time,sort_order,status,create_time,update_time)
VALUES
('HOME_TOP_01','首页顶部轮播',1,0,'MINI',1,'2026-12-01 00:00:00','2027-01-31 23:59:59',1,1,NOW(),NOW()),
('TOPIC_FRESH','专题-当季鲜果',2,0,'MINI',2,'2026-12-01 00:00:00','2027-01-31 23:59:59',2,1,NOW(),NOW()),
('ACT_WEEK','活动-每周特价',3,1,'MINI',3,'2026-12-20 00:00:00','2026-12-31 23:59:59',3,1,NOW(),NOW());

INSERT INTO `oms_return_receipt`
(receipt_no,ticket_no,order_id,store_id,sku_id,batch_id,return_qty,inspect_result,inspect_remark,stock_action,operator_emp_id,create_time,update_time,is_deleted)
SELECT 'RR20261225001','AS20261225001',1,1,1,1,2.000,0,NULL,0,2,NOW(),NOW(),0 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM oms_return_receipt WHERE receipt_no='RR20261225001');

INSERT IGNORE INTO `oms_fulfillment_policy`
(policy_code,store_id,warehouse_id,priority,min_stock_rate,radius_km,status,create_time,update_time)
VALUES
('FP-STORE-01',1,1,1,0.3000,5.00,1,NOW(),NOW()),
('FP-CENTER-01',1,2,2,0.2000,30.00,1,NOW(),NOW());

INSERT INTO `crm_growth_record`(member_id,change_value,before_value,after_value,reason,biz_no,create_time)
SELECT 1,50,980,1030,'12月消费成长值','ORD-20261201-001',NOW() FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM crm_growth_record WHERE member_id=1 AND biz_no='ORD-20261201-001');

INSERT IGNORE INTO `crm_group_buy`
(group_no,sku_id,store_id,leader_member_id,target_qty,joined_qty,group_price,status,expire_time,create_time,update_time)
VALUES
('GB20261225001',1,1,1,10,6,15.90,0,'2026-12-31 23:59:59',NOW(),NOW()),
('GB20261225002',2,1,3,5,5,28.80,1,'2026-12-30 23:59:59',NOW(),NOW());

INSERT IGNORE INTO `crm_group_member`(group_id,member_id,qty,pay_amount,join_time) VALUES
(1,1,4,63.60,NOW()),
(1,2,2,31.80,NOW()),
(2,3,5,144.00,NOW());

INSERT INTO `crm_commission`(group_id,member_id,commission_amount,status,settle_time,create_time)
SELECT 2,3,14.40,0,NULL,NOW() FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM crm_commission WHERE group_id=2 AND member_id=3);