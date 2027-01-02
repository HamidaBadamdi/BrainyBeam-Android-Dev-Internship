
package com.hamida.compscitrail.teacher.curriculum;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.hamida.compscitrail.R;
import com.hamida.compscitrail.models.RegionModel;
import com.hamida.compscitrail.services.CurriculumService;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.List;

public class RegionManagementActivity extends AppCompatActivity {

    private EditText etRegionName, etRegionDescription;
    private Button btnAddRegion;
    private ProgressBar progressBarRegions;
    private TextView tvEmptyRegions;
    private RecyclerView rvRegions;

    private CurriculumService curriculumService;
    private FirebaseFirestore db;
    private FirebaseAuth auth;

    private final List<RegionModel> regionList = new ArrayList<>();
    private RegionAdapter adapter;

    private ListenerRegistration regionListener;

    private String editingRegionId = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_region_management);

        initializeViews();

        curriculumService = new CurriculumService();
        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();

        adapter = new RegionAdapter(regionList);

        rvRegions.setLayoutManager(new LinearLayoutManager(this));
        rvRegions.setAdapter(adapter);

        btnAddRegion.setOnClickListener(v -> {
            if (editingRegionId == null) {
                addRegion();
            } else {
                updateRegion();
            }
        });

        loadRegions();
    }

    private void initializeViews() {
        etRegionName = findViewById(R.id.etRegionName);
        etRegionDescription = findViewById(R.id.etRegionDescription);
        btnAddRegion = findViewById(R.id.btnAddRegion);
        progressBarRegions = findViewById(R.id.progressBarRegions);
        tvEmptyRegions = findViewById(R.id.tvEmptyRegions);
        rvRegions = findViewById(R.id.rvRegions);
    }

    private boolean validateRegion(String name, String description) {

        if (name.length() < 2 || name.length() > 100) {
            etRegionName.setError(
                    "Region name must be 2–100 characters."
            );
            etRegionName.requestFocus();
            return false;
        }

        if (description.isEmpty() || description.length() > 1000) {
            etRegionDescription.setError(
                    "Description is required and must not exceed 1000 characters."
            );
            etRegionDescription.requestFocus();
            return false;
        }

        return true;
    }

    private void addRegion() {

        String name = etRegionName.getText().toString().trim();
        String description =
                etRegionDescription.getText().toString().trim();

        if (!validateRegion(name, description)) {
            return;
        }

        if (auth.getCurrentUser() == null) {
            Toast.makeText(
                    this,
                    "Please login again.",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        btnAddRegion.setEnabled(false);
        btnAddRegion.setText("Saving...");
        progressBarRegions.setVisibility(View.VISIBLE);

        curriculumService.addRegion(
                name,
                description,

                regionId -> {
                    progressBarRegions.setVisibility(View.GONE);
                    btnAddRegion.setEnabled(true);
                    btnAddRegion.setText("Add Region");

                    etRegionName.setText("");
                    etRegionDescription.setText("");

                    Toast.makeText(
                            this,
                            "Region added successfully!",
                            Toast.LENGTH_SHORT
                    ).show();
                },

                exception -> {
                    progressBarRegions.setVisibility(View.GONE);
                    btnAddRegion.setEnabled(true);
                    btnAddRegion.setText("Add Region");

                    Toast.makeText(
                            this,
                            "Failed: " + exception.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                }
        );
    }

    private void loadRegions() {

        if (auth.getCurrentUser() == null) {
            tvEmptyRegions.setText("Please login to view regions.");
            tvEmptyRegions.setVisibility(View.VISIBLE);
            return;
        }

        String userId = auth.getCurrentUser().getUid();

        progressBarRegions.setVisibility(View.VISIBLE);
        tvEmptyRegions.setVisibility(View.GONE);

        regionListener = db.collection("curriculum_regions")
                .whereEqualTo("createdBy", userId)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .addSnapshotListener((snapshots, error) -> {

                    progressBarRegions.setVisibility(View.GONE);

                    if (error != null) {
                        tvEmptyRegions.setText(
                                "Unable to load regions. Please try again."
                        );
                        tvEmptyRegions.setVisibility(View.VISIBLE);

                        Toast.makeText(
                                this,
                                error.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();

                        return;
                    }

                    if (snapshots == null) return;

                    regionList.clear();

                    for (DocumentSnapshot document :
                            snapshots.getDocuments()) {

                        RegionModel region =
                                document.toObject(RegionModel.class);

                        if (region != null) {
                            region.setRegionId(document.getId());
                            regionList.add(region);
                        }
                    }

                    adapter.notifyDataSetChanged();

                    boolean isEmpty = regionList.isEmpty();

                    tvEmptyRegions.setVisibility(
                            isEmpty ? View.VISIBLE : View.GONE
                    );

                    rvRegions.setVisibility(
                            isEmpty ? View.GONE : View.VISIBLE
                    );

                    if (isEmpty) {
                        tvEmptyRegions.setText(
                                "No regions available. Add your first region."
                        );
                    }
                });
    }

    private void startEditingRegion(RegionModel region) {

        if (!"draft".equalsIgnoreCase(
                region.getPublicationStatus())) {

            Toast.makeText(
                    this,
                    "Only Draft regions can be edited.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        editingRegionId = region.getRegionId();

        etRegionName.setText(region.getName());
        etRegionDescription.setText(region.getDescription());

        btnAddRegion.setText("Update Region");

        Toast.makeText(
                this,
                "Edit the region details and tap Update Region.",
                Toast.LENGTH_LONG
        ).show();
    }

    private void updateRegion() {

        if (editingRegionId == null) return;

        String name = etRegionName.getText().toString().trim();
        String description =
                etRegionDescription.getText().toString().trim();

        if (!validateRegion(name, description)) {
            return;
        }

        if (auth.getCurrentUser() == null) {
            Toast.makeText(
                    this,
                    "Please login again.",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        btnAddRegion.setEnabled(false);
        btnAddRegion.setText("Updating...");
        progressBarRegions.setVisibility(View.VISIBLE);

        db.collection("curriculum_regions")
                .document(editingRegionId)
                .get()
                .addOnSuccessListener(document -> {

                    if (!document.exists()) {
                        finishUpdate(false, "Region no longer exists.");
                        return;
                    }

                    String owner = document.getString("createdBy");
                    String status =
                            document.getString("publicationStatus");

                    String currentUserId =
                            auth.getCurrentUser().getUid();

                    if (!currentUserId.equals(owner)
                            || !"draft".equalsIgnoreCase(status)) {

                        finishUpdate(
                                false,
                                "You cannot edit this region."
                        );
                        return;
                    }

                    db.collection("curriculum_regions")
                            .document(editingRegionId)
                            .update(
                                    "name", name,
                                    "description", description,
                                    "updatedAt",
                                    FieldValue.serverTimestamp()
                            )
                            .addOnSuccessListener(unused ->
                                    finishUpdate(
                                            true,
                                            "Region updated successfully!"
                                    )
                            )
                            .addOnFailureListener(error ->
                                    finishUpdate(
                                            false,
                                            "Update failed: " + error.getMessage()
                                    )
                            );
                })
                .addOnFailureListener(error ->
                        finishUpdate(
                                false,
                                "Unable to verify region: "
                                        + error.getMessage()
                        )
                );
    }

    private void finishUpdate(boolean success, String message) {

        progressBarRegions.setVisibility(View.GONE);
        btnAddRegion.setEnabled(true);

        Toast.makeText(
                this,
                message,
                success ? Toast.LENGTH_SHORT : Toast.LENGTH_LONG
        ).show();

        if (success) {
            resetEditMode();
        } else {
            btnAddRegion.setText("Update Region");
        }
    }

    private void resetEditMode() {

        editingRegionId = null;

        etRegionName.setText("");
        etRegionDescription.setText("");

        btnAddRegion.setText("Add Region");
        btnAddRegion.setEnabled(true);
    }

    // Submit a Draft region for Admin approval.
    private void confirmSubmitForApproval(RegionModel region) {

        if (auth.getCurrentUser() == null) {
            Toast.makeText(
                    this,
                    "Please login again.",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle("Submit Region")
                .setMessage(
                        "Are you sure you want to submit \""
                                + region.getName()
                                + "\" for Admin approval?"
                )
                .setPositiveButton("Submit", (dialog, which) ->
                        submitRegion(region)
                )
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void submitRegion(RegionModel region) {

        if (!"draft".equalsIgnoreCase(
                region.getPublicationStatus())) {

            Toast.makeText(
                    this,
                    "Only Draft regions can be submitted.",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        curriculumService.submitRegionForApproval(
                region.getRegionId(),

                unused -> Toast.makeText(
                        this,
                        "Region submitted for approval.",
                        Toast.LENGTH_SHORT
                ).show(),

                error -> Toast.makeText(
                        this,
                        "Submission failed: " + error.getMessage(),
                        Toast.LENGTH_LONG
                ).show()
        );
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();

        if (regionListener != null) {
            regionListener.remove();
        }
    }

    // RecyclerView Adapter
    private class RegionAdapter
            extends RecyclerView.Adapter<RegionAdapter.RegionViewHolder> {

        private final List<RegionModel> regions;

        RegionAdapter(List<RegionModel> regions) {
            this.regions = regions;
        }

        @NonNull
        @Override
        public RegionViewHolder onCreateViewHolder(
                @NonNull ViewGroup parent,
                int viewType) {

            LinearLayout container = new LinearLayout(
                    parent.getContext()
            );

            container.setOrientation(LinearLayout.VERTICAL);
            container.setPadding(20, 18, 20, 18);
            container.setBackgroundColor(0xFFFFFFFF);

            RecyclerView.LayoutParams params =
                    new RecyclerView.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT
                    );

            params.setMargins(0, 6, 0, 12);
            container.setLayoutParams(params);

            TextView tvDetails = new TextView(
                    parent.getContext()
            );

            tvDetails.setTextSize(15);
            tvDetails.setTextColor(0xFF172B4D);

            Button btnEdit = new Button(parent.getContext());
            btnEdit.setText("Edit Region");

            Button btnSubmit = new Button(parent.getContext());
            btnSubmit.setText("Submit for Approval");

            container.addView(tvDetails);
            container.addView(btnEdit);
            container.addView(btnSubmit);

            return new RegionViewHolder(
                    container,
                    tvDetails,
                    btnEdit,
                    btnSubmit
            );
        }

        @Override
        public void onBindViewHolder(
                @NonNull RegionViewHolder holder,
                int position) {

            RegionModel region = regions.get(position);

            String status = region.getPublicationStatus();

            holder.tvDetails.setText(
                    region.getName()
                            + "\n\n"
                            + region.getDescription()
                            + "\n\nStatus: "
                            + status
            );

            boolean isDraft =
                    "draft".equalsIgnoreCase(status);

            holder.btnEdit.setVisibility(
                    isDraft ? View.VISIBLE : View.GONE
            );

            holder.btnSubmit.setVisibility(
                    isDraft ? View.VISIBLE : View.GONE
            );

            holder.btnEdit.setOnClickListener(v ->
                    startEditingRegion(region)
            );

            holder.btnSubmit.setOnClickListener(v ->
                    confirmSubmitForApproval(region)
            );
        }

        @Override
        public int getItemCount() {
            return regions.size();
        }

        class RegionViewHolder extends RecyclerView.ViewHolder {

            TextView tvDetails;
            Button btnEdit;
            Button btnSubmit;

            RegionViewHolder(
                    @NonNull View itemView,
                    TextView tvDetails,
                    Button btnEdit,
                    Button btnSubmit) {

                super(itemView);

                this.tvDetails = tvDetails;
                this.btnEdit = btnEdit;
                this.btnSubmit = btnSubmit;
            }
        }
    }
}
