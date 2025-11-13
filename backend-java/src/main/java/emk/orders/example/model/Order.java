package emk.orders.example.model;

public record Order(String orderId, double amount, String item) {
    @Override
    public String toString() {
        return "{" +
                "orderId='" + orderId + '\'' +
                ", amount=" + amount +
                ", item='" + item + '\'' +
                '}';
    }
}
