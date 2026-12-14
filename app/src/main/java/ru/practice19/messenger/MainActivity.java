package ru.practice19.messenger;

import static ru.practice19.messenger.UserStaticInfo.POSITION;
import static ru.practice19.messenger.UserStaticInfo.users;

import android.content.Context;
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

public class MainActivity extends AppCompatActivity {
    ListView listView;
    Context context;
    LayoutInflater layoutInflater;
    UserListAdapter userListAdapter;

    //Панель профиля пользователя
    FrameLayout UserPanel;
    TextView NameTextView, StateTextView, AgeTextView;
    int positionActiveUser = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        new UserStaticInfo();
        Init();
        if (savedInstanceState != null) {
            positionActiveUser = savedInstanceState.getInt(POSITION, -1);
            if (positionActiveUser >= 0) {
                InitPanel(users.get(positionActiveUser));
                UserVisibility(true);
            }
        }
    }

    private void Init() {
        UserPanel = findViewById(R.id.userPanel);
        NameTextView = UserPanel.findViewById(R.id.NameTextView);
        StateTextView = UserPanel.findViewById(R.id.StateTextView);
        AgeTextView = UserPanel.findViewById(R.id.AgeTextView);
        listView = findViewById(R.id.listView);
        context = this;
        layoutInflater = LayoutInflater.from(context);
        userListAdapter = new UserListAdapter();
        listView.setAdapter(userListAdapter);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (positionActiveUser >= 0) {
            UpdateListAndUserPanel(users.get(positionActiveUser));
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        outState.putInt(POSITION, positionActiveUser);
        super.onSaveInstanceState(outState);
    }

    public void BackToList(View view) {
        UserVisibility(false);
        positionActiveUser = -1;
    }

    private void UserVisibility(boolean visible) {
        if (visible)
            UserPanel.setVisibility(View.VISIBLE);
        else
            UserPanel.setVisibility(View.GONE);
    }

    private void InitPanel(User item) {
        NameTextView.setText(item.getName());
        StateTextView.setText(item.getState());
        AgeTextView.setText(String.valueOf(item.getAge()));
    }

    public void GoToUserProfile(int position) {
        //намерение открытия UserActivity
        Intent intent = new Intent(context, UserActivity.class);
        //передаём в активити позицию элемента списка
        intent.putExtra(POSITION, position);
        startActivity(intent);
    }

    public void EditUser(View view) {
        GoToUserProfile(positionActiveUser);
    }

    public void UpdateListAndUserPanel(User user) {
        userListAdapter.notifyDataSetChanged();
        InitPanel(user);
    }

    private class UserListAdapter extends BaseAdapter {
        /** Возвращает длину списка пользователей */
        @Override
        public int getCount() {
            return users.size();
        }

        /** Возвращает объект из списка пользователей */
        @Override
        public User getItem(int position) {
            return users.get(position);
        }

        /** Возвращает позицию объекта в списке пользователей */
        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public View getView(int position, View currentView, ViewGroup parent) {
            //пользователь из списка
            User currentUser = getItem(position);
            //"наполняем" view разметкой "item_user"
            currentView = layoutInflater.inflate(R.layout.item_user, parent, false);
            //получем NameTextView из currentView(который содержит R.layout.item_user)
            TextView nameView = currentView.findViewById(R.id.NameTextView);
            //получем StateTextView из currentView(который содержит R.layout.item_user)
            TextView stateView = currentView.findViewById(R.id.StateTextView);
            //устанавливаем нужный текст
            nameView.setText(currentUser.getName());
            stateView.setText(currentUser.getState());

            //получем StateRound из currentView(который содержит R.layout.item_user)
            FrameLayout StateRound = currentView.findViewById(R.id.StateRound);
            //установка отображения статуса сигнала
            switch (currentUser.getStateSignal())
            {
                case 0:
                    StateRound.setBackgroundResource(R.drawable.back_offline);
                    break;
                case 1:
                    StateRound.setBackgroundResource(R.drawable.back_online);
                    break;
                case 2:
                    StateRound.setBackgroundResource(R.drawable.back_departed);
                    break;
            }

            currentView.setOnClickListener((view) -> {
                positionActiveUser = position;
                InitPanel(getItem(position));
                UserVisibility(true);
            });

            //возвращаем отображаемый элемент списка
            return currentView;
        }
    }
}
