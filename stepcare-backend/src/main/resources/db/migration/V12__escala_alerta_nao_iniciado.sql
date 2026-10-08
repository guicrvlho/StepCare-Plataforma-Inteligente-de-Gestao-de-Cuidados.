-- Marca quando o alerta de "plantão não iniciado" já foi disparado para um turno agendado,
-- para não repetir o aviso a cada execução do job.
ALTER TABLE escala_turno ADD COLUMN alerta_nao_iniciado_em TIMESTAMPTZ;
