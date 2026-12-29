package edu.mci.labgroup3.player_client.view.board;

import java.util.Optional;

public enum TreasureSymbol {
    KEY("01_schluessel"),
    CROWN("02_krone"),
    CRYSTAL("03_kristall"),
    SKULL("04_schaedel"),
    MOON("05_mond"),
    SUN("06_sonne"),
    OWL("07_eule"),
    MUSHROOM("08_pilz"),
    POTION("09_zaubertrank"),
    DRAGON("10_drache"),
    TREASURE_CHEST("11_schatztruhe"),
    COMPASS("12_kompass"),
    RING("13_ring"),
    SPELLBOOK("14_zauberbuch"),
    SWORD("15_schwert"),
    SHIELD("16_schild"),
    LANTERN("17_laterne"),
    FEATHER("18_feder"),
    ANCHOR("19_anker"),
    GOBLET("20_goldkelch"),
    TREASURE_MAP("21_schatzkarte"),
    HOURGLASS("22_sandglas"),
    CASTLE("23_burg"),
    FROG("24_frosch"),
    RAVEN("25_rabe"),
    SPIDER("26_spinne"),
    BAT("27_fledermaus"),
    GHOST("28_geist"),
    HEART("29_herz"),
    STAR("30_stern"),
    GOLDEN_APPLE("31_goldapfel"),
    ACORN("32_eichel"),
    MUSIC_NOTE("33_musiknote"),
    EYE("34_auge"),
    FLAME("35_flamme"),
    SNOWFLAKE("36_schneeflocke");

    private final String file;

    TreasureSymbol(String file) {
        this.file = file;
    }

    public String imagePath() {
        return "labyrinth/treasures/" + file + ".svg";
    }

    public String getTranslationKey() {
        return "game-board-view.treasure." + name();
    }

    public static Optional<TreasureSymbol> getTreasureSymbolFromId(int id) {
        return id >= 0 && id < values().length ? Optional.of(values()[id]) : Optional.empty();
    }
}
