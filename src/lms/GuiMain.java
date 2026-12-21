package lms;

import lms.model.Book;
import lms.model.DVD;
import lms.model.Magazine;
import lms.model.Staff;
import lms.model.Student;
import lms.service.Library;
import lms.service.LibraryController;
import lms.ui.MainFrame;

import javax.swing.SwingUtilities;

/**
 * GUI entry point for the Library Management System.
 * Populates sample catalog items and members, then launches MainFrame on the Swing EDT.
 */
public class GuiMain {
    public static void main(String[] args) {
        Library library = buildSampleLibrary();
        LibraryController controller = new LibraryController(library);

        // Swing components are not thread-safe, so frame creation must run on the EDT
        SwingUtilities.invokeLater(() -> new MainFrame(controller).setVisible(true));
    }

    private static Library buildSampleLibrary() {
        Library library = new Library();

        library.addMember(new Student("S001", "Kasun Perera"));
        library.addMember(new Student("S002", "Nimasha Silva"));
        library.addMember(new Staff("E001", "Dr. Chandana Gamage"));

        library.addItem(new Book("B001", "Clean Code", "Robert C. Martin"));
        library.addItem(new Book("B002", "Refactoring", "Martin Fowler"));
        library.addItem(new DVD("D001", "Introduction to Java", 120));
        library.addItem(new Magazine("G001", "Software Weekly", 42));

        return library;
    }
}
