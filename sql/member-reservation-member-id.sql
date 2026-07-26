-- 为已存在的 reservation 表增加小程序家属归属字段。
-- 历史数据没有家属归属，member_id 保持 NULL；新创建的预约会由后端写入当前小程序家属 ID。
ALTER TABLE `reservation`
    ADD COLUMN `member_id` bigint NULL COMMENT '小程序家属ID' AFTER `id`,
    ADD KEY `idx_reservation_member_time` (`member_id`, `time`),
    ADD KEY `idx_reservation_member_status_update_time` (`member_id`, `status`, `update_time`);
