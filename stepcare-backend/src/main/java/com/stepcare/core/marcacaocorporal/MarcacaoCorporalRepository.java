package com.stepcare.core.marcacaocorporal;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface MarcacaoCorporalRepository extends JpaRepository<MarcacaoCorporal, UUID> {

    List<MarcacaoCorporal> findByPacienteIdOrderByCriadoEmDesc(UUID pacienteId);
}
