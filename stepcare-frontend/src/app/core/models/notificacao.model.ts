export type TipoNotificacao =
  | 'DOSE_REGISTRADA'
  | 'DOSE_ATRASADA'
  | 'ESTOQUE_BAIXO'
  | 'OCORRENCIA_REGISTRADA'
  | 'TURNO_ABERTO'
  | 'TURNO_FECHADO';

export interface Notificacao {
  id: string;
  tipo: TipoNotificacao;
  titulo: string;
  corpo: string | null;
  lida: boolean;
  referenciaEntidade: string | null;
  criadoEm: string;
}
