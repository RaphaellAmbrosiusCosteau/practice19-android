package ru.practice19.messenger;

import com.google.android.gms.tasks.Task;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ServerValue;

import java.util.HashMap;
import java.util.Map;

final class ChatData {
    static final String CHAT_LIST = "Chats";
    static final String MESSAGES = "Messages";
    private static final String DIALOGS = "Dialogs";
    static final String COMPANION_ID = "companionId";
    static final String DIALOG_ID = "dialogId";

    private final DatabaseReference root = FirebaseDatabase.getInstance().getReference();

    static String dialogId(String uid, String companionId) {
        return firstId(uid, companionId) + "~" + secondId(uid, companionId);
    }

    private static String firstId(String uid, String companionId) {
        return uid.compareTo(companionId) < 0 ? uid : companionId;
    }

    private static String secondId(String uid, String companionId) {
        return uid.compareTo(companionId) < 0 ? companionId : uid;
    }

    Task<Void> openDialog(String uid, String companionId) {
        Map<String, String> participants = new HashMap<>();
        participants.put("firstId", firstId(uid, companionId));
        participants.put("secondId", secondId(uid, companionId));
        return root.child(DIALOGS).child(dialogId(uid, companionId)).setValue(participants);
    }

    DatabaseReference profiles() {
        return root.child(UserStaticInfo.USERS_PROFILE_INFO);
    }

    DatabaseReference chats(String uid) {
        return root.child(CHAT_LIST).child(uid);
    }

    DatabaseReference messages(String dialogId) {
        return root.child(MESSAGES).child(dialogId);
    }

    Task<Void> send(String uid, String companionId, String text, boolean forwarded) {
        String dialogId = dialogId(uid, companionId);
        String messageId = messages(dialogId).push().getKey();

        Map<String, Object> message = new HashMap<>();
        message.put("id", messageId);
        message.put("senderId", uid);
        message.put("text", text);
        message.put("timestamp", ServerValue.TIMESTAMP);
        message.put("forwarded", forwarded);

        // Сообщение и оба превью обновляются одним запросом.
        Map<String, Object> changes = new HashMap<>();
        changes.put(MESSAGES + "/" + dialogId + "/" + messageId, message);
        changes.put(CHAT_LIST + "/" + uid + "/" + dialogId, preview(companionId, text, forwarded));
        changes.put(CHAT_LIST + "/" + companionId + "/" + dialogId, preview(uid, text, forwarded));
        return root.updateChildren(changes);
    }

    private Map<String, Object> preview(String companionId, String text, boolean forwarded) {
        Map<String, Object> preview = new HashMap<>();
        preview.put(COMPANION_ID, companionId);
        preview.put("lastMessage", forwarded ? "Переслано: " + text : text);
        preview.put("lastTime", ServerValue.TIMESTAMP);
        return preview;
    }
}
