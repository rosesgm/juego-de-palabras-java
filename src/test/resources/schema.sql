CREATE TABLE IF NOT EXISTS `user` (
    id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(150) NOT NULL,
    email VARCHAR(85) NOT NULL UNIQUE,
    password VARCHAR(450) NOT NULL,
    profile TINYINT NOT NULL DEFAULT 0
);
CREATE TABLE IF NOT EXISTS `level` (
    id             INT          NOT NULL AUTO_INCREMENT PRIMARY KEY,
    level_number   TINYINT      NOT NULL UNIQUE,
    title          VARCHAR(120) NOT NULL,
    image_filename VARCHAR(255) NOT NULL,
    hint           TEXT         NOT NULL,
    word           TEXT         NOT NULL
);
INSERT INTO `level` (level_number, title, image_filename, hint, word) VALUES
(1, 'My Little Pony', 'nivel_1.png', 'Configura la pista desde el admin', 'palabra'),
(2, 'BLACKPINK',      'nivel_2.png', 'Configura la pista desde el admin', 'palabra');
