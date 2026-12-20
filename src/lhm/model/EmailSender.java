package lhm.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Bridge pattern: CONCRETE IMPLEMENTOR A. Delivers by email.
 * No mail server is contacted; each message is written to an outbox so it can be inspected and tested.
 */
public class EmailSender implements MessageSender {

    private final List<String> outbox = new ArrayList<>();

    @Override
    public void deliver(String message, Person recipient) {
        outbox.add("EMAIL to " + recipient.getContactDetails() + ": " + message);
    }

    public List<String> getOutbox() {
        return Collections.unmodifiableList(outbox);
    }
}
