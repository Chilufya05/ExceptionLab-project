import java.io.*;
import java.util.*;
import java.util.logging.*;

/**
 * Custom UNCHECKED exception (extends RuntimeException), thrown when the
 * same student number appears more than once in the marks file.
 */
class DuplicateStudentException extends RuntimeException {
    public DuplicateStudentException(String studentId) {
        super("Duplicate student number: " + studentId);
    }
}

public class MarksImporter {

    private static final Logger LOGGER = Logger.getLogger(MarksImporter.class.getName());

    /*
     * RECOVERY STRATEGY (decision): SKIP the bad record and CONTINUE.
     * One faulty line (bad number, out-of-range mark, duplicate ID or wrong
     * field count) should not stop the valid records from being imported.
     * Each skipped line is reported to the user in friendly words and its
     * technical details are written to the log file. Only problems with the
     * file itself (missing / unreadable) stop the whole import.
     */
    static void importMarks(String filename) throws IOException {
        Set<String> seen = new HashSet<>();
        int lineNo = 0, accepted = 0, skipped = 0;

        // try-with-resources: the BufferedReader implements AutoCloseable, so Java
        // calls br.close() automatically when the try block ends, whether it ends
        // normally or because an exception was thrown. No finally/close() needed.
        try (BufferedReader br = new BufferedReader(new FileReader(filename))) {
            String line;
            while ((line = br.readLine()) != null) {
                lineNo++;
                if (line.trim().isEmpty()) continue;          // ignore blank lines

                try {
                    String[] parts = line.split(",");

                    // TODO 1: exactly 2 fields
                    if (parts.length != 2) {
                        throw new IllegalArgumentException(
                                "Expected 2 fields (ID, mark) but found " + parts.length);
                    }
                    String id = parts[0].trim();
                    if (id.isEmpty()) {
                        throw new IllegalArgumentException("Student number is empty");
                    }

                    // TODO 2: parse mark and validate range 0..100
                    int mark = Integer.parseInt(parts[1].trim());   // may throw NumberFormatException
                    if (mark < 0 || mark > 100) {
                        throw new IllegalArgumentException(
                                "Mark " + mark + " is outside the range 0..100");
                    }

                    // TODO 3: repeated student ID
                    if (!seen.add(id)) {                       // add() returns false if already present
                        throw new DuplicateStudentException(id);
                    }

                    // TODO 4: display accepted record
                    System.out.println("Accepted: " + id + " -> " + mark);
                    accepted++;

                } catch (NumberFormatException e) {            // must come BEFORE IllegalArgumentException (its parent)
                    skipped++;
                    System.out.println("Line " + lineNo + " skipped: the mark is not a valid number.");
                    LOGGER.log(Level.WARNING, "Line " + lineNo + " [" + line + "] "
                            + e.getClass().getSimpleName() + ": " + e.getMessage(), e);
                } catch (IllegalArgumentException e) {
                    skipped++;
                    System.out.println("Line " + lineNo + " skipped: invalid record. " + e.getMessage() + ".");
                    LOGGER.log(Level.WARNING, "Line " + lineNo + " [" + line + "] "
                            + e.getClass().getSimpleName() + ": " + e.getMessage(), e);
                } catch (DuplicateStudentException e) {
                    skipped++;
                    System.out.println("Line " + lineNo + " skipped: " + e.getMessage() + " (first record kept).");
                    LOGGER.log(Level.WARNING, "Line " + lineNo + " [" + line + "] "
                            + e.getClass().getSimpleName() + ": " + e.getMessage(), e);
                }
            }
        }
        System.out.println("Summary: " + accepted + " accepted, " + skipped + " skipped.");
    }

    public static void main(String[] args) {
        setupLogger();
        String filename = (args.length > 0) ? args[0] : "marks.txt";

        try {
            importMarks(filename);
        } catch (FileNotFoundException e) {                    // more specific, so it comes first
            System.out.println("Marks file not found; check the file name.");
            LOGGER.log(Level.SEVERE, "FileNotFoundException: " + e.getMessage(), e);
        } catch (IOException e) {                              // general I/O problem (parent of the above)
            System.out.println("Could not read the marks file. Please try again later.");
            LOGGER.log(Level.SEVERE, "IOException: " + e.getMessage(), e);
        } catch (DuplicateStudentException | IllegalArgumentException e) {
            // Safety net: normally handled per line inside importMarks (skip strategy).
            System.out.println("Import stopped because of invalid data: " + e.getMessage());
            LOGGER.log(Level.SEVERE, e.getClass().getSimpleName() + ": " + e.getMessage(), e);
        } finally {
            System.out.println("Import attempt finished");
        }
    }

    /** Send technical logs to import.log only, so users never see stack traces on the console. */
    private static void setupLogger() {
        LOGGER.setUseParentHandlers(false);                    // switch off the default console handler
        try {
            FileHandler fh = new FileHandler("import.log", true);
            fh.setFormatter(new SimpleFormatter());
            LOGGER.addHandler(fh);
        } catch (IOException e) {
            System.out.println("Warning: log file could not be created.");
        }
    }
}
