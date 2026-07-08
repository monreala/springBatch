-- Наполнение справочника стран. Значения name точно совпадают с колонкой Country в CSV,
-- чтобы JOIN в Job экспорта находил соответствия для всех строк.

INSERT INTO country (name, region) VALUES ('All', 'Aggregate');
INSERT INTO country (name, region) VALUES ('Total (excluding China)', 'Aggregate');
INSERT INTO country (name, region) VALUES ('China', 'Asia');
INSERT INTO country (name, region) VALUES ('Japan', 'Asia');
INSERT INTO country (name, region) VALUES ('East Asia (excluding China)', 'Asia');
INSERT INTO country (name, region) VALUES ('Australia', 'Oceania');
INSERT INTO country (name, region) VALUES ('European Union (27)', 'Europe');
INSERT INTO country (name, region) VALUES ('United Kingdom', 'Europe');
INSERT INTO country (name, region) VALUES ('United States', 'Americas');
