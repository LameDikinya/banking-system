package bank.controller;

/** What the account table shows: plain text only, so views never touch model classes. */
public record AccountRow(String number, String type, String branch, String balance) { }
