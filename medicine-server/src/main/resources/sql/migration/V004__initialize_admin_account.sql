-- 初始化管理端首个管理员账号。
-- 初始密码仅用于本地开发，部署到其他环境后应立即通过管理员维护接口修改。

SET NAMES utf8mb4;
USE `zysd`;

INSERT INTO `admin_user` (`name`, `username`, `password_hash`, `status`)
SELECT '系统管理员', 'admin', '$2b$12$tKjDT5wrVNrhc/dXHF9Am.hHK5A7u48DVOvu2TCPn984vH0pDYIte', 1
WHERE NOT EXISTS (
    SELECT 1 FROM `admin_user` WHERE `username` = 'admin' AND `deleted` = 0
);
