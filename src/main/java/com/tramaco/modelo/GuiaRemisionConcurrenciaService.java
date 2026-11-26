package com.tramaco.servicio;

import com.tramaco.modelo.Conductor;
import com.tramaco.modelo.GuiaRemision;
import com.tramaco.modelo.Paquete;
import jakarta.persistence.*;

public class GuiaRemisionConcurrenciaService {

    private final EntityManagerFactory emf;

    public GuiaRemisionConcurrenciaService(EntityManagerFactory emf) {
        this.emf = emf;
    }

    // Bloqueo optimista: actualiza fecha o numeroGuia con reintento ante conflicto de version
    public boolean actualizarFechaGuia(Long guiaId, String nuevaFecha, int maxReintentos) {
        int intento = 0;

        while (intento < maxReintentos) {
            EntityManager em = emf.createEntityManager();
            EntityTransaction tx = em.getTransaction();

            try {
                tx.begin();
                GuiaRemision guia = em.find(GuiaRemision.class, guiaId);
                if (guia == null) {
                    tx.rollback();
                    return false;
                }

                guia.setFecha(nuevaFecha);
                tx.commit();
                return true;

            } catch (OptimisticLockException ex) {
                if (tx.isActive()) {
                    tx.rollback();
                }
                intento++;
            } catch (RuntimeException ex) {
                if (tx.isActive()) {
                    tx.rollback();
                }
                throw ex;
            } finally {
                em.close();
            }
        }
        return false;
    }

    // Bloqueo pesimista: bloquea guia_remision y paquete para asignar paquete de forma segura
    public boolean asignarPaqueteYConductor(Long guiaId, Long paqueteId, Long conductorId) {
        EntityManager em = emf.createEntityManager();
        EntityTransaction tx = em.getTransaction();

        try {
            tx.begin();

            GuiaRemision guia = em.find(
                    GuiaRemision.class,
                    guiaId,
                    LockModeType.PESSIMISTIC_WRITE
            );
            Paquete paquete = em.find(
                    Paquete.class,
                    paqueteId,
                    LockModeType.PESSIMISTIC_WRITE
            );
            Conductor conductor = (conductorId != null)
                    ? em.find(Conductor.class, conductorId, LockModeType.PESSIMISTIC_WRITE)
                    : null;

            if (guia == null || paquete == null || (conductorId != null && conductor == null)) {
                tx.rollback();
                return false;
            }

            guia.setPaquete(paquete);
            if (conductor != null) {
                guia.setConductor(conductor);
            }

            tx.commit();
            return true;

        } catch (PersistenceException ex) {
            if (tx.isActive()) {
                tx.rollback();
            }
            throw ex;
        } finally {
            em.close();
        }
    }
}