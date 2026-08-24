CREATE TABLE familia (
    id              UUID PRIMARY KEY,
    nome            VARCHAR(150) NOT NULL,
    plano           VARCHAR(50),
    criado_em       TIMESTAMPTZ NOT NULL,
    atualizado_em   TIMESTAMPTZ NOT NULL
);

CREATE TABLE usuario (
    id              UUID PRIMARY KEY,
    familia_id      UUID REFERENCES familia(id),
    nome            VARCHAR(150) NOT NULL,
    email           VARCHAR(180) NOT NULL UNIQUE,
    telefone        VARCHAR(30),
    keycloak_id     VARCHAR(100) UNIQUE,
    role_principal  VARCHAR(20) NOT NULL
        CHECK (role_principal IN ('RESPONSAVEL', 'CUIDADOR', 'PACIENTE', 'ADMIN_ORG')),
    criado_em       TIMESTAMPTZ NOT NULL,
    atualizado_em   TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_usuario_familia_id ON usuario(familia_id);

CREATE TABLE paciente (
    id                      UUID PRIMARY KEY,
    familia_id              UUID NOT NULL REFERENCES familia(id),
    nome                    VARCHAR(150) NOT NULL,
    data_nascimento         DATE NOT NULL,
    modulo_ativo            VARCHAR(10) NOT NULL DEFAULT 'IDOSO'
        CHECK (modulo_ativo IN ('IDOSO', 'TEA', 'AMBOS')),
    foto_url                VARCHAR(255),
    alergias                TEXT,
    fobias                  TEXT,
    contato_emergencia      VARCHAR(150),
    medico_responsavel      VARCHAR(150),
    criado_em               TIMESTAMPTZ NOT NULL,
    atualizado_em           TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_paciente_familia_id ON paciente(familia_id);

CREATE TABLE cuidador_paciente (
    id              UUID PRIMARY KEY,
    cuidador_id     UUID NOT NULL REFERENCES usuario(id),
    paciente_id     UUID NOT NULL REFERENCES paciente(id),
    data_inicio     DATE NOT NULL,
    data_fim        DATE,
    ativo           BOOLEAN NOT NULL DEFAULT TRUE,
    criado_em       TIMESTAMPTZ NOT NULL,
    atualizado_em   TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_cuidador_paciente_cuidador_id ON cuidador_paciente(cuidador_id);
CREATE INDEX idx_cuidador_paciente_paciente_id ON cuidador_paciente(paciente_id);

-- Garante que um cuidador só tenha um vínculo ATIVO por paciente por vez
CREATE UNIQUE INDEX ux_cuidador_paciente_ativo
    ON cuidador_paciente(cuidador_id, paciente_id)
    WHERE ativo = TRUE;
