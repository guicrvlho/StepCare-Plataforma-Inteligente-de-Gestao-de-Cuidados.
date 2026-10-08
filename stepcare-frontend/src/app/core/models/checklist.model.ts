export interface ChecklistItem {
  id: string;
  descricao: string;
  ordem: number;
}

export interface ChecklistItemDoTurno {
  itemId: string;
  descricao: string;
  feito: boolean;
  feitoEm: string | null;
  feitoPorNome: string | null;
}

/** Rotina sugerida para quem ainda não montou a do paciente. */
export const ROTINA_SUGERIDA = [
  'Banho e higiene',
  'Café da manhã',
  'Almoço',
  'Jantar',
  'Hidratação (água ao longo do dia)',
  'Mudança de posição / caminhada leve',
  'Troca de fralda ou ida ao banheiro',
];
