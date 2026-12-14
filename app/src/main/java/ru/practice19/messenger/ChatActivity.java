package ru.practice19.messenger;

import android.os.Bundle;
import android.text.format.DateFormat;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class ChatActivity extends AppCompatActivity {
    static final String COMPANION_NAME = "companionName";
    private final List<Message> messages = new ArrayList<>();
    private DatabaseReference messageRef;
    private ChatData data;
    private String uid, companionId;
    private EditText input;
    private Button sendButton;
    private TextView emptyView;
    private RecyclerView recycler;
    private MessageAdapter adapter;
    private ValueEventListener listener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        MessengerApp.initialize(this);
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        companionId = getIntent().getStringExtra(ChatData.COMPANION_ID);
        if (currentUser == null || companionId == null) {
            finish();
            return;
        }

        uid = currentUser.getUid();
        data = new ChatData();
        messageRef = data.messages(ChatData.dialogId(uid, companionId));
        setContentView(R.layout.activity_chat);
        TextView title = findViewById(R.id.chatName);
        title.setText(getIntent().getStringExtra(COMPANION_NAME));
        findViewById(R.id.chatBack).setOnClickListener(view -> finish());
        input = findViewById(R.id.messageInput);
        sendButton = findViewById(R.id.messageSend);
        emptyView = findViewById(R.id.messageEmpty);
        recycler = findViewById(R.id.messageList);

        LinearLayoutManager layout = new LinearLayoutManager(this);
        layout.setStackFromEnd(true);
        recycler.setLayoutManager(layout);
        adapter = new MessageAdapter();
        recycler.setAdapter(adapter);
        sendButton.setOnClickListener(view -> sendMessage());

        listener = new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {
                int oldSize = messages.size();
                boolean atEnd = oldSize == 0 || layout.findLastVisibleItemPosition() >= oldSize - 2;
                messages.clear();
                for (DataSnapshot entry : snapshot.getChildren()) {
                    Message message = entry.getValue(Message.class);
                    if (message != null) {
                        messages.add(message);
                    }
                }
                messages.sort(Comparator.comparingLong((Message m) -> m.timestamp)
                        .thenComparing(m -> m.id));
                adapter.notifyDataSetChanged();
                emptyView.setText(R.string.no_messages);
                emptyView.setVisibility(messages.isEmpty() ? View.VISIBLE : View.GONE);
                if (atEnd && !messages.isEmpty()) {
                    recycler.scrollToPosition(messages.size() - 1);
                }
            }

            @Override
            public void onCancelled(DatabaseError error) {
                emptyView.setText(R.string.connection_error);
                emptyView.setVisibility(View.VISIBLE);
            }
        };
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (messageRef != null) {
            messageRef.addValueEventListener(listener);
        }
    }

    @Override
    protected void onStop() {
        if (messageRef != null) {
            messageRef.removeEventListener(listener);
        }
        super.onStop();
    }

    private void sendMessage() {
        String draft = input.getText().toString();
        String text = draft.trim();
        if (text.isEmpty()) {
            return;
        }

        sendButton.setEnabled(false);
        data.send(uid, companionId, text, false).addOnCompleteListener(task -> {
            if (isFinishing() || isDestroyed()) {
                return;
            }
            sendButton.setEnabled(true);
            if (task.isSuccessful()) {
                if (input.getText().toString().equals(draft)) {
                    input.setText("");
                }
                if (!messages.isEmpty()) {
                    recycler.scrollToPosition(messages.size() - 1);
                }
            } else {
                Toast.makeText(this, R.string.send_error, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showMessageMenu(Message message) {
        new AlertDialog.Builder(this)
                .setItems(new String[]{getString(R.string.forward)}, (dialog, button) -> pickDialog(message))
                .show();
    }

    private void pickDialog(Message message) {
        data.chats(uid).get().addOnSuccessListener(this, snapshot -> {
            List<ChatSummary> targets = new ArrayList<>();
            for (DataSnapshot entry : snapshot.getChildren()) {
                ChatSummary chat = entry.getValue(ChatSummary.class);
                if (chat != null && chat.companionId != null && !companionId.equals(chat.companionId)) {
                    targets.add(chat);
                }
            }
            if (targets.isEmpty()) {
                Toast.makeText(this, R.string.no_forward_targets, Toast.LENGTH_LONG).show();
                return;
            }

            targets.sort(Comparator.comparingLong((ChatSummary chat) -> chat.lastTime).reversed());
            data.profiles().get().addOnSuccessListener(this, profiles -> showTargets(message, targets, profiles))
                    .addOnFailureListener(this, error ->
                            Toast.makeText(this, R.string.connection_error, Toast.LENGTH_SHORT).show());
        }).addOnFailureListener(this, error ->
                Toast.makeText(this, R.string.connection_error, Toast.LENGTH_SHORT).show());
    }

    private void showTargets(Message message, List<ChatSummary> targets, DataSnapshot profiles) {
        CharSequence[] names = new CharSequence[targets.size()];
        for (int i = 0; i < targets.size(); i++) {
            Profile profile = profiles.child(targets.get(i).companionId).getValue(Profile.class);
            names[i] = profile == null ? getString(R.string.user_unknown)
                    : getString(R.string.forward_target, profile.name, profile.login);
        }

        new AlertDialog.Builder(this)
                .setTitle(R.string.choose_dialog)
                .setItems(names, (dialog, position) -> forwardMessage(message, targets.get(position)))
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void forwardMessage(Message message, ChatSummary target) {
        data.send(uid, target.companionId, message.text, true).addOnCompleteListener(this, task ->
                Toast.makeText(this, task.isSuccessful() ? R.string.forwarded_success : R.string.send_error,
                        Toast.LENGTH_SHORT).show());
    }

    private class MessageAdapter extends RecyclerView.Adapter<MessageHolder> {
        @NonNull
        @Override
        public MessageHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_message, parent, false);
            return new MessageHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull MessageHolder holder, int position) {
            Message message = messages.get(position);
            boolean outgoing = uid.equals(message.senderId);
            LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) holder.bubble.getLayoutParams();
            params.gravity = outgoing ? Gravity.END : Gravity.START;
            holder.bubble.setLayoutParams(params);
            holder.bubble.setBackgroundResource(outgoing ? R.drawable.bubble_outgoing : R.drawable.bubble_incoming);
            holder.forwarded.setVisibility(message.forwarded ? View.VISIBLE : View.GONE);
            holder.text.setText(message.text);
            holder.time.setText(DateFormat.getTimeFormat(ChatActivity.this).format(message.timestamp));
            holder.bubble.setOnLongClickListener(view -> {
                showMessageMenu(message);
                return true;
            });
        }

        @Override
        public int getItemCount() {
            return messages.size();
        }
    }

    private static class MessageHolder extends RecyclerView.ViewHolder {
        final View bubble;
        final TextView forwarded, text, time;

        MessageHolder(View item) {
            super(item);
            bubble = item.findViewById(R.id.messageBubble);
            forwarded = item.findViewById(R.id.messageForwarded);
            text = item.findViewById(R.id.messageText);
            time = item.findViewById(R.id.messageTime);
        }
    }
}
