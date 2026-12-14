package ru.practice19.messenger;

import android.content.Intent;
import android.os.Bundle;
import android.text.format.DateUtils;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ListView;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class MessengerActivity extends AppCompatActivity {
    private static final String SHOW_CONTACTS = "showContacts";
    private final Map<String, Profile> profiles = new LinkedHashMap<>();
    private final List<ChatSummary> chats = new ArrayList<>();
    private final List<String> visibleIds = new ArrayList<>();
    private String uid;
    private ChatData data;
    private ListView listView;
    private TextView emptyView, accountName;
    private ChatListAdapter adapter;
    private boolean contacts, opening, profilesLoaded, chatsLoaded;
    private ValueEventListener profilesListener, chatsListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        MessengerApp.initialize(this);
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser == null) {
            signOut();
            return;
        }

        uid = currentUser.getUid();
        data = new ChatData();
        contacts = savedInstanceState != null && savedInstanceState.getBoolean(SHOW_CONTACTS);

        setContentView(R.layout.activity_messenger);
        listView = findViewById(R.id.contactList);
        emptyView = findViewById(R.id.contactEmpty);
        accountName = findViewById(R.id.accountName);
        accountName.setText(currentUser.getEmail());
        adapter = new ChatListAdapter();
        listView.setAdapter(adapter);
        listView.setEmptyView(emptyView);
        listView.setOnItemClickListener((parent, view, position, id) ->
                openChat(visibleIds.get(position)));
        findViewById(R.id.showChats).setOnClickListener(view -> selectList(false));
        findViewById(R.id.showContacts).setOnClickListener(view -> selectList(true));
        findViewById(R.id.messengerMenu).setOnClickListener(this::showMenu);
        selectList(contacts);

        profilesListener = new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {
                profiles.clear();
                for (DataSnapshot entry : snapshot.getChildren()) {
                    Profile profile = entry.getValue(Profile.class);
                    if (profile != null) {
                        profiles.put(entry.getKey(), profile);
                    }
                }
                Profile me = profiles.get(uid);
                if (me != null) {
                    accountName.setText(me.name);
                }
                profilesLoaded = true;
                refreshList();
            }

            @Override
            public void onCancelled(DatabaseError error) {
                showLoadError();
            }
        };
        chatsListener = new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {
                chats.clear();
                for (DataSnapshot entry : snapshot.getChildren()) {
                    ChatSummary chat = entry.getValue(ChatSummary.class);
                    if (chat != null && chat.companionId != null) {
                        chats.add(chat);
                    }
                }
                chats.sort(Comparator.comparingLong((ChatSummary chat) -> chat.lastTime).reversed());
                chatsLoaded = true;
                refreshList();
            }

            @Override
            public void onCancelled(DatabaseError error) {
                showLoadError();
            }
        };
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (data != null) {
            data.profiles().addValueEventListener(profilesListener);
            data.chats(uid).addValueEventListener(chatsListener);
        }
    }

    @Override
    protected void onStop() {
        if (data != null) {
            data.profiles().removeEventListener(profilesListener);
            data.chats(uid).removeEventListener(chatsListener);
        }
        super.onStop();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        outState.putBoolean(SHOW_CONTACTS, contacts);
        super.onSaveInstanceState(outState);
    }

    private void selectList(boolean showContacts) {
        contacts = showContacts;
        findViewById(R.id.showChats).setSelected(!contacts);
        findViewById(R.id.showContacts).setSelected(contacts);
        refreshList();
    }

    private void refreshList() {
        visibleIds.clear();
        if (contacts) {
            for (String id : profiles.keySet()) {
                if (!uid.equals(id)) {
                    visibleIds.add(id);
                }
            }
            visibleIds.sort(Comparator.comparing(id -> profiles.get(id).name,
                    String.CASE_INSENSITIVE_ORDER));
        } else {
            for (ChatSummary chat : chats) {
                visibleIds.add(chat.companionId);
            }
        }
        if (contacts ? !profilesLoaded : !chatsLoaded) {
            emptyView.setText(R.string.loading_list);
        } else {
            emptyView.setText(contacts ? R.string.no_contacts : R.string.no_chats);
        }
        adapter.notifyDataSetChanged();
    }

    private void openChat(String companion) {
        if (opening) {
            return;
        }
        opening = true;
        data.openDialog(uid, companion).addOnCompleteListener(task -> {
            opening = false;
            if (isFinishing() || isDestroyed() || !getLifecycle().getCurrentState().isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED)) {
                return;
            }
            if (task.isSuccessful()) {
                Profile profile = profiles.get(companion);
                Intent intent = new Intent(this, ChatActivity.class);
                intent.putExtra(ChatData.COMPANION_ID, companion);
                intent.putExtra(ChatActivity.COMPANION_NAME,
                        profile == null ? getString(R.string.user_unknown) : profile.name);
                startActivity(intent);
            } else {
                Toast.makeText(this, R.string.chat_open_error, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showMenu(View anchor) {
        PopupMenu menu = new PopupMenu(this, anchor);
        menu.getMenu().add(R.string.open_practice_16).setOnMenuItemClickListener(item -> {
            startActivity(new Intent(this, MainActivity.class));
            return true;
        });
        menu.getMenu().add(R.string.sign_out).setOnMenuItemClickListener(item -> {
            signOut();
            return true;
        });
        menu.show();
    }

    private void signOut() {
        FirebaseAuth.getInstance().signOut();
        UserStaticInfo.profileId = null;
        startActivity(new Intent(this, SignActivity.class));
        finish();
    }

    private void showLoadError() {
        emptyView.setText(R.string.connection_error);
        Toast.makeText(this, R.string.connection_error, Toast.LENGTH_SHORT).show();
    }

    private class ChatListAdapter extends BaseAdapter {
        @Override
        public int getCount() {
            return visibleIds.size();
        }

        @Override
        public String getItem(int position) {
            return visibleIds.get(position);
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public View getView(int position, View view, ViewGroup parent) {
            if (view == null) {
                view = getLayoutInflater().inflate(R.layout.item_contact, parent, false);
            }
            Profile profile = profiles.get(getItem(position));
            TextView avatar = view.findViewById(R.id.contactInitial);
            TextView title = view.findViewById(R.id.contactName);
            TextView preview = view.findViewById(R.id.contactPreview);
            TextView time = view.findViewById(R.id.contactTime);
            String name = profile == null ? getString(R.string.user_unknown) : profile.name;
            avatar.setText(name.isEmpty() ? "?" : name.substring(0, name.offsetByCodePoints(0, 1)));
            title.setText(name);

            if (contacts) {
                preview.setText(profile == null ? "" : profile.state);
                time.setVisibility(View.GONE);
            } else {
                ChatSummary chat = chats.get(position);
                preview.setText(chat.lastMessage);
                time.setText(DateUtils.formatDateTime(MessengerActivity.this, chat.lastTime,
                        DateUtils.isToday(chat.lastTime) ? DateUtils.FORMAT_SHOW_TIME
                                : DateUtils.FORMAT_SHOW_DATE | DateUtils.FORMAT_ABBREV_MONTH));
                time.setVisibility(View.VISIBLE);
            }
            return view;
        }
    }
}
