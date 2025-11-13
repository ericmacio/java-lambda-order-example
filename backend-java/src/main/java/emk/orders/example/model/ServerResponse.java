package emk.orders.example.model;

public record ServerResponse(
        int status,
        String data,
        String error
) {

    public String toJsonString() {
        return '{' + "\"status\":" + status + ", \"data\":\"" + data + "\", \"error\":\"" + error + "\"" + "}";
    }
}
