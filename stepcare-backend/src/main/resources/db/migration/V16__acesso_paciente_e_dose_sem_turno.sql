-- Login próprio do paciente (App do Paciente): liga o usuário PACIENTE ao registro de paciente
-- que ele representa. Nulo enquanto o Responsável não criar esse acesso.
ALTER TABLE paciente ADD COLUMN usuario_id UUID UNIQUE REFERENCES usuario(id);

-- Dose confirmada pelo próprio paciente ou pelo Responsável, fora de um turno de cuidador.
ALTER TABLE dose_registro ALTER COLUMN turno_id DROP NOT NULL;
