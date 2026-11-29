INSERT INTO users (username, password, role)
SELECT 'Читач', '!', 'USER'
WHERE NOT EXISTS (SELECT 1 FROM users WHERE username = 'Читач');

INSERT INTO users (username, password, role)
SELECT 'Книжковий клуб', '!', 'USER'
WHERE NOT EXISTS (SELECT 1 FROM users WHERE username = 'Книжковий клуб');
