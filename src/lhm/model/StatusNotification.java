package lhm.model;

import java.util.List;

/** Bridge pattern: the REFINED ABSTRACTION. A notification about a change in the status of a treatment course. */
public class StatusNotification extends Notification {

    private final String status;

    public StatusNotification(String message, String status, List<Person> recipients, MessageSender sender) {
        super(message, recipients, sender);
        this.status = Person.requireText(status, "status");
    }

    public String getStatus() {
        return status;
    }

    @Override
    public void send() {
        String text = "[" + status + "] " + getMessage();
        for (Person recipient : getRecipients()) {
            getSender().deliver(text, recipient);
        }
    }
}
