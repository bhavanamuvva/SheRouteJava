package com.sheroute.model;

import java.sql.Timestamp;

/**
 * Represents a trusted emergency contact stored in {@code emergency_contacts}.
 */
public class EmergencyContact {
    private int contactId;
    private int userId;
    private String contactName;
    private String phoneNumber;
    private String relationship;
    private Timestamp createdAt;

    public EmergencyContact() {
    }

    public EmergencyContact(int contactId, int userId, String contactName, String phoneNumber, String relationship, Timestamp createdAt) {
        this.contactId = contactId;
        this.userId = userId;
        this.contactName = contactName;
        this.phoneNumber = phoneNumber;
        this.relationship = relationship;
        this.createdAt = createdAt;
    }

    public int getContactId() {
        return contactId;
    }

    public void setContactId(int contactId) {
        this.contactId = contactId;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public String getContactName() {
        return contactName;
    }

    public void setContactName(String contactName) {
        this.contactName = contactName;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    public String getRelationship() {
        return relationship;
    }

    public void setRelationship(String relationship) {
        this.relationship = relationship;
    }

    public Timestamp getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Timestamp createdAt) {
        this.createdAt = createdAt;
    }
}
