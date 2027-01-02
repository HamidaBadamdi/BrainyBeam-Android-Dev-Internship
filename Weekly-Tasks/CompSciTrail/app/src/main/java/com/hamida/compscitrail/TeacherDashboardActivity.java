
package com.hamida.compscitrail;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.hamida.compscitrail.teacher.curriculum.RegionManagementActivity;
import com.hamida.compscitrail.teacher.curriculum.StageManagementActivity;
import com.hamida.compscitrail.teacher.curriculum.SubjectManagementActivity;

public class TeacherDashboardActivity extends AppCompatActivity {

    Button btnMyProfile, btnMyPupils;
    Button btnLearningContent, btnLogout;

    FirebaseAuth auth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_teacher_dashboard);

        auth = FirebaseAuth.getInstance();

        // Region Management
        Button btnRegionManagement =
                findViewById(R.id.btnRegionManagement);

        btnRegionManagement.setOnClickListener(v -> {
            Intent intent = new Intent(
                    TeacherDashboardActivity.this,
                    RegionManagementActivity.class
            );
            startActivity(intent);
        });

        // Stage Management
        Button btnStageManagement =
                findViewById(R.id.btnStageManagement);

        btnStageManagement.setOnClickListener(v -> {
            Intent intent = new Intent(
                    TeacherDashboardActivity.this,
                    StageManagementActivity.class
            );
            startActivity(intent);
        });

        // Subject Management
        Button btnSubjectManagement =
                findViewById(R.id.btnSubjectManagement);

        btnSubjectManagement.setOnClickListener(v -> {
            Intent intent = new Intent(
                    TeacherDashboardActivity.this,
                    SubjectManagementActivity.class
            );
            startActivity(intent);
        });

        // Existing dashboard buttons
        btnMyProfile = findViewById(R.id.btnMyProfile);
        btnMyPupils = findViewById(R.id.btnMyPupils);
        btnLearningContent = findViewById(R.id.btnLearningContent);
        btnLogout = findViewById(R.id.btnLogout);

        btnMyProfile.setOnClickListener(v -> {
            Intent intent = new Intent(
                    TeacherDashboardActivity.this,
                    ProfileActivity.class
            );
            startActivity(intent);
        });

        btnMyPupils.setOnClickListener(v -> {
            Toast.makeText(
                    this,
                    "My Pupils - Coming Soon",
                    Toast.LENGTH_SHORT
            ).show();
        });

        btnLearningContent.setOnClickListener(v -> {
            Toast.makeText(
                    this,
                    "Learning Content - Coming Soon",
                    Toast.LENGTH_SHORT
            ).show();
        });

        btnLogout.setOnClickListener(v -> showLogoutDialog());
    }

    private void showLogoutDialog() {

        new AlertDialog.Builder(this)
                .setTitle("Logout")
                .setMessage("Are you sure you want to logout?")
                .setPositiveButton("Logout", (dialog, which) -> {

                    auth.signOut();

                    Toast.makeText(
                            this,
                            "Logged out successfully!",
                            Toast.LENGTH_SHORT
                    ).show();

                    Intent intent = new Intent(
                            TeacherDashboardActivity.this,
                            LoginActivity.class
                    );

                    intent.setFlags(
                            Intent.FLAG_ACTIVITY_NEW_TASK |
                                    Intent.FLAG_ACTIVITY_CLEAR_TASK
                    );

                    startActivity(intent);
                    finish();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}
