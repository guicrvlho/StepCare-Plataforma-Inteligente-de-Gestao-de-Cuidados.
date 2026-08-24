import { Usuario } from './usuario.model';

export interface Familia {
  id: string;
  nome: string;
  plano: string | null;
  criadoEm: string;
}

export interface OnboardingResponse {
  familia: Familia;
  responsavel: Usuario;
}
