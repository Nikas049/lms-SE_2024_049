package lms.service;

import lms.contract.Reservable;
import lms.exception.DataAccessException;
import lms.exception.ItemNotAvailableException;
import lms.exception.MemberNotFoundException;
import lms.model.Book;
import lms.model.DVD;
import lms.model.LibraryItem;
import lms.model.Magazine;
import lms.model.Member;

import java.sql.SQLException;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Collectors;

/**
 * Service orchestrating Library inventory, lending workflows, and custom exception routing.
 * Stores items and members in generic Repository instances.
 */
public class Library {
    private final Repository<LibraryItem> items = new Repository<>(LibraryItem::getId);
    private final Repository<Member> members = new Repository<>(Member::getMemberId);

    public void addItem(LibraryItem item) {
        items.add(item);
    }

    public void addItem(Book book) {
        items.add(book);
    }

    public void addItem(DVD dvd) {
        items.add(dvd);
    }

    public void addItem(Magazine mag) {
        items.add(mag);
    }

    public void addMember(Member member) {
        members.add(member);
    }

    /**
     * Checks whether an item with the given ID exists in the catalog.
     *
     * @param id item identifier to check
     * @return true if a matching item is present, false otherwise
     */
    public boolean hasItem(String id) {
        return items.exists(id);
    }

    /**
     * Looks up an item by its ID.
     * Throws checked ItemNotAvailableException if no matching item exists.
     *
     * @param id the item ID
     * @return the LibraryItem instance
     * @throws ItemNotAvailableException if item does not exist
     */
    public LibraryItem findItem(String id) throws ItemNotAvailableException {
        if (id == null || id.isBlank()) {
            throw new ItemNotAvailableException("Item ID cannot be null or blank.");
        }
        return items.findById(id)
                .orElseThrow(() -> new ItemNotAvailableException(
                        "Item with ID '" + id + "' does not exist in the library catalog."));
    }

    /**
     * Looks up a member by identifier.
     * Throws unchecked MemberNotFoundException if not found, storing the offending memberId.
     *
     * @param memberId unique member ID
     * @return registered Member
     * @throws MemberNotFoundException if member is not registered
     */
    public Member findMember(String memberId) throws MemberNotFoundException {
        if (memberId == null || memberId.isBlank()) {
            throw new MemberNotFoundException(memberId, "Member ID cannot be null or blank.");
        }
        return members.findById(memberId)
                .orElseThrow(() -> new MemberNotFoundException(memberId));
    }

    /**
     * Loans an item to a member using checked exception control flow.
     *
     * @param itemId   item identifier
     * @param memberId member identifier
     * @throws ItemNotAvailableException if item not found, already loaned, or limit exceeded
     * @throws MemberNotFoundException   if member does not exist
     */
    public void loanItem(String itemId, String memberId) throws ItemNotAvailableException {
        Member member = findMember(memberId); // May throw MemberNotFoundException (Unchecked)
        LibraryItem item = findItem(itemId);  // May throw ItemNotAvailableException (Checked)
        item.loan(member);                    // May throw ItemNotAvailableException (Checked)
    }

    /**
     * Returns an item and clears state.
     *
     * @param itemId item identifier
     * @throws ItemNotAvailableException if item not found or was not loaned out
     */
    public void returnItem(String itemId) throws ItemNotAvailableException {
        LibraryItem item = findItem(itemId);  // May throw ItemNotAvailableException (Checked)
        item.returnItem();                   // May throw ItemNotAvailableException (Checked)
    }

    /**
     * Removes an item from the catalog, refusing if it is currently on loan.
     *
     * @param itemId item identifier
     * @throws ItemNotAvailableException if item does not exist or is currently borrowed
     */
    public void removeItem(String itemId) throws ItemNotAvailableException {
        LibraryItem item = findItem(itemId);
        if (item.isBorrowed()) {
            throw new ItemNotAvailableException(
                    "Cannot delete \"" + item.getTitle() + "\" (ID: " + item.getId() + ") while it is on loan.");
        }
        items.remove(itemId);
    }

    /**
     * Reserves an item for a member.
     *
     * @param itemId   item identifier
     * @param memberId member identifier
     * @throws ItemNotAvailableException if item does not exist or does not support reservations
     */
    public void reserveItem(String itemId, String memberId) throws ItemNotAvailableException {
        Member member = findMember(memberId);
        LibraryItem item = findItem(itemId);
        if (item instanceof Reservable reservable) {
            reservable.reserve(member);
        } else {
            throw new ItemNotAvailableException("Item \"" + item.getTitle() + "\" (" +
                    item.getClass().getSimpleName() + ") does not support reservations.");
        }
    }

    /**
     * Cancels a reservation hold.
     *
     * @param itemId item identifier
     * @throws ItemNotAvailableException if item not found or not reservable
     */
    public void cancelReservation(String itemId) throws ItemNotAvailableException {
        LibraryItem item = findItem(itemId);
        if (item instanceof Reservable reservable) {
            reservable.cancelReservation();
        } else {
            throw new ItemNotAvailableException("Item \"" + item.getTitle() + "\" is not a reservable asset.");
        }
    }

