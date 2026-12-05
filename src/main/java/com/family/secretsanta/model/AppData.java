package com.family.secretsanta.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.TreeMap;

/** Everything the app persists. */
public class AppData {
    private List<Member> members = new ArrayList<>();
    private TreeMap<Integer, Draw> draws = new TreeMap<>();
    private Settings settings = new Settings();

    public List<Member> getMembers() { return members; }
    public TreeMap<Integer, Draw> getDraws() {
        if (draws == null) draws = new TreeMap<>();
        return draws;
    }
    public Settings getSettings() {
        if (settings == null) settings = new Settings();
        return settings;
    }

    public Optional<Member> find(String id) {
        if (id == null) return Optional.empty();
        return members.stream().filter(m -> m.getId().equals(id)).findFirst();
    }

    /** Display name for an id, even if that member has since been deleted. */
    public String nameOf(String id) {
        return find(id).map(Member::getName).orElse("(former member)");
    }

    public List<Member> activeMembers() {
        return members.stream().filter(Member::isActive).toList();
    }

    public Draw draw(int year) { return getDraws().get(year); }

    /** Links two members as spouses (symmetric), un-linking any previous partners. Pass null b to unlink a. */
    public void setSpouse(Member a, Member b) {
        find(a.getSpouseId()).ifPresent(old -> old.setSpouseId(null));
        a.setSpouseId(null);
        if (b != null) {
            find(b.getSpouseId()).ifPresent(old -> old.setSpouseId(null));
            a.setSpouseId(b.getId());
            b.setSpouseId(a.getId());
        }
    }

    public void removeMember(Member m) {
        setSpouse(m, null);
        members.remove(m);
    }
}
