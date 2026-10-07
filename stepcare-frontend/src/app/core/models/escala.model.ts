export interface EscalaTurno {
  id: string;
  cuidadorId: string;
  cuidadorNome: string;
  pacienteId: string;
  pacienteNome: string;
  inicio: string;
  fim: string;
  observacao: string | null;
}

export interface CriarEscalaPayload {
  cuidadorId: string;
  pacienteId: string;
  inicio: string;
  fim: string;
  observacao?: string | null;
  repetirSemanas?: number;
}
