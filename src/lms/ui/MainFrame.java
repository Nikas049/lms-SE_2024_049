package lms.ui;

import lms.exception.ItemNotAvailableException;
import lms.exception.MemberNotFoundException;
import lms.model.Book;
import lms.model.DVD;
import lms.model.LibraryItem;
import lms.model.Magazine;
import lms.model.Member;
import lms.service.LibraryController;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.List;
import java.util.Objects;

/**
 * Main application window (View) for the Library Management System Swing UI.
 * Communicates exclusively through LibraryController to keep UI decoupled from Library internals.
 */
public class MainFrame extends JFrame {
    private static final String[] TABLE_COLUMNS = {"ID", "Title", "Type", "Detail", "Status"};

    private final LibraryController controller;
    private final DefaultTableModel tableModel;
    private final JTable catalogTable;

    private final JComboBox<String> typeCombo = new JComboBox<>(new String[]{"Book", "DVD", "Magazine"});
    private final JTextField idField = new JTextField(12);
    private final JTextField titleField = new JTextField(12);
    private final JTextField detailField = new JTextField(12);

    private final JTextField searchField = new JTextField(20);
    private final JComboBox<String> memberCombo = new JComboBox<>();
    private final JLabel statusLabel = new JLabel(" Ready");

    /**
     * Constructs the main LMS window bound to the given MVC controller.
     *
     * @param controller controller mediating catalog and lending operations
     */
    public MainFrame(LibraryController controller) {
        super("Library Management System");
        this.controller = Objects.requireNonNull(controller, "Controller cannot be null");
        this.tableModel = createReadOnlyTableModel();
        this.catalogTable = createCatalogTable();

        configureWindow();
        setLayout(new BorderLayout(8, 8));

        add(buildHeaderPanel(), BorderLayout.NORTH);
        add(buildWestFormPanel(), BorderLayout.WEST);
        add(new JScrollPane(catalogTable), BorderLayout.CENTER);
        add(buildSouthBar(), BorderLayout.SOUTH);

        populateMembers();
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

    private JTable createCatalogTable() {
        JTable table = new JTable(tableModel);
        table.setFillsViewportHeight(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        return table;
    }

    private void configureWindow() {
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(820, 460);
        setLocationRelativeTo(null); // Center on the primary screen
    }

    private JPanel buildHeaderPanel() {
        JPanel headerPanel = new JPanel(new BorderLayout(0, 4));
        headerPanel.setBorder(BorderFactory.createEmptyBorder(8, 8, 4, 8));

        JLabel heading = new JLabel("Library Management System", SwingConstants.CENTER);
        heading.setFont(heading.getFont().deriveFont(Font.BOLD, 18f));
        headerPanel.add(heading, BorderLayout.NORTH);

        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 0));
        JButton searchButton = new JButton("Search");
        // Pressing Enter in searchField or clicking Search both run the same query handler
        searchField.addActionListener(e -> onSearch());
        searchButton.addActionListener(e -> onSearch());

        searchPanel.add(new JLabel("Search:"));
        searchPanel.add(searchField);
        searchPanel.add(searchButton);
        headerPanel.add(searchPanel, BorderLayout.SOUTH);

        return headerPanel;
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

        JButton addButton = new JButton("Add Item");
        addButton.addActionListener(e -> onAdd());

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

    private void populateMembers() {
        memberCombo.removeAllItems();
        for (Member member : controller.getMembers()) {
            memberCombo.addItem(member.getMemberId() + " - " + member.getName());
        }
    }

    /**
     * Clears the table model and reloads rows matching the current search query.
     */
    public void refreshTable() {
        refreshTable(controller.search(searchField.getText()));
    }

    /**
     * Clears the table model and populates it with the supplied items.
     *
     * @param items items to display in the catalog table
     */
    public void refreshTable(List<LibraryItem> items) {
        tableModel.setRowCount(0);
        for (LibraryItem item : items) {
            tableModel.addRow(new Object[]{
                    item.getId(),
                    item.getTitle(),
                    item.getClass().getSimpleName(),
                    formatDetail(item),
                    formatStatus(item)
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

    private String formatStatus(LibraryItem item) {
        if (item.isBorrowed() && item.getBorrower() != null) {
            return "On loan: " + item.getBorrower().getName();
        }
        return item.isBorrowed() ? "On loan" : "Available";
    }

    private JPanel buildSouthBar() {
        JPanel southPanel = new JPanel(new BorderLayout());
        southPanel.setBorder(BorderFactory.createEmptyBorder(0, 4, 6, 6));

        // CENTER lets Swing ellipsize long status messages instead of overlapping EAST controls
        southPanel.add(statusLabel, BorderLayout.CENTER);

        // FlowLayout(RIGHT) keeps member picker and action buttons grouped on the bottom right
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        JButton borrowButton = new JButton("Borrow");
        JButton returnButton = new JButton("Return");
        JButton deleteButton = new JButton("Delete");
        JButton reportButton = new JButton("Loan Report");
        JButton borrowedBooksButton = new JButton("Borrowed Books");
        borrowButton.addActionListener(e -> onBorrow());
        returnButton.addActionListener(e -> onReturn());
        deleteButton.addActionListener(e -> onDelete());
        reportButton.addActionListener(e -> onLoanReport());
        borrowedBooksButton.addActionListener(e -> onBorrowedBooks());

        buttonPanel.add(memberCombo);
        buttonPanel.add(borrowButton);
        buttonPanel.add(returnButton);
        buttonPanel.add(deleteButton);
        buttonPanel.add(reportButton);
        buttonPanel.add(borrowedBooksButton);
        southPanel.add(buttonPanel, BorderLayout.EAST);

        return southPanel;
    }

    private void onSearch() {
        List<LibraryItem> matches = controller.search(searchField.getText());
        refreshTable(matches);
        String query = searchField.getText().trim();
        statusLabel.setText(query.isEmpty()
                ? " Showing all " + matches.size() + " item(s)"
                : " Search '" + query + "': " + matches.size() + " match(es)");
    }

    private void onLoanReport() {
        JOptionPane.showMessageDialog(this, controller.loanReport(), "Loan Report", JOptionPane.INFORMATION_MESSAGE);
    }

    private void onBorrowedBooks() {
        List<String> titles = controller.borrowedBookTitles();
        String message = titles.isEmpty()
                ? "No books are currently borrowed."
                : "Borrowed books:\n  - " + String.join("\n  - ", titles);
        JOptionPane.showMessageDialog(this, message, "Borrowed Books", JOptionPane.INFORMATION_MESSAGE);
    }

    private void onDelete() {
        String itemId = getSelectedItemId();
        if (itemId == null) {
            return;
        }
        try {
            controller.removeItem(itemId);
            statusLabel.setText(" Deleted " + itemId);
        } catch (ItemNotAvailableException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Delete Failed", JOptionPane.WARNING_MESSAGE);
            statusLabel.setText(" Delete failed: " + ex.getMessage());
        } finally {
            refreshTable();
        }
    }

    private void onAdd() {
        String type = (String) typeCombo.getSelectedItem();
        String id = idField.getText();
        String title = titleField.getText();
        String detail = detailField.getText();

        try {
            controller.addItem(type, id, title, detail);
            clearFormFields();
            refreshTable();
            statusLabel.setText(" Added " + type + ": " + id.trim());
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Invalid Input", JOptionPane.WARNING_MESSAGE);
            statusLabel.setText(" Add failed: " + ex.getMessage());
        }
    }

    private void onBorrow() {
        String itemId = getSelectedItemId();
        if (itemId == null) {
            return;
        }
        String memberId = getSelectedMemberId();
        if (memberId == null) {
            return;
        }

        try {
            controller.borrow(itemId, memberId);
            statusLabel.setText(" Borrowed " + itemId + " to " + memberId);
        } catch (ItemNotAvailableException | MemberNotFoundException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Borrow Failed", JOptionPane.WARNING_MESSAGE);
            statusLabel.setText(" Borrow failed: " + ex.getMessage());
        } finally {
            // Always resync the table with current model state after an attempted loan
            refreshTable();
        }
    }

    private void onReturn() {
        String itemId = getSelectedItemId();
        if (itemId == null) {
            return;
        }

        try {
            controller.giveBack(itemId);
            statusLabel.setText(" Returned " + itemId);
        } catch (ItemNotAvailableException | MemberNotFoundException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Return Failed", JOptionPane.WARNING_MESSAGE);
            statusLabel.setText(" Return failed: " + ex.getMessage());
        } finally {
            refreshTable();
        }
    }

    private void clearFormFields() {
        idField.setText("");
        titleField.setText("");
        detailField.setText("");
        idField.requestFocusInWindow();
    }

    private String getSelectedItemId() {
        int selectedRow = catalogTable.getSelectedRow();
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "Please select an item from the table first.", "No Selection", JOptionPane.INFORMATION_MESSAGE);
            return null;
        }
        return (String) tableModel.getValueAt(selectedRow, 0);
    }

    private String getSelectedMemberId() {
        String selected = (String) memberCombo.getSelectedItem();
        if (selected == null || selected.isBlank()) {
            JOptionPane.showMessageDialog(this, "No member is available to borrow items.", "No Member", JOptionPane.INFORMATION_MESSAGE);
            return null;
        }
        // Member entries follow "<id> - <name>" format
        return selected.split(" - ", 2)[0].trim();
    }
}
