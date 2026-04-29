package be.lars.backendservice.domain;

public record Transaction(long id, String name, double amount, String category, boolean matched) {
    public Transaction withMatched(boolean matchedStatus) {
        return new Transaction(id, name, amount, category, matchedStatus);
    }
}