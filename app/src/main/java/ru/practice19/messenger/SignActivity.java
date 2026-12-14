package ru.practice19.messenger;

import static ru.practice19.messenger.Transform.APP_PREFERENCES;
import static ru.practice19.messenger.Transform.SaveUser;
import static ru.practice19.messenger.Transform.StringNoNull;
import static ru.practice19.messenger.Transform.Vibrate;
import static ru.practice19.messenger.UserStaticInfo.LOGIN;
import static ru.practice19.messenger.UserStaticInfo.PROFILE_ID;
import static ru.practice19.messenger.UserStaticInfo.USERS_PROFILE_INFO;
import static ru.practice19.messenger.UserStaticInfo.USERS_SIGN_IN_INFO;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;
import android.util.Patterns;
import android.view.View;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.EditText;
import android.widget.TabHost;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseUser;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class SignActivity extends AppCompatActivity {
    private EditText LoginTextView, PasswordTextView;
    private EditText NewLoginTextView, NewPasswordTextView, NewAgeTextView, NewNameTextView, NewStateTextView;
    private FirebaseAuth auth;
    private boolean busy;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        MessengerApp.initialize(this);
        auth = FirebaseAuth.getInstance();
        setContentView(R.layout.activity_sign);
        Init();
        CheckSignInInfo();
    }

    private void Init() {
        TabHost tabHost = findViewById(R.id.tabHost);
        tabHost.setup();
        TabHost.TabSpec tabSpec = tabHost.newTabSpec("tag1");
        //вкладка "Вход"
        tabSpec.setContent(R.id.tabSignIn);
        tabSpec.setIndicator("Вход");
        tabHost.addTab(tabSpec);

        //вкладка "Регистрация"
        tabSpec = tabHost.newTabSpec("tag2");
        tabSpec.setContent(R.id.tabSignUp);
        tabSpec.setIndicator("Регистрация");
        tabHost.addTab(tabSpec);
        tabHost.setCurrentTab(0);

        LoginTextView = findViewById(R.id.LoginTextView);
        PasswordTextView = findViewById(R.id.PasswordTextView);
        NewLoginTextView = findViewById(R.id.NewLoginTextView);
        NewPasswordTextView = findViewById(R.id.NewPasswordTextView);
        NewAgeTextView = findViewById(R.id.NewAgeTextView);
        NewNameTextView = findViewById(R.id.NewNameTextView);
        NewStateTextView = findViewById(R.id.NewStateTextView);
    }

    private void CheckSignInInfo() {
        SharedPreferences sp = getSharedPreferences(APP_PREFERENCES, Context.MODE_PRIVATE);
        String login = sp.getString(LOGIN, "");
        LoginTextView.setText(login);
        FirebaseUser currentUser = auth.getCurrentUser();
        if (currentUser != null) {
            goNext(currentUser.getUid(), login);
        }
    }

    public void SignIn(View view) {
        SignIn();
    }

    public void SignIn() {
        if (busy) {
            return;
        }

        if (EditTextNoNullWithAnimation(LoginTextView) & EditTextNoNullWithAnimation(PasswordTextView)) {
            String login = getLogin().trim();
            String email = emailForLogin(login);
            if (email == null) {
                LoginTextView.setError(getString(R.string.login_format));
                return;
            }

            setBusy(true);
            auth.signInWithEmailAndPassword(email, getPassword())
                    .addOnCompleteListener(task -> {
                        setBusy(false);
                        if (isFinishing() || isDestroyed()) {
                            return;
                        }
                        if (task.isSuccessful() && task.getResult().getUser() != null) {
                            goNext(task.getResult().getUser().getUid(), login);
                        } else if (task.getException() instanceof FirebaseNetworkException) {
                            showMessage(R.string.auth_connection_error);
                        } else if (task.getException() instanceof FirebaseAuthInvalidCredentialsException
                                || task.getException() instanceof FirebaseAuthInvalidUserException) {
                            CantSignIn();
                        } else {
                            Exception error = task.getException();
                            if (error != null) {
                                Log.w("SignActivity", "Sign-in failed: " + error.getClass().getSimpleName());
                            }
                            showMessage(R.string.auth_sign_in_error);
                        }
                    });
        }
        else {
            emptyFields();
        }
    }

    public void SignUp(View view) {
        if (busy) {
            return;
        }

        //getNewAge по дефолту = 0, так что можно не проверять NewAgeTextView
        if (!(EditTextNoNullWithAnimation(NewLoginTextView)
                & EditTextNoNullWithAnimation(NewPasswordTextView)
                & EditTextNoNullWithAnimation(NewNameTextView)
                & EditTextNoNullWithAnimation(NewStateTextView))) {
            emptyFields();
            return;
        }

        String login = getNewLogin().trim();
        String email = emailForLogin(login);
        if (email == null) {
            NewLoginTextView.setError(getString(R.string.login_format));
            return;
        }
        String password = getNewPassword();
        if (password.length() < 6) {
            NewPasswordTextView.setError(getString(R.string.password_length));
            return;
        }
        if (getNewAge() > 150) {
            NewAgeTextView.setError(getString(R.string.age_range));
            return;
        }

        Profile profile = new Profile(getNewName().trim(), getNewState().trim(),
                getNewAge(), login, 0);
        setBusy(true);
        auth.createUserWithEmailAndPassword(email, password).addOnCompleteListener(task -> {
            if (task.isSuccessful() && task.getResult().getUser() != null) {
                saveProfile(task.getResult().getUser(), profile);
            } else {
                setBusy(false);
                if (task.getException() instanceof FirebaseAuthUserCollisionException) {
                    NewLoginTextView.setError(getString(R.string.login_taken));
                } else if (task.getException() instanceof FirebaseNetworkException) {
                    showMessage(R.string.connection_error);
                } else {
                    showMessage(R.string.registration_error);
                }
            }
        });
    }

    private void saveProfile(FirebaseUser user, Profile profile) {
        String id = user.getUid();
        Map<String, Object> info = new HashMap<>();
        info.put(LOGIN, profile.login);
        info.put(PROFILE_ID, id);

        Map<String, Object> changes = new HashMap<>();
        changes.put(USERS_SIGN_IN_INFO + "/" + id, info);
        changes.put(USERS_PROFILE_INFO + "/" + id, profile);
        MessengerApp.database().getReference().updateChildren(changes)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        setBusy(false);
                        if (!isFinishing() && !isDestroyed()) {
                            goNext(id, profile.login);
                        }
                    } else {
                        user.delete().addOnCompleteListener(cleanup -> {
                            auth.signOut();
                            setBusy(false);
                            showMessage(R.string.registration_error);
                        });
                    }
                });
    }

    private void goNext(String profileId, String login) {
        SaveUser(getSharedPreferences(APP_PREFERENCES, Context.MODE_PRIVATE), login);
        UserStaticInfo.profileId = profileId;
        //переход к LoadedUserDataActivity
        Intent intent = new Intent(this, LoadedUserDataActivity.class);
        startActivity(intent);
        finish();
    }

    public void OpenUsers(View view) {
        TabHost tabHost = findViewById(R.id.tabHost);
        tabHost.setCurrentTab(0);
        showMessage(R.string.sign_in_for_users);
    }

    private void setBusy(boolean value) {
        busy = value;
        findViewById(R.id.signInButton).setEnabled(!value);
        findViewById(R.id.signUpButton).setEnabled(!value);
        findViewById(R.id.signProgress).setVisibility(value ? View.VISIBLE : View.GONE);
    }

    private void emptyFields() {
        Vibrate(SignActivity.this);
        showMessage(R.string.NullParametersMessage);
    }

    private void CantSignIn() {
        Toast.makeText(SignActivity.this,
                getResources().getText(R.string.CantSignInMessage),
                Toast.LENGTH_SHORT).show();
    }

    private void showMessage(int message) {
        if (!isFinishing() && !isDestroyed()) {
            Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
        }
    }

    private boolean EditTextNoNullWithAnimation(EditText animationTextView) {
        boolean NoNullText = StringNoNull(animationTextView.getText().toString().trim());
        Animation animation = AnimationUtils.loadAnimation(SignActivity.this, R.anim.error_edit);
        if (!NoNullText)
            animationTextView.startAnimation(animation);
        return NoNullText;
    }

    private String emailForLogin(String login) {
        String normalized = login.toLowerCase(Locale.ROOT);
        if (normalized.length() > 100) {
            return null;
        }
        if (normalized.matches("[a-z0-9][a-z0-9_-]{1,39}")) {
            return normalized + "@practice19.example";
        }
        return Patterns.EMAIL_ADDRESS.matcher(normalized).matches() ? normalized : null;
    }

    private String getLogin() {
        return LoginTextView.getText().toString();
    }

    private String getPassword() {
        return PasswordTextView.getText().toString();
    }

    private String getNewLogin() {
        return NewLoginTextView.getText().toString();
    }

    private String getNewPassword() {
        return NewPasswordTextView.getText().toString();
    }

    private int getNewAge() {
        try {
            return Transform.parseIntOrDefault(NewAgeTextView.getText().toString(),0);
        }
        catch (Exception NumberFormatException)
        {
            return 0;
        }
    }

    private String getNewName() {
        return NewNameTextView.getText().toString();
    }

    private String getNewState() {
        return NewStateTextView.getText().toString();
    }
}
