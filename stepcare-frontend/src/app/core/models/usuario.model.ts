export type RolePrincipal = 'RESPONSAVEL' | 'CUIDADOR' | 'PACIENTE' | 'ADMIN_ORG';

export interface Usuario {
  id: string;
  nome: string;
  email: string;
  telefone: string | null;
  rolePrincipal: RolePrincipal;
  familiaId: string | null;
}
