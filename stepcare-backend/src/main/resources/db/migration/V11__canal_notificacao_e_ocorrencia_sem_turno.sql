-- Novos tipos de notificação usados pelos módulos de alerta (plantão não iniciado, sinais vitais,
-- SOS, check-in, resumo do dia, reposição de medicamento e saída da área segura).
ALTER TABLE notificacao DROP CONSTRAINT notificacao_tipo_check;
ALTER TABLE notificacao ADD CONSTRAINT notificacao_tipo_check CHECK (tipo IN (
    'DOSE_REGISTRADA', 'DOSE_ATRASADA', 'ESTOQUE_BAIXO', 'OCORRENCIA_REGISTRADA', 'TURNO_ABERTO', 'TURNO_FECHADO',
    'TURNO_NAO_INICIADO', 'SINAL_VITAL_ALERTA', 'SOS', 'CHECKIN_PERDIDO', 'RESUMO_DIA',
    'REPOSICAO_SOLICITADA', 'SAIDA_AREA_SEGURA'));

-- Envio de notificações por canal externo. Enquanto não houver credenciais da API oficial do
-- WhatsApp Business, os envios ficam com status SIMULADO (mensagem montada e registrada, não enviada).
CREATE TABLE notificacao_envio (
    id              UUID PRIMARY KEY,
    notificacao_id  UUID NOT NULL REFERENCES notificacao(id),
    canal           VARCHAR(20) NOT NULL CHECK (canal IN ('WHATSAPP')),
    destino         VARCHAR(30) NOT NULL,
    status          VARCHAR(20) NOT NULL CHECK (status IN ('SIMULADO', 'ENVIADO', 'FALHOU')),
    mensagem        TEXT NOT NULL,
    criado_em       TIMESTAMPTZ NOT NULL,
    atualizado_em   TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_notificacao_envio_notificacao_id ON notificacao_envio(notificacao_id);

-- Ocorrência sem turno: SOS do paciente e registro feito pelo Responsável ou em autocuidado.
ALTER TABLE ocorrencia ALTER COLUMN turno_id DROP NOT NULL;
ALTER TABLE ocorrencia DROP CONSTRAINT ocorrencia_tipo_check;
ALTER TABLE ocorrencia ADD CONSTRAINT ocorrencia_tipo_check
    CHECK (tipo IN ('CRISE', 'RECUSA_ALIMENTO', 'FEBRE', 'HUMOR', 'QUEDA', 'OUTRO', 'SOS'));
