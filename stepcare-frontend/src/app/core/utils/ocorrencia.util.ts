import { GravidadeOcorrencia, TipoOcorrencia } from '../models/ocorrencia.model';

export const TIPO_OCORRENCIA_LABEL: Record<TipoOcorrencia, string> = {
  CRISE: 'Crise',
  RECUSA_ALIMENTO: 'Recusa de alimento',
  FEBRE: 'Febre',
  HUMOR: 'Mudança de humor',
  QUEDA: 'Queda',
  OUTRO: 'Outro',
};

export const GRAVIDADE_COR: Record<GravidadeOcorrencia, string> = {
  ALTA: '#e8546a',
  MEDIA: '#e8a33c',
  BAIXA: '#7f9fe8',
};
