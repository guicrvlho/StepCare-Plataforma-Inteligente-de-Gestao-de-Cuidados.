export type StatusTurno = 'ABERTO' | 'FECHADO';

export interface Turno {
  id: string;
  cuidadorId: string;
  cuidadorNome: string;
  pacienteId: string;
  inicio: string;
  fim: string | null;
  status: StatusTurno;
  resumoAbertura: string | null;
  resumoFechamento: string | null;
  passagemFeito: string | null;
  passagemPendencias: string | null;
  passagemRecado: string | null;
}

export interface PassagemPlantao {
  feito?: string | null;
  pendencias?: string | null;
  recado?: string | null;
}
