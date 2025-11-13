package emk.orders.example.exceptions;

public enum ExceptionCode {

    PARSING("PARSING_EXCEPTION"),
    ENV("ENV_EXCEPTION"),
    S3_READ("S3_READ_EXCEPTION"),
    S3_WRITE("S3_WRITE_EXCEPTION");

    private final String value;

    ExceptionCode(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

}
