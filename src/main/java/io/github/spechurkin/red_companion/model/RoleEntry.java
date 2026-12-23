package io.github.spechurkin.red_companion.model;

import java.io.Serial;
import java.io.Serializable;

public final class RoleEntry implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    private String role;
    private int rank;

    public RoleEntry(String role, int rank) {
        setRole(role);
        setRank(rank);
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role == null || role.isBlank() ? "Соло" : role.strip();
    }

    public int getRank() {
        return rank;
    }

    public void setRank(int rank) {
        this.rank = Math.max(1, Math.min(10, rank));
    }

    @Override
    public String toString() {
        return role + " " + rank;
    }
}
