package sumdu.edu.ua.web.mail;

/** Лист не вдалося передати поштовому HTTP-сервісу. */
public class MailDeliveryException extends RuntimeException {
    public MailDeliveryException(String message) { super(message); }
    public MailDeliveryException(String message, Throwable cause) { super(message, cause); }
}
