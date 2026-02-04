export interface AuthUser {
  id: number;
  nombre: string | null;
  usuario: string;
  cargo: string | null;
  departamento1: string | null;
  departamento2: string | null;
}

export interface AuthResponse {
  accessToken: string;
  user: AuthUser;
}

export interface LoginPayload {
  username: string;
  password: string;
}
