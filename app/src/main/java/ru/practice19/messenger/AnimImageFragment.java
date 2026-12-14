package ru.practice19.messenger;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;

import androidx.fragment.app.Fragment;

public class AnimImageFragment extends Fragment {
    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_anim_image, container, false);
        Init(view);
        return view;
    }

    private void Init(View view) {
        Animation animation = AnimationUtils.loadAnimation(requireContext(), R.anim.logo_rotate_animation);
        view.findViewById(R.id.imageForLoaded).startAnimation(animation);
    }

    @Override
    public void onDestroyView() {
        if (getView() != null) {
            getView().findViewById(R.id.imageForLoaded).clearAnimation();
        }
        super.onDestroyView();
    }
}
