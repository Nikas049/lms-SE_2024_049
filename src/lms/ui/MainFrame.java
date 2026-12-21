package lms.ui;

import lms.service.Library;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.Objects;

/**
 * Main application window for the Library Management System Swing UI.
 * Uses BorderLayout at the frame level so the catalog table expands on resize
 * while peripheral panels (heading, form, status bar) keep fixed edges.
 */
public class MainFrame extends JFrame {
    private final Library library;

    /**
     * Constructs the main LMS window bound to the given library service.
     *
     * @param library backing library service containing items and members
     */
    public MainFrame(Library library) {
        super("Library Management System");
        this.library = Objects.requireNonNull(library, "Library cannot be null");

        configureWindow();
        setLayout(new BorderLayout(8, 8));

        add(buildHeaderPanel(), BorderLayout.NORTH);
        add(buildSouthBar(), BorderLayout.SOUTH);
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
