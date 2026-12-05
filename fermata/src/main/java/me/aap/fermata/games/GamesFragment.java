package me.aap.fermata.games;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.List;

import me.aap.fermata.R;
import me.aap.fermata.ui.fragment.MainActivityFragment;

/** Offline games for the phone and the car screen; playable only while parked in a car. */
public class GamesFragment extends MainActivityFragment {
	private final List<GameScreen> games = List.of(new MergeScreen(), new MemoryScreen(),
			new TicTacToeScreen(), new SnakeScreen());
	@Nullable private GamesView view;

	@Override
	public int getFragmentId() {
		return R.id.games_fragment;
	}

	@Override
	public CharSequence getFragmentTitle() {
		return getResources().getString(R.string.games_title);
	}

	@Nullable
	@Override
	public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
			@Nullable Bundle savedInstanceState) {
		return view = new GamesView(inflater.getContext(), getActivityDelegate().isCarActivity(), games);
	}

	@Override
	public void onDestroyView() {
		view = null;
		super.onDestroyView();
	}

	@Override
	public boolean onBackPressed() {
		return ((view != null) && view.back()) || super.onBackPressed();
	}
}
