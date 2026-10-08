-- Consentimento LGPD (art. 11, I) para o tratamento dos dados de saúde do paciente.
-- TITULAR: o próprio paciente aceitou no app; TITULAR_PRESENCIAL: o paciente concordou e o
-- Responsável registrou; RESPONSAVEL_LEGAL: curador ou pais/responsáveis de criança/adolescente.
CREATE TABLE consentimento (
    id              UUID PRIMARY KEY,
    paciente_id     UUID NOT NULL REFERENCES paciente(id),
    versao_termo    VARCHAR(20) NOT NULL,
    forma           VARCHAR(30) NOT NULL CHECK (forma IN ('TITULAR', 'TITULAR_PRESENCIAL', 'RESPONSAVEL_LEGAL')),
    registrado_por  UUID NOT NULL REFERENCES usuario(id),
    revogado_em     TIMESTAMPTZ,
    criado_em       TIMESTAMPTZ NOT NULL,
    atualizado_em   TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_consentimento_paciente_id ON consentimento(paciente_id);
