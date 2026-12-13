-- PostgreSQL 示例数据（幂等：ON CONFLICT DO NOTHING，重启容器不会重复插入）

INSERT INTO orders (order_no,user_id,username,receiver_name,receiver_phone,
                    receiver_address,product_info,total_amount,status,
                    tracking_no,shipping_company,deleted) VALUES
('ORD-20240601-00001',1001,'张三','张三','13800138001',
 '北京市朝阳区某街道100号','[{"name":"iPhone 15 Pro","qty":1,"price":8999}]',
 8999.00,'SHIPPED','SF1234567890','顺丰快递',0),
('ORD-20240602-00002',1001,'张三','张三','13800138001',
 '北京市朝阳区某街道100号','[{"name":"AirPods Pro","qty":2,"price":1799}]',
 3598.00,'PAID',null,null,0),
('ORD-20240603-00003',1002,'李四','李四','13900139002',
 '上海市浦东新区张江高科技园区','[{"name":"MacBook Pro 14寸","qty":1,"price":14999}]',
 14999.00,'COMPLETED','YT9876543210','圆通快递',0),
('ORD-20240604-00004',1002,'李四','李四','13900139002',
 '上海市浦东新区张江高科技园区','[{"name":"机械键盘","qty":1,"price":599}]',
 599.00,'PENDING_PAYMENT',null,null,0),
('ORD-20240605-00005',1003,'王五','王五','13700137003',
 '广州市天河区珠江新城','[{"name":"运动耳机","qty":1,"price":299}]',
 299.00,'REFUNDING',null,null,0)
ON CONFLICT (order_no) DO NOTHING;

INSERT INTO tickets (ticket_no,order_id,order_no,user_id,username,
                     title,description,type,priority,status,deleted) VALUES
('TKT-20240601-00001',1,'ORD-20240601-00001',1001,'张三',
 '手机发货后一直未更新物流','订单 ORD-20240601-00001 已发货3天，物流信息一直显示"已揽件"，请核查',
 'LOGISTICS','HIGH','IN_PROGRESS',0),
('TKT-20240602-00002',5,'ORD-20240605-00005',1003,'王五',
 '申请退款 - 耳机音质问题','购买的运动耳机左耳声音明显小于右耳，属于质量问题，申请退款',
 'REFUND','MEDIUM','OPEN',0)
ON CONFLICT (ticket_no) DO NOTHING;

INSERT INTO chat_sessions (id,user_id,username,status,unread_count) VALUES
('dev-session-0001',1001,'张三','AI_SERVING',0)
ON CONFLICT (id) DO NOTHING;

-- 消息表无业务唯一键：用 NOT EXISTS 保证只插一次
INSERT INTO chat_messages (session_id,role,sender_id,sender_name,content,message_type)
SELECT 'dev-session-0001','USER',1001,'张三','你好，我想查一下订单','TEXT'
WHERE NOT EXISTS (SELECT 1 FROM chat_messages WHERE session_id = 'dev-session-0001');

INSERT INTO chat_messages (session_id,role,sender_id,sender_name,content,message_type)
SELECT 'dev-session-0001','AI',null,'小智','您好，请提供订单编号，我来帮您查询。','TEXT'
WHERE NOT EXISTS (SELECT 1 FROM chat_messages WHERE session_id = 'dev-session-0001');
