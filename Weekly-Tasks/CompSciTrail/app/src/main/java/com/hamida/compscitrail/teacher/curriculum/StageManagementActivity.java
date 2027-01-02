
package com.hamida.compscitrail.teacher.curriculum;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.hamida.compscitrail.R;
import com.hamida.compscitrail.models.RegionModel;
import com.hamida.compscitrail.models.StageModel;
import com.hamida.compscitrail.services.CurriculumService;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.List;

public class StageManagementActivity extends AppCompatActivity {

    private Spinner spinnerRegions;
    private EditText etStageName, etStageDescription;
    private Button btnAddStage;
    private ProgressBar progressBarStages;
    private TextView tvEmptyStages;
    private RecyclerView rvStages;

    private FirebaseFirestore db;
    private FirebaseAuth auth;
    private CurriculumService curriculumService;

    private final List<RegionModel> regionList = new ArrayList<>();
    private final List<String> regionNames = new ArrayList<>();
    private final List<StageModel> stageList = new ArrayList<>();

    private StageAdapter adapter;
    private ArrayAdapter<String> regionAdapter;

    private ListenerRegistration regionListener;
    private ListenerRegistration stageListener;

    private String editingStageId = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_stage_management);

        initializeViews();

        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();
        curriculumService = new CurriculumService();

        setupRegionSpinner();
        setupStageRecyclerView();

        btnAddStage.setOnClickListener(v -> {
            if (editingStageId == null) {
                addStage();
            } else {
                updateStage();
            }
        });

        loadRegions();
    }

    private void initializeViews() {

        spinnerRegions = findViewById(R.id.spinnerRegions);

        etStageName = findViewById(R.id.etStageName);
        etStageDescription = findViewById(R.id.etStageDescription);

        btnAddStage = findViewById(R.id.btnAddStage);

        progressBarStages = findViewById(R.id.progressBarStages);
        tvEmptyStages = findViewById(R.id.tvEmptyStages);

        rvStages = findViewById(R.id.rvStages);
    }

    // Region dropdown
    private void setupRegionSpinner() {

        regionNames.add("Select Region");

        regionAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                regionNames
        );

        regionAdapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spinnerRegions.setAdapter(regionAdapter);

        spinnerRegions.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {

                    @Override
                    public void onItemSelected(
                            AdapterView<?> parent,
                            View view,
                            int position,
                            long id) {

                        if (position > 0 &&
                                position <= regionList.size()) {

                            RegionModel selectedRegion =
                                    regionList.get(position - 1);

                            loadStages(selectedRegion.getRegionId());

                        } else {

                            if (stageListener != null) {
                                stageListener.remove();
                                stageListener = null;
                            }

                            stageList.clear();
                            adapter.notifyDataSetChanged();

                            rvStages.setVisibility(View.GONE);

                            tvEmptyStages.setText(
                                    "Select a region to view stages."
                            );

                            tvEmptyStages.setVisibility(View.VISIBLE);
                        }
                    }

                    @Override
                    public void onNothingSelected(
                            AdapterView<?> parent) {
                    }
                }
        );
    }

    // RecyclerView setup
    private void setupStageRecyclerView() {

        adapter = new StageAdapter(stageList);

        rvStages.setLayoutManager(
                new LinearLayoutManager(this)
        );

        rvStages.setAdapter(adapter);
    }

    // Load teacher regions
    private void loadRegions() {

        if (auth.getCurrentUser() == null) {

            Toast.makeText(
                    this,
                    "Please login first.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        String userId = auth.getCurrentUser().getUid();

        regionListener = db.collection("curriculum_regions")
                .whereEqualTo("createdBy", userId)
                .addSnapshotListener((snapshots, error) -> {

                    if (error != null) {

                        Toast.makeText(
                                this,
                                "Unable to load regions: "
                                        + error.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();

                        return;
                    }

                    regionList.clear();
                    regionNames.clear();

                    regionNames.add("Select Region");

                    if (snapshots != null) {

                        for (DocumentSnapshot document :
                                snapshots.getDocuments()) {

                            RegionModel region =
                                    document.toObject(RegionModel.class);

                            if (region != null) {

                                region.setRegionId(document.getId());

                                regionList.add(region);
                                regionNames.add(region.getName());
                            }
                        }
                    }

                    regionAdapter.notifyDataSetChanged();

                    spinnerRegions.setSelection(0);

                    if (regionList.isEmpty()) {

                        if (stageListener != null) {
                            stageListener.remove();
                            stageListener = null;
                        }

                        stageList.clear();
                        adapter.notifyDataSetChanged();

                        rvStages.setVisibility(View.GONE);

                        tvEmptyStages.setText(
                                "Create a region before adding stages."
                        );

                        tvEmptyStages.setVisibility(View.VISIBLE);
                    }
                });
    }

    // Validate stage fields
    private boolean validateStage(
            String stageName,
            String description) {

        if (stageName.isEmpty()) {

            etStageName.setError("Stage name is required");
            etStageName.requestFocus();

            return false;
        }

        if (stageName.length() < 2 ||
                stageName.length() > 100) {

            etStageName.setError(
                    "Stage name must be 2–100 characters."
            );

            etStageName.requestFocus();

            return false;
        }

        if (description.isEmpty() ||
                description.length() > 1000) {

            etStageDescription.setError(
                    "Description is required and must not exceed 1000 characters."
            );

            etStageDescription.requestFocus();

            return false;
        }

        return true;
    }

    // Add stage
    private void addStage() {

        int selectedPosition =
                spinnerRegions.getSelectedItemPosition();

        if (selectedPosition <= 0 ||
                selectedPosition > regionList.size()) {

            Toast.makeText(
                    this,
                    "Please select a region.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        String stageName =
                etStageName.getText().toString().trim();

        String description =
                etStageDescription.getText().toString().trim();

        if (!validateStage(stageName, description)) {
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

        RegionModel selectedRegion =
                regionList.get(selectedPosition - 1);

        btnAddStage.setEnabled(false);
        btnAddStage.setText("Saving...");

        progressBarStages.setVisibility(View.VISIBLE);

        curriculumService.addStage(
                selectedRegion.getRegionId(),
                stageName,
                description,

                stageId -> {

                    progressBarStages.setVisibility(View.GONE);

                    btnAddStage.setEnabled(true);
                    btnAddStage.setText("Add Stage");

                    etStageName.setText("");
                    etStageDescription.setText("");

                    Toast.makeText(
                            this,
                            "Stage added successfully!",
                            Toast.LENGTH_SHORT
                    ).show();
                },

                exception -> {

                    progressBarStages.setVisibility(View.GONE);

                    btnAddStage.setEnabled(true);
                    btnAddStage.setText("Add Stage");

                    Toast.makeText(
                            this,
                            "Failed: " + exception.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                }
        );
    }

    // Load stages for selected region
    private void loadStages(String regionId) {

        if (stageListener != null) {
            stageListener.remove();
            stageListener = null;
        }

        if (auth.getCurrentUser() == null) {
            return;
        }

        String userId = auth.getCurrentUser().getUid();

        progressBarStages.setVisibility(View.VISIBLE);
        tvEmptyStages.setVisibility(View.GONE);

        stageListener = db.collection("curriculum_stages")
                .whereEqualTo("regionId", regionId)
                .whereEqualTo("createdBy", userId)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .addSnapshotListener((snapshots, error) -> {

                    progressBarStages.setVisibility(View.GONE);

                    if (error != null) {

                        tvEmptyStages.setText(
                                "Unable to load stages."
                        );

                        tvEmptyStages.setVisibility(View.VISIBLE);

                        Toast.makeText(
                                this,
                                error.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();

                        return;
                    }

                    stageList.clear();

                    if (snapshots != null) {

                        for (DocumentSnapshot document :
                                snapshots.getDocuments()) {

                            StageModel stage =
                                    document.toObject(StageModel.class);

                            if (stage != null) {

                                stage.setStageId(document.getId());

                                stageList.add(stage);
                            }
                        }
                    }

                    adapter.notifyDataSetChanged();

                    boolean empty = stageList.isEmpty();

                    tvEmptyStages.setText(
                            "No stages available for this region."
                    );

                    tvEmptyStages.setVisibility(
                            empty ? View.VISIBLE : View.GONE
                    );

                    rvStages.setVisibility(
                            empty ? View.GONE : View.VISIBLE
                    );
                });
    }

    // Load selected Draft stage into form
    private void startEditingStage(StageModel stage) {

        if (!"draft".equalsIgnoreCase(
                stage.getPublicationStatus())) {

            Toast.makeText(
                    this,
                    "Only Draft stages can be edited.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        editingStageId = stage.getStageId();

        etStageName.setText(stage.getName());
        etStageDescription.setText(stage.getDescription());

        // Keep the stage's existing Region selected.
        for (int i = 0; i < regionList.size(); i++) {

            if (regionList.get(i).getRegionId()
                    .equals(stage.getRegionId())) {

                spinnerRegions.setSelection(i + 1);
                break;
            }
        }

        btnAddStage.setText("Update Stage");

        Toast.makeText(
                this,
                "Edit the stage details and tap Update Stage.",
                Toast.LENGTH_LONG
        ).show();
    }

    // Update existing Draft stage
    private void updateStage() {

        if (editingStageId == null) {
            return;
        }

        String stageName =
                etStageName.getText().toString().trim();

        String description =
                etStageDescription.getText().toString().trim();

        if (!validateStage(stageName, description)) {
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

        btnAddStage.setEnabled(false);
        btnAddStage.setText("Updating...");

        progressBarStages.setVisibility(View.VISIBLE);

        db.collection("curriculum_stages")
                .document(editingStageId)
                .get()
                .addOnSuccessListener(document -> {

                    if (!document.exists()) {

                        finishStageUpdate(
                                false,
                                "Stage no longer exists."
                        );

                        return;
                    }

                    String owner =
                            document.getString("createdBy");

                    String status =
                            document.getString("publicationStatus");

                    String currentUserId =
                            auth.getCurrentUser().getUid();

                    if (!currentUserId.equals(owner) ||
                            !"draft".equalsIgnoreCase(status)) {

                        finishStageUpdate(
                                false,
                                "You cannot edit this stage."
                        );

                        return;
                    }

                    db.collection("curriculum_stages")
                            .document(editingStageId)
                            .update(
                                    "name", stageName,
                                    "description", description,
                                    "updatedAt",
                                    FieldValue.serverTimestamp()
                            )
                            .addOnSuccessListener(unused -> {

                                finishStageUpdate(
                                        true,
                                        "Stage updated successfully!"
                                );
                            })
                            .addOnFailureListener(error -> {

                                finishStageUpdate(
                                        false,
                                        "Update failed: "
                                                + error.getMessage()
                                );
                            });
                })
                .addOnFailureListener(error -> {

                    finishStageUpdate(
                            false,
                            "Unable to verify stage: "
                                    + error.getMessage()
                    );
                });
    }

    private void finishStageUpdate(
            boolean success,
            String message) {

        progressBarStages.setVisibility(View.GONE);

        btnAddStage.setEnabled(true);

        Toast.makeText(
                this,
                message,
                success ? Toast.LENGTH_SHORT : Toast.LENGTH_LONG
        ).show();

        if (success) {

            resetEditMode();

        } else {
            btnAddStage.setText("Update Stage");
        }
    }

    // Reset editing form
    private void resetEditMode() {

        editingStageId = null;

        etStageName.setText("");
        etStageDescription.setText("");

        btnAddStage.setText("Add Stage");
        btnAddStage.setEnabled(true);
    }

    // Confirm stage submission
    private void confirmSubmitForApproval(StageModel stage) {

        if (auth.getCurrentUser() == null) {

            Toast.makeText(
                    this,
                    "Please login again.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        new AlertDialog.Builder(this)
                .setTitle("Submit Stage")
                .setMessage(
                        "Are you sure you want to submit \""
                                + stage.getName()
                                + "\" for Admin approval?"
                )
                .setPositiveButton("Submit", (dialog, which) ->
                        submitStage(stage)
                )
                .setNegativeButton("Cancel", null)
                .show();
    }

    // Submit Draft stage for approval
    private void submitStage(StageModel stage) {

        if (!"draft".equalsIgnoreCase(
                stage.getPublicationStatus())) {

            Toast.makeText(
                    this,
                    "Only Draft stages can be submitted.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        curriculumService.submitStageForApproval(
                stage.getStageId(),

                unused -> Toast.makeText(
                        this,
                        "Stage submitted for approval.",
                        Toast.LENGTH_SHORT
                ).show(),

                error -> Toast.makeText(
                        this,
                        "Submission failed: " + error.getMessage(),
                        Toast.LENGTH_LONG
                ).show()
        );
    }

    // Stage RecyclerView Adapter
    private class StageAdapter
            extends RecyclerView.Adapter<StageAdapter.StageViewHolder> {

        private final List<StageModel> stages;

        StageAdapter(List<StageModel> stages) {
            this.stages = stages;
        }

        @NonNull
        @Override
        public StageViewHolder onCreateViewHolder(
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
            tvDetails.setTextColor(0xFF243B64);

            Button btnEdit = new Button(
                    parent.getContext()
            );

            btnEdit.setText("Edit Stage");

            Button btnSubmit = new Button(
                    parent.getContext()
            );

            btnSubmit.setText("Submit for Approval");

            container.addView(tvDetails);
            container.addView(btnEdit);
            container.addView(btnSubmit);

            return new StageViewHolder(
                    container,
                    tvDetails,
                    btnEdit,
                    btnSubmit
            );
        }

        @Override
        public void onBindViewHolder(
                @NonNull StageViewHolder holder,
                int position) {

            StageModel stage = stages.get(position);

            String status = stage.getPublicationStatus();

            holder.tvDetails.setText(
                    stage.getName()
                            + "\n\n"
                            + stage.getDescription()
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
                    startEditingStage(stage)
            );

            holder.btnSubmit.setOnClickListener(v ->
                    confirmSubmitForApproval(stage)
            );
        }

        @Override
        public int getItemCount() {
            return stages.size();
        }

        class StageViewHolder extends RecyclerView.ViewHolder {

            TextView tvDetails;
            Button btnEdit;
            Button btnSubmit;

            StageViewHolder(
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

    @Override
    protected void onDestroy() {
        super.onDestroy();

        if (regionListener != null) {
            regionListener.remove();
        }

        if (stageListener != null) {
            stageListener.remove();
        }
    }
}
