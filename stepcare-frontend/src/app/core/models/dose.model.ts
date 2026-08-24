export type StatusDose = 'OK' | 'ATRASADO' | 'PULADO';

export interface DoseRegistro {
  id: string;
  medicamentoId: string;
  medicamentoNome: string;
  turnoId: string;
  horarioPrevisto: string;
  horarioAplicado: string | null;
  temFoto: boolean;
  confirmadoPorId: string;
  confirmadoPorNome: string;
  status: StatusDose;
}

export interface DosePendente {
  medicamentoId: string;
  medicamentoNome: string;
  exigeFoto: boolean;
  horarioPrevisto: string;
  atrasada: boolean;
}
