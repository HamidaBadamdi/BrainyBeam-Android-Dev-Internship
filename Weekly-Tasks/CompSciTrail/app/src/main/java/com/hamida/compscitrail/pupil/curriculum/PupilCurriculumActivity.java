package com.hamida.compscitrail.pupil.curriculum;

import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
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
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.List;
import androidx.appcompat.app.AlertDialog;

public class PupilCurriculumActivity extends AppCompatActivity {

    private Spinner spinnerRegions, spinnerStages;
    private TextView tvSummary, tvEmpty;
    private ProgressBar progressBar;
    private RecyclerView rvSubjects;

    private FirebaseFirestore db;

    private final List<RegionModel> regionList = new ArrayList<>();
    private final List<StageModel> stageList = new ArrayList<>();
    private final List<SubjectModel> subjectList = new ArrayList<>();

    private ArrayAdapter<String> regionAdapter;
    private ArrayAdapter<String> stageAdapter;
    private SubjectAdapter subjectAdapter;

    private ListenerRegistration regionListener;
    private ListenerRegistration stageListener;
    private ListenerRegistration subjectListener;

    private boolean regionSelectionReady = false;
    private boolean stageSelectionReady = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_pupil_curriculum);

        db = FirebaseFirestore.getInstance();

        initializeViews();
        setupAdapters();
        setupSpinners();

        loadPublishedRegions();
    }

    private void initializeViews() {

        spinnerRegions = findViewById(R.id.spinnerPupilRegions);
        spinnerStages = findViewById(R.id.spinnerPupilStages);

        tvSummary = findViewById(R.id.tvPupilCurriculumSummary);
        tvEmpty = findViewById(R.id.tvEmptyPupilCurriculum);

        progressBar = findViewById(R.id.progressBarPupilCurriculum);
        rvSubjects = findViewById(R.id.rvPupilSubjects);

        rvSubjects.setLayoutManager(new LinearLayoutManager(this));

        subjectAdapter = new SubjectAdapter();
        rvSubjects.setAdapter(subjectAdapter);
    }

    private void setupAdapters() {

        regionAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                new ArrayList<>()
        );

        regionAdapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spinnerRegions.setAdapter(regionAdapter);

        stageAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                new ArrayList<>()
        );

        stageAdapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spinnerStages.setAdapter(stageAdapter);
    }

    private void setupSpinners() {

        spinnerRegions.setOnItemSelectedListener(
                new android.widget.AdapterView.OnItemSelectedListener() {

                    @Override
                    public void onItemSelected(
                            android.widget.AdapterView<?> parent,
                            View view,
                            int position,
                            long id) {

                        if (!regionSelectionReady) {
                            regionSelectionReady = true;
                            return;
                        }

                        if (position < 0 || position >= regionList.size()) {
                            return;
                        }

                        loadPublishedStages(
                                regionList.get(position).getRegionId()
                        );
                    }

                    @Override
                    public void onNothingSelected(
                            android.widget.AdapterView<?> parent) {
                    }
                }
        );

        spinnerStages.setOnItemSelectedListener(
                new android.widget.AdapterView.OnItemSelectedListener() {

                    @Override
                    public void onItemSelected(
                            android.widget.AdapterView<?> parent,
                            View view,
                            int position,
                            long id) {

                        if (!stageSelectionReady) {
                            stageSelectionReady = true;
                            return;
                        }

                        if (position < 0 || position >= stageList.size()) {
                            return;
                        }

                        StageModel selectedStage = stageList.get(position);

                        RegionModel selectedRegion =
                                regionList.get(spinnerRegions.getSelectedItemPosition());

                        loadPublishedSubjects(
                                selectedRegion.getRegionId(),
                                selectedStage.getStageId()
                        );
                    }

                    @Override
                    public void onNothingSelected(
                            android.widget.AdapterView<?> parent) {
                    }
                }
        );
    }

    private void loadPublishedRegions() {

        progressBar.setVisibility(View.VISIBLE);

        regionListener = db.collection("curriculum_regions")
                .whereEqualTo("publicationStatus", "published")
                .addSnapshotListener((snapshots, error) -> {

                    progressBar.setVisibility(View.GONE);

                    if (error != null) {
                        showEmpty("Unable to load regions. Please try again.");
                        return;
                    }

                    regionList.clear();
                    regionAdapter.clear();

                    if (snapshots == null || snapshots.isEmpty()) {
                        clearStagesAndSubjects();
                        showEmpty("No published regions available.");
                        return;
                    }

                    for (DocumentSnapshot document : snapshots.getDocuments()) {

                        RegionModel region = document.toObject(RegionModel.class);

                        if (region != null) {
                            region.setRegionId(document.getId());
                            regionList.add(region);
                            regionAdapter.add(region.getName());
                        }
                    }

                    regionAdapter.notifyDataSetChanged();

                    if (!regionList.isEmpty()) {
                        spinnerRegions.setSelection(0);
                        loadPublishedStages(regionList.get(0).getRegionId());
                    }
                });
    }

    private void loadPublishedStages(String regionId) {

        removeListener(stageListener);
        removeListener(subjectListener);

        stageList.clear();
        stageAdapter.clear();
        subjectList.clear();
        subjectAdapter.notifyDataSetChanged();

        tvEmpty.setVisibility(View.GONE);
        tvSummary.setText("Available Subjects");
        rvSubjects.setVisibility(View.GONE);

        progressBar.setVisibility(View.VISIBLE);

        stageSelectionReady = false;

        stageListener = db.collection("curriculum_stages")
                .whereEqualTo("regionId", regionId)
                .whereEqualTo("publicationStatus", "published")
                .addSnapshotListener((snapshots, error) -> {

                    progressBar.setVisibility(View.GONE);

                    if (error != null) {
                        showEmpty("Unable to load stages.");
                        return;
                    }

                    stageList.clear();
                    stageAdapter.clear();

                    if (snapshots == null || snapshots.isEmpty()) {
                        clearSubjects();
                        showEmpty("No published stages available.");
                        return;
                    }

                    for (DocumentSnapshot document : snapshots.getDocuments()) {

                        StageModel stage = document.toObject(StageModel.class);

                        if (stage != null) {
                            stage.setStageId(document.getId());
                            stageList.add(stage);
                            stageAdapter.add(stage.getName());
                        }
                    }

                    stageAdapter.notifyDataSetChanged();

                    if (!stageList.isEmpty()) {
                        spinnerStages.setSelection(0);
                        stageSelectionReady = true;

                        loadPublishedSubjects(
                                regionId,
                                stageList.get(0).getStageId()
                        );
                    }
                });
    }

    private void loadPublishedSubjects(String regionId, String stageId) {

        removeListener(subjectListener);

        subjectList.clear();
        subjectAdapter.notifyDataSetChanged();

        tvEmpty.setVisibility(View.GONE);
        rvSubjects.setVisibility(View.GONE);

        progressBar.setVisibility(View.VISIBLE);

        subjectListener = db.collection("curriculum_subjects")
                .whereEqualTo("regionId", regionId)
                .whereEqualTo("stageId", stageId)
                .whereEqualTo("publicationStatus", "published")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .addSnapshotListener((snapshots, error) -> {

                    progressBar.setVisibility(View.GONE);

                    if (error != null) {
                        showEmpty("Unable to load subjects. Please try again.");
                        return;
                    }

                    subjectList.clear();

                    if (snapshots != null) {

                        for (DocumentSnapshot document : snapshots.getDocuments()) {

                            SubjectModel subject =
                                    document.toObject(SubjectModel.class);

                            if (subject != null) {
                                subject.setSubjectId(document.getId());
                                subjectList.add(subject);
                            }
                        }
                    }

                    subjectAdapter.notifyDataSetChanged();

                    tvSummary.setText(
                            "Available Subjects (" + subjectList.size() + ")"
                    );

                    if (subjectList.isEmpty()) {
                        showEmpty("No published subjects available for this stage.");
                    } else {
                        tvEmpty.setVisibility(View.GONE);
                        rvSubjects.setVisibility(View.VISIBLE);
                    }
                });
    }

    private void clearStagesAndSubjects() {

        stageList.clear();
        stageAdapter.clear();

        clearSubjects();
    }

    private void clearSubjects() {

        removeListener(subjectListener);

        subjectList.clear();
        subjectAdapter.notifyDataSetChanged();

        rvSubjects.setVisibility(View.GONE);
        tvSummary.setText("Available Subjects");
    }

    private void showEmpty(String message) {

        tvEmpty.setText(message);
        tvEmpty.setVisibility(View.VISIBLE);
        rvSubjects.setVisibility(View.GONE);
    }

    private void removeListener(ListenerRegistration listener) {

        if (listener != null) {
            listener.remove();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();

        removeListener(regionListener);
        removeListener(stageListener);
        removeListener(subjectListener);
    }

    // Subject RecyclerView Adapter

    private class SubjectAdapter
            extends RecyclerView.Adapter<SubjectAdapter.SubjectViewHolder> {

        @NonNull
        @Override
        public SubjectViewHolder onCreateViewHolder(
                @NonNull ViewGroup parent,
                int viewType) {

            TextView textView = new TextView(parent.getContext());

            textView.setTextColor(0xFF243B64);
            textView.setTextSize(16);
            textView.setPadding(20, 18, 20, 18);
            textView.setBackgroundColor(0xFFFFFFFF);

            RecyclerView.LayoutParams params =
                    new RecyclerView.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT
                    );

            params.setMargins(0, 0, 0, 12);
            textView.setLayoutParams(params);

            return new SubjectViewHolder(textView);
        }


        @Override
        public void onBindViewHolder(
                @NonNull SubjectViewHolder holder,
                int position) {

            SubjectModel subject = subjectList.get(position);

            holder.tvSubject.setText(
                    subject.getName()
                            + "\n\n"
                            + subject.getDescription()
                            + "\n\nStatus: Published"
            );

            holder.itemView.setOnClickListener(v -> {

                new AlertDialog.Builder(PupilCurriculumActivity.this)
                        .setTitle(subject.getName())
                        .setMessage(
                                "Subject Details\n\n"
                                        + "Name: " + subject.getName()
                                        + "\n\nDescription: "
                                        + subject.getDescription()
                                        + "\n\nPublication Status: Published"
                        )
                        .setPositiveButton("Close", (dialog, which) -> {
                            dialog.dismiss();
                        })
                        .show();
            });
        }

        @Override
        public int getItemCount() {
            return subjectList.size();
        }

        class SubjectViewHolder extends RecyclerView.ViewHolder {

            TextView tvSubject;

            SubjectViewHolder(@NonNull View itemView) {
                super(itemView);
                tvSubject = (TextView) itemView;
            }
        }
    }
}
