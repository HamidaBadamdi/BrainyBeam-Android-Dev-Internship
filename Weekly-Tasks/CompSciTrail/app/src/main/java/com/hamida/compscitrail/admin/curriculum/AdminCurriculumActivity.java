
package com.hamida.compscitrail.admin.curriculum;

import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.ViewGroup;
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
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class AdminCurriculumActivity extends AppCompatActivity {

    private EditText etSearchCurriculum;
    private Spinner spinnerCurriculumStatus;
    private TextView tvCurriculumSummary;
    private TextView tvEmptyAdminCurriculum;
    private ProgressBar progressBarAdminCurriculum;
    private RecyclerView rvAdminCurriculum;

    private LinearLayout sectionLayout;
    private Button btnSubjects;
    private Button btnRegions;
    private Button btnStages;

    private FirebaseFirestore db;

    private final List<SubjectModel> allSubjects = new ArrayList<>();
    private final List<SubjectModel> filteredSubjects = new ArrayList<>();

    private final List<RegionModel> allRegions = new ArrayList<>();
    private final List<RegionModel> filteredRegions = new ArrayList<>();

    private final List<StageModel> allStages = new ArrayList<>();
    private final List<StageModel> filteredStages = new ArrayList<>();

    private final Map<String, String> regionNameCache = new HashMap<>();
    private final Map<String, String> stageNameCache = new HashMap<>();

    private CurriculumAdapter adapter;

    private ListenerRegistration subjectListener;
    private ListenerRegistration regionListener;
    private ListenerRegistration stageListener;

    private String selectedSection = "subjects";
    private String selectedStatus = "All Statuses";
    private String searchText = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_curriculum);

        initializeViews();
        initializeFirebase();
        setupSectionButtons();
        setupStatusSpinner();
        setupRecyclerView();
        setupSearch();

        loadSubjects();
        loadRegions();
        loadStages();
    }

    private void initializeViews() {
        etSearchCurriculum = findViewById(R.id.etSearchCurriculum);
        spinnerCurriculumStatus = findViewById(R.id.spinnerCurriculumStatus);
        tvCurriculumSummary = findViewById(R.id.tvCurriculumSummary);
        tvEmptyAdminCurriculum = findViewById(R.id.tvEmptyAdminCurriculum);
        progressBarAdminCurriculum = findViewById(R.id.progressBarAdminCurriculum);
        rvAdminCurriculum = findViewById(R.id.rvAdminCurriculum);
    }

    private void initializeFirebase() {
        db = FirebaseFirestore.getInstance();
    }

    private void setupSectionButtons() {

        sectionLayout = new LinearLayout(this);
        sectionLayout.setOrientation(LinearLayout.HORIZONTAL);
        sectionLayout.setPadding(0, 12, 0, 12);

        btnSubjects = createSectionButton("Subjects");
        btnRegions = createSectionButton("Regions");
        btnStages = createSectionButton("Stages");

        sectionLayout.addView(btnSubjects,
                new LinearLayout.LayoutParams(0,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 1));

        sectionLayout.addView(btnRegions,
                new LinearLayout.LayoutParams(0,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 1));

        sectionLayout.addView(btnStages,
                new LinearLayout.LayoutParams(0,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 1));

        ViewGroup parent = (ViewGroup) rvAdminCurriculum.getParent();

        int index = parent.indexOfChild(rvAdminCurriculum);
        parent.addView(sectionLayout, index);

        btnSubjects.setOnClickListener(v -> selectSection("subjects"));
        btnRegions.setOnClickListener(v -> selectSection("regions"));
        btnStages.setOnClickListener(v -> selectSection("stages"));

        updateSectionButtons();
    }

    private Button createSectionButton(String title) {

        Button button = new Button(this);
        button.setText(title);
        button.setTextSize(12);
        button.setAllCaps(false);

        return button;
    }

    private void selectSection(String section) {

        selectedSection = section;
        searchText = "";

        etSearchCurriculum.setText("");

        updateSectionButtons();
        applyFilters();
    }

    private void updateSectionButtons() {

        btnSubjects.setEnabled(!selectedSection.equals("subjects"));
        btnRegions.setEnabled(!selectedSection.equals("regions"));
        btnStages.setEnabled(!selectedSection.equals("stages"));
    }

    private void setupStatusSpinner() {

        String[] statuses = {
                "All Statuses",
                "Draft",
                "Pending",
                "Published",
                "Rejected",
                "Archived"
        };

        ArrayAdapter<String> statusAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                statuses
        );

        statusAdapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spinnerCurriculumStatus.setAdapter(statusAdapter);

        spinnerCurriculumStatus.setOnItemSelectedListener(
                new android.widget.AdapterView.OnItemSelectedListener() {

                    @Override
                    public void onItemSelected(
                            android.widget.AdapterView<?> parent,
                            View view,
                            int position,
                            long id) {

                        selectedStatus = statuses[position];
                        applyFilters();
                    }

                    @Override
                    public void onNothingSelected(
                            android.widget.AdapterView<?> parent) {
                    }
                }
        );
    }

    private void setupRecyclerView() {

        rvAdminCurriculum.setLayoutManager(
                new LinearLayoutManager(this)
        );

        adapter = new CurriculumAdapter();
        rvAdminCurriculum.setAdapter(adapter);
    }

    private void setupSearch() {

        etSearchCurriculum.addTextChangedListener(new TextWatcher() {

            @Override
            public void beforeTextChanged(
                    CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(
                    CharSequence s, int start, int before, int count) {

                searchText = s.toString()
                        .trim()
                        .toLowerCase(Locale.ROOT);

                applyFilters();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    // ---------------- SUBJECTS ----------------

    private void loadSubjects() {

        subjectListener = db.collection("curriculum_subjects")
                .addSnapshotListener((value, error) -> {

                    if (error != null) {
                        showLoadError();
                        return;
                    }

                    if (value == null) return;

                    allSubjects.clear();

                    for (DocumentSnapshot document : value.getDocuments()) {

                        SubjectModel subject =
                                document.toObject(SubjectModel.class);

                        if (subject != null) {
                            subject.setSubjectId(document.getId());
                            allSubjects.add(subject);
                        }
                    }

                    applyFilters();
                });
    }

    // ---------------- REGIONS ----------------

    private void loadRegions() {

        regionListener = db.collection("curriculum_regions")
                .addSnapshotListener((value, error) -> {

                    if (error != null) {
                        showLoadError();
                        return;
                    }

                    if (value == null) return;

                    allRegions.clear();
                    regionNameCache.clear();

                    for (DocumentSnapshot document : value.getDocuments()) {

                        RegionModel region =
                                document.toObject(RegionModel.class);

                        if (region != null) {
                            region.setRegionId(document.getId());
                            allRegions.add(region);

                            if (region.getName() != null) {
                                regionNameCache.put(
                                        document.getId(),
                                        region.getName()
                                );
                            }
                        }
                    }

                    applyFilters();
                });
    }

    // ---------------- STAGES ----------------

    private void loadStages() {

        stageListener = db.collection("curriculum_stages")
                .addSnapshotListener((value, error) -> {

                    if (error != null) {
                        showLoadError();
                        return;
                    }

                    if (value == null) return;

                    allStages.clear();
                    stageNameCache.clear();

                    for (DocumentSnapshot document : value.getDocuments()) {

                        StageModel stage =
                                document.toObject(StageModel.class);

                        if (stage != null) {
                            stage.setStageId(document.getId());
                            allStages.add(stage);

                            if (stage.getName() != null) {
                                stageNameCache.put(
                                        document.getId(),
                                        stage.getName()
                                );
                            }
                        }
                    }

                    applyFilters();
                });
    }

    private void showLoadError() {

        if (isFinishing()) return;

        progressBarAdminCurriculum.setVisibility(View.GONE);

        Toast.makeText(
                this,
                "Unable to load curriculum records. Check your connection and permissions.",
                Toast.LENGTH_LONG
        ).show();
    }

    // ---------------- FILTERS ----------------

    private void applyFilters() {

        if (adapter == null) return;

        filteredSubjects.clear();
        filteredRegions.clear();
        filteredStages.clear();

        if (selectedSection.equals("subjects")) {

            for (SubjectModel subject : allSubjects) {

                String name = safeText(subject.getName());
                String status = safeStatus(subject.getPublicationStatus());

                boolean matchesSearch = name.contains(searchText);
                boolean matchesStatus = matchesStatus(status);

                if (matchesSearch && matchesStatus) {
                    filteredSubjects.add(subject);
                }
            }

        } else if (selectedSection.equals("regions")) {

            for (RegionModel region : allRegions) {

                String name = safeText(region.getName());
                String status = safeStatus(region.getPublicationStatus());

                if (name.contains(searchText) && matchesStatus(status)) {
                    filteredRegions.add(region);
                }
            }

        } else {

            for (StageModel stage : allStages) {

                String name = safeText(stage.getName());
                String status = safeStatus(stage.getPublicationStatus());

                if (name.contains(searchText) && matchesStatus(status)) {
                    filteredStages.add(stage);
                }
            }
        }

        adapter.notifyDataSetChanged();

        int count;

        if (selectedSection.equals("subjects")) {
            count = filteredSubjects.size();
        } else if (selectedSection.equals("regions")) {
            count = filteredRegions.size();
        } else {
            count = filteredStages.size();
        }

        String sectionName = selectedSection.substring(0, 1).toUpperCase(Locale.ROOT)
                + selectedSection.substring(1);

        tvCurriculumSummary.setText(
                "Total " + sectionName + ": " + count
        );

        if (count == 0) {
            rvAdminCurriculum.setVisibility(View.GONE);
            tvEmptyAdminCurriculum.setText(
                    "No " + selectedSection + " records found."
            );
            tvEmptyAdminCurriculum.setVisibility(View.VISIBLE);
        } else {
            rvAdminCurriculum.setVisibility(View.VISIBLE);
            tvEmptyAdminCurriculum.setVisibility(View.GONE);
        }
    }

    private String safeText(String value) {
        return value == null ? "" : value.toLowerCase(Locale.ROOT);
    }

    private String safeStatus(String value) {
        return value == null ? "draft" : value;
    }

    private boolean matchesStatus(String status) {

        return selectedStatus.equals("All Statuses")
                || status.equalsIgnoreCase(selectedStatus);
    }

    // ---------------- CURRICULUM NAME LOOKUP ----------------

    private void loadCurriculumNames(
            SubjectModel subject,
            TextView tvRegion,
            TextView tvStage) {

        String subjectId = subject.getSubjectId();
        String regionId = subject.getRegionId();
        String stageId = subject.getStageId();

        tvRegion.setTag(subjectId);
        tvStage.setTag(subjectId);

        tvRegion.setText("Region: Loading...");
        tvStage.setText("Stage: Loading...");

        if (regionId == null || regionId.isEmpty()) {

            tvRegion.setText("Region: Not available");

        } else if (regionNameCache.containsKey(regionId)) {

            tvRegion.setText(
                    "Region: " + regionNameCache.get(regionId)
            );

        } else {

            db.collection("curriculum_regions")
                    .document(regionId)
                    .get()
                    .addOnSuccessListener(document -> {

                        String name = document.exists()
                                ? document.getString("name")
                                : null;

                        if (name == null || name.isEmpty()) {
                            name = "Not available";
                        }

                        regionNameCache.put(regionId, name);

                        if (subjectId.equals(tvRegion.getTag())) {
                            tvRegion.setText("Region: " + name);
                        }
                    })
                    .addOnFailureListener(error -> {

                        if (subjectId.equals(tvRegion.getTag())) {
                            tvRegion.setText("Region: Not available");
                        }
                    });
        }

        if (stageId == null || stageId.isEmpty()) {

            tvStage.setText("Stage: Not available");

        } else if (stageNameCache.containsKey(stageId)) {

            tvStage.setText(
                    "Stage: " + stageNameCache.get(stageId)
            );

        } else {

            db.collection("curriculum_stages")
                    .document(stageId)
                    .get()
                    .addOnSuccessListener(document -> {

                        String name = document.exists()
                                ? document.getString("name")
                                : null;

                        if (name == null || name.isEmpty()) {
                            name = "Not available";
                        }

                        stageNameCache.put(stageId, name);

                        if (subjectId.equals(tvStage.getTag())) {
                            tvStage.setText("Stage: " + name);
                        }
                    })
                    .addOnFailureListener(error -> {

                        if (subjectId.equals(tvStage.getTag())) {
                            tvStage.setText("Stage: Not available");
                        }
                    });
        }
    }

    private void loadStageRegionName(
            StageModel stage,
            TextView textView) {

        String stageId = stage.getStageId();
        String regionId = stage.getRegionId();

        textView.setTag(stageId);
        textView.setText("Region: Loading...");

        if (regionId == null || regionId.isEmpty()) {
            textView.setText("Region: Not available");
            return;
        }

        if (regionNameCache.containsKey(regionId)) {

            textView.setText(
                    "Region: " + regionNameCache.get(regionId)
            );

            return;
        }

        db.collection("curriculum_regions")
                .document(regionId)
                .get()
                .addOnSuccessListener(document -> {

                    String name = document.exists()
                            ? document.getString("name")
                            : null;

                    if (name == null || name.isEmpty()) {
                        name = "Not available";
                    }

                    regionNameCache.put(regionId, name);

                    if (stageId.equals(textView.getTag())) {
                        textView.setText("Region: " + name);
                    }
                })
                .addOnFailureListener(error -> {

                    if (stageId.equals(textView.getTag())) {
                        textView.setText("Region: Not available");
                    }
                });
    }

    // ---------------- STATUS MANAGEMENT ----------------

    private void updateRecordStatus(
            String collection,
            String documentId,
            String newStatus,
            String recordType) {

        db.collection(collection)
                .document(documentId)
                .update(
                        "publicationStatus", newStatus,
                        "updatedAt", FieldValue.serverTimestamp()
                )
                .addOnSuccessListener(unused -> {

                    Toast.makeText(
                            this,
                            recordType + " " + newStatus + " successfully.",
                            Toast.LENGTH_SHORT
                    ).show();
                })
                .addOnFailureListener(exception -> {

                    Toast.makeText(
                            this,
                            "Update failed: " + exception.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });
    }

    private void confirmStatusChange(
            String collection,
            String documentId,
            String newStatus,
            String recordType) {

        new AlertDialog.Builder(this)
                .setTitle("Confirm Action")
                .setMessage(
                        "Are you sure you want to " + newStatus
                                + " this " + recordType + "?"
                )
                .setNegativeButton("Cancel", (dialog, which) ->
                        dialog.dismiss()
                )
                .setPositiveButton("Confirm", (dialog, which) ->
                        updateRecordStatus(
                                collection,
                                documentId,
                                newStatus,
                                recordType
                        )
                )
                .show();
    }

    private void showStatusButtons(
            SubjectViewHolder holder,
            String collection,
            String documentId,
            String status,
            String recordType) {

        boolean pending = "pending".equalsIgnoreCase(status);
        boolean published = "published".equalsIgnoreCase(status);

        holder.btnApprove.setVisibility(
                pending ? View.VISIBLE : View.GONE
        );

        holder.btnReject.setVisibility(
                pending ? View.VISIBLE : View.GONE
        );

        holder.btnArchive.setVisibility(
                published ? View.VISIBLE : View.GONE
        );

        holder.btnApprove.setOnClickListener(v ->
                confirmStatusChange(
                        collection, documentId,
                        "published", recordType
                )
        );

        holder.btnReject.setOnClickListener(v ->
                confirmStatusChange(
                        collection, documentId,
                        "rejected", recordType
                )
        );

        holder.btnArchive.setOnClickListener(v ->
                confirmStatusChange(
                        collection, documentId,
                        "archived", recordType
                )
        );
    }

    // ---------------- SUBJECT DETAILS ----------------

    private void openSubjectDetails(SubjectModel subject) {

        Intent intent = new Intent(
                AdminCurriculumActivity.this,
                AdminCurriculumDetailsActivity.class
        );

        intent.putExtra("subjectName", subject.getName());
        intent.putExtra("description", subject.getDescription());
        intent.putExtra("regionId", subject.getRegionId());
        intent.putExtra("stageId", subject.getStageId());
        intent.putExtra("status", subject.getPublicationStatus());

        startActivity(intent);
    }

    private void showRegionDetails(RegionModel region) {

        new AlertDialog.Builder(this)
                .setTitle(region.getName())
                .setMessage(
                        "Description: " + region.getDescription()
                                + "\n\nStatus: "
                                + safeStatus(region.getPublicationStatus())
                                + "\n\nCreated By: "
                                + region.getCreatedBy()
                )
                .setPositiveButton("Close", null)
                .show();
    }

    private void showStageDetails(
            StageModel stage,
            String regionName) {

        new AlertDialog.Builder(this)
                .setTitle(stage.getName())
                .setMessage(
                        "Region: " + regionName
                                + "\n\nDescription: " + stage.getDescription()
                                + "\n\nStatus: "
                                + safeStatus(stage.getPublicationStatus())
                                + "\n\nCreated By: " + stage.getCreatedBy()
                )
                .setPositiveButton("Close", null)
                .show();
    }

    // ---------------- RECYCLER VIEW ADAPTER ----------------

    private class CurriculumAdapter
            extends RecyclerView.Adapter<SubjectViewHolder> {

        @NonNull
        @Override
        public SubjectViewHolder onCreateViewHolder(
                @NonNull ViewGroup parent,
                int viewType) {

            LinearLayout container = new LinearLayout(
                    AdminCurriculumActivity.this
            );

            container.setOrientation(LinearLayout.VERTICAL);
            container.setPadding(20, 18, 20, 18);
            container.setBackgroundColor(Color.WHITE);

            RecyclerView.LayoutParams params =
                    new RecyclerView.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT
                    );

            params.setMargins(0, 0, 0, 16);
            container.setLayoutParams(params);

            TextView tvName = new TextView(
                    AdminCurriculumActivity.this
            );

            tvName.setTextSize(17);
            tvName.setTextColor(Color.parseColor("#243B64"));
            tvName.setTypeface(null, Typeface.BOLD);

            TextView tvDescription = new TextView(
                    AdminCurriculumActivity.this
            );

            tvDescription.setTextSize(14);
            tvDescription.setTextColor(Color.parseColor("#77839A"));

            TextView tvRegion = new TextView(
                    AdminCurriculumActivity.this
            );

            tvRegion.setTextSize(13);
            tvRegion.setTextColor(Color.parseColor("#77839A"));

            TextView tvStage = new TextView(
                    AdminCurriculumActivity.this
            );

            tvStage.setTextSize(13);
            tvStage.setTextColor(Color.parseColor("#77839A"));

            TextView tvStatus = new TextView(
                    AdminCurriculumActivity.this
            );

            tvStatus.setTextSize(13);
            tvStatus.setPadding(0, 12, 0, 12);

            Button btnApprove = new Button(
                    AdminCurriculumActivity.this
            );
            btnApprove.setText("Approve");

            Button btnReject = new Button(
                    AdminCurriculumActivity.this
            );
            btnReject.setText("Reject");

            Button btnArchive = new Button(
                    AdminCurriculumActivity.this
            );
            btnArchive.setText("Archive");

            container.addView(tvName);
            container.addView(tvDescription);
            container.addView(tvRegion);
            container.addView(tvStage);
            container.addView(tvStatus);
            container.addView(btnApprove);
            container.addView(btnReject);
            container.addView(btnArchive);

            return new SubjectViewHolder(
                    container,
                    tvName,
                    tvDescription,
                    tvRegion,
                    tvStage,
                    tvStatus,
                    btnApprove,
                    btnReject,
                    btnArchive
            );
        }

        @Override
        public void onBindViewHolder(
                @NonNull SubjectViewHolder holder,
                int position) {

            holder.reset();

            if (selectedSection.equals("subjects")) {

                SubjectModel subject = filteredSubjects.get(position);

                holder.tvName.setText(subject.getName());

                holder.tvDescription.setText(
                        subject.getDescription()
                );

                holder.tvDescription.setVisibility(View.VISIBLE);
                holder.tvRegion.setVisibility(View.VISIBLE);
                holder.tvStage.setVisibility(View.VISIBLE);

                loadCurriculumNames(
                        subject,
                        holder.tvRegion,
                        holder.tvStage
                );

                String status = safeStatus(
                        subject.getPublicationStatus()
                );

                holder.tvStatus.setText(
                        "Publication Status: "
                                + status.toUpperCase(Locale.ROOT)
                );

                holder.itemView.setOnClickListener(v ->
                        openSubjectDetails(subject)
                );

                showStatusButtons(
                        holder,
                        "curriculum_subjects",
                        subject.getSubjectId(),
                        status,
                        "subject"
                );

            } else if (selectedSection.equals("regions")) {

                RegionModel region = filteredRegions.get(position);

                holder.tvName.setText(region.getName());
                holder.tvDescription.setText(region.getDescription());

                holder.tvDescription.setVisibility(View.VISIBLE);
                holder.tvRegion.setVisibility(View.GONE);
                holder.tvStage.setVisibility(View.GONE);

                String status = safeStatus(
                        region.getPublicationStatus()
                );

                holder.tvStatus.setText(
                        "Publication Status: "
                                + status.toUpperCase(Locale.ROOT)
                );

                holder.itemView.setOnClickListener(v ->
                        showRegionDetails(region)
                );

                showStatusButtons(
                        holder,
                        "curriculum_regions",
                        region.getRegionId(),
                        status,
                        "region"
                );

            } else {

                StageModel stage = filteredStages.get(position);

                holder.tvName.setText(stage.getName());
                holder.tvDescription.setText(stage.getDescription());

                holder.tvDescription.setVisibility(View.VISIBLE);
                holder.tvRegion.setVisibility(View.VISIBLE);
                holder.tvStage.setVisibility(View.GONE);

                loadStageRegionName(stage, holder.tvRegion);

                String status = safeStatus(
                        stage.getPublicationStatus()
                );

                holder.tvStatus.setText(
                        "Publication Status: "
                                + status.toUpperCase(Locale.ROOT)
                );

                holder.itemView.setOnClickListener(v -> {

                    String regionName = regionNameCache.get(
                            stage.getRegionId()
                    );

                    if (regionName == null) {
                        regionName = "Not available";
                    }

                    showStageDetails(stage, regionName);
                });

                showStatusButtons(
                        holder,
                        "curriculum_stages",
                        stage.getStageId(),
                        status,
                        "stage"
                );
            }
        }

        @Override
        public int getItemCount() {

            if (selectedSection.equals("subjects")) {
                return filteredSubjects.size();
            }

            if (selectedSection.equals("regions")) {
                return filteredRegions.size();
            }

            return filteredStages.size();
        }
    }

    // ---------------- VIEW HOLDER ----------------

    private static class SubjectViewHolder
            extends RecyclerView.ViewHolder {

        TextView tvName;
        TextView tvDescription;
        TextView tvRegion;
        TextView tvStage;
        TextView tvStatus;

        Button btnApprove;
        Button btnReject;
        Button btnArchive;

        SubjectViewHolder(
                @NonNull View itemView,
                TextView tvName,
                TextView tvDescription,
                TextView tvRegion,
                TextView tvStage,
                TextView tvStatus,
                Button btnApprove,
                Button btnReject,
                Button btnArchive) {

            super(itemView);

            this.tvName = tvName;
            this.tvDescription = tvDescription;
            this.tvRegion = tvRegion;
            this.tvStage = tvStage;
            this.tvStatus = tvStatus;

            this.btnApprove = btnApprove;
            this.btnReject = btnReject;
            this.btnArchive = btnArchive;
        }

        void reset() {

            tvRegion.setTag(null);
            tvStage.setTag(null);

            tvRegion.setText("");
            tvStage.setText("");

            tvRegion.setVisibility(View.GONE);
            tvStage.setVisibility(View.GONE);

            btnApprove.setVisibility(View.GONE);
            btnReject.setVisibility(View.GONE);
            btnArchive.setVisibility(View.GONE);

            itemView.setOnClickListener(null);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();

        if (subjectListener != null) {
            subjectListener.remove();
        }

        if (regionListener != null) {
            regionListener.remove();
        }

        if (stageListener != null) {
            stageListener.remove();
        }
    }
}
