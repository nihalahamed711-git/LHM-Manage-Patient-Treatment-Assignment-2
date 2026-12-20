package lhm.model;

/**
 * Abstract parent of everyone the system holds details about.
 * Abstraction and inheritance: {@link Client} and {@link Practitioner} reuse the name and
 * contact details instead of repeating them. A plain "person" is never created, so the class is abstract.
 */
public abstract class Person {

    private final String name;
    private final String contactDetails;

    protected Person(String name, String contactDetails) {
        this.name = requireText(name, "name");
        this.contactDetails = requireText(contactDetails, "contact details");
    }

    public String getName() {
        return name;
    }

    public String getContactDetails() {
        return contactDetails;
    }

    /** Shared validation helper for subclasses. */
    protected static String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return value.trim();
    }
}
