
package com.hamida.compscitrail.models;

import com.google.firebase.Timestamp;

public class RegionModel {

    private String regionId;
    private String name;
    private String description;
    private String createdBy;
    private String publicationStatus;
    private Timestamp createdAt;
    private Timestamp updatedAt;

    // Required empty constructor for Firestore
    public RegionModel() {
    }

    // Parameterized constructor
    public RegionModel(
            String regionId,
            String name,
            String description,
            String createdBy,
            String publicationStatus,
            Timestamp createdAt,
            Timestamp updatedAt) {

        this.regionId = regionId;
        this.name = name;
        this.description = description;
        this.createdBy = createdBy;
        this.publicationStatus = publicationStatus;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    // Getters and Setters

    public String getRegionId() {
        return regionId;
    }

    public void setRegionId(String regionId) {
        this.regionId = regionId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(String createdBy) {
        this.createdBy = createdBy;
    }

    public String getPublicationStatus() {
        return publicationStatus;
    }

    public void setPublicationStatus(String publicationStatus) {
        this.publicationStatus = publicationStatus;
    }

    public Timestamp getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Timestamp createdAt) {
        this.createdAt = createdAt;
    }

    public Timestamp getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Timestamp updatedAt) {
        this.updatedAt = updatedAt;
    }
}
