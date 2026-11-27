-- ==========================================
-- ESQUEMA: usuarios
-- ==========================================
CREATE SCHEMA IF NOT EXISTS usuarios;

CREATE TABLE IF NOT EXISTS usuarios.usuario (
    id          BIGSERIAL PRIMARY KEY,
    nombre      VARCHAR(100) NOT NULL,
    email       VARCHAR(150) NOT NULL UNIQUE,
    password    VARCHAR(255) NOT NULL,
    fecha_registro TIMESTAMP DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS usuarios.restriccion (
    id          BIGSERIAL PRIMARY KEY,
    usuario_id  BIGINT NOT NULL REFERENCES usuarios.usuario(id),
    ingrediente VARCHAR(100) NOT NULL,
    tipo        VARCHAR(30) NOT NULL CHECK (tipo IN ('ALERGIA','INTOLERANCIA','PREFERENCIA'))
);

-- ==========================================
-- ESQUEMA: productos
-- ==========================================
CREATE SCHEMA IF NOT EXISTS productos;

CREATE TABLE IF NOT EXISTS productos.producto (
    id              BIGSERIAL PRIMARY KEY,
    nombre          VARCHAR(150) NOT NULL,
    marca           VARCHAR(100),
    categoria       VARCHAR(80),
    codigo_barras   VARCHAR(50) NOT NULL UNIQUE,
    descripcion     TEXT
);

CREATE TABLE IF NOT EXISTS productos.ingrediente (
    id          BIGSERIAL PRIMARY KEY,
    nombre      VARCHAR(100) NOT NULL UNIQUE,
    tipo        VARCHAR(80),
    descripcion TEXT,
    nivel_riesgo VARCHAR(20) NOT NULL CHECK (nivel_riesgo IN ('BAJO','MEDIO','ALTO'))
);

CREATE TABLE IF NOT EXISTS productos.producto_ingrediente (
    producto_id     BIGINT NOT NULL REFERENCES productos.producto(id),
    ingrediente_id  BIGINT NOT NULL REFERENCES productos.ingrediente(id),
    concentracion   VARCHAR(50),
    PRIMARY KEY (producto_id, ingrediente_id)
);

-- ==========================================
-- ESQUEMA: analisis
-- ==========================================
CREATE SCHEMA IF NOT EXISTS analisis;

CREATE TABLE IF NOT EXISTS analisis.analisis (
    id              BIGSERIAL PRIMARY KEY,
    codigo_barras   VARCHAR(50) NOT NULL REFERENCES productos.producto(codigo_barras),
    puntuacion      INTEGER NOT NULL CHECK (puntuacion BETWEEN 0 AND 100),
    clasificacion   VARCHAR(30) NOT NULL CHECK (clasificacion IN (
                        'BUENO','RIESGO_BAJO','REGULAR','RIESGO_ALTO','MALO'
                    )),
    detalle         TEXT,
    fecha           TIMESTAMP DEFAULT NOW()
);

-- ==========================================
-- ESQUEMA: recomendaciones
-- ==========================================
CREATE SCHEMA IF NOT EXISTS recomendaciones;

CREATE TABLE IF NOT EXISTS recomendaciones.recomendacion (
    id              BIGSERIAL PRIMARY KEY,
    usuario_id      BIGINT NOT NULL,
    codigo_barras   VARCHAR(50) NOT NULL REFERENCES productos.producto(codigo_barras),
    resultado       VARCHAR(30) NOT NULL CHECK (resultado IN (
                        'APTO','NO_APTO','USAR_CON_PRECAUCION'
                    )),
    motivo          TEXT,
    fecha           TIMESTAMP DEFAULT NOW()
);

-- ==========================================
-- DATOS DE PRUEBA - INGREDIENTES (100+)
-- ==========================================
INSERT INTO productos.ingrediente (nombre, tipo, nivel_riesgo) VALUES
-- BAJO RIESGO
('Agua', 'Solvente', 'BAJO'),
('Agua Mineral', 'Agua', 'BAJO'),
('Agua Carbonatada', 'Gasificante', 'BAJO'),
('Glicerina', 'Humectante', 'BAJO'),
('Vitamina E', 'Antioxidante', 'BAJO'),
('Alcohol Cetílico', 'Emoliente', 'BAJO'),
('Aloe Vera', 'Humectante', 'BAJO'),
('Ácido Hialurónico', 'Humectante', 'BAJO'),
('Niacinamida', 'Acondicionador', 'BAJO'),
('Panthenol', 'Acondicionador', 'BAJO'),
('Allantoína', 'Calmante', 'BAJO'),
('Bisabolol', 'Calmante', 'BAJO'),
('Cera de Abeja', 'Emoliente', 'BAJO'),
('Lanolina', 'Emoliente', 'BAJO'),
('Escualeno', 'Emoliente', 'BAJO'),
('Jojoba', 'Emoliente', 'BAJO'),
('Almendras', 'Emoliente', 'BAJO'),
('Coco', 'Emoliente', 'BAJO'),
('Shea Butter', 'Emoliente', 'BAJO'),
('Manteca de Cacao', 'Emoliente', 'BAJO'),
('Aceite de Oliva', 'Emoliente', 'BAJO'),
('Aceite de Girasol', 'Emoliente', 'BAJO'),
('Aceite de Argán', 'Emoliente', 'BAJO'),
('Aceite de Rosa Mosqueta', 'Emoliente', 'BAJO'),
('Aceite de Linaza', 'Emoliente', 'BAJO'),
('Aceite de Coco', 'Emoliente', 'BAJO'),
-- ('Aceite de Palma', 'Emoliente', 'BAJO'),
('Aceite de Soja', 'Emoliente', 'BAJO'),
('Ácido Láctico', 'Exfoliante', 'BAJO'),
('Ácido Cítrico', 'Exfoliante', 'BAJO'),
('Ácido Málico', 'Exfoliante', 'BAJO'),
('Ácido Tartárico', 'Exfoliante', 'BAJO'),
('Betaína', 'Acondicionador', 'BAJO'),
('Trehalosa', 'Humectante', 'BAJO'),
('Manitol', 'Humectante', 'BAJO'),
('Sorbitol', 'Humectante', 'BAJO'),
('Xilitol', 'Humectante', 'BAJO'),
('Eritritol', 'Humectante', 'BAJO'),
('Glucosa', 'Humectante', 'BAJO'),
('Fructosa', 'Humectante', 'BAJO'),
('Maltosa', 'Humectante', 'BAJO'),
('Raffinosa', 'Humectante', 'BAJO'),
('Avena', 'Calmante', 'BAJO'),
('Caléndula', 'Calmante', 'BAJO'),
('Manzanilla', 'Calmante', 'BAJO'),
('Romero', 'Antioxidante', 'BAJO'),
('Té Verde', 'Antioxidante', 'BAJO'),
('Gas Carbónico', 'Gasificante', 'BAJO'),
('Extracto de Hierba Luisa', 'Saborizante', 'BAJO'),
('Saborizante Natural', 'Saborizante', 'BAJO'),
('Minerales', 'Electrolitos', 'BAJO'),
('Leche Entera', 'Lácteo', 'BAJO'),
('Suero de Leche', 'Lácteo', 'BAJO'),
('Jarabe de Maíz de Alta Fructosa', 'Endulzante', 'MEDIO'),

-- MEDIO RIESGO
('Sulfato de Sodio', 'Surfactante', 'MEDIO'),
('Sulfato de Amonio', 'Surfactante', 'MEDIO'),
('Sulfato de Laureth', 'Surfactante', 'MEDIO'),
('Sodium Laureth Sulfate', 'Surfactante', 'MEDIO'),
('Cocamidopropyl Betaine', 'Surfactante', 'BAJO'),
('Sodium Chloride', 'Viscosizante', 'BAJO'),
('Fragancia Sintética', 'Perfume', 'MEDIO'),
('Alcohol Bencílico', 'Conservante', 'MEDIO'),
('Fenoxietanol', 'Conservante', 'MEDIO'),
('Sorbato de Potasio', 'Conservante', 'MEDIO'),
('Benzoato de Sodio', 'Conservante', 'MEDIO'),
('Silicona', 'Acondicionador', 'MEDIO'),
('Dimeticona', 'Acondicionador', 'MEDIO'),
('Ciclopentasiloxano', 'Acondicionador', 'MEDIO'),
('Aceite Mineral', 'Emoliente', 'MEDIO'),
('Vaselina', 'Emoliente', 'MEDIO'),
('Parafina', 'Emoliente', 'MEDIO'),
('Microplásticos', 'Exfoliante', 'MEDIO'),
('PEG-40', 'Emulsionante', 'MEDIO'),
('Polisorbato 20', 'Emulsionante', 'MEDIO'),
('Polisorbato 80', 'Emulsionante', 'MEDIO'),
('Laureth-4', 'Emulsionante', 'MEDIO'),
('Laureth-7', 'Emulsionante', 'MEDIO'),
('Ceteareth-20', 'Emulsionante', 'MEDIO'),
('Triclosán', 'Antibacteriano', 'MEDIO'),
('Cloruro de Benzalconio', 'Conservante', 'MEDIO'),
('Diazolidinil Urea', 'Conservante', 'MEDIO'),
('Metilisotiazolinona', 'Conservante', 'MEDIO'),
('Azúcar', 'Endulzante', 'MEDIO'),
('Ácido Fosfórico', 'Acidulante', 'MEDIO'),
('Cafeína', 'Estimulante', 'MEDIO'),
('Sal', 'Condimento', 'MEDIO'),
('Colorante Caramelo', 'Colorante', 'BAJO'),
('Saborizante Artificial', 'Saborizante', 'MEDIO'),
('Gluten', 'Proteína', 'ALTO'),

-- ALTO RIESGO
('Parabenos', 'Conservante', 'ALTO'),
('Metilparabeno', 'Conservante', 'ALTO'),
('Etilparabeno', 'Conservante', 'ALTO'),
('Propilparabeno', 'Conservante', 'ALTO'),
('Butilparabeno', 'Conservante', 'ALTO'),
('Formaldehido', 'Conservante', 'ALTO'),
('DMDM Hidantoína', 'Conservante', 'ALTO'),
('Quaternium-15', 'Conservante', 'ALTO'),
('Imidazolidinyl Urea', 'Conservante', 'ALTO'),
('Bronopol', 'Conservante', 'ALTO'),
-- ('Triclosán (Antibacteriano)', 'Antibacteriano', 'ALTO'),
('BHT', 'Antioxidante', 'ALTO'),
('BHA', 'Antioxidante', 'ALTO'),
('Ftalatos', 'Plastificante', 'ALTO'),
('Dibutil Ftalato', 'Plastificante', 'ALTO'),
('Dietil Ftalato', 'Plastificante', 'ALTO'),
('Dimetil Ftalato', 'Plastificante', 'ALTO'),
('Resorcinol', 'Acondicionador', 'ALTO'),
('Hidroquinona', 'Blanqueador', 'ALTO'),
('Mercurio', 'Conservante', 'ALTO'),
('Plomo', 'Colorante', 'ALTO'),
('Arsénico', 'Colorante', 'ALTO'),
('Cadmio', 'Colorante', 'ALTO'),
('Níquel', 'Colorante', 'ALTO'),
('Cobalto', 'Colorante', 'ALTO'),
('Cromo', 'Colorante', 'ALTO'),
('Colorantes Sintéticos', 'Colorante', 'ALTO'),
('Tartrazina', 'Colorante', 'ALTO'),
('Amarillo 5', 'Colorante', 'ALTO'),
('Rojo 40', 'Colorante', 'ALTO'),
('Azul 1', 'Colorante', 'ALTO'),
('Verde 3', 'Colorante', 'ALTO'),
('Violeta 2', 'Colorante', 'ALTO'),
('Naranja 4', 'Colorante', 'ALTO'),
('Carmín', 'Colorante', 'ALTO'),
('Huevo', 'Proteína', 'ALTO'),
('Soya', 'Proteína', 'ALTO'),
('Maní', 'Fruto Seco', 'ALTO'),
('Avellanas', 'Fruto Seco', 'BAJO'),
('Cacao Desgrasado', 'Cacao', 'BAJO'),
('Lecitina de Soja', 'Emulsionante', 'BAJO'),
('Vainillina', 'Saborizante', 'BAJO'),
('Aceite de Palma', 'Aceite', 'ALTO');

-- ==========================================
-- DATOS DE PRUEBA - PRODUCTOS (PERÚ)
-- ==========================================
INSERT INTO productos.producto (nombre, marca, categoria, codigo_barras, descripcion) VALUES
-- BEBIDAS
('Agua San Luis Sin Gas', 'San Luis', 'Bebidas', '7750182001229', 'Agua mineral sin gas 625ml'),
('Agua Cielo Saborizada Naranja', 'Cielo', 'Bebidas', '7750670020985', 'Agua sabor naranja 600ml'),
('Coca-Cola Original', 'Coca-Cola', 'Bebidas', '7750182006095', 'Bebida gaseosa 600ml'),
('Inca Kola', 'Inca Kola', 'Bebidas', '7750182006088', 'Bebida gaseosa 2.5L'),
('Sprite Limón', 'Sprite', 'Bebidas', '7501055311453', 'Bebida gaseosa limón 600ml'),
('Fanta Naranja', 'Fanta', 'Bebidas', '8901764022272', 'Bebida gaseosa naranja 600ml'),
('Agua San Luis Con Gas', 'San Luis', 'Bebidas', '7750182007269', 'Agua mineral con gas 625ml'),
('Coca-Cola Zero', 'Coca-Cola', 'Bebidas', '5449000131836', 'Bebida gaseosa sin azúcar 600ml'),
('Gatorade', 'Gatorade', 'Bebidas', '7702192224051', 'Bebida deportiva 500ml'),
('Pepsi Cola', 'Pepsi', 'Bebidas', '7751580000883', 'Bebida gaseosa 600ml'),

-- LÁCTEOS
('Leche Gloria Entera', 'Gloria', 'Lácteos', '7750513000001', 'Leche entera pasteurizada 1L'),
('Leche Gloria Descremada', 'Gloria', 'Lácteos', '7750513000002', 'Leche descremada 0% grasa 1L'),
('Yogurt Gloria Natural', 'Gloria', 'Lácteos', '7750513000003', 'Yogurt natural sin azúcar'),
('Yogurt Gloria Fresa', 'Gloria', 'Lácteos', '7750513000004', 'Yogurt de fresa'),
('Queso Fresco Gloria', 'Gloria', 'Lácteos', '7750513000005', 'Queso fresco pasteurizado'),
('Mantequilla Gloria', 'Gloria', 'Lácteos', '7750513000006', 'Mantequilla de leche'),

-- CUIDADO PERSONAL
('Shampoo Sedal Liso Perfecto', 'Sedal', 'Cuidado Personal', '7702099000001', 'Shampoo para cabello liso'),
('Shampoo Seda Natural', 'Seda', 'Cuidado Personal', '7702099000002', 'Shampoo con ingredientes naturales'),
('Shampoo Head & Shoulders', 'Head & Shoulders', 'Cuidado Personal', '7702099000003', 'Shampoo anticaspa 400ml'),
('Acondicionador Sedal', 'Sedal', 'Cuidado Personal', '7702099000004', 'Acondicionador para cabello liso'),
('Crema Dental Colgate', 'Colgate', 'Cuidado Personal', '7702187000001', 'Pasta dental con flúor 100ml'),
('Crema Dental Sensodyne', 'Sensodyne', 'Cuidado Personal', '7702187000002', 'Pasta dental para dientes sensibles'),
('Jabón Líquido Sapolio', 'Sapolio', 'Cuidado Personal', '7750203000001', 'Jabón líquido antibacterial'),
('Desodorante Rexona', 'Rexona', 'Cuidado Personal', '7750203000002', 'Desodorante antitranspirante'),
('Crema Corporal Nivea', 'Nivea', 'Cuidado Personal', '7750203000003', 'Crema hidratante corporal 200ml'),
('Protector Solar Eucerin SPF 50', 'Eucerin', 'Cuidado Personal', '7750203000004', 'Protector solar SPF 50'),

-- COMESTIBLES
('Pan Integral Gloria', 'Gloria', 'Comestibles', '7750513000007', 'Pan integral con fibra'),
('Cereal Ángel', 'Ángel', 'Comestibles', '7750513000008', 'Cereal de granola y avena'),
('Mermelala Fresa', 'Gloria', 'Comestibles', '7750513000009', 'Mermelada de fresa natural'),
('Miel de Abeja', 'Gloria', 'Comestibles', '7750513000010', 'Miel de abeja pura'),
('Aceite de Oliva', 'Gloria', 'Comestibles', '7750513000011', 'Aceite de oliva extra virgen'),
('Arroz Costeño', 'Costeño', 'Comestibles', '7750513000012', 'Arroz blanco 1kg'),
('Fideos Don Vittorio', 'Don Vittorio', 'Comestibles', '7750513000013', 'Fideos spaghetti 500g'),
('Azúcar Rubia', 'Rubia', 'Comestibles', '7750513000014', 'Azúcar blanca 1kg'),
('Harina Preparada', 'Preparada', 'Comestibles', '7750513000015', 'Harina de trigo 1kg'),
('Salsa de Tomate', 'Ketchup', 'Comestibles', '7750513000016', 'Salsa de tomate 500g'),

-- LIMPIEZA
('Detergente Sapolio', 'Sapolio', 'Limpieza', '7750203000005', 'Detergente en polvo 500g'),
('Lavandina Clorox', 'Clorox', 'Limpieza', '7750203000006', 'Lavandina líquida 1L'),
('Limpiador Multiuso', 'Mr. Músculo', 'Limpieza', '7750203000007', 'Limpiador multiuso 500ml'),
('Jabón de Tocador', 'Protex', 'Limpieza', '7750203000008', 'Jabón de tocador antibacterial'),


-- ==========================================
-- PRODUCTOS EXTRA (Agregados al final)
-- ==========================================
('Agua Cielo Mesa Sin Gas', 'Cielo', 'Bebidas', '7751731157350', 'Agua de mesa sin gas 625ml'),
('Nutella Chocolate', 'Nutella', 'Comestibles', '3017620425035', 'Chocolate muy muy rico'),
('KR Cola', 'KR', 'Bebidas', '7751731006283', 'Bebida KR sabor Cola');

-- ==========================================
-- RELACIONES PRODUCTO-INGREDIENTE
-- ==========================================

-- Agua San Luis Sin Gas (id 1)
INSERT INTO productos.producto_ingrediente (producto_id, ingrediente_id, concentracion)
SELECT 1, id, '99.5%' FROM productos.ingrediente WHERE nombre = 'Agua Mineral'
UNION ALL
SELECT 1, id, '0.5%' FROM productos.ingrediente WHERE nombre = 'Minerales';

-- Agua Cielo Saborizada Naranja (id 2)
INSERT INTO productos.producto_ingrediente (producto_id, ingrediente_id, concentracion)
SELECT 2, id, '95%' FROM productos.ingrediente WHERE nombre = 'Agua Mineral'
UNION ALL
SELECT 2, id, '3%' FROM productos.ingrediente WHERE nombre = 'Azúcar'
UNION ALL
SELECT 2, id, '1%' FROM productos.ingrediente WHERE nombre = 'Ácido Cítrico'
UNION ALL
SELECT 2, id, '0.5%' FROM productos.ingrediente WHERE nombre = 'Saborizante Natural';

-- Coca-Cola Original (id 3)
INSERT INTO productos.producto_ingrediente (producto_id, ingrediente_id, concentracion)
SELECT 3, id, '90%' FROM productos.ingrediente WHERE nombre = 'Agua Carbonatada'
UNION ALL
SELECT 3, id, '8%' FROM productos.ingrediente WHERE nombre = 'Jarabe de Maíz de Alta Fructosa'
UNION ALL
SELECT 3, id, '1%' FROM productos.ingrediente WHERE nombre = 'Colorante Caramelo'
UNION ALL
SELECT 3, id, '0.5%' FROM productos.ingrediente WHERE nombre = 'Ácido Fosfórico'
UNION ALL
SELECT 3, id, '0.1%' FROM productos.ingrediente WHERE nombre = 'Cafeína';

-- Inca Kola (id 4)
INSERT INTO productos.producto_ingrediente (producto_id, ingrediente_id, concentracion)
SELECT 4, id, '90%' FROM productos.ingrediente WHERE nombre = 'Agua Carbonatada'
UNION ALL
SELECT 4, id, '8%' FROM productos.ingrediente WHERE nombre = 'Azúcar'
UNION ALL
SELECT 4, id, '1%' FROM productos.ingrediente WHERE nombre = 'Extracto de Hierba Luisa'
UNION ALL
SELECT 4, id, '0.5%' FROM productos.ingrediente WHERE nombre = 'Saborizante Natural'
UNION ALL
SELECT 4, id, '0.5%' FROM productos.ingrediente WHERE nombre = 'Colorante Caramelo';

-- Leche Gloria Entera (id 11)
INSERT INTO productos.producto_ingrediente (producto_id, ingrediente_id, concentracion)
SELECT 11, id, '100%' FROM productos.ingrediente WHERE nombre = 'Leche Entera';

-- Yogurt Gloria Natural (id 13)
INSERT INTO productos.producto_ingrediente (producto_id, ingrediente_id, concentracion)
SELECT 13, id, '90%' FROM productos.ingrediente WHERE nombre = 'Leche Entera'
UNION ALL
SELECT 13, id, '10%' FROM productos.ingrediente WHERE nombre = 'Suero de Leche';

-- Shampoo Sedal Liso Perfecto (id 17)
INSERT INTO productos.producto_ingrediente (producto_id, ingrediente_id, concentracion)
SELECT 17, id, '15%' FROM productos.ingrediente WHERE nombre = 'Sodium Laureth Sulfate'
UNION ALL
SELECT 17, id, '5%' FROM productos.ingrediente WHERE nombre = 'Cocamidopropyl Betaine'
UNION ALL
SELECT 17, id, '2%' FROM productos.ingrediente WHERE nombre = 'Sodium Chloride'
UNION ALL
SELECT 17, id, '1%' FROM productos.ingrediente WHERE nombre = 'Fragancia Sintética'
UNION ALL
SELECT 17, id, '2%' FROM productos.ingrediente WHERE nombre = 'Glicerina';

-- Shampoo Seda Natural (id 18)
INSERT INTO productos.producto_ingrediente (producto_id, ingrediente_id, concentracion)
SELECT 18, id, '12%' FROM productos.ingrediente WHERE nombre = 'Sodium Laureth Sulfate'
UNION ALL
SELECT 18, id, '4%' FROM productos.ingrediente WHERE nombre = 'Cocamidopropyl Betaine'
UNION ALL
SELECT 18, id, '3%' FROM productos.ingrediente WHERE nombre = 'Glicerina'
UNION ALL
SELECT 18, id, '0.5%' FROM productos.ingrediente WHERE nombre = 'Ácido Cítrico'
UNION ALL
SELECT 18, id, '0.5%' FROM productos.ingrediente WHERE nombre = 'Benzoato de Sodio';

-- Crema Dental Colgate (id 21)
INSERT INTO productos.producto_ingrediente (producto_id, ingrediente_id, concentracion)
SELECT 21, id, '70%' FROM productos.ingrediente WHERE nombre = 'Agua Mineral'
UNION ALL
SELECT 21, id, '15%' FROM productos.ingrediente WHERE nombre = 'Glicerina'
UNION ALL
SELECT 21, id, '5%' FROM productos.ingrediente WHERE nombre = 'Minerales'
UNION ALL
SELECT 21, id, '1%' FROM productos.ingrediente WHERE nombre = 'Benzoato de Sodio';

-- Jabón Líquido Sapolio (id 23)
INSERT INTO productos.producto_ingrediente (producto_id, ingrediente_id, concentracion)
SELECT 23, id, '20%' FROM productos.ingrediente WHERE nombre = 'Sodium Laureth Sulfate'
UNION ALL
SELECT 23, id, '3%' FROM productos.ingrediente WHERE nombre = 'Sodium Chloride'
UNION ALL
SELECT 23, id, '1%' FROM productos.ingrediente WHERE nombre = 'Ácido Cítrico'
UNION ALL
SELECT 23, id, '1%' FROM productos.ingrediente WHERE nombre = 'Fragancia Sintética';

-- ==========================================
-- PRODUCTOS EXTRA - RELACIONES
-- ==========================================

-- Agua Cielo Mesa Sin Gas
INSERT INTO productos.producto_ingrediente (producto_id, ingrediente_id, concentracion)
SELECT p.id, i.id, '100%' FROM productos.producto p, productos.ingrediente i
WHERE p.codigo_barras = '7751731157350' AND i.nombre = 'Agua';

-- Nutella Chocolate (id 44)
INSERT INTO productos.producto_ingrediente (producto_id, ingrediente_id, concentracion)
SELECT p.id, i.id, '56.3%' FROM productos.producto p, productos.ingrediente i
WHERE p.codigo_barras = '3017620425035' AND i.nombre = 'Azúcar'
UNION ALL
SELECT p.id, i.id, '30.9%' FROM productos.producto p, productos.ingrediente i
WHERE p.codigo_barras = '3017620425035' AND i.nombre = 'Aceite de Palma'
UNION ALL
SELECT p.id, i.id, '13%' FROM productos.producto p, productos.ingrediente i
WHERE p.codigo_barras = '3017620425035' AND i.nombre = 'Avellanas'
UNION ALL
SELECT p.id, i.id, '7.4%' FROM productos.producto p, productos.ingrediente i
WHERE p.codigo_barras = '3017620425035' AND i.nombre = 'Cacao Desgrasado'
UNION ALL
SELECT p.id, i.id, '6.3%' FROM productos.producto p, productos.ingrediente i
WHERE p.codigo_barras = '3017620425035' AND i.nombre = 'Leche Entera'
UNION ALL
SELECT p.id, i.id, '0.5%' FROM productos.producto p, productos.ingrediente i
WHERE p.codigo_barras = '3017620425035' AND i.nombre = 'Lecitina de Soja'
UNION ALL
SELECT p.id, i.id, '0.1%' FROM productos.producto p, productos.ingrediente i
WHERE p.codigo_barras = '3017620425035' AND i.nombre = 'Vainillina';


-- KR Cola (id 45)
INSERT INTO productos.producto_ingrediente (producto_id, ingrediente_id, concentracion)
SELECT p.id, i.id, '90%' FROM productos.producto p, productos.ingrediente i
WHERE p.codigo_barras = '7751731006283' AND i.nombre = 'Agua Carbonatada'
UNION ALL
SELECT p.id, i.id, '8%' FROM productos.producto p, productos.ingrediente i
WHERE p.codigo_barras = '7751731006283' AND i.nombre = 'Azúcar'
UNION ALL
SELECT p.id, i.id, '1%' FROM productos.producto p, productos.ingrediente i
WHERE p.codigo_barras = '7751731006283' AND i.nombre = 'Colorante Caramelo'
UNION ALL
SELECT p.id, i.id, '0.5%' FROM productos.producto p, productos.ingrediente i
WHERE p.codigo_barras = '7751731006283' AND i.nombre = 'Ácido Fosfórico'
UNION ALL
SELECT p.id, i.id, '0.1%' FROM productos.producto p, productos.ingrediente i
WHERE p.codigo_barras = '7751731006283' AND i.nombre = 'Cafeína';
