package com.tramaco;

import com.tramaco.modelo.GuiaRemision;
import com.tramaco.modelo.Paquete;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;
import jakarta.persistence.TypedQuery;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;

public class VentanaTramaco extends JFrame {

    private final EntityManagerFactory emf;

    // Controles CRUD Paquete
    private JTextField txtId;
    private JTextField txtDescripcion;
    private JTextField txtPeso;
    private DefaultTableModel modeloCrud;
    private JTable tablaCrud;

    // Controles Consultas JPQL
    private DefaultTableModel modeloJpql;
    private JLabel lblResumenJpql;

    // Controles Filtro + Orden + Paginación
    private JTextField txtFiltro;
    private JComboBox<String> cmbOrden;
    private DefaultTableModel modeloPaginado;
    private JLabel lblPagina;
    private int paginaActual = 0;
    private final int tamanoPagina = 3;

    public VentanaTramaco() {
        this.emf = Persistence.createEntityManagerFactory("tramacoPU");

        setTitle("TRAMACO - Gestión Logística (JPA / Hibernate)");
        setSize(900, 560);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(new Font("Segoe UI", Font.BOLD, 13));
        tabs.addTab("1. CRUD Paquetes (Productos)", crearPanelCrud());
        tabs.addTab("2. Consultas JPQL", crearPanelJpql());
        tabs.addTab("3. Filtro, Orden y Paginación", crearPanelPaginacion());

        add(tabs);
        cargarTablaCrud();
        ejecutarPaginacion();
    }

    // ==================== PESTAÑA 1: CRUD INTERACTIVO ====================
    private JPanel crearPanelCrud() {
        JPanel principal = new JPanel(new BorderLayout(12, 12));
        principal.setBorder(new EmptyBorder(12, 12, 12, 12));

        // Panel izquierdo: Formulario
        JPanel panelForm = new JPanel(new GridBagLayout());
        panelForm.setBorder(BorderFactory.createTitledBorder("Datos del Paquete / Producto"));
        panelForm.setPreferredSize(new Dimension(310, 0));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.gridx = 0;

        txtId = new JTextField();
        txtId.setEditable(false);
        txtId.setBackground(new Color(235, 235, 235));
        txtDescripcion = new JTextField();
        txtPeso = new JTextField();

        gbc.gridy = 0; panelForm.add(new JLabel("ID (Automático):"), gbc);
        gbc.gridy = 1; panelForm.add(txtId, gbc);
        gbc.gridy = 2; panelForm.add(new JLabel("Descripción del producto:"), gbc);
        gbc.gridy = 3; panelForm.add(txtDescripcion, gbc);
        gbc.gridy = 4; panelForm.add(new JLabel("Peso (Kg):"), gbc);
        gbc.gridy = 5; panelForm.add(txtPeso, gbc);

        JPanel panelBotones = new JPanel(new GridLayout(2, 2, 8, 8));
        JButton btnGuardar = new JButton("Guardar");
        JButton btnActualizar = new JButton("Actualizar");
        JButton btnEliminar = new JButton("Eliminar");
        JButton btnLimpiar = new JButton("Limpiar");

        panelBotones.add(btnGuardar);
        panelBotones.add(btnActualizar);
        panelBotones.add(btnEliminar);
        panelBotones.add(btnLimpiar);

        gbc.gridy = 6;
        gbc.insets = new Insets(16, 6, 6, 6);
        panelForm.add(panelBotones, gbc);

        // Panel derecho: Tabla interactiva
        modeloCrud = new DefaultTableModel(new Object[]{"ID", "Descripción", "Peso (Kg)"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tablaCrud = new JTable(modeloCrud);
        tablaCrud.setRowHeight(24);
        tablaCrud.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        // Al hacer clic en una fila, carga los datos al formulario
        tablaCrud.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int fila = tablaCrud.getSelectedRow();
                if (fila >= 0) {
                    txtId.setText(modeloCrud.getValueAt(fila, 0).toString());
                    txtDescripcion.setText(modeloCrud.getValueAt(fila, 1).toString());
                    txtPeso.setText(modeloCrud.getValueAt(fila, 2).toString());
                }
            }
        });

        // Eventos CRUD reales contra MariaDB
        btnGuardar.addActionListener(e -> guardarPaquete());
        btnActualizar.addActionListener(e -> actualizarPaquete());
        btnEliminar.addActionListener(e -> eliminarPaquete());
        btnLimpiar.addActionListener(e -> limpiarFormulario());

        JScrollPane scrollTabla = new JScrollPane(tablaCrud);
        scrollTabla.setBorder(BorderFactory.createTitledBorder("Registros en Base de Datos (Clic para seleccionar)"));

