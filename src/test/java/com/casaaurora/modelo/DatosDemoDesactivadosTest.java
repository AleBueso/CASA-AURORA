package com.casaaurora.modelo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

/**
 * Simula producción (app.datos-demo=false, como en el perfil prod de Render):
 * los datos de ejemplo no se cargan y la base arranca vacía para los datos reales de Ruth.
 */
@SpringBootTest(properties = "app.datos-demo=false")
class DatosDemoDesactivadosTest {

    @Autowired
    private ApplicationContext contexto;

    @PersistenceContext
    private EntityManager em;

    @Test
    void enProduccionNoSeCarganLosDatosDeEjemplo() {
        assertTrue(contexto.getBeansOfType(DatosIniciales.class).isEmpty());

        Long lotes = em.createQuery("select count(l) from Lote l", Long.class).getSingleResult();
        Long pedidos = em.createQuery("select count(p) from Pedido p", Long.class).getSingleResult();

        assertEquals(0, lotes.intValue());
        assertEquals(0, pedidos.intValue());
    }
}