package com.auctionhud;

/** Saved to config/auctionhud.json. Edit while the game is closed. */
public class AuctionConfig {
    // last used values (pre-filled in the setup screen)
    public String lastItem = "minecraft:diamond_sword";
    public int lastCount = 1;
    public String lastTitle = "";
    public String lastDescription = "";
    public String lastStartPrice = "1m";
    public String lastWorth = "";
    public String lastDuration = "5m";
    public String lastMinRaise = "100k";
    public int antiSnipeSeconds = 10;

    /** HIGHEST = a player's bid is their biggest single payment. CUMULATIVE = all their payments added up. */
    public String bidMode = "HIGHEST";
    /** Regex with named groups "user" and "amount". Change it if the server's pay message looks different. */
    public String paymentRegex = PaymentParser.DEFAULT_REGEX;

    public boolean hudVisible = true;
    public int hudTopOffset = 6;
    public int endedLingerSeconds = 25;
    public boolean sounds = true;
}
