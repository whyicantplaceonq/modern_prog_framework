ALTER TABLE users RENAME COLUMN username TO author_key;
ALTER TABLE users ALTER COLUMN author_key DROP NOT NULL;
ALTER TABLE users ADD COLUMN email VARCHAR(128);
ALTER TABLE users ADD COLUMN nickname VARCHAR(128);
ALTER TABLE users ADD COLUMN verified BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE users ADD COLUMN verification_token VARCHAR(64) UNIQUE;
UPDATE users SET nickname = author_key,
    email = CONCAT('legacy-', CAST(id AS VARCHAR), '@contacts.invalid');
UPDATE users u SET email = LOWER(TRIM(u.author_key))
WHERE u.author_key LIKE '%_@_%._%'
  AND LOWER(TRIM(u.author_key)) NOT LIKE '%@contacts.invalid'
  AND (SELECT COUNT(*) FROM users other
       WHERE LOWER(TRIM(other.author_key)) = LOWER(TRIM(u.author_key))) = 1;
ALTER TABLE users ALTER COLUMN nickname SET NOT NULL;
ALTER TABLE users ALTER COLUMN email SET NOT NULL;
ALTER TABLE users ADD CONSTRAINT uq_users_email UNIQUE(email);
