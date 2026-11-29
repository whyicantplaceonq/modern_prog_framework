package sumdu.edu.ua.web.error;

public final class HttpProblem extends RuntimeException {
    private final int status;
    public HttpProblem(int status, String message) {
        super(message);
        this.status = status;
    }
    public int status() { return status; }
}