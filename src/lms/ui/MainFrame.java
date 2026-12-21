package lms.ui;

import lms.model.Book;
import lms.model.DVD;
import lms.model.LibraryItem;
import lms.model.Magazine;
import lms.service.Library;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.Objects;

/**
 * Main application window for the Library Management System Swing UI.
 * Uses BorderLayout at the frame level so the catalog table expands on resize
 * while peripheral panels (heading, form, status bar) keep fixed edges.
 */
public class MainFrame extends JFrame {
    private static final String[] TABLE_COLUMNS = {"ID", "Title", "Type", "Detail", "Status"};

    private final Library library;
    private final DefaultTableModel tableModel;

    /**
     * Constructs the main LMS window bound to the given library service.
     *
     * @param library backing library service containing items and members
     */
    public MainFrame(Library library) {
        super("Library Management System");
        this.library = Objects.requireNonNull(library, "Library cannot be null");
        this.tableModel = createReadOnlyTableModel();

        configureWindow();
        setLayout(new BorderLayout(8, 8));

        add(buildHeaderPanel(), BorderLayout.NORTH);
        add(buildWestFormPanel(), BorderLayout.WEST);
        add(buildCatalogPanel(), BorderLayout.CENTER);
        add(buildSouthBar(), BorderLayout.SOUTH);

        refreshTable();
    }

    private DefaultTableModel createReadOnlyTableModel() {
        return new DefaultTableModel(TABLE_COLUMNS, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                // Catalog rows represent live domain items and should not be edited inline
                return false;
            }
        };
    }

    private void configureWindow() {
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(820, 460);
        setLocationRelativeTo(null); // Center on the primary screen
    }

    private JLabel buildHeaderPanel() {
        JLabel heading = new JLabel("Library Management System", SwingConstants.CENTER);
        heading.setFont(heading.getFont().deriveFont(Font.BOLD, 18f));
        heading.setBorder(BorderFactory.createEmptyBorder(8, 8, 4, 8));
        return heading;
    }

    private JPanel buildWestFormPanel() {
        JPanel formPanel = buildNewItemForm();

        // Placing the form in BorderLayout.NORTH prevents WEST from stretching rows vertically
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 0));
        wrapper.add(formPanel, BorderLayout.NORTH);
        return wrapper;
    }

    private JPanel buildNewItemForm() {
        JPanel formPanel = new JPanel(new GridLayout(0, 2, 6, 8));
        formPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder("New item"),
                BorderFactory.createEmptyBorder(6, 6, 6, 6)
        ));

        JComboBox<String> typeCombo = new JComboBox<>(new String[]{"Book", "DVD", "Magazine"});
        JTextField idField = new JTextField(12);
        JTextField titleField = new JTextField(12);
        JTextField detailField = new JTextField(12);
        JButton addButton = new JButton("Add Item");

        formPanel.add(new JLabel("Type:"));
        formPanel.add(typeCombo);
        formPanel.add(new JLabel("ID:"));
        formPanel.add(idField);
        formPanel.add(new JLabel("Title:"));
        formPanel.add(titleField);
        formPanel.add(new JLabel("Detail:"));
        formPanel.add(detailField);
        formPanel.add(new JLabel()); // Filler cell keeps "Add Item" aligned in the right column
        formPanel.add(addButton);

        return formPanel;
    }

    private JScrollPane buildCatalogPanel() {
        JTable table = new JTable(tableModel);
        table.setFillsViewportHeight(true);
        // JScrollPane provides scrolling and displays the JTable column header
        return new JScrollPane(table);
    }

    /**
     * Clears the table model and reloads one row per item from the backing Library.
     */
    public void refreshTable() {
        tableModel.setRowCount(0);
        for (LibraryItem item : library.getItems()) {
            tableModel.addRow(new Object[]{
                    item.getId(),
                    item.getTitle(),
                    item.getClass().getSimpleName(),
                    formatDetail(item),
                    item.isBorrowed() ? "Borrowed" : "Available"
            });
        }
    }

    private String formatDetail(LibraryItem item) {
        if (item instanceof Book book) {
            return book.getAuthor();
        }
        if (item instanceof DVD dvd) {
            return dvd.getDurationMinutes() + " min";
        }
        if (item instanceof Magazine magazine) {
            return "Issue " + magazine.getIssueNumber();
        }
        return "";
    }

    private JPanel buildSouthBar() {
        JPanel southPanel = new JPanel(new BorderLayout());
        southPanel.setBorder(BorderFactory.createEmptyBorder(0, 4, 6, 6));

        JLabel statusLabel = new JLabel(" Ready");
        southPanel.add(statusLabel, BorderLayout.WEST);

        // FlowLayout(RIGHT) keeps action buttons grouped cleanly on the bottom right
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttonPanel.add(new JButton("Borrow"));
        buttonPanel.add(new JButton("Return"));
        southPanel.add(buttonPanel, BorderLayout.EAST);

        return southPanel;
    }
}
