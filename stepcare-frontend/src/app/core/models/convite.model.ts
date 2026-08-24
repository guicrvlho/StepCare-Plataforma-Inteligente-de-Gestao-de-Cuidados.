export type StatusConvite = 'PENDENTE' | 'ACEITO' | 'EXPIRADO' | 'CANCELADO';

export interface ConviteCuidador {
  id: string;
  email: string;
  token: string;
  status: StatusConvite;
  expiraEm: string;
}
