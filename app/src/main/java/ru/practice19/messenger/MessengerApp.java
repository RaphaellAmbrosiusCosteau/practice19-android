package ru.practice19.messenger;

import android.content.Context;

import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.FirebaseDatabase;

final class MessengerApp {
    private static FirebaseDatabase database;
    private static final String DEMO_PROJECT = "demo-practice19";
    private static final String EMULATOR_HOST = "10.0.2.2";

    private MessengerApp() {}

    static synchronized void initialize(Context context) {
        if (database != null) {
            return;
        }

        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseOptions options = new FirebaseOptions.Builder()
                    .setApplicationId("1:1234567890:android:19")
                    .setProjectId(DEMO_PROJECT)
                    .setApiKey("fake-api-key")
                    .setDatabaseUrl("https://" + DEMO_PROJECT + "-default-rtdb.firebaseio.com")
                    .build();
            FirebaseApp.initializeApp(context, options);
        }

        database = FirebaseDatabase.getInstance();
        if (DEMO_PROJECT.equals(FirebaseApp.getInstance().getOptions().getProjectId())) {
            FirebaseAuth.getInstance().useEmulator(EMULATOR_HOST, 9099);
            database.useEmulator(EMULATOR_HOST, 9000);
        }
    }

    static FirebaseDatabase database() {
        return database;
    }
}
