ALTER TABLE medicamento ADD COLUMN categoria VARCHAR(30) NOT NULL DEFAULT 'OUTRO';

ALTER TABLE estoque_medicamento ADD COLUMN quantidade_inicial INTEGER NOT NULL DEFAULT 0;

UPDATE estoque_medicamento SET quantidade_inicial = quantidade_atual WHERE quantidade_inicial = 0;
