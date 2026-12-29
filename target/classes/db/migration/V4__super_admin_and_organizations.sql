-- Platform-level role that can create organizations and create users for any organization.
INSERT INTO roles (name) VALUES ('SUPER_ADMIN');

-- Existing installations: the first admin ever created (the bootstrap admin) becomes the super admin.
UPDATE app_users
   SET role_id = (SELECT id FROM roles WHERE name = 'SUPER_ADMIN')
 WHERE id = (SELECT MIN(u.id) FROM app_users u JOIN roles r ON r.id = u.role_id WHERE r.name = 'ADMIN');
