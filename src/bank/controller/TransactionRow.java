package bank.controller;

/** One line of the transaction history, ready to display. */
public record TransactionRow(String time, String type, String amount, String balanceAfter, String note) { }
