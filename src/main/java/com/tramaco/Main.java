package com.tramaco;

import com.tramaco.modelo.Cliente;
import com.tramaco.modelo.Conductor;
import com.tramaco.modelo.GuiaRemision;
import com.tramaco.modelo.Paquete;
import com.tramaco.modelo.Sucursal;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.LockModeType;
import jakarta.persistence.OptimisticLockException;
import jakarta.persistence.Persistence;
import java.util.List;

public class Main {

    public static void main(String[] args) {
        System.out.println("Iniciando prueba de conexion con JPA y Hibernate...");
        EntityManagerFactory emf = null;

        try {
            emf = Persistence.createEntityManagerFactory("tramacoPU");
            System.out.println("Conexion exitosa! EntityManagerFactory creado.");

            // --- 0. CARGA INICIAL DE DATOS DE PRUEBA (SI LA BD ESTA VACIA) ---
            seedDatosPrueba(emf);

            // --- 1. CONSULTAS JPQL DE LECTURA (tu base actual) ---
            ejecutarConsultasLectura(emf);

            // --- 2. PRUEBA DE BLOQUEO OPTIMISTA (@Version) EN GuiaRemision ---
            probarBloqueoOptimistaGuia(emf, 1L, "2026-11-26");

            // --- 3. PRUEBA DE BLOQUEO PESIMISTA (PESSIMISTIC_WRITE) EN Paquete ---
            probarBloqueoPesimistaPaquete(emf, 1L, 12.5);

        } catch (Exception e) {
            System.err.println("Error en la ejecucion:");
            e.printStackTrace();
        } finally {
            if (emf != null && emf.isOpen()) {
                emf.close();
            }
        }
    }

