package com.ojodchakra.agricultor.comunicado;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ComunicadoRepository extends JpaRepository<Comunicado, String> {

    List<Comunicado> findAllByActivoTrueOrderByCreadoDesc();
}
