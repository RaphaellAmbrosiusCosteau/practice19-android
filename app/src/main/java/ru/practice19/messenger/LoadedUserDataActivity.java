package ru.practice19.messenger;

import android.app.AlertDialog;
import android.content.Intent;
import android.media.MediaPlayer;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.FirebaseDatabase;

public class LoadedUserDataActivity extends AppCompatActivity {
    MediaPlayer mPlayer;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean complete;

    @Override
    protected void onCreate(Bundle savedInstanceState)
    {
        super.onCreate(savedInstanceState);
        MessengerApp.initialize(this);
        setContentView(R.layout.activity_loaded_user_data);
        Init();
        loadProfile();
    }

    private void Init() {
        mPlayer = MediaPlayer.create(this, R.raw.noise);
        if (mPlayer != null) {
            //устанавливаем громкость
            mPlayer.setVolume(0.2f,0.2f);
            mPlayer.setLooping(true);
            mPlayer.start();
        }
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (mPlayer != null) {
            mPlayer.start();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (mPlayer != null && !mPlayer.isPlaying()) {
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

        long started = SystemClock.uptimeMillis();
        handler.postDelayed(() -> showLoadError(R.string.connection_error), 12000);
        FirebaseDatabase.getInstance().getReference(UserStaticInfo.USERS_PROFILE_INFO)
                .child(user.getUid()).get().addOnCompleteListener(task -> {
                    if (complete || isFinishing() || isDestroyed()) {
                        return;
                    }
                    if (!task.isSuccessful()) {
                        showLoadError(R.string.connection_error);
                        return;
                    }
                    if (!task.getResult().exists()) {
                        showLoadError(R.string.profile_missing);
                        return;
                    }
                    complete = true;
                    handler.removeCallbacksAndMessages(null);
                    long delay = Math.max(0, 1000 - (SystemClock.uptimeMillis() - started));
                    handler.postDelayed(() -> {
                        if (!isFinishing()) {
                            startActivity(new Intent(this, MessengerActivity.class));
                            finish();
                        }
                    }, delay);
                });
    }

    private void showLoadError(int message) {
        if (complete || isFinishing() || isDestroyed()) {
            return;
        }
        complete = true;
        handler.removeCallbacksAndMessages(null);
        if (mPlayer != null && mPlayer.isPlaying()) {
            mPlayer.pause();
        }
        new AlertDialog.Builder(this).setMessage(message)
                .setPositiveButton(R.string.back, (dialog, button) -> returnToSignIn())
                .setOnCancelListener(dialog -> returnToSignIn()).show();
    }

    private void returnToSignIn() {
        FirebaseAuth.getInstance().signOut();
        startActivity(new Intent(this, SignActivity.class));
        finish();
    }
}
