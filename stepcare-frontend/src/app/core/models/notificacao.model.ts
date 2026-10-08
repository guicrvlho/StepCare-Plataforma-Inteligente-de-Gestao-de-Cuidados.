export type TipoNotificacao =
  | 'DOSE_REGISTRADA'
  | 'DOSE_ATRASADA'
  | 'ESTOQUE_BAIXO'
  | 'OCORRENCIA_REGISTRADA'
  | 'TURNO_ABERTO'
  | 'TURNO_FECHADO'
  | 'TURNO_NAO_INICIADO'
  | 'SINAL_VITAL_ALERTA'
  | 'SOS'
  | 'CHECKIN_PERDIDO'
  | 'RESUMO_DIA'
  | 'REPOSICAO_SOLICITADA'
  | 'SAIDA_AREA_SEGURA';

export interface Notificacao {
  id: string;
  tipo: TipoNotificacao;
  titulo: string;
  corpo: string | null;
  lida: boolean;
  referenciaEntidade: string | null;
  criadoEm: string;
  /** Status do envio pelo WhatsApp (SIMULADO/ENVIADO/FALHOU) ou null se não foi enviado. */
  whatsapp: string | null;
}

export interface EnvioWhatsapp {
  id: string;
  canal: string;
  destino: string;
  status: string;
  mensagem: string;
  criadoEm: string;
}
