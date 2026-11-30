import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;

public class VentanaExamenJPQL extends JFrame {

    private final DefaultTableModel modeloTabla = new DefaultTableModel(
            new Object[]{"ID", "Campo 1", "Campo 2", "Campo 3"}, 0
    );
    private final JTextArea areaResultados = new JTextArea(12, 50);
    private int paginaActual = 0;
    private final int tamanoPagina = 5;

    public VentanaExamenJPQL() {
        setTitle("Sistema Persistencia JPA/Hibernate");
        setSize(820, 540);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("CRUD", crearPanelCrud());
        tabs.addTab("Consultas JPQL", crearPanelJpql());
        tabs.addTab("Filtro + Orden + Paginación", crearPanelPaginacion());

        add(tabs);
    }

    private JPanel crearPanelCrud() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        JPanel form = new JPanel(new GridLayout(4, 2, 6, 6));

        JTextField txtId = new JTextField();
        JTextField txtCampo1 = new JTextField();
        JTextField txtCampo2 = new JTextField();
        JTextField txtCampo3 = new JTextField();

        form.add(new JLabel("ID:"));
        form.add(txtId);
        form.add(new JLabel("Campo 1:"));
        form.add(txtCampo1);
        form.add(new JLabel("Campo 2:"));
        form.add(txtCampo2);
        form.add(new JLabel("Campo 3:"));
        form.add(txtCampo3);

        JTable tabla = new JTable(modeloTabla);
        JPanel botones = new JPanel(new FlowLayout());

        JButton btnSave = new JButton("Save");
        JButton btnUpdate = new JButton("Update");
        JButton btnDelete = new JButton("Delete");
        JButton btnConsult = new JButton("Consult");

        btnSave.addActionListener(e -> {
            // Llama a tu método persist(...) y refresca la tabla
            modeloTabla.addRow(new Object[]{txtId.getText(), txtCampo1.getText(), txtCampo2.getText(), txtCampo3.getText()});
        });

        btnUpdate.addActionListener(e -> {
            // Llama a tu método merge(...) y refresca la tabla
        });

        btnDelete.addActionListener(e -> {
            // Llama a tu método remove(...) y refresca la tabla
        });

        btnConsult.addActionListener(e -> {
            // Carga registros desde tu repositorio JPQL hacia modeloTabla
        });

        botones.add(btnSave);
        botones.add(btnUpdate);
        botones.add(btnDelete);
        botones.add(btnConsult);

        panel.add(form, BorderLayout.NORTH);
        panel.add(new JScrollPane(tabla), BorderLayout.CENTER);
        panel.add(botones, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel crearPanelJpql() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        JPanel top = new JPanel(new FlowLayout());

        JButton btnQ1 = new JButton("JPQL 1");
        JButton btnQ2 = new JButton("JPQL 2");
        JButton btnQ3 = new JButton("JPQL 3");

        areaResultados.setEditable(false);

        btnQ1.addActionListener(e -> areaResultados.setText("Resultado JPQL 1:\n..."));
        btnQ2.addActionListener(e -> areaResultados.setText("Resultado JPQL 2:\n..."));
        btnQ3.addActionListener(e -> areaResultados.setText("Resultado JPQL 3:\n..."));

        top.add(btnQ1);
        top.add(btnQ2);
        top.add(btnQ3);

        panel.add(top, BorderLayout.NORTH);
        panel.add(new JScrollPane(areaResultados), BorderLayout.CENTER);
        return panel;
    }

    private JPanel crearPanelPaginacion() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        JPanel controles = new JPanel(new FlowLayout());

        JTextField txtFiltro = new JTextField(14);
        JComboBox<String> cmbOrden = new JComboBox<>(new String[]{"ASC", "DESC"});
        JButton btnBuscar = new JButton("Buscar");
        JButton btnPrev = new JButton("Anterior");
        JButton btnNext = new JButton("Siguiente");
        JLabel lblPagina = new JLabel("Página: 1");

        Runnable ejecutarConsulta = () -> {
            int firstResult = paginaActual * tamanoPagina;
            // Llama a tu método: buscarFiltradoOrdenadoPaginado(txtFiltro.getText(), cmbOrden.getSelectedItem().toString(), firstResult, tamanoPagina)
            lblPagina.setText("Página: " + (paginaActual + 1));
            areaResultados.setText("Filtro: " + txtFiltro.getText()
                    + " | Orden: " + cmbOrden.getSelectedItem()
                    + " | Offset: " + firstResult + " | Limit: " + tamanoPagina);
        };

        btnBuscar.addActionListener(e -> {
            paginaActual = 0;
            ejecutarConsulta.run();
        });
        btnPrev.addActionListener(e -> {
            if (paginaActual > 0) {
                paginaActual--;
                ejecutarConsulta.run();
            }
        });
        btnNext.addActionListener(e -> {
            paginaActual++;
            ejecutarConsulta.run();
        });

        controles.add(new JLabel("Filtro:"));
        controles.add(txtFiltro);
        controles.add(new JLabel("Orden:"));
        controles.add(cmbOrden);
        controles.add(btnBuscar);
        controles.add(btnPrev);
        controles.add(btnNext);
        controles.add(lblPagina);

        panel.add(controles, BorderLayout.NORTH);
        panel.add(new JScrollPane(areaResultados), BorderLayout.CENTER);
        return panel;
    }
}