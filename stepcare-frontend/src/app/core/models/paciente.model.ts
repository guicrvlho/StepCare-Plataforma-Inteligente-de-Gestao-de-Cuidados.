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
}
