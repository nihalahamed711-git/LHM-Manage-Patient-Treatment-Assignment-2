package lhm.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Bridge pattern: CONCRETE IMPLEMENTOR B. Delivers by text message.
 * A text message is limited to 160 characters (an assumption), so longer messages are shortened.
 */
public class SmsSender implements MessageSender {

    public static final int MAX_LENGTH = 160;

    private final List<String> outbox = new ArrayList<>();

    /**
     * <pre>
     * context SmsSender::deliver(message, recipient)
     * post BR-30: outbox->last().size() &lt;= MAX_LENGTH + (recipient.contactDetails.size() + 12)
     * </pre>
     */
    @Override
    public void deliver(String message, Person recipient) {
        String text = message.length() > MAX_LENGTH ? message.substring(0, MAX_LENGTH - 3) + "..." : message;
        outbox.add("SMS to " + recipient.getContactDetails() + ": " + text);
    }

    public List<String> getOutbox() {
        return Collections.unmodifiableList(outbox);
    }
}
