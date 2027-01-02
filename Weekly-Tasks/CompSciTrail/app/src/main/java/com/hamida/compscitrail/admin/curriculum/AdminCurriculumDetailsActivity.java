
package com.hamida.compscitrail.admin.curriculum;

import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.hamida.compscitrail.R;
import com.google.firebase.firestore.FirebaseFirestore;

public class AdminCurriculumDetailsActivity extends AppCompatActivity {

    private TextView tvSubjectName;
    private TextView tvDescription;
    private TextView tvRegion;
    private TextView tvStage;
    private TextView tvStatus;

    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_curriculum_details);

        db = FirebaseFirestore.getInstance();

        initializeViews();
        loadSubjectDetails();
    }

    private void initializeViews() {

        tvSubjectName = findViewById(
                R.id.tvAdminDetailSubjectName
        );

        tvDescription = findViewById(
                R.id.tvAdminDetailDescription
        );

        tvRegion = findViewById(
                R.id.tvAdminDetailRegion
        );

        tvStage = findViewById(
                R.id.tvAdminDetailStage
        );

        tvStatus = findViewById(
                R.id.tvAdminDetailStatus
        );

        Button btnClose = findViewById(
                R.id.btnCloseCurriculumDetails
        );

        btnClose.setOnClickListener(v -> finish());
    }

    private void loadSubjectDetails() {

        String subjectName = getIntent().getStringExtra("subjectName");
        String description = getIntent().getStringExtra("description");
        String regionId = getIntent().getStringExtra("regionId");
        String stageId = getIntent().getStringExtra("stageId");
        String status = getIntent().getStringExtra("status");

        tvSubjectName.setText(
                subjectName == null ? "Not available" : subjectName
        );

        tvDescription.setText(
                description == null || description.trim().isEmpty()
                        ? "No description available."
                        : description
        );

        tvStatus.setText(
                status == null ? "Not available" : status.toUpperCase()
        );

        loadRegionName(regionId);
        loadStageName(stageId);
    }

    private void loadRegionName(String regionId) {

        if (regionId == null || regionId.isEmpty()) {
            tvRegion.setText("Not available");
            return;
        }

        tvRegion.setText("Loading...");

        db.collection("curriculum_regions")
                .document(regionId)
                .get()
                .addOnSuccessListener(document -> {

                    if (document.exists()) {

                        String name = document.getString("name");

                        tvRegion.setText(
                                name == null ? regionId : name
                        );

                    } else {
                        tvRegion.setText(regionId);
                    }
                })
                .addOnFailureListener(error ->
                        tvRegion.setText(regionId)
                );
    }

    private void loadStageName(String stageId) {

        if (stageId == null || stageId.isEmpty()) {
            tvStage.setText("Not available");
            return;
        }

        tvStage.setText("Loading...");

        db.collection("curriculum_stages")
                .document(stageId)
                .get()
                .addOnSuccessListener(document -> {

                    if (document.exists()) {

                        String name = document.getString("name");

                        tvStage.setText(
                                name == null ? stageId : name
                        );

                    } else {
                        tvStage.setText(stageId);
                    }
                })
                .addOnFailureListener(error ->
                        tvStage.setText(stageId)
                );
    }
}
