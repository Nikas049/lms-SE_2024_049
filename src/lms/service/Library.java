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
import java.util.List;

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
