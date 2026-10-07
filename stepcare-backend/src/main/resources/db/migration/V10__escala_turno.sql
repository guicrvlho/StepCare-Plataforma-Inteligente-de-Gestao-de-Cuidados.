-- Turno agendado (escala): planejamento prévio de quem cuida de quem e quando.
-- Diferente de `turno` (operacional: cuidador abre/fecha ao chegar e sair), aqui o Responsável
-- monta a escala no calendário com antecedência.
CREATE TABLE escala_turno (
    id              UUID PRIMARY KEY,
    familia_id      UUID NOT NULL REFERENCES familia(id),
    cuidador_id     UUID NOT NULL REFERENCES usuario(id),
    paciente_id     UUID NOT NULL REFERENCES paciente(id),
    inicio          TIMESTAMPTZ NOT NULL,
    fim             TIMESTAMPTZ NOT NULL,
    observacao      TEXT,
    criado_em       TIMESTAMPTZ NOT NULL,
    atualizado_em   TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_escala_turno_familia_id ON escala_turno(familia_id);
CREATE INDEX idx_escala_turno_cuidador_id ON escala_turno(cuidador_id);
CREATE INDEX idx_escala_turno_paciente_id ON escala_turno(paciente_id);
CREATE INDEX idx_escala_turno_inicio ON escala_turno(inicio);
