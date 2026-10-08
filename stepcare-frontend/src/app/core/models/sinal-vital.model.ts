export type TipoSinalVital =
  | 'PRESSAO_ARTERIAL'
  | 'GLICEMIA'
  | 'TEMPERATURA'
  | 'SATURACAO'
  | 'FREQUENCIA_CARDIACA'
  | 'PESO';

export interface SinalVital {
  id: string;
  tipo: TipoSinalVital;
  rotulo: string;
  unidade: string;
  valor: number;
  valor2: number | null;
  formatado: string;
  medidoEm: string;
  foraDaFaixa: boolean;
  observacao: string | null;
  registradoPorNome: string;
}

export interface RegistrarSinalPayload {
  tipo: TipoSinalVital;
  valor: number;
  valor2?: number | null;
  observacao?: string | null;
}

export const TIPOS_SINAL: { tipo: TipoSinalVital; rotulo: string; unidade: string; icone: string }[] = [
  { tipo: 'PRESSAO_ARTERIAL', rotulo: 'Pressão', unidade: 'mmHg', icone: '♥' },
  { tipo: 'GLICEMIA', rotulo: 'Glicemia', unidade: 'mg/dL', icone: '◆' },
  { tipo: 'TEMPERATURA', rotulo: 'Temperatura', unidade: '°C', icone: '🌡' },
  { tipo: 'SATURACAO', rotulo: 'Saturação', unidade: '%', icone: 'O₂' },
  { tipo: 'FREQUENCIA_CARDIACA', rotulo: 'Freq. cardíaca', unidade: 'bpm', icone: '∿' },
  { tipo: 'PESO', rotulo: 'Peso', unidade: 'kg', icone: '⚖' },
];
