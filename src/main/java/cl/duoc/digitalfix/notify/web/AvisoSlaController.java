package cl.duoc.digitalfix.notify.web;

import cl.duoc.digitalfix.notify.service.AvisoSlaService;
import cl.duoc.digitalfix.notify.web.dto.AvisoSlaDto;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** GET /api/avisos/sla: avisos al supervisor por alertas de SLA, filtrados por empresa. */
@RestController
@RequestMapping("/api/avisos/sla")
public class AvisoSlaController {

    private final AvisoSlaService avisos;

    public AvisoSlaController(AvisoSlaService avisos) {
        this.avisos = avisos;
    }

    @GetMapping
    public List<AvisoSlaDto> recientes(@RequestHeader(value = AvisoController.EMPRESA, required = false) Long empresaId) {
        return avisos.recientes(empresaId);
    }
}
