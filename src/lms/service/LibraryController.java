package lms.service;

import lms.exception.ItemNotAvailableException;
import lms.model.Book;
import lms.model.DVD;
import lms.model.LibraryItem;
import lms.model.Magazine;
import lms.model.Member;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * MVC Controller mediating between Swing views and the Library domain model.
 * Keeps UI components decoupled from domain construction, parsing, and lookup rules.
 */
public class LibraryController {
    private final Library library;

    /**
     * Constructs a controller wrapping the given Library instance.
     *
     * @param library backing library service
     */
    public LibraryController(Library library) {
        this.library = Objects.requireNonNull(library, "Library cannot be null");
    }

    /**
     * Validates input, creates the requested LibraryItem subtype, and adds it to the library.
     *
     * @param type   item type ("Book", "DVD", or "Magazine")
     * @param id     unique item identifier
     * @param title  item title
     * @param detail author for books, runtime minutes for DVDs, or issue number for magazines
     * @throws IllegalArgumentException if any field is invalid, numeric input is malformed, or ID already exists
     */
    public void addItem(String type, String id, String title, String detail) {
        if (id != null && !id.isBlank() && library.hasItem(id)) {
            throw new IllegalArgumentException("Item ID '" + id.trim() + "' already exists");
        }
        LibraryItem item = buildItem(type, id, title, detail);
        library.addItem(item);
    }

    private LibraryItem buildItem(String type, String id, String title, String detail) {
        if (type == null || type.isBlank()) {
            throw new IllegalArgumentException("Item type cannot be blank");
        }
        return switch (type.trim().toLowerCase(Locale.ROOT)) {
            case "book" -> new Book(id, title, detail);
            case "dvd" -> new DVD(id, title, parseWholeNumber(detail, "Duration must be a whole number"));
            case "magazine" -> new Magazine(id, title, parseWholeNumber(detail, "Issue must be a whole number"));
            default -> throw new IllegalArgumentException("Unknown item type: " + type);
        };
    }

    private int parseWholeNumber(String raw, String errorMessage) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException(errorMessage);
        }
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException ex) {
            // Translate low-level parse error into a domain-friendly validation message
            throw new IllegalArgumentException(errorMessage, ex);
        }
    }

    /**
     * Loans an item to a member.
     *
     * @param itemId   item identifier
     * @param memberId member identifier
     * @throws ItemNotAvailableException if the item is missing, already loaned, or borrow limit is reached
     */
    public void borrow(String itemId, String memberId) throws ItemNotAvailableException {
        library.loanItem(itemId, memberId);
    }

    /**
     * Returns a currently borrowed item back to the library.
     *
     * @param itemId item identifier
     * @throws ItemNotAvailableException if the item is missing or not currently on loan
     */
    public void giveBack(String itemId) throws ItemNotAvailableException {
        library.returnItem(itemId);
    }

    /**
     * Deletes an available item from the catalog.
     *
     * @param itemId item identifier
     * @throws ItemNotAvailableException if item is missing or currently on loan
     */
    public void removeItem(String itemId) throws ItemNotAvailableException {
        library.removeItem(itemId);
    }

    public List<LibraryItem> getItems() {
        return library.getItems();
    }

    public List<Member> getMembers() {
        return library.getMembers();
    }

    /**
     * Searches items by query text; blank queries return all catalog items.
     *
     * @param query search string
     * @return matching items
     */
    public List<LibraryItem> search(String query) {
        if (query == null || query.isBlank()) {
            return library.getItems();
        }
        return library.search(query);
    }

    /**
     * Builds a formatted summary of active loans per member and available item count.
     *
     * @return multi-line loan report text
     */
    public String loanReport() {
        Map<String, Long> loans = library.loansPerMember();
        int availableCount = library.availableItems().size();

        StringBuilder report = new StringBuilder("Items currently on loan:\n");
        if (loans.isEmpty()) {
            report.append("  (none)\n");
        } else {
            loans.forEach((memberName, count) ->
                    report.append("  ").append(memberName).append(": ").append(count).append("\n"));
        }
        report.append("\nAvailable: ").append(availableCount);
        return report.toString();
    }

    /**
     * Returns the titles of all currently borrowed books, sorted alphabetically.
     *
     * @return list of borrowed book titles
     */
    public List<String> borrowedBookTitles() {
        return library.borrowedBookTitles();
    }
}
