package edu.charlotte.assignment10;

import com.google.firebase.Timestamp;

import java.util.HashMap;
import java.util.Map;

public class Forum {
    private String id;
    private String title;
    private String text;
    private String createdBy;
    private String createdByName;
    private Timestamp createdAt;
    private Map<String, Boolean> likedBy;

    public Forum() {
        // Firestore requires a public no-arg constructor.
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(String createdBy) {
        this.createdBy = createdBy;
    }

    public String getCreatedByName() {
        return createdByName;
    }

    public void setCreatedByName(String createdByName) {
        this.createdByName = createdByName;
    }

    public Timestamp getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Timestamp createdAt) {
        this.createdAt = createdAt;
    }

    public Map<String, Boolean> getLikedBy() {
        if (likedBy == null) {
            likedBy = new HashMap<>();
        }
        return likedBy;
    }

    public void setLikedBy(Map<String, Boolean> likedBy) {
        this.likedBy = likedBy;
    }
}

