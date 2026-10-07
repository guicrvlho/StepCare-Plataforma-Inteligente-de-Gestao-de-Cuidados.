export type TipoOcorrencia = 'CRISE' | 'RECUSA_ALIMENTO' | 'FEBRE' | 'HUMOR' | 'QUEDA' | 'OUTRO';
export type GravidadeOcorrencia = 'BAIXA' | 'MEDIA' | 'ALTA';

export interface Ocorrencia {
  id: string;
  pacienteId: string;
  turnoId: string;
  tipo: TipoOcorrencia;
  descricao: string | null;
  gravidade: GravidadeOcorrencia;
  temFoto: boolean;
  registradoPorId: string;
  registradoPorNome: string;
  criadoEm: string;
  posicaoX: number | null;
  posicaoY: number | null;
}
