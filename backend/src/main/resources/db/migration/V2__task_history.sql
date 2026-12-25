-- 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。
ALTER TABLE wms_task
    ADD COLUMN revision BIGINT NOT NULL DEFAULT 0,
    ADD COLUMN request_key VARCHAR(32),
    ADD COLUMN created_by VARCHAR(64),
    ADD COLUMN first_owner VARCHAR(40),
    ADD CONSTRAINT uk_wms_task_request UNIQUE (request_key);

CREATE TABLE wms_task_transition (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    task_id BIGINT NOT NULL,
    task_revision BIGINT NOT NULL,
    actor_name VARCHAR(64) NOT NULL,
    old_status VARCHAR(20),
    new_status VARCHAR(20) NOT NULL,
    old_qty INT NOT NULL,
    new_qty INT NOT NULL,
    old_owner VARCHAR(40),
    new_owner VARCHAR(40),
    note VARCHAR(200),
    occurred_at DATETIME(6) NOT NULL,
    CONSTRAINT uk_task_transition UNIQUE (task_id, task_revision),
    CONSTRAINT fk_transition_task FOREIGN KEY (task_id) REFERENCES wms_task(id)
);