        principal.add(panelForm, BorderLayout.WEST);
        principal.add(scrollTabla, BorderLayout.CENTER);
        return principal;
    }

    private void guardarPaquete() {
        String desc = txtDescripcion.getText().trim();
        String pesoStr = txtPeso.getText().trim();
        if (desc.isEmpty() || pesoStr.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Completa descripción y peso.", "Aviso", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            double peso = Double.parseDouble(pesoStr);
            EntityManager em = emf.createEntityManager();
            try {
                em.getTransaction().begin();
                Paquete p = new Paquete();
                p.setDescripcion(desc);
                p.setPesoKg(peso);
                em.persist(p);
                em.getTransaction().commit();
            } finally {
                em.close();
            }
            limpiarFormulario();
            cargarTablaCrud();
            JOptionPane.showMessageDialog(this, "Paquete guardado en MariaDB.");
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "El peso debe ser un número válido (ej: 12.5).", "Error", JOptionPane.ERROR_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error al guardar: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void actualizarPaquete() {
        if (txtId.getText().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Selecciona primero un registro de la tabla.", "Aviso", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            Long id = Long.parseLong(txtId.getText());
            String desc = txtDescripcion.getText().trim();
            double peso = Double.parseDouble(txtPeso.getText().trim());

            EntityManager em = emf.createEntityManager();
            try {
                em.getTransaction().begin();
                Paquete p = em.find(Paquete.class, id);
                if (p != null) {
                    p.setDescripcion(desc);
                    p.setPesoKg(peso);
                    em.merge(p);
                }
                em.getTransaction().commit();
            } finally {
                em.close();
            }
            limpiarFormulario();
            cargarTablaCrud();
            JOptionPane.showMessageDialog(this, "Paquete actualizado.");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error al actualizar: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void eliminarPaquete() {
        if (txtId.getText().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Selecciona primero un registro de la tabla.", "Aviso", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            Long id = Long.parseLong(txtId.getText());
            EntityManager em = emf.createEntityManager();
            try {
                em.getTransaction().begin();
                Paquete p = em.find(Paquete.class, id);
                if (p != null) {
                    em.remove(p);
                }
                em.getTransaction().commit();
            } finally {
                em.close();
            }
            limpiarFormulario();
            cargarTablaCrud();
            JOptionPane.showMessageDialog(this, "Paquete eliminado.");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "No se puede eliminar (puede estar asociado a una Guía de Remisión): " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void cargarTablaCrud() {
        modeloCrud.setRowCount(0);
        EntityManager em = emf.createEntityManager();
        try {
            List<Paquete> lista = em.createQuery("SELECT p FROM Paquete p ORDER BY p.id DESC", Paquete.class).getResultList();
            for (Paquete p : lista) {
                modeloCrud.addRow(new Object[]{p.getId(), p.getDescripcion(), p.getPesoKg()});
            }
        } finally {
            em.close();
        }
    }

    private void limpiarFormulario() {
        txtId.setText("");
        txtDescripcion.setText("");
        txtPeso.setText("");
        tablaCrud.clearSelection();
    }

    // ==================== PESTAÑA 2: 3 CONSULTAS JPQL ====================
    private JPanel crearPanelJpql() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(new EmptyBorder(12, 12, 12, 12));

        JPanel barraBotones = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        JButton btnQ1 = new JButton("JPQL 1: Paquetes pesados (> 5 kg)");
        JButton btnQ2 = new JButton("JPQL 2: Guías por Sucursal");
        JButton btnQ3 = new JButton("JPQL 3: Todos los Paquetes ordenados");

        barraBotones.add(btnQ1);
        barraBotones.add(btnQ2);
        barraBotones.add(btnQ3);

        modeloJpql = new DefaultTableModel(new Object[]{"Columna 1", "Columna 2", "Columna 3"}, 0);
        JTable tablaJpql = new JTable(modeloJpql);
        tablaJpql.setRowHeight(24);

        lblResumenJpql = new JLabel("Selecciona una consulta JPQL para ejecutarla.");
        lblResumenJpql.setFont(new Font("Segoe UI", Font.ITALIC, 12));

        // Consulta 1
        btnQ1.addActionListener(e -> {
            modeloJpql.setColumnIdentifiers(new Object[]{"ID Paquete", "Descripción", "Peso (Kg)"});
            modeloJpql.setRowCount(0);
            EntityManager em = emf.createEntityManager();
            try {
                List<Paquete> res = em.createQuery(
                                "SELECT p FROM Paquete p WHERE p.pesoKg > :minPeso ORDER BY p.pesoKg DESC", Paquete.class)
                        .setParameter("minPeso", 5.0)
                        .getResultList();
                for (Paquete p : res) {
                    modeloJpql.addRow(new Object[]{p.getId(), p.getDescripcion(), p.getPesoKg()});
                }
                lblResumenJpql.setText("JPQL 1 ejecutada -> Paquetes con peso > 5 kg encontrados: " + res.size());
            } finally {
                em.close();
            }
        });

        // Consulta 2
        btnQ2.addActionListener(e -> {
            modeloJpql.setColumnIdentifiers(new Object[]{"ID Guía", "Número Guía", "Fecha"});
            modeloJpql.setRowCount(0);
            EntityManager em = emf.createEntityManager();
            try {
                List<GuiaRemision> res = em.createQuery(
                                "SELECT g FROM GuiaRemision g JOIN g.sucursal s ORDER BY g.fecha DESC", GuiaRemision.class)
                        .getResultList();
                for (GuiaRemision g : res) {
                    modeloJpql.addRow(new Object[]{g.getId(), g.getNumeroGuia(), g.getFecha()});
                }
                lblResumenJpql.setText("JPQL 2 ejecutada -> Guías de remisión con JOIN a Sucursal: " + res.size());
            } finally {
                em.close();
            }
        });

        // Consulta 3
        btnQ3.addActionListener(e -> {
            modeloJpql.setColumnIdentifiers(new Object[]{"ID", "Descripción", "Peso (Kg)"});
            modeloJpql.setRowCount(0);
            EntityManager em = emf.createEntityManager();
            try {
                List<Paquete> res = em.createQuery(
                                "SELECT p FROM Paquete p ORDER BY p.descripcion ASC", Paquete.class)
                        .getResultList();
                for (Paquete p : res) {
                    modeloJpql.addRow(new Object[]{p.getId(), p.getDescripcion(), p.getPesoKg()});
                }
                lblResumenJpql.setText("JPQL 3 ejecutada -> Total paquetes ordenados alfabéticamente: " + res.size());
            } finally {
                em.close();
            }
        });

        panel.add(barraBotones, BorderLayout.NORTH);
        panel.add(new JScrollPane(tablaJpql), BorderLayout.CENTER);
        panel.add(lblResumenJpql, BorderLayout.SOUTH);
        return panel;
    }

    // ==================== PESTAÑA 3: FILTRO + ORDEN + PAGINACIÓN ====================
    private JPanel crearPanelPaginacion() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(new EmptyBorder(12, 12, 12, 12));

        JPanel barraTop = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        txtFiltro = new JTextField(15);
        cmbOrden = new JComboBox<>(new String[]{"Peso ASC", "Peso DESC", "Descripción ASC"});
        JButton btnBuscar = new JButton("Filtrar y Ordenar");
        JButton btnAnterior = new JButton("<< Anterior");
        JButton btnSiguiente = new JButton("Siguiente >>");
        lblPagina = new JLabel("Página: 1");

        barraTop.add(new JLabel("Filtro descripción:"));
        barraTop.add(txtFiltro);
        barraTop.add(new JLabel("Orden:"));
        barraTop.add(cmbOrden);
        barraTop.add(btnBuscar);
        barraTop.add(btnAnterior);
        barraTop.add(btnSiguiente);
        barraTop.add(lblPagina);

        modeloPaginado = new DefaultTableModel(new Object[]{"ID", "Descripción", "Peso (Kg)"}, 0);
        JTable tablaPaginada = new JTable(modeloPaginado);
        tablaPaginada.setRowHeight(24);

        btnBuscar.addActionListener(e -> {
            paginaActual = 0;
            ejecutarPaginacion();
        });
        btnAnterior.addActionListener(e -> {
            if (paginaActual > 0) {
                paginaActual--;
                ejecutarPaginacion();
            }
        });
        btnSiguiente.addActionListener(e -> {
            paginaActual++;
            ejecutarPaginacion();
        });

        panel.add(barraTop, BorderLayout.NORTH);
        panel.add(new JScrollPane(tablaPaginada), BorderLayout.CENTER);
        return panel;
    }

    private void ejecutarPaginacion() {
        modeloPaginado.setRowCount(0);
        String filtro = txtFiltro.getText().trim();
        String seleccionOrden = (String) cmbOrden.getSelectedItem();

        String orderBy;
        if ("Peso DESC".equals(seleccionOrden)) {
            orderBy = "p.pesoKg DESC";
        } else if ("Descripción ASC".equals(seleccionOrden)) {
            orderBy = "p.descripcion ASC";
        } else {
            orderBy = "p.pesoKg ASC";
        }

        String jpql = "SELECT p FROM Paquete p WHERE LOWER(p.descripcion) LIKE :filtro ORDER BY " + orderBy;

        EntityManager em = emf.createEntityManager();
        try {
            TypedQuery<Paquete> query = em.createQuery(jpql, Paquete.class);
            query.setParameter("filtro", "%" + filtro.toLowerCase() + "%");
            query.setFirstResult(paginaActual * tamanoPagina);
            query.setMaxResults(tamanoPagina);

            List<Paquete> resultados = query.getResultList();
            for (Paquete p : resultados) {
                modeloPaginado.addRow(new Object[]{p.getId(), p.getDescripcion(), p.getPesoKg()});
            }
            lblPagina.setText("Página: " + (paginaActual + 1) + " (Mostrando máx. " + tamanoPagina + ")");
        } finally {
            em.close();
        }
    }

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
        }
        SwingUtilities.invokeLater(() -> new VentanaTramaco().setVisible(true));
    }
}