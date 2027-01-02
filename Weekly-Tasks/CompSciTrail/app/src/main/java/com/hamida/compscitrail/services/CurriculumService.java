
package com.hamida.compscitrail.services;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.DocumentReference;

import java.util.HashMap;
import java.util.Map;

public class CurriculumService {

    private final FirebaseFirestore db;
    private final FirebaseAuth auth;

    private static final String REGIONS = "curriculum_regions";
    private static final String STAGES = "curriculum_stages";
    private static final String SUBJECTS = "curriculum_subjects";

    public CurriculumService() {
        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();
    }

    // ---------------- SUBMIT REGION FOR APPROVAL ----------------

    public void submitRegionForApproval(
            String regionId,
            OnSuccessListener<Void> onSuccess,
            OnFailureListener onFailure) {

        submitRecordForApproval(
                REGIONS,
                regionId,
                "Region",
                onSuccess,
                onFailure
        );
    }

    // ---------------- SUBMIT STAGE FOR APPROVAL ----------------

    public void submitStageForApproval(
            String stageId,
            OnSuccessListener<Void> onSuccess,
            OnFailureListener onFailure) {

        submitRecordForApproval(
                STAGES,
                stageId,
                "Stage",
                onSuccess,
                onFailure
        );
    }

    // ---------------- COMMON APPROVAL METHOD ----------------

    private void submitRecordForApproval(
            String collection,
            String documentId,
            String recordType,
            OnSuccessListener<Void> onSuccess,
            OnFailureListener onFailure) {

        if (auth.getCurrentUser() == null) {
            onFailure.onFailure(
                    new Exception("Please log in again.")
            );
            return;
        }

        if (documentId == null || documentId.trim().isEmpty()) {
            onFailure.onFailure(
                    new Exception(recordType + " ID is missing.")
            );
            return;
        }

        String userId = auth.getCurrentUser().getUid();

        db.collection(collection)
                .document(documentId)
                .get()
                .addOnSuccessListener(document -> {

                    if (!document.exists()) {
                        onFailure.onFailure(
                                new Exception(recordType + " not found.")
                        );
                        return;
                    }

                    String createdBy = document.getString("createdBy");
                    String status = document.getString("publicationStatus");

                    if (!userId.equals(createdBy)) {
                        onFailure.onFailure(
                                new Exception(
                                        "You cannot submit this " +
                                                recordType.toLowerCase() + "."
                                )
                        );
                        return;
                    }

                    if (!"draft".equals(status)) {
                        onFailure.onFailure(
                                new Exception(
                                        "Only draft " +
                                                recordType.toLowerCase() +
                                                "s can be submitted."
                                )
                        );
                        return;
                    }

                    document.getReference()
                            .update(
                                    "publicationStatus", "pending",
                                    "updatedAt", FieldValue.serverTimestamp()
                            )
                            .addOnSuccessListener(unused ->
                                    onSuccess.onSuccess(null)
                            )
                            .addOnFailureListener(onFailure::onFailure);
                })
                .addOnFailureListener(onFailure::onFailure);
    }

    // ---------------- SUBMIT SUBJECT FOR APPROVAL ----------------

    public void submitSubjectForApproval(
            String subjectId,
            OnSuccessListener<Void> onSuccess,
            OnFailureListener onFailure) {

        submitRecordForApproval(
                SUBJECTS,
                subjectId,
                "Subject",
                onSuccess,
                onFailure
        );
    }

    // ---------------- ADD REGION ----------------

    public void addRegion(
            String name,
            String description,
            OnSuccessListener<String> listener,
            OnFailureListener failureListener) {

        if (auth.getCurrentUser() == null) {
            failureListener.onFailure(
                    new Exception("Please login first.")
            );
            return;
        }

        DocumentReference document = db.collection(REGIONS).document();

        Map<String, Object> data = new HashMap<>();
        data.put("regionId", document.getId());
        data.put("name", name.trim());
        data.put("description", description.trim());
        data.put("createdBy", auth.getCurrentUser().getUid());
        data.put("publicationStatus", "draft");
        data.put("createdAt", FieldValue.serverTimestamp());
        data.put("updatedAt", FieldValue.serverTimestamp());

        document.set(data)
                .addOnSuccessListener(unused ->
                        listener.onSuccess(document.getId()))
                .addOnFailureListener(failureListener::onFailure);
    }

    // ---------------- ADD STAGE ----------------

    public void addStage(
            String regionId,
            String name,
            String description,
            OnSuccessListener<String> listener,
            OnFailureListener failureListener) {

        if (auth.getCurrentUser() == null) {
            failureListener.onFailure(
                    new Exception("Please login first.")
            );
            return;
        }

        DocumentReference document = db.collection(STAGES).document();

        Map<String, Object> data = new HashMap<>();
        data.put("stageId", document.getId());
        data.put("regionId", regionId);
        data.put("name", name.trim());
        data.put("description", description.trim());
        data.put("createdBy", auth.getCurrentUser().getUid());
        data.put("publicationStatus", "draft");
        data.put("createdAt", FieldValue.serverTimestamp());
        data.put("updatedAt", FieldValue.serverTimestamp());

        document.set(data)
                .addOnSuccessListener(unused ->
                        listener.onSuccess(document.getId()))
                .addOnFailureListener(failureListener::onFailure);
    }

    // ---------------- ADD SUBJECT ----------------

    public void addSubject(
            String regionId,
            String stageId,
            String name,
            String description,
            OnSuccessListener<String> listener,
            OnFailureListener failureListener) {

        if (auth.getCurrentUser() == null) {
            failureListener.onFailure(
                    new Exception("Please login first.")
            );
            return;
        }

        DocumentReference document = db.collection(SUBJECTS).document();

        Map<String, Object> data = new HashMap<>();
        data.put("subjectId", document.getId());
        data.put("regionId", regionId);
        data.put("stageId", stageId);
        data.put("name", name.trim());
        data.put("description", description.trim());
        data.put("createdBy", auth.getCurrentUser().getUid());
        data.put("publicationStatus", "draft");
        data.put("createdAt", FieldValue.serverTimestamp());
        data.put("updatedAt", FieldValue.serverTimestamp());

        document.set(data)
                .addOnSuccessListener(unused ->
                        listener.onSuccess(document.getId()))
                .addOnFailureListener(failureListener::onFailure);
    }

    // ---------------- CALLBACK INTERFACES ----------------

    public interface OnSuccessListener<T> {
        void onSuccess(T result);
    }

    public interface OnFailureListener {
        void onFailure(Exception exception);
    }
}
