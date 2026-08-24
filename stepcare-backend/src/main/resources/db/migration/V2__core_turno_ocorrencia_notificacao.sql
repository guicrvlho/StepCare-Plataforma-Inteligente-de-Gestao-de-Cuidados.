CREATE TABLE turno (
    id                  UUID PRIMARY KEY,
    cuidador_id         UUID NOT NULL REFERENCES usuario(id),
    paciente_id         UUID NOT NULL REFERENCES paciente(id),
    inicio              TIMESTAMPTZ NOT NULL,
    fim                 TIMESTAMPTZ,
    status              VARCHAR(10) NOT NULL DEFAULT 'ABERTO'
        CHECK (status IN ('ABERTO', 'FECHADO')),
    resumo_abertura     TEXT,
    resumo_fechamento   TEXT,
    criado_em           TIMESTAMPTZ NOT NULL,
    atualizado_em       TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_turno_cuidador_id ON turno(cuidador_id);
CREATE INDEX idx_turno_paciente_id ON turno(paciente_id);

-- Garante no máximo um turno ABERTO por paciente ao mesmo tempo
CREATE UNIQUE INDEX ux_turno_aberto_por_paciente
    ON turno(paciente_id)
    WHERE status = 'ABERTO';

CREATE TABLE ocorrencia (
    id              UUID PRIMARY KEY,
    paciente_id     UUID NOT NULL REFERENCES paciente(id),
    turno_id        UUID NOT NULL REFERENCES turno(id),
    tipo            VARCHAR(20) NOT NULL
        CHECK (tipo IN ('CRISE', 'RECUSA_ALIMENTO', 'FEBRE', 'HUMOR', 'QUEDA', 'OUTRO')),
    descricao       TEXT,
    gravidade       VARCHAR(10) NOT NULL
        CHECK (gravidade IN ('BAIXA', 'MEDIA', 'ALTA')),
    foto_url        VARCHAR(255),
    registrado_por  UUID NOT NULL REFERENCES usuario(id),
    criado_em       TIMESTAMPTZ NOT NULL,
    atualizado_em   TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_ocorrencia_paciente_id ON ocorrencia(paciente_id);
CREATE INDEX idx_ocorrencia_turno_id ON ocorrencia(turno_id);

CREATE TABLE notificacao (
    id                      UUID PRIMARY KEY,
    destinatario_id         UUID NOT NULL REFERENCES usuario(id),
    tipo                    VARCHAR(30) NOT NULL
        CHECK (tipo IN ('DOSE_REGISTRADA', 'DOSE_ATRASADA', 'ESTOQUE_BAIXO', 'OCORRENCIA_REGISTRADA', 'TURNO_ABERTO', 'TURNO_FECHADO')),
    titulo                  VARCHAR(150) NOT NULL,
    corpo                   TEXT,
    lida                    BOOLEAN NOT NULL DEFAULT FALSE,
    referencia_entidade     VARCHAR(100),
    criado_em               TIMESTAMPTZ NOT NULL,
    atualizado_em           TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_notificacao_destinatario_id ON notificacao(destinatario_id);
CREATE INDEX idx_notificacao_destinatario_lida ON notificacao(destinatario_id, lida);
