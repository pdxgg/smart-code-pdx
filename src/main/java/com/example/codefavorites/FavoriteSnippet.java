package com.example.codefavorites;

public class FavoriteSnippet {
    public String id = "";
    public String text = "";
    public String filePath = "";
    public int startLine;
    public int endLine;
    public long createdAtEpochMillis;

    public FavoriteSnippet() {
    }

    public FavoriteSnippet(String id, String text, String filePath, int startLine, int endLine, long createdAtEpochMillis) {
        this.id = id;
        this.text = text;
        this.filePath = filePath;
        this.startLine = startLine;
        this.endLine = endLine;
        this.createdAtEpochMillis = createdAtEpochMillis;
    }

    public String displayName() {
        String firstLine = text == null ? "" : text.strip().lines().findFirst().orElse("");
        if (firstLine.length() > 80) {
            firstLine = firstLine.substring(0, 77) + "...";
        }

        String location = filePath == null || filePath.isBlank()
                ? "Unknown file"
                : filePath.substring(filePath.lastIndexOf('/') + 1);
        if (startLine > 0) {
            location += ":" + startLine;
        }

        return firstLine.isBlank() ? location : firstLine + "  (" + location + ")";
    }

    @Override
    public String toString() {
        return displayName();
    }
}
