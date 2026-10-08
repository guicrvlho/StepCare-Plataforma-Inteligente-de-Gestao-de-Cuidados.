-- Passagem de plantão estruturada, preenchida pelo cuidador ao fechar o turno e mostrada
-- a quem abre o próximo turno do mesmo paciente.
ALTER TABLE turno ADD COLUMN passagem_feito TEXT;
ALTER TABLE turno ADD COLUMN passagem_pendencias TEXT;
ALTER TABLE turno ADD COLUMN passagem_recado TEXT;
