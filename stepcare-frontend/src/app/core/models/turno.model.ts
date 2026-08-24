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
}
