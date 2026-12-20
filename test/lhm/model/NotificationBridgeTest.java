package lhm.model;

import static org.junit.Assert.*;

import java.util.List;
import org.junit.Test;

/** Unit tests for the Bridge pattern: Notification (abstraction) and the two senders (implementors) (TC_NB_xx). */
public class NotificationBridgeTest {

    private static List<Person> recipients() {
        return List.of(TestFixture.client(), TestFixture.surgeon());
    }

    @Test
    public void emailSenderDeliversToEveryRecipient() { // TC_NB_01
        EmailSender email = new EmailSender();
        new StatusNotification("Plan updated", "ACTIVE", recipients(), email).send();
        assertEquals(2, email.getOutbox().size());
        assertTrue(email.getOutbox().get(0).startsWith("EMAIL to aisha@example.com"));
        assertTrue(email.getOutbox().get(0).contains("[ACTIVE] Plan updated"));
    }

    @Test
    public void channelCanBeSwappedAtRunTime() { // TC_NB_02  (the bridge itself)
        EmailSender email = new EmailSender();
        SmsSender sms = new SmsSender();
        Notification n = new StatusNotification("Plan updated", "ACTIVE", recipients(), email);
        n.send();
        n.setSender(sms);
        n.send();
        assertEquals(2, email.getOutbox().size());
        assertEquals(2, sms.getOutbox().size());
        assertTrue(sms.getOutbox().get(0).startsWith("SMS to"));
    }

    @Test
    public void longSmsIsShortenedToLimit() { // TC_NB_03  (BR-30)
        SmsSender sms = new SmsSender();
        sms.deliver("x".repeat(500), TestFixture.client());
        String line = sms.getOutbox().get(0);
        String text = line.substring(line.indexOf(": ") + 2);
        assertEquals(SmsSender.MAX_LENGTH, text.length());
        assertTrue(text.endsWith("..."));
    }

    @Test
    public void shortSmsIsNotChanged() { // TC_NB_04
        SmsSender sms = new SmsSender();
        sms.deliver("hello", TestFixture.client());
        assertEquals("SMS to aisha@example.com: hello", sms.getOutbox().get(0));
    }

    @Test(expected = IllegalArgumentException.class)
    public void notificationNeedsRecipients() { // TC_NB_05  (BR-27)
        new StatusNotification("Plan updated", "ACTIVE", List.of(), new EmailSender());
    }

    @Test(expected = IllegalArgumentException.class)
    public void notificationNeedsMessage() { // TC_NB_06  (BR-27)
        new StatusNotification(" ", "ACTIVE", recipients(), new EmailSender());
    }

    @Test(expected = NullPointerException.class)
    public void notificationNeedsSender() { // TC_NB_07  (BR-27)
        new StatusNotification("Plan updated", "ACTIVE", recipients(), null);
    }

    @Test(expected = UnsupportedOperationException.class)
    public void outboxIsReadOnly() { // TC_NB_08
        new EmailSender().getOutbox().add("forged");
    }
}
