export type ModuloAtivo = 'IDOSO' | 'TEA' | 'AMBOS';

export interface Paciente {
  id: string;
  familiaId: string;
  nome: string;
  dataNascimento: string;
  moduloAtivo: ModuloAtivo;
  fotoUrl: string | null;
  alergias: string | null;
  fobias: string | null;
  contatoEmergencia: string | null;
  medicoResponsavel: string | null;
  /** E-mail do login próprio do paciente (App do Paciente), ou null. */
  acessoEmail: string | null;
}

export interface CheckinStatus {
  ativo: boolean;
  horario: string | null;
  toleranciaMin: number;
  respondidoHoje: boolean;
  respondidoEm: string | null;
  /** Já passou do horário de hoje e ainda não respondeu. */
  pendente: boolean;
}
