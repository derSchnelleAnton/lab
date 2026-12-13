package edu.mci.labgroup3.common.domain;

/**
 * Immutable domain representation of a treasure card.
 * id ranges from 0 to 23, name is a human-readable label.
 */
public record Treasure(int id, String name) {}
