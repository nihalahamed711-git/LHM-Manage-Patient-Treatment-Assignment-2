package lhm.model;

/** Bridge pattern: the IMPLEMENTOR. The one operation every delivery channel must provide. */
public interface MessageSender {

    void deliver(String message, Person recipient);
}