    /**
     * Simulates underlying persistence layer failure, converting checked low-level exceptions
     * into a structured unchecked DataAccessException.
     *
     * @throws DataAccessException always thrown to test fault tolerance
     */
    public void simulateDatabaseFailure() {
        try {
            // Simulate SQL connection failure
            throw new SQLException("SQLState 08001: Connection refused at host: 192.168.1.50:3306 (DB_TIMEOUT)");
        } catch (SQLException ex) {
            throw new DataAccessException("Data layer failure: Unable to commit transaction to primary catalog store.", ex);
        }
    }

    /**
     * Searches catalog items by case-insensitive substring match on ID, title, or Book author.
     *
     * @param text search query (blank returns all items)
     * @return matching items
     */
    public List<LibraryItem> search(String text) {
        if (text == null || text.isBlank()) {
            return items.findAll();
        }
        String query = text.trim().toLowerCase(Locale.ROOT);
        return items.search(item -> matchesSearchQuery(item, query));
    }

    private boolean matchesSearchQuery(LibraryItem item, String query) {
        if (item.getId().toLowerCase(Locale.ROOT).contains(query)
                || item.getTitle().toLowerCase(Locale.ROOT).contains(query)) {
            return true;
        }
        return item instanceof Book book
                && book.getAuthor().toLowerCase(Locale.ROOT).contains(query);
    }

    /**
     * Counts currently borrowed items grouped by borrower name in alphabetical order.
     *
     * @return sorted map of member name to active loan count
     */
    public Map<String, Long> loansPerMember() {
        return items.findAll().stream()
                .filter(item -> item.isBorrowed() && item.getBorrower() != null)
                .collect(Collectors.groupingBy(
                        item -> item.getBorrower().getName(),
                        TreeMap::new,
                        Collectors.counting()
                ));
    }

    /**
     * Returns all available (not borrowed) items sorted alphabetically by title.
     *
     * @return sorted list of available items
     */
    public List<LibraryItem> availableItems() {
        return items.findAll().stream()
                .filter(item -> !item.isBorrowed())
                .sorted(Comparator.comparing(LibraryItem::getTitle, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    /**
     * Returns the titles of all currently borrowed books, sorted alphabetically.
     *
     * @return sorted list of borrowed book titles
     */
    public List<String> borrowedBookTitles() {
        return items.findAll().stream()
                .filter(LibraryItem::isBorrowed)
                .filter(Book.class::isInstance)
                .map(LibraryItem::getTitle)
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .toList();
    }

    /**
     * Finds the most frequently borrowed title among currently loaned items.
     *
     * @return Optional containing the top title, or empty if no items are currently borrowed
     */
    public Optional<String> mostPopularTitle() {
        Map<String, Long> counts = items.findAll().stream()
                .filter(LibraryItem::isBorrowed)
                .collect(Collectors.groupingBy(LibraryItem::getTitle, Collectors.counting()));
        return counts.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey);
    }

    /**
     * Returns all unique book authors in alphabetical order.
     *
     * @return sorted Set of unique author names
     */
    public Set<String> uniqueAuthors() {
        return items.findAll().stream()
                .filter(Book.class::isInstance)
                .map(Book.class::cast)
                .map(Book::getAuthor)
                .collect(Collectors.toCollection(TreeSet::new));
    }

    /**
     * Ranks members by activity (borrowedCount descending).
     * Sorts a copy from Repository to avoid altering repository order.
     *
     * @return sorted list of members
     */
    public List<Member> getMembersSortedByActivity() {
        List<Member> copy = members.findAll();
        Collections.sort(copy);
        return copy;
    }

    public void printAllLateFees(int daysLate) {
        System.out.println("\n--- Late Fee Breakdown for " + daysLate + " Overdue Days ---");
        for (LibraryItem item : items.findAll()) {
            double fee = item.calculateLateFee(daysLate);
            System.out.printf("  [%-4s] %-25s (%-8s) -> Fee: Rs. %-7.2f%n",
                    item.getId(), "\"" + item.getTitle() + "\"", item.getClass().getSimpleName(), fee);
        }
    }

    public void displayCatalog() {
        List<LibraryItem> allItems = items.findAll();
        System.out.println("\n--- Catalog Inventory (" + allItems.size() + " items) ---");
        for (LibraryItem item : allItems) {
            System.out.println("  " + item);
        }
    }

    public void displayMembers() {
        List<Member> allMembers = members.findAll();
        System.out.println("\n--- Registered Members (" + allMembers.size() + " members) ---");
        for (Member member : allMembers) {
            System.out.println("  " + member);
        }
    }

    public List<LibraryItem> getItems() {
        return Collections.unmodifiableList(items.findAll());
    }

    public List<Member> getMembers() {
        return Collections.unmodifiableList(members.findAll());
    }
}
