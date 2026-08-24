export interface CuidadorPaciente {
  id: string;
  cuidadorId: string;
  cuidadorNome: string;
  pacienteId: string;
  dataInicio: string;
  dataFim: string | null;
  ativo: boolean;
}
