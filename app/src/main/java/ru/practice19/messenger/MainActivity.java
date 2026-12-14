package ru.practice19.messenger;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.FrameLayout;
import android.widget.ListView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class MainActivity extends AppCompatActivity {
    private static final String SELECTED_UID = "selectedUid";

    private final Map<String, Profile> profiles = new LinkedHashMap<>();
    private final List<String> orderedUids = new ArrayList<>();
    private String currentUid, selectedUid;
    private FrameLayout userPanel;
    private TextView nameView, stateView, ageView, emptyView;
    private View editButton;
    private UserListAdapter adapter;
    private DatabaseReference profileList;
    private final ValueEventListener profileListener = new ValueEventListener() {
        @Override
        public void onDataChange(DataSnapshot snapshot) {
            profiles.clear();
            for (DataSnapshot entry : snapshot.getChildren()) {
                Profile profile = entry.getValue(Profile.class);
                if (profile != null && profile.name != null && entry.getKey() != null) {
                    profiles.put(entry.getKey(), profile);
                }
            }

            orderedUids.clear();
            orderedUids.addAll(profiles.keySet());
            orderedUids.sort(Comparator.comparing(uid -> profiles.get(uid).name,
                    String.CASE_INSENSITIVE_ORDER));
            emptyView.setText(R.string.no_users);
            adapter.notifyDataSetChanged();
            updatePanel();
        }

        @Override
        public void onCancelled(DatabaseError error) {
            profiles.clear();
            orderedUids.clear();
            emptyView.setText(R.string.connection_error);
            adapter.notifyDataSetChanged();
            updatePanel();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        MessengerApp.initialize(this);
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser == null) {
            finish();
            return;
        }

        currentUid = currentUser.getUid();
        profileList = new ChatData().profiles();
        if (savedInstanceState != null) {
            selectedUid = savedInstanceState.getString(SELECTED_UID);
        }

        setContentView(R.layout.activity_main);
        userPanel = findViewById(R.id.userPanel);
        nameView = userPanel.findViewById(R.id.NameTextView);
        stateView = userPanel.findViewById(R.id.StateTextView);
        ageView = userPanel.findViewById(R.id.AgeTextView);
        editButton = userPanel.findViewById(R.id.editProfileButton);
        emptyView = findViewById(R.id.userListEmpty);
        ListView listView = findViewById(R.id.listView);
        adapter = new UserListAdapter();
        listView.setAdapter(adapter);
        listView.setEmptyView(emptyView);
        listView.setOnItemClickListener((parent, view, position, id) -> {
            selectedUid = orderedUids.get(position);
            updatePanel();
        });
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (profileList != null) {
            profileList.addValueEventListener(profileListener);
        }
    }

    @Override
    protected void onStop() {
        if (profileList != null) {
            profileList.removeEventListener(profileListener);
        }
        super.onStop();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        outState.putString(SELECTED_UID, selectedUid);
        super.onSaveInstanceState(outState);
    }

    public void BackToList(View view) {
        selectedUid = null;
        updatePanel();
    }

    private void updatePanel() {
        Profile profile = profiles.get(selectedUid);
        if (profile == null) {
            userPanel.setVisibility(View.GONE);
            return;
        }

        nameView.setText(profile.name);
        stateView.setText(profile.state);
        ageView.setText(String.valueOf(profile.age));
        editButton.setVisibility(currentUid.equals(selectedUid) ? View.VISIBLE : View.GONE);
        userPanel.setVisibility(View.VISIBLE);
    }

    public void EditUser(View view) {
        if (currentUid.equals(selectedUid)) {
            startActivity(new Intent(this, UserActivity.class));
        }
    }

    private class UserListAdapter extends BaseAdapter {
        private final LayoutInflater inflater = LayoutInflater.from(MainActivity.this);

        @Override
        public int getCount() {
            return orderedUids.size();
        }

        @Override
        public Profile getItem(int position) {
            return profiles.get(orderedUids.get(position));
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public View getView(int position, View currentView, ViewGroup parent) {
            Profile profile = getItem(position);
            if (currentView == null) {
                currentView = inflater.inflate(R.layout.item_user, parent, false);
            }
            TextView name = currentView.findViewById(R.id.NameTextView);
            TextView state = currentView.findViewById(R.id.StateTextView);
            name.setText(profile.name);
            state.setText(profile.state);

            FrameLayout StateRound = currentView.findViewById(R.id.StateRound);
            switch (profile.stateSignal) {
                case 1:
                    StateRound.setBackgroundResource(R.drawable.back_online);
                    break;
                case 2:
                    StateRound.setBackgroundResource(R.drawable.back_departed);
                    break;
                default:
                    StateRound.setBackgroundResource(R.drawable.back_offline);
                    break;
            }
            return currentView;
        }
    }
}
