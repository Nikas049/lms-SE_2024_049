# Lab 6 (Week 9) — GUI II: Events, Dialogs & MVC Experiments

All experiments below were run on branch `week9-gui-events-mvc`. Each temporary change was reverted immediately after observing and recording the real output.

---

## Experiment 1: Click Borrow with no row selected (selection check temporarily removed)

- **Temporary Change:** Removed `if (selectedRow == -1)` from `MainFrame.getSelectedItemId()` so `tableModel.getValueAt(selectedRow, 0)` was called directly when `selectedRow == -1`.
- **Prediction:** Calling `DefaultTableModel.getValueAt(-1, 0)` will throw an uncaught `ArrayIndexOutOfBoundsException` on the Swing Event Dispatch Thread (EDT), printing a stack trace to `stderr` while the borrow action fails to run.
- **Real Output:**
  ```text
  Selected row before click: -1
  Caused by: java.lang.ArrayIndexOutOfBoundsException: Index -1 out of bounds for length 1
  	at java.base/java.util.Vector.elementData(Vector.java:731)
  	at java.base/java.util.Vector.elementAt(Vector.java:469)
  	at java.desktop/javax.swing.table.DefaultTableModel.getValueAt(DefaultTableModel.java:660)
  	at lms.ui.MainFrame.getSelectedItemId(MainFrame.java:266)
  	at lms.ui.MainFrame.onBorrow(MainFrame.java:219)
  ```
- **Takeaway:** Always guard `JTable.getSelectedRow() == -1` before indexing into the table model and guide the user with a friendly `JOptionPane` message instead of letting an index exception crash the EDT action. *(Reverted cleanly.)*

---

## Experiment 2: Register the same listener twice on one button and click once

- **Temporary Change:** Registered the same `ActionListener` instance (`e -> onBorrow()`) twice on `borrowButton` in `MainFrame.buildSouthBar()`.
- **Prediction:** Swing stores listeners in an `EventListenerList` (not a deduplicated `Set`), so one click fires `onBorrow()` twice: the first call borrows `B001` and refreshes the table (clearing selection), and the second call sees no row selected and pops up the `"No Selection"` dialog.
- **Real Output:**
  ```text
  Registered ActionListeners on Borrow button: 2
  Modal dialog shown -> title='No Selection', message='Please select an item from the table first.'
  After 1 click: B001 status in table = On loan: Nadeesha Perera
  After 1 click: member borrowedCount = 1
  ```
- **Takeaway:** `AbstractButton.addActionListener` does not deduplicate identical listeners; registering a listener twice executes its side effects twice per click. *(Reverted cleanly.)*

---

## Experiment 3: Make `onBorrow` catch `Exception` instead of the two specific exceptions

- **Temporary Change:** Changed `catch (ItemNotAvailableException | MemberNotFoundException ex)` in `MainFrame.onBorrow()` to `catch (Exception ex)` and tested with a controller throwing a simulated `NullPointerException`.
- **Prediction:** It will compile without error, but catching broad `Exception` swallows programmer bugs (`NullPointerException`, `ArrayIndexOutOfBoundsException`, etc.) and presents them as normal `"Borrow Failed"` user messages, losing compile-time verification and failure differentiation.
- **Real Output:**
  ```text
  javac exit code: 0
  Modal dialog shown -> title='Borrow Failed', message=Cannot invoke "String.length()" because "<local3>" is null
  Status bar text -> ' Borrow failed: Cannot invoke "String.length()" because "<local3>" is null'
  ```
- **What Is Lost:**
  1. **Bug vs. domain-error separation:** A raw JVM `NullPointerException` was disguised as a `"Borrow Failed"` warning dialog with internal stack details (`<local3>`).
  2. **Compile-time enforcement:** If `LibraryController.borrow` adds or changes checked exceptions, the compiler stops warning the View caller.
  3. **Exception-specific handling:** Access to domain-specific fields/behavior (such as `MemberNotFoundException.getOffendingMemberId()`) is lost. *(Reverted cleanly.)*

---

## Experiment 4: Add `import javax.swing.*;` to `Book.java`

- **Temporary Change:** Added `import javax.swing.*;` to `src/lms/model/Book.java`.
- **Prediction:** `javac` will compile cleanly (`exit code 0`) because `javax.swing` is in the standard JDK and unused imports are legal, but it violates the MVC boundary (`docs/mvc-week9.png`: *"The Model never prints and never imports javax.swing."*).
- **Real Output:**
  ```text
  javac exit code: 0
  ```
- **Why It Is Still a Bad Idea:**
  1. **Violates MVC decoupling:** `lms.model` becomes tied to a desktop UI framework (`Swing`) instead of remaining UI-agnostic.
  2. **Hurts portability & reuse:** Model classes could no longer cleanly serve a CLI, web API, mobile client, or run in a headless/minimal JRE without `java.desktop`.
  3. **Invites accidental coupling:** Wildcard-importing `javax.swing.*` brings dozens of UI classes into model scope, risking name collisions (e.g., `Timer`) or future Swing references creeping into domain entities. *(Reverted cleanly.)*