    private static void seedDatosPrueba(EntityManagerFactory emf) {
        EntityManager em = emf.createEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            Long totalGuias = em.createQuery("SELECT COUNT(g) FROM GuiaRemision g", Long.class)
                    .getSingleResult();
            if (totalGuias > 0) {
                return;
            }

            tx.begin();

            Sucursal sucursal = new Sucursal();
            sucursal.setNombre("Matriz Quito");
            sucursal.setCiudad("Quito");
            em.persist(sucursal);

            Cliente cliente = new Cliente();
            cliente.setNombre("Distribuidora Andes");
            cliente.setDireccion("Av. Amazonas y Naciones Unidas");
            em.persist(cliente);

            Conductor conductor = new Conductor();
            conductor.setNombre("Carlos Mendez");
            conductor.setLicencia("1712345678");
            em.persist(conductor);

            Paquete paquete = new Paquete();
            paquete.setDescripcion("Caja de repuestos");
            paquete.setPesoKg(8.5);
            em.persist(paquete);

            GuiaRemision guia = new GuiaRemision();
            guia.setNumeroGuia("GUI-0001");
            guia.setFecha("2026-11-25");
            guia.setSucursal(sucursal);
            guia.setCliente(cliente);
            guia.setConductor(conductor);
            guia.setPaquete(paquete);
            em.persist(guia);

            tx.commit();
            System.out.println("Datos de prueba insertados correctamente.");
        } catch (Exception e) {
            if (tx.isActive()) {
                tx.rollback();
            }
            throw e;
        } finally {
            em.close();
        }
    }

    private static void ejecutarConsultasLectura(EntityManagerFactory emf) {
        EntityManager em = emf.createEntityManager();
        try {
            System.out.println("\n--- 1. CONSULTA JPQL CON FILTRO Y ORDENAMIENTO ---");
            String jpql1 = "SELECT g FROM GuiaRemision g WHERE g.sucursal.nombre = :nombreSucursal ORDER BY g.fecha DESC";
            List<GuiaRemision> guiasSucursal = em.createQuery(jpql1, GuiaRemision.class)
                    .setParameter("nombreSucursal", "Matriz Quito")
                    .getResultList();
            System.out.println("Guias encontradas: " + guiasSucursal.size());

            System.out.println("\n--- 2. CONSULTA JPQL CON PAGINACION ---");
            String jpql2 = "SELECT c FROM Cliente c ORDER BY c.nombre ASC";
            List<Cliente> clientesPaginados = em.createQuery(jpql2, Cliente.class)
                    .setFirstResult(0)
                    .setMaxResults(5)
                    .getResultList();
            System.out.println("Clientes en esta pagina: " + clientesPaginados.size());

            System.out.println("\n--- 3. CONSULTA JPQL DE PAQUETES CON FILTRO DE PESO ---");
            String jpql3 = "SELECT p FROM Paquete p WHERE p.pesoKg > :pesoMinimo ORDER BY p.pesoKg ASC";
            List<Paquete> paquetesPesados = em.createQuery(jpql3, Paquete.class)
                    .setParameter("pesoMinimo", 5.0)
                    .getResultList();
            System.out.println("Paquetes pesados encontrados: " + paquetesPesados.size());
        } finally {
            em.close();
        }
    }

    // Simula dos hilos intentando actualizar la fecha de la misma GuiaRemision
    private static void probarBloqueoOptimistaGuia(EntityManagerFactory emf, Long guiaId, String nuevaFecha)
            throws InterruptedException {
        System.out.println("\n--- 4. PRUEBA BLOQUEO OPTIMISTA EN GuiaRemision (ID=" + guiaId + ") ---");

        Runnable tareaOperador = () -> {
            String hilo = Thread.currentThread().getName();
            int reintentos = 3;

            for (int intento = 1; intento <= reintentos; intento++) {
                EntityManager em = emf.createEntityManager();
                EntityTransaction tx = em.getTransaction();
                try {
                    tx.begin();
                    GuiaRemision guia = em.find(GuiaRemision.class, guiaId);
                    if (guia == null) {
                        System.out.println(hilo + ": Guia no encontrada.");
                        tx.rollback();
                        return;
                    }

                    // Pausa breve para forzar que ambos hilos lean la misma version
                    Thread.sleep(150);

                    guia.setFecha(nuevaFecha + " (" + hilo + ")");
                    tx.commit();
                    System.out.println(hilo + ": Commit exitoso en intento " + intento + ".");
                    return;

                } catch (OptimisticLockException ex) {
                    if (tx.isActive()) {
                        tx.rollback();
                    }
                    System.out.println(hilo + ": Conflicto de version en intento " + intento + ", reintentando...");
                } catch (Exception ex) {
                    if (tx.isActive()) {
                        tx.rollback();
                    }
                    ex.printStackTrace();
                    return;
                } finally {
                    em.close();
                }
            }
            System.out.println(hilo + ": No se pudo completar tras " + reintentos + " reintentos.");
        };

        Thread t1 = new Thread(tareaOperador, "Operador-A");
        Thread t2 = new Thread(tareaOperador, "Operador-B");
        t1.start();
        t2.start();
        t1.join();
        t2.join();
    }

    // Simula dos hilos modificando el peso del mismo Paquete con bloqueo pesimista
    private static void probarBloqueoPesimistaPaquete(EntityManagerFactory emf, Long paqueteId, double nuevoPeso)
            throws InterruptedException {
        System.out.println("\n--- 5. PRUEBA BLOQUEO PESIMISTA EN Paquete (ID=" + paqueteId + ") ---");

        Runnable tareaBodega = () -> {
            String hilo = Thread.currentThread().getName();
            EntityManager em = emf.createEntityManager();
            EntityTransaction tx = em.getTransaction();
            try {
                tx.begin();
                System.out.println(hilo + ": Solicitando bloqueo PESSIMISTIC_WRITE...");
                Paquete paquete = em.find(Paquete.class, paqueteId, LockModeType.PESSIMISTIC_WRITE);
                if (paquete == null) {
                    System.out.println(hilo + ": Paquete no encontrado.");
                    tx.rollback();
                    return;
                }

                System.out.println(hilo + ": Bloqueo obtenido, actualizando peso...");
                Thread.sleep(200);
                paquete.setPesoKg(nuevoPeso);
                tx.commit();
                System.out.println(hilo + ": Transaccion confirmada.");

            } catch (Exception ex) {
                if (tx.isActive()) {
                    tx.rollback();
                }
                System.out.println(hilo + ": Error o timeout en bloqueo -> " + ex.getMessage());
            } finally {
                em.close();
            }
        };

        Thread t1 = new Thread(tareaBodega, "Bodega-1");
        Thread t2 = new Thread(tareaBodega, "Bodega-2");
        t1.start();
        t2.start();
        t1.join();
        t2.join();
    }
}
