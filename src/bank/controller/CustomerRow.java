package bank.controller;

/** One customer as shown to a teller. */
public record CustomerRow(String id, String name, int accountCount) {
    @Override
    public String toString() { return id + " - " + name; }
}
