-- Local development account only. Change or remove it before any shared deployment.
-- Username: admin
-- Password: Admin@123
INSERT INTO admin_user(name, username, password_hash, status)
SELECT '系统管理员', 'admin', '$2b$12$xNxpFrbi.IjVxYyIDaA8weYoSa.R1MAlpB9yJV5xxqR.JztBa2gEW', 1
WHERE NOT EXISTS (SELECT 1 FROM admin_user WHERE username='admin' AND deleted=0);
