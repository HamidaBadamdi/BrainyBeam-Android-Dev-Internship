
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
import com.hamida.compscitrail.models.SubjectModel;
import com.hamida.compscitrail.services.CurriculumService;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class SubjectManagementActivity extends AppCompatActivity {

    private Spinner spinnerRegions, spinnerStages;
    private EditText etSubjectName, etSubjectDescription;
    private Button btnAddSubject;
    private ProgressBar progressBarSubjects;
    private TextView tvEmptySubjects;
    private RecyclerView rvSubjects;

    private FirebaseFirestore db;
    private FirebaseAuth auth;
    private CurriculumService curriculumService;

    private final List<RegionModel> regionList = new ArrayList<>();
    private final List<StageModel> stageList = new ArrayList<>();
    private final List<SubjectModel> subjectList = new ArrayList<>();

    private final List<String> regionNames = new ArrayList<>();
    private final List<String> stageNames = new ArrayList<>();

    private ArrayAdapter<String> regionAdapter;
    private ArrayAdapter<String> stageAdapter;
    private SubjectAdapter subjectAdapter;

    private ListenerRegistration regionListener;
    private ListenerRegistration stageListener;
    private ListenerRegistration subjectListener;

    private boolean initialRegionSelection = true;

    private String selectedRegionId;
    private String selectedStageId;
    private String editingSubjectId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_subject_management);

        initializeViews();
        initializeFirebase();
        setupSpinners();
        setupRecyclerView();
        setupListeners();

        loadRegions();
    }

    private void initializeViews() {

        spinnerRegions = findViewById(R.id.spinnerSubjectRegions);
        spinnerStages = findViewById(R.id.spinnerSubjectStages);

        etSubjectName = findViewById(R.id.etSubjectName);
        etSubjectDescription = findViewById(R.id.etSubjectDescription);

        btnAddSubject = findViewById(R.id.btnAddSubject);

        progressBarSubjects = findViewById(R.id.progressBarSubjects);
        tvEmptySubjects = findViewById(R.id.tvEmptySubjects);

        rvSubjects = findViewById(R.id.rvSubjects);
    }

    private void initializeFirebase() {

        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();

        curriculumService = new CurriculumService();
    }

    private void setupSpinners() {

        regionNames.clear();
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

        stageNames.clear();
        stageNames.add("Select Stage");

        stageAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                stageNames
        );

        stageAdapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spinnerStages.setAdapter(stageAdapter);

        spinnerRegions.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {

                    @Override
                    public void onItemSelected(
                            AdapterView<?> parent,
                            View view,
                            int position,
                            long id) {

                        if (position == 0) {
                            selectedRegionId = null;
                            clearStages();
                            return;
                        }

                        if (position <= regionList.size()) {

                            RegionModel region =
                                    regionList.get(position - 1);

                            String newRegionId = region.getRegionId();

                            if (!newRegionId.equals(selectedRegionId)) {

                                selectedRegionId = newRegionId;

                                loadStages(selectedRegionId);
                            }
                        }
                    }

                    @Override
                    public void onNothingSelected(AdapterView<?> parent) {
                    }
                }
        );

        spinnerStages.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {

                    @Override
                    public void onItemSelected(
                            AdapterView<?> parent,
                            View view,
                            int position,
                            long id) {

                        if (position == 0) {

                            selectedStageId = null;

                            clearSubjects(
                                    "Select a stage to view subjects."
                            );

                            return;
                        }

                        if (position <= stageList.size()) {

                            StageModel stage =
                                    stageList.get(position - 1);

                            String newStageId = stage.getStageId();

                            if (!newStageId.equals(selectedStageId)) {

                                selectedStageId = newStageId;

                                loadSubjects(
                                        selectedRegionId,
                                        selectedStageId
                                );
                            }
                        }
                    }

                    @Override
                    public void onNothingSelected(AdapterView<?> parent) {
                    }
                }
        );
    }

    private void setupRecyclerView() {

        rvSubjects.setLayoutManager(
                new LinearLayoutManager(this)
        );

        subjectAdapter = new SubjectAdapter(subjectList);

        rvSubjects.setAdapter(subjectAdapter);
    }

    private void setupListeners() {

        btnAddSubject.setOnClickListener(v -> {

            if (editingSubjectId == null) {
                addSubject();
            } else {
                updateSubject();
            }
        });
    }

    // =====================================
    // LOAD REGIONS
    // =====================================

    private void loadRegions() {

        if (auth.getCurrentUser() == null) {

            Toast.makeText(
                    this,
                    "Please log in again.",
                    Toast.LENGTH_SHORT
            ).show();

            finish();
            return;
        }

        String userId = auth.getCurrentUser().getUid();

        regionListener = db.collection("curriculum_regions")
                .whereEqualTo("createdBy", userId)
                .addSnapshotListener((value, error) -> {

                    if (error != null) {

                        Toast.makeText(
                                this,
                                "Unable to load regions.",
                                Toast.LENGTH_SHORT
                        ).show();

                        return;
                    }

                    if (value == null) return;

                    regionList.clear();
                    regionNames.clear();

                    regionNames.add("Select Region");

                    for (DocumentSnapshot document : value.getDocuments()) {

                        RegionModel region =
                                document.toObject(RegionModel.class);

                        if (region != null) {

                            region.setRegionId(document.getId());

                            regionList.add(region);
                            regionNames.add(region.getName());
                        }
                    }

                    regionAdapter.notifyDataSetChanged();

                    if (regionList.isEmpty()) {

                        selectedRegionId = null;

                        clearStages();

                        clearSubjects(
                                "Create a region and stage before adding subjects."
                        );

                    } else if (initialRegionSelection) {

                        initialRegionSelection = false;
                        spinnerRegions.setSelection(0);
                    }
                });
    }

    // =====================================
    // LOAD STAGES
    // =====================================

    private void loadStages(String regionId) {

        if (stageListener != null) {
            stageListener.remove();
            stageListener = null;
        }

        stageList.clear();
        stageNames.clear();
        stageNames.add("Select Stage");

        stageAdapter.notifyDataSetChanged();

        selectedStageId = null;

        clearSubjects("Select a stage to view subjects.");

        if (auth.getCurrentUser() == null) return;

        String userId = auth.getCurrentUser().getUid();

        stageListener = db.collection("curriculum_stages")
                .whereEqualTo("regionId", regionId)
                .whereEqualTo("createdBy", userId)
                .addSnapshotListener((value, error) -> {

                    if (error != null) {

                        Toast.makeText(
                                this,
                                "Unable to load stages.",
                                Toast.LENGTH_SHORT
                        ).show();

                        return;
                    }

                    if (value == null) return;

                    stageList.clear();
                    stageNames.clear();

                    stageNames.add("Select Stage");

                    for (DocumentSnapshot document : value.getDocuments()) {

                        StageModel stage =
                                document.toObject(StageModel.class);

                        if (stage != null) {

                            stage.setStageId(document.getId());

                            stageList.add(stage);
                            stageNames.add(stage.getName());
                        }
                    }

                    stageAdapter.notifyDataSetChanged();

                    spinnerStages.setSelection(0);

                    if (stageList.isEmpty()) {

                        clearSubjects(
                                "No stages found. Add a stage first."
                        );
                    }
                });
    }

    // =====================================
    // LOAD SUBJECTS
    // =====================================

    private void loadSubjects(String regionId, String stageId) {

        if (subjectListener != null) {
            subjectListener.remove();
            subjectListener = null;
        }

        subjectList.clear();
        subjectAdapter.notifyDataSetChanged();

        progressBarSubjects.setVisibility(View.VISIBLE);
        rvSubjects.setVisibility(View.GONE);
        tvEmptySubjects.setVisibility(View.GONE);

        if (auth.getCurrentUser() == null) {

            progressBarSubjects.setVisibility(View.GONE);
            return;
        }

        String userId = auth.getCurrentUser().getUid();

        subjectListener = db.collection("curriculum_subjects")
                .whereEqualTo("regionId", regionId)
                .whereEqualTo("stageId", stageId)
                .whereEqualTo("createdBy", userId)
                .addSnapshotListener((value, error) -> {

                    progressBarSubjects.setVisibility(View.GONE);

                    if (error != null) {

                        clearSubjects("Unable to load subjects.");

                        Toast.makeText(
                                this,
                                "Failed to load subjects.",
                                Toast.LENGTH_SHORT
                        ).show();

                        return;
                    }

                    if (value == null) return;

                    subjectList.clear();

                    for (DocumentSnapshot document : value.getDocuments()) {

                        SubjectModel subject =
                                document.toObject(SubjectModel.class);

                        if (subject != null) {

                            subject.setSubjectId(document.getId());

                            subjectList.add(subject);
                        }
                    }

                    subjectAdapter.notifyDataSetChanged();

                    if (subjectList.isEmpty()) {

                        clearSubjects(
                                "No subjects added for this stage yet."
                        );

                    } else {

                        tvEmptySubjects.setVisibility(View.GONE);
                        rvSubjects.setVisibility(View.VISIBLE);
                    }
                });
    }

    // =====================================
    // ADD SUBJECT
    // =====================================

    private void addSubject() {

        if (selectedRegionId == null) {

            Toast.makeText(
                    this,
                    "Please select a region.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        if (selectedStageId == null) {

            Toast.makeText(
                    this,
                    "Please select a stage.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        String name = etSubjectName.getText()
                .toString().trim();

        String description = etSubjectDescription.getText()
                .toString().trim();

        if (!validateSubject(name, description)) return;

        if (auth.getCurrentUser() == null) {

            Toast.makeText(
                    this,
                    "Please log in again.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        btnAddSubject.setEnabled(false);
        progressBarSubjects.setVisibility(View.VISIBLE);

        curriculumService.addSubject(
                selectedRegionId,
                selectedStageId,
                name,
                description,

                subjectId -> {

                    progressBarSubjects.setVisibility(View.GONE);
                    btnAddSubject.setEnabled(true);

                    etSubjectName.setText("");
                    etSubjectDescription.setText("");

                    Toast.makeText(
                            this,
                            "Subject added successfully.",
                            Toast.LENGTH_SHORT
                    ).show();
                },

                exception -> {

                    progressBarSubjects.setVisibility(View.GONE);
                    btnAddSubject.setEnabled(true);

                    Toast.makeText(
                            this,
                            "Failed to add subject: "
                                    + exception.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                }
        );
    }

    // =====================================
    // EDIT SUBJECT
    // =====================================

    private void startEditingSubject(SubjectModel subject) {

        if (!"draft".equalsIgnoreCase(
                subject.getPublicationStatus())) {

            Toast.makeText(
                    this,
                    "Only Draft subjects can be edited.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        editingSubjectId = subject.getSubjectId();

        etSubjectName.setText(subject.getName());
        etSubjectDescription.setText(subject.getDescription());

        btnAddSubject.setText("Update Subject");

        Toast.makeText(
                this,
                "Edit the subject details and tap Update Subject.",
                Toast.LENGTH_LONG
        ).show();
    }

    private void updateSubject() {

        if (editingSubjectId == null) return;

        String name = etSubjectName.getText()
                .toString().trim();

        String description = etSubjectDescription.getText()
                .toString().trim();

        if (!validateSubject(name, description)) return;

        if (auth.getCurrentUser() == null) {

            Toast.makeText(
                    this,
                    "Please log in again.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        btnAddSubject.setEnabled(false);
        progressBarSubjects.setVisibility(View.VISIBLE);

        db.collection("curriculum_subjects")
                .document(editingSubjectId)
                .get()
                .addOnSuccessListener(document -> {

                    if (!document.exists()) {

                        finishSubjectUpdate(
                                false,
                                "Subject no longer exists."
                        );

                        return;
                    }

                    String currentStatus =
                            document.getString("publicationStatus");

                    String owner =
                            document.getString("createdBy");

                    String currentUserId =
                            auth.getCurrentUser().getUid();

                    if (!"draft".equalsIgnoreCase(currentStatus)
                            || !currentUserId.equals(owner)) {

                        finishSubjectUpdate(
                                false,
                                "This subject cannot be edited."
                        );

                        return;
                    }

                    // Update only fields permitted by Firestore rules.
                    db.collection("curriculum_subjects")
                            .document(editingSubjectId)
                            .update(
                                    "name", name,
                                    "description", description,
                                    "updatedAt",
                                    FieldValue.serverTimestamp()
                            )
                            .addOnSuccessListener(unused -> {

                                finishSubjectUpdate(
                                        true,
                                        "Subject updated successfully."
                                );
                            })
                            .addOnFailureListener(error -> {

                                finishSubjectUpdate(
                                        false,
                                        "Update failed: "
                                                + error.getMessage()
                                );
                            });
                })
                .addOnFailureListener(error -> {

                    finishSubjectUpdate(
                            false,
                            "Unable to verify subject: "
                                    + error.getMessage()
                    );
                });
    }

    private void finishSubjectUpdate(
            boolean success,
            String message) {

        progressBarSubjects.setVisibility(View.GONE);
        btnAddSubject.setEnabled(true);

        Toast.makeText(
                this,
                message,
                success ? Toast.LENGTH_SHORT : Toast.LENGTH_LONG
        ).show();

        if (success) {
            resetEditMode();
        }
    }

    private void resetEditMode() {

        editingSubjectId = null;

        etSubjectName.setText("");
        etSubjectDescription.setText("");

        btnAddSubject.setText("Add Subject");
        btnAddSubject.setEnabled(true);
    }

    // =====================================
    // VALIDATION
    // =====================================

    private boolean validateSubject(
            String name,
            String description) {

        if (name.length() < 2 || name.length() > 100) {

            etSubjectName.setError(
                    "Subject name must be 2–100 characters."
            );

            etSubjectName.requestFocus();

            return false;
        }

        if (description.isEmpty() || description.length() > 1000) {

            etSubjectDescription.setError(
                    "Description is required and must not exceed 1000 characters."
            );

            etSubjectDescription.requestFocus();

            return false;
        }

        return true;
    }

    // =====================================
    // CLEAR DATA
    // =====================================

    private void clearStages() {

        if (stageListener != null) {
            stageListener.remove();
            stageListener = null;
        }

        stageList.clear();
        stageNames.clear();
        stageNames.add("Select Stage");

        if (stageAdapter != null) {
            stageAdapter.notifyDataSetChanged();
        }

        selectedStageId = null;

        if (spinnerStages != null) {
            spinnerStages.setSelection(0);
        }

        clearSubjects("Select a stage to view subjects.");
    }

    private void clearSubjects(String message) {

        if (subjectListener != null) {
            subjectListener.remove();
            subjectListener = null;
        }

        subjectList.clear();

        if (subjectAdapter != null) {
            subjectAdapter.notifyDataSetChanged();
        }

        progressBarSubjects.setVisibility(View.GONE);
        rvSubjects.setVisibility(View.GONE);

        tvEmptySubjects.setText(message);
        tvEmptySubjects.setVisibility(View.VISIBLE);
    }

    // =====================================
    // SUBJECT ADAPTER
    // =====================================

    private class SubjectAdapter
            extends RecyclerView.Adapter<SubjectAdapter.SubjectViewHolder> {

        private final List<SubjectModel> subjects;

        SubjectAdapter(List<SubjectModel> subjects) {
            this.subjects = subjects;
        }

        @NonNull
        @Override
        public SubjectViewHolder onCreateViewHolder(
                @NonNull ViewGroup parent,
                int viewType) {

            LinearLayout container = new LinearLayout(
                    SubjectManagementActivity.this
            );

            container.setOrientation(LinearLayout.VERTICAL);
            container.setPadding(20, 18, 20, 18);

            container.setBackgroundColor(
                    android.graphics.Color.WHITE
            );

            RecyclerView.LayoutParams params =
                    new RecyclerView.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT
                    );

            params.setMargins(0, 0, 0, 16);

            container.setLayoutParams(params);

            TextView tvName = new TextView(
                    SubjectManagementActivity.this
            );

            tvName.setTextSize(17);

            tvName.setTextColor(
                    android.graphics.Color.parseColor("#243B64")
            );

            tvName.setTypeface(
                    null,
                    android.graphics.Typeface.BOLD
            );

            TextView tvDescription = new TextView(
                    SubjectManagementActivity.this
            );

            tvDescription.setTextSize(14);

            tvDescription.setTextColor(
                    android.graphics.Color.parseColor("#77839A")
            );

            TextView tvStatus = new TextView(
                    SubjectManagementActivity.this
            );

            tvStatus.setTextSize(13);
            tvStatus.setPadding(0, 12, 0, 12);

            Button btnEdit = new Button(
                    SubjectManagementActivity.this
            );

            btnEdit.setText("Edit");

            Button btnSubmit = new Button(
                    SubjectManagementActivity.this
            );

            btnSubmit.setText("Submit for Approval");

            container.addView(tvName);
            container.addView(tvDescription);
            container.addView(tvStatus);
            container.addView(btnEdit);
            container.addView(btnSubmit);

            return new SubjectViewHolder(
                    container,
                    tvName,
                    tvDescription,
                    tvStatus,
                    btnEdit,
                    btnSubmit
            );
        }

        @Override
        public void onBindViewHolder(
                @NonNull SubjectViewHolder holder,
                int position) {

            SubjectModel subject = subjects.get(position);

            holder.tvName.setText(subject.getName());

            holder.tvDescription.setText(
                    subject.getDescription()
            );

            String status = subject.getPublicationStatus();

            if (status == null) {
                status = "draft";
            }

            holder.tvStatus.setText(
                    "Publication Status: "
                            + status.toUpperCase(Locale.ROOT)
            );

            boolean isDraft =
                    "draft".equalsIgnoreCase(status);

            holder.btnEdit.setVisibility(
                    isDraft ? View.VISIBLE : View.GONE
            );

            holder.btnEdit.setOnClickListener(v ->
                    startEditingSubject(subject)
            );

            if (isDraft) {

                holder.btnSubmit.setVisibility(View.VISIBLE);
                holder.btnSubmit.setEnabled(true);

                holder.btnSubmit.setOnClickListener(v -> {

                    new AlertDialog.Builder(
                            SubjectManagementActivity.this
                    )
                            .setTitle("Submit Subject")
                            .setMessage(
                                    "Are you sure you want to submit this subject for approval?"
                            )
                            .setNegativeButton("Cancel", (dialog, which) ->
                                    dialog.dismiss()
                            )
                            .setPositiveButton("Submit", (dialog, which) -> {

                                holder.btnSubmit.setEnabled(false);

                                curriculumService.submitSubjectForApproval(
                                        subject.getSubjectId(),

                                        result -> {

                                            holder.btnSubmit.setEnabled(true);

                                            Toast.makeText(
                                                    SubjectManagementActivity.this,
                                                    "Subject submitted for approval.",
                                                    Toast.LENGTH_SHORT
                                            ).show();
                                        },

                                        exception -> {

                                            holder.btnSubmit.setEnabled(true);

                                            Toast.makeText(
                                                    SubjectManagementActivity.this,
                                                    "Submission failed: "
                                                            + exception.getMessage(),
                                                    Toast.LENGTH_LONG
                                            ).show();
                                        }
                                );
                            })
                            .show();
                });

            } else {

                holder.btnSubmit.setVisibility(View.GONE);
                holder.btnSubmit.setOnClickListener(null);
            }
        }

        @Override
        public int getItemCount() {
            return subjects.size();
        }

        class SubjectViewHolder extends RecyclerView.ViewHolder {

            TextView tvName;
            TextView tvDescription;
            TextView tvStatus;

            Button btnEdit;
            Button btnSubmit;

            SubjectViewHolder(
                    @NonNull View itemView,
                    TextView tvName,
                    TextView tvDescription,
                    TextView tvStatus,
                    Button btnEdit,
                    Button btnSubmit) {

                super(itemView);

                this.tvName = tvName;
                this.tvDescription = tvDescription;
                this.tvStatus = tvStatus;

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

        if (subjectListener != null) {
            subjectListener.remove();
        }
    }
}
