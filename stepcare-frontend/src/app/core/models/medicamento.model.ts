export type CategoriaMedicamento = 'CARDIOVASCULAR' | 'DIABETES' | 'DOR_E_SONO' | 'VITAMINAS' | 'CURATIVOS' | 'OUTRO';

export interface Estoque {
  id: string;
  quantidadeAtual: number;
  quantidadeInicial: number;
  quantidadeMinimaAlerta: number;
  unidade: string;
  estoqueBaixo: boolean;
}

export interface Medicamento {
  id: string;
  pacienteId: string;
  nome: string;
  dosagem: string;
  via: string | null;
  categoria: CategoriaMedicamento;
  /** Horários no formato "HH:mm:ss", como o Jackson serializa um LocalTime. */
  horarios: string[];
  exigeFoto: boolean;
  ativo: boolean;
  estoque: Estoque;
}
