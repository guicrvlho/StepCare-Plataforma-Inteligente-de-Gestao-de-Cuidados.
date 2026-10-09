-- Pedido de reposição de medicamento para farmácia parceira. Hoje o envio é simulado
-- (o app registra o pedido e oferece o link de compra); a integração real entra no canal.
CREATE TABLE pedido_reposicao (
    id              UUID PRIMARY KEY,
    medicamento_id  UUID NOT NULL REFERENCES medicamento(id),
    farmacia        VARCHAR(80) NOT NULL,
    quantidade      INTEGER NOT NULL CHECK (quantidade > 0),
    status          VARCHAR(20) NOT NULL CHECK (status IN ('SOLICITADO', 'RECEBIDO', 'CANCELADO')),
    link_compra     VARCHAR(500),
    protocolo       VARCHAR(40),
    solicitado_por  UUID NOT NULL REFERENCES usuario(id),
    recebido_em     TIMESTAMPTZ,
    criado_em       TIMESTAMPTZ NOT NULL,
    atualizado_em   TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_pedido_reposicao_medicamento_id ON pedido_reposicao(medicamento_id);
