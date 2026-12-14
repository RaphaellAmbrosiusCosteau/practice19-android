package ru.practice19.messenger;

import android.app.AlertDialog;
import android.content.Intent;
import android.media.MediaPlayer;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.ValueEventListener;

public class LoadedUserDataActivity extends AppCompatActivity {
    private static final long SLOW_CONNECTION_MS = 12000;
    private static final long PROFILE_TIMEOUT_MS = 45000;

    private MediaPlayer mPlayer;
    private TextView loadingText;
    private DatabaseReference profileReference;
    private ValueEventListener profileListener;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable showSlowConnection = () -> loadingText.setText(R.string.profile_load_wait);
    private final Runnable profileTimeout = () -> showLoadError(R.string.profile_load_connection_error, true);

    @Override
    protected void onCreate(Bundle savedInstanceState)
    {
        super.onCreate(savedInstanceState);
        MessengerApp.initialize(this);
        setContentView(R.layout.activity_loaded_user_data);
        loadingText = findViewById(R.id.profileLoadingText);
        Init();
        loadProfile();
    }

    private void Init() {
        mPlayer = MediaPlayer.create(this, R.raw.noise);
        if (mPlayer != null) {
            //устанавливаем громкость
            mPlayer.setVolume(0.2f,0.2f);
            mPlayer.setLooping(true);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (profileListener != null && mPlayer != null && !mPlayer.isPlaying()) {
            mPlayer.start();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (mPlayer != null && mPlayer.isPlaying()) {
            mPlayer.pause();
        }
    }

    @Override
    public void onDestroy() {
        stopProfileLoad();
        handler.removeCallbacksAndMessages(null);
        if (mPlayer != null) {
            mPlayer.release();
            mPlayer = null;
        }
        super.onDestroy();
    }

    private void loadProfile() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            returnToSignIn();
            return;
        }

        loadingText.setText(R.string.loading_profile);
        if (mPlayer != null && !mPlayer.isPlaying()) {
            mPlayer.start();
        }

        long started = SystemClock.uptimeMillis();
        profileReference = MessengerApp.database()
                .getReference(UserStaticInfo.USERS_PROFILE_INFO).child(user.getUid());
        profileListener = new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {
                if (profileListener != this || isFinishing() || isDestroyed()) {
                    return;
                }
                if (!snapshot.exists()) {
                    showLoadError(R.string.profile_missing, false);
                    return;
                }

                stopProfileLoad();
                long delay = Math.max(0, 1000 - (SystemClock.uptimeMillis() - started));
                handler.postDelayed(() -> {
                    if (!isFinishing() && !isDestroyed()) {
                        startActivity(new Intent(LoadedUserDataActivity.this, MessengerActivity.class));
                        finish();
                    }
                }, delay);
            }

            @Override
            public void onCancelled(DatabaseError error) {
                if (profileListener != this || isFinishing() || isDestroyed()) {
                    return;
                }
                Log.w("ProfileLoad", "Profile listener cancelled: " + error.getCode());
                boolean accessDenied = error.getCode() == DatabaseError.PERMISSION_DENIED;
                showLoadError(accessDenied ? R.string.profile_access_error : R.string.profile_load_connection_error,
                        !accessDenied);
            }
        };
        handler.postDelayed(showSlowConnection, SLOW_CONNECTION_MS);
        handler.postDelayed(profileTimeout, PROFILE_TIMEOUT_MS);
        profileReference.addValueEventListener(profileListener);
    }

    private void stopProfileLoad() {
        handler.removeCallbacks(showSlowConnection);
        handler.removeCallbacks(profileTimeout);
        if (profileListener != null) {
            profileReference.removeEventListener(profileListener);
            profileListener = null;
        }
    }

    private void showLoadError(int message, boolean retryable) {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        stopProfileLoad();
        if (mPlayer != null && mPlayer.isPlaying()) {
            mPlayer.pause();
        }
        loadingText.setText(message);

        AlertDialog.Builder dialog = new AlertDialog.Builder(this).setMessage(message).setCancelable(false);
        if (retryable) {
            dialog.setPositiveButton(R.string.retry_profile_load, (window, button) -> loadProfile());
            dialog.setNegativeButton(R.string.sign_out, (window, button) -> returnToSignIn());
        } else {
            dialog.setPositiveButton(R.string.sign_out, (window, button) -> returnToSignIn());
        }
        dialog.show();
    }

    private void returnToSignIn() {
        FirebaseAuth.getInstance().signOut();
        startActivity(new Intent(this, SignActivity.class));
        finish();
    }
}
