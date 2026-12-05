package com.family.secretsanta.model;

import java.util.LinkedHashMap;
import java.util.Map;

/** One year's set of giver → recipient assignments. */
public class Draw {
    private int year;
    private String drawnAt;
    private boolean imported;
    /** giverId → recipientId */
    private Map<String, String> pairs = new LinkedHashMap<>();
    /** giverId → ISO timestamp of the successful notification */
    private Map<String, String> notified = new LinkedHashMap<>();

    public Draw() { }

    public Draw(int year, Map<String, String> pairs, String drawnAt) {
        this.year = year;
        this.pairs = new LinkedHashMap<>(pairs);
        this.drawnAt = drawnAt;
    }

    public int getYear() { return year; }
    public String getDrawnAt() { return drawnAt; }
    public boolean isImported() { return imported; }
    public void setImported(boolean imported) { this.imported = imported; }
    public Map<String, String> getPairs() {
        if (pairs == null) pairs = new LinkedHashMap<>();
        return pairs;
    }
    public Map<String, String> getNotified() {
        if (notified == null) notified = new LinkedHashMap<>();
        return notified;
    }
    public boolean isNotified(String giverId) { return getNotified().containsKey(giverId); }
    public boolean anyNotified() { return !getNotified().isEmpty(); }
    public boolean allNotified() { return getNotified().keySet().containsAll(getPairs().keySet()); }
}
