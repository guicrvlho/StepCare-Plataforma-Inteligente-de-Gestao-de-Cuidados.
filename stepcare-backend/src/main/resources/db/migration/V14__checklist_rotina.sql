-- Rotina do turno: itens definidos pelo Responsável para cada paciente e marcados pelo cuidador.
CREATE TABLE checklist_item (
    id              UUID PRIMARY KEY,
    paciente_id     UUID NOT NULL REFERENCES paciente(id),
    descricao       VARCHAR(120) NOT NULL,
    ordem           INTEGER NOT NULL DEFAULT 0,
    ativo           BOOLEAN NOT NULL DEFAULT TRUE,
    criado_em       TIMESTAMPTZ NOT NULL,
    atualizado_em   TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_checklist_item_paciente_id ON checklist_item(paciente_id);

CREATE TABLE checklist_marcacao (
    id              UUID PRIMARY KEY,
    turno_id        UUID NOT NULL REFERENCES turno(id),
    item_id         UUID NOT NULL REFERENCES checklist_item(id),
    feito_por       UUID NOT NULL REFERENCES usuario(id),
    criado_em       TIMESTAMPTZ NOT NULL,
    atualizado_em   TIMESTAMPTZ NOT NULL,
    CONSTRAINT ux_checklist_marcacao_turno_item UNIQUE (turno_id, item_id)
);

CREATE INDEX idx_checklist_marcacao_turno_id ON checklist_marcacao(turno_id);
