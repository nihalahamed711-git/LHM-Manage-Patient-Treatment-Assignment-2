package lhm.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Bridge pattern: the ABSTRACTION. It says what is communicated and delegates the delivery to a
 * {@link MessageSender} (the implementor), so the kind of notification and the channel can vary independently.
 * <pre>
 * context Notification
 * inv BR-27: recipients->notEmpty() and message.size() > 0 and sender &lt;&gt; null
 * </pre>
 */
public abstract class Notification {

    private final String message;
    private final List<Person> recipients;
    private MessageSender sender;

    protected Notification(String message, List<Person> recipients, MessageSender sender) {
        this.message = Person.requireText(message, "message");
        if (recipients == null || recipients.isEmpty()) {
            throw new IllegalArgumentException("a notification needs at least one recipient");
        }
        this.recipients = new ArrayList<>(recipients);
        this.sender = Objects.requireNonNull(sender, "sender must not be null");
    }

    /** The bridge: the channel can be swapped at run time. */
    public void setSender(MessageSender sender) {
        this.sender = Objects.requireNonNull(sender, "sender must not be null");
    }

    protected MessageSender getSender() {
        return sender;
    }

    public String getMessage() {
        return message;
    }

    public List<Person> getRecipients() {
        return Collections.unmodifiableList(recipients);
    }

    /** Each kind of notification decides what to send. */
    public abstract void send();
}
