package ru.practice19.messenger;

import static ru.practice19.messenger.UserStaticInfo.AGE;
import static ru.practice19.messenger.UserStaticInfo.NAME;
import static ru.practice19.messenger.UserStaticInfo.STATE;

import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseReference;

import java.util.HashMap;
import java.util.Map;

public class UserActivity extends AppCompatActivity {
    private static final String INITIAL_AGE = "initialAge";
    private DatabaseReference profileReference;
    private EditText nameView, stateView, ageView;
    private View saveButton;
    private int initialAge;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        MessengerApp.initialize(this);
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser == null) {
            finish();
            return;
        }

        setContentView(R.layout.activity_user);
        nameView = findViewById(R.id.NameTextView);
        stateView = findViewById(R.id.StateTextView);
        ageView = findViewById(R.id.AgeTextView);
        saveButton = findViewById(R.id.saveProfileButton);
        profileReference = new ChatData().profiles().child(currentUser.getUid());
        if (savedInstanceState != null && savedInstanceState.containsKey(INITIAL_AGE)) {
            initialAge = savedInstanceState.getInt(INITIAL_AGE);
        } else {
            loadProfile();
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        if (nameView != null && nameView.isEnabled()) {
            outState.putInt(INITIAL_AGE, initialAge);
        }
        super.onSaveInstanceState(outState);
    }

    private void loadProfile() {
        nameView.setEnabled(false);
        stateView.setEnabled(false);
        ageView.setEnabled(false);
        saveButton.setEnabled(false);
        profileReference.get().addOnCompleteListener(task -> {
            if (isFinishing() || isDestroyed()) {
                return;
            }
            if (!task.isSuccessful()) {
                Toast.makeText(this, R.string.connection_error, Toast.LENGTH_SHORT).show();
                finish();
                return;
            }

            Profile profile = task.getResult().getValue(Profile.class);
            if (profile == null) {
                Toast.makeText(this, R.string.profile_missing, Toast.LENGTH_SHORT).show();
                finish();
                return;
            }

            initialAge = profile.age;
            nameView.setText(profile.name);
            stateView.setText(profile.state);
            ageView.setText(String.valueOf(initialAge));
            nameView.setEnabled(true);
            stateView.setEnabled(true);
            ageView.setEnabled(true);
            saveButton.setEnabled(true);
        });
    }

    public void Back(View view) {
        finish();
    }

    public void Save(View view) {
        String name = nameView.getText().toString().trim();
        if (name.isEmpty()) {
            nameView.setError(getString(R.string.enter_profile_name));
            return;
        }

        int age = Transform.parseIntOrDefault(ageView.getText().toString(), initialAge);
        if (age < 0 || age > 150) {
            ageView.setError(getString(R.string.age_range));
            return;
        }

        Map<String, Object> changes = new HashMap<>();
        changes.put(NAME, name);
        changes.put(STATE, stateView.getText().toString().trim());
        changes.put(AGE, age);
        saveButton.setEnabled(false);
        profileReference.updateChildren(changes).addOnCompleteListener(task -> {
            if (isFinishing() || isDestroyed()) {
                return;
            }
            if (task.isSuccessful()) {
                finish();
            } else {
                saveButton.setEnabled(true);
                Toast.makeText(this, R.string.profile_save_error, Toast.LENGTH_SHORT).show();
            }
        });
    }
}
