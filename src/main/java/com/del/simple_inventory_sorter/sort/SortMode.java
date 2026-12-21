package com.del.simple_inventory_sorter.sort;

public enum SortMode {
    SORT("sort"),
    COLUMNS("sort_columns"),
    ROWS("sort_rows");

    private final String name;

    SortMode(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }
}
