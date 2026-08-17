package com.dss.armoury.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "notes")
public class Note {

    /** Opaque key from the client, e.g. "armouryid:12345". Stored verbatim. */
    @Id
    @Column(name = "item_key", length = 255)
    private String itemKey;

    @Column(length = 2000)
    private String note;

    @Column(length = 100)
    private String owner;

    /** Category id (e.g. "loaned_from") or null for a free-form / uncategorised note. */
    @Column(length = 64)
    private String category;

    /** Resolved server-side from the category; free-form hex only when category is null. */
    @Column(length = 32)
    private String colour;

    @Column(name = "updated_at")
    private Instant updatedAt;

    /** "Name [id]" of whoever last wrote this note. */
    @Column(name = "updated_by", length = 120)
    private String updatedBy;

    public String getItemKey() { return itemKey; }
    public void setItemKey(String v) { this.itemKey = v; }

    public String getNote() { return note; }
    public void setNote(String v) { this.note = v; }

    public String getOwner() { return owner; }
    public void setOwner(String v) { this.owner = v; }

    public String getCategory() { return category; }
    public void setCategory(String v) { this.category = v; }

    public String getColour() { return colour; }
    public void setColour(String v) { this.colour = v; }

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant v) { this.updatedAt = v; }

    public String getUpdatedBy() { return updatedBy; }
    public void setUpdatedBy(String v) { this.updatedBy = v; }

    public boolean isEmpty() {
        return (note == null || note.isBlank())
            && (owner == null || owner.isBlank())
            && (colour == null || colour.isBlank())
            && (category == null || category.isBlank());
    }
}
