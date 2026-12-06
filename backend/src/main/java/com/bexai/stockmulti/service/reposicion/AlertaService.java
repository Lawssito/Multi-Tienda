package com.bexai.stockmulti.service.reposicion;

import com.bexai.stockmulti.dto.reposicion.AlertaRevisadaDto;
import com.bexai.stockmulti.dto.reposicion.AlertaRevisadaRequest;
import com.bexai.stockmulti.model.reposicion.AlertaRevisada;
import com.bexai.stockmulti.repository.reposicion.AlertaRevisadaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

/** Marcas de "revisada" que gerencia pone sobre las alertas. */
@Service
@RequiredArgsConstructor
public class AlertaService {

    private final AlertaRevisadaRepository repository;

    public List<AlertaRevisadaDto> revisadas() {
        return repository.findAll().stream().map(AlertaRevisadaDto::from).toList();
    }

    @Transactional
    public AlertaRevisadaDto marcar(AlertaRevisadaRequest req) {
        AlertaRevisada a = new AlertaRevisada(req.clave().trim(), Instant.now(),
                req.nota() == null ? "" : req.nota().trim());
        return AlertaRevisadaDto.from(repository.save(a));
    }

    @Transactional
    public void desmarcar(String clave) {
        repository.deleteById(clave);
    }
}
