package com.uninter.raiazesdonordeste.usuario.domain.listener;

import com.uninter.raiazesdonordeste.usuario.domain.events.AuditoriaEvent;
import com.uninter.raiazesdonordeste.usuario.domain.service.AuditoriaService;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class AuditoriaEventListener {
    private final AuditoriaService auditoriaService;

    public AuditoriaEventListener(AuditoriaService auditoriaService) {
        this.auditoriaService = auditoriaService;
    }

    @EventListener
    @Transactional
    public void registrar(AuditoriaEvent event) {
        auditoriaService.registrar(event);
    }
}
